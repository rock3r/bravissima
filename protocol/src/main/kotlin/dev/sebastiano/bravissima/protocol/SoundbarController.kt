package dev.sebastiano.bravissima.protocol

import dev.sebastiano.bravissima.protocol.model.FeatureAvailability
import dev.sebastiano.bravissima.protocol.model.FeatureCodec
import dev.sebastiano.bravissima.protocol.model.FeatureSnapshot
import dev.sebastiano.bravissima.protocol.model.FeatureValue
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.protocol.model.SoundbarState
import dev.sebastiano.bravissima.protocol.model.toggleOnOrNull
import dev.sebastiano.bravissima.protocol.transport.DeviceEndpoint
import dev.sebastiano.bravissima.protocol.transport.SoundbarConnectionException
import dev.sebastiano.bravissima.protocol.transport.SoundbarTimeoutException
import dev.sebastiano.bravissima.protocol.transport.SoundbarTransport
import dev.sebastiano.bravissima.protocol.transport.TransportEvent
import dev.sebastiano.bravissima.protocol.transport.TransportException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonPrimitive
import java.util.concurrent.ConcurrentHashMap

/**
 * Owns one soundbar connection and exposes an immutable [SoundbarState].
 *
 * Accountless flow: connect TCP 33336 → check `system.externalcontrol` → if off, enable it
 * (when allowed) → probe the Bar 9 feature catalogue → fetch values. Notifications update
 * state; writes are optimistic and roll back on refusal/timeout/disconnect; DRC and Auto
 * Volume are polled because the bar does not push them.
 */
class SoundbarController(
    private val scope: CoroutineScope,
    private val transportFactory: (DeviceEndpoint) -> SoundbarTransport,
    private val clock: () -> Long = System::currentTimeMillis,
    private val pollIntervalMs: Long = 20_000,
) {
    private val lifecycleMutex = Mutex()
    private val writeMutex = Mutex()
    private val _state = MutableStateFlow(SoundbarState())
    val state: StateFlow<SoundbarState> = _state.asStateFlow()

    private var transport: SoundbarTransport? = null
    private val pendingLock = Any()
    private val pendingSeq = HashMap<SoundbarFeature, Long>()
    private val pendingRaw = HashMap<SoundbarFeature, String>()
    private var nextSeq = 0L
    private var eventsJob: Job? = null
    private var pollJob: Job? = null
    private var closingIntentionally = false

    /**
     * Connects and syncs. When External Control is off, [enableExternalControl] controls
     * whether the app may flip it on (the approved first-connect behavior). Returns true when
     * the bar is connected and its state is usable.
     */
    suspend fun connect(
        endpoint: DeviceEndpoint,
        enableExternalControl: Boolean = true,
    ): Boolean = lifecycleMutex.withLock {
        closeInternal()
        synchronized(pendingLock) {
            pendingSeq.clear()
            pendingRaw.clear()
        }
        val previous = _state.value
        _state.value = SoundbarState(
            link = LinkPhase.CONNECTING,
            host = endpoint.host,
            // Warm reconnect: keep last-known values visible (disabled) while resyncing.
            features = if (previous.host == endpoint.host) previous.features else emptyMap(),
            updatedAtMillis = clock(),
        )
        val t = transportFactory(endpoint)
        try {
            t.connect()
        } catch (e: CancellationException) {
            runCatching { t.close() }
            throw e
        } catch (e: Exception) {
            _state.update {
                it.copy(link = LinkPhase.DISCONNECTED, lastError = friendlyMessage(e), updatedAtMillis = clock())
            }
            runCatching { t.close() }
            return false
        }
        transport = t
        closingIntentionally = false
        eventsJob = scope.launch(start = CoroutineStart.UNDISPATCHED) { t.events.collect { handleEvent(it) } }
        try {
            val externalOk = bootstrapExternalControl(t, enableExternalControl)
            if (externalOk) {
                probeFeatures(t)
            } else {
                _state.update {
                    it.copy(
                        lastError = "External Control is off. Enable it to control the soundbar.",
                        updatedAtMillis = clock(),
                    )
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _state.update { it.copy(lastError = friendlyMessage(e), updatedAtMillis = clock()) }
        }
        // Publish CONNECTED only after bootstrap + full probe so screens/widgets never
        // flash a half-populated ("Connected" with missing controls) state. A transport
        // timeout/error during bootstrap leaves the link DISCONNECTED so the UI keeps its
        // reconnecting surface and the repository retries; only the deliberate
        // "External Control is off" diagnostic keeps the transport-connected state.
        val errorNow = _state.value.lastError
        val externalControlOnly = errorNow?.startsWith("External Control is off") == true
        val promoteConnected = errorNow == null || externalControlOnly
        _state.update { st ->
            if (st.link == LinkPhase.CONNECTING) {
                st.copy(
                    link = if (promoteConnected) LinkPhase.CONNECTED else LinkPhase.DISCONNECTED,
                    connectedAtMillis = if (promoteConnected) clock() else st.connectedAtMillis,
                    updatedAtMillis = clock(),
                )
            } else {
                st
            }
        }
        if (_state.value.link == LinkPhase.CONNECTED && _state.value.lastError == null) {
            startPolling(t)
        }
        _state.value.link == LinkPhase.CONNECTED && _state.value.lastError == null
    }

    private suspend fun bootstrapExternalControl(t: SoundbarTransport, allowEnable: Boolean): Boolean {
        val initial = t.get(SoundbarFeature.EXTERNAL_CONTROL.wireKey)
        putSnapshot(SoundbarFeature.EXTERNAL_CONTROL, initial)
        return when {
            initial.equals("on", ignoreCase = true) -> true
            initial.equals("off", ignoreCase = true) -> {
                if (!allowEnable) return false
                val ack = t.set(SoundbarFeature.EXTERNAL_CONTROL.wireKey, JsonPrimitive("on"))
                if (!ack.equals("ACK", ignoreCase = true)) {
                    putSnapshot(SoundbarFeature.EXTERNAL_CONTROL, "off")
                    return false
                }
                val check = t.get(SoundbarFeature.EXTERNAL_CONTROL.wireKey)
                putSnapshot(SoundbarFeature.EXTERNAL_CONTROL, check)
                check.equals("on", ignoreCase = true)
            }
            // Unknown feature (ERR/NAK) on another model: let the probe reveal what works.
            else -> true
        }
    }

    private suspend fun probeFeatures(t: SoundbarTransport) {
        if (_state.value.link == LinkPhase.DISCONNECTED) return
        val features = SoundbarFeature.probeOrder.filter { it != SoundbarFeature.EXTERNAL_CONTROL }
        // Pipelined reads: the transport paces writes but allows multiple replies in flight,
        // so the whole probe finishes in roughly one bar processing pass instead of N RTTs.
        val probed = LinkedHashMap<SoundbarFeature, FeatureSnapshot>()
        val results = coroutineScope {
            features.map { feature ->
                async {
                    try {
                        val raw = t.get(feature.wireKey)
                        feature to snapshotFromRaw(feature, raw, clock())
                    } catch (_: SoundbarTimeoutException) {
                        // Leave UNKNOWN; a single slow feature must not abort the whole sync.
                        null
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        if (_state.value.link != LinkPhase.DISCONNECTED) {
                            _state.update { it.copy(lastError = friendlyMessage(e), updatedAtMillis = clock()) }
                        }
                        null
                    }
                }
            }.awaitAll()
        }
        results.forEach { pair ->
            if (pair != null) probed[pair.first] = pair.second
        }
        if (probed.isNotEmpty()) {
            val now = clock()
            _state.update { st ->
                // Publish one complete capability snapshot so screens never flash a
                // half-probed UI; keep newer notification values that arrived meanwhile.
                val merged = LinkedHashMap(probed)
                st.features.forEach { (feature, existing) ->
                    val fromProbe = merged[feature]
                    if (fromProbe == null || existing.updatedAtMillis >= fromProbe.updatedAtMillis) {
                        merged[feature] = existing
                    }
                }
                st.copy(features = merged, updatedAtMillis = now)
            }
        }
    }

    private fun startPolling(t: SoundbarTransport) {
        pollJob?.cancel()
        if (pollIntervalMs <= 0) return
        pollJob = scope.launch {
            while (true) {
                delay(pollIntervalMs)
                pollOnce()
            }
        }
    }

    /** Fetch the features the bar does not push (`audio.drangecomp`, `audio.aav`). */
    suspend fun pollOnce() {
        val t = transport ?: return
        if (_state.value.link != LinkPhase.CONNECTED) return
        for (feature in SoundbarFeature.entries.filter { it.polls && it.writable }) {
            if (!_state.value.supports(feature)) continue
            try {
                putSnapshot(feature, t.get(feature.wireKey))
            } catch (e: CancellationException) {
                throw e
            } catch (_: SoundbarTimeoutException) {
                // ignore transient poll failure
            } catch (_: Exception) {
                return
            }
        }
    }

    /**
     * Accountless Bluetooth pairing sequence observed on BRAVIA Theatre models:
     * switch input to Bluetooth, set `bluetooth.mode` to `Off`, pause 500 ms, then `RX`.
     * Restores the previous input if the bar refuses the sequence. Returns true when the
     * bar acknowledged the final step; the bar's pairing window then runs on its own.
     */
    suspend fun startBluetoothPairing(): Boolean {
        val snapshot = _state.value
        if (snapshot.link != LinkPhase.CONNECTED) return false
        val previousInput = snapshot.choice(SoundbarFeature.INPUT)
        val switchedInput = previousInput != "bluetooth"
        if (switchedInput && !set(SoundbarFeature.INPUT, FeatureValue.Choice("bluetooth"))) {
            return false
        }
        val offOk = set(SoundbarFeature.BT_MODE, FeatureValue.Text("Off"))
        if (!offOk) {
            if (switchedInput && previousInput != null) {
                set(SoundbarFeature.INPUT, FeatureValue.Choice(previousInput))
            }
            return false
        }
        delay(500)
        val rxOk = set(SoundbarFeature.BT_MODE, FeatureValue.Text("RX"))
        if (!rxOk && switchedInput && previousInput != null) {
            set(SoundbarFeature.INPUT, FeatureValue.Choice(previousInput))
        }
        return rxOk
    }

    /** Refresh a single feature from the device. */
    suspend fun refresh(feature: SoundbarFeature): Boolean {
        val t = transport ?: return false
        return try {
            putSnapshot(feature, t.get(feature.wireKey))
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }
    }

    /** Re-run the capability/value probe (e.g. after enabling External Control). */
    suspend fun refreshAll(): Boolean {
        val t = transport ?: return false
        return try {
            // Refresh must observe, not reverse, a deliberate External Control opt-out.
            val externalOk = bootstrapExternalControl(t, allowEnable = false)
            if (externalOk) {
                probeFeatures(t)
                if (_state.value.link == LinkPhase.CONNECTED) {
                    _state.update { it.copy(lastError = null) }
                    startPolling(t)
                }
            } else {
                _state.update {
                    it.copy(lastError = "External Control is off. Enable it to control the soundbar.")
                }
            }
            externalOk && _state.value.link == LinkPhase.CONNECTED
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _state.update { it.copy(lastError = friendlyMessage(e)) }
            false
        }
    }

    /**
     * Optimistically applies [value] synchronously before any suspension, then sends it to
     * the device under a serialized writer. Rapid taps update the UI immediately; stale
     * intermediate writes are coalesced and their notifications ignored so the latest intent
     * never flashes back to an older value. Rollback happens only if the latest attempt fails.
     */
    suspend fun set(feature: SoundbarFeature, value: FeatureValue): Boolean {
        if (!feature.writable) return false
        val jsonValue = FeatureCodec.encodeJson(feature, value) ?: return false
        val raw = FeatureCodec.encodeRaw(feature.spec, value) ?: return false
        val now = clock()
        val seq: Long
        val previous: FeatureSnapshot?
        synchronized(pendingLock) {
            if (transport == null) return false
            nextSeq += 1
            seq = nextSeq
            previous = _state.value.features[feature]
            pendingSeq[feature] = seq
            pendingRaw[feature] = raw
            _state.update { st ->
                st.copy(
                    features = st.features + (feature to FeatureSnapshot(raw, value, FeatureAvailability.AVAILABLE, now)),
                    pendingWrites = pendingSeq.keys.toSet(),
                    lastError = null,
                    updatedAtMillis = now,
                )
            }
        }
        return writeMutex.withLock {
            val latest = synchronized(pendingLock) { pendingSeq[feature] == seq }
            if (!latest) {
                // Superseded by a newer tap before our turn on the wire: skip entirely.
                return@withLock true
            }
            val t = transport ?: run {
                failLatestWrite(feature, seq, previous, "Not connected to the soundbar")
                return@withLock false
            }
            try {
                val reply = t.set(feature.wireKey, jsonValue)
                if (reply.equals("ACK", ignoreCase = true)) {
                    if (!feature.notifies) {
                        try {
                            putSnapshot(feature, t.get(feature.wireKey))
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            // Keep the optimistic value; polling will reconcile.
                        }
                    }
                    finishWrite(feature, seq)
                    true
                } else {
                    failLatestWrite(feature, seq, previous, "The soundbar refused to change ${feature.wireKey} ($reply)")
                    false
                }
            } catch (e: CancellationException) {
                failLatestWrite(feature, seq, previous, "Change cancelled")
                throw e
            } catch (e: Exception) {
                failLatestWrite(feature, seq, previous, friendlyMessage(e))
                false
            }
        }
    }

    private fun finishWrite(feature: SoundbarFeature, seq: Long) {
        synchronized(pendingLock) {
            if (pendingSeq[feature] != seq) return
            pendingSeq.remove(feature)
            pendingRaw.remove(feature)
            val pending = pendingSeq.keys.toSet()
            _state.update { it.copy(pendingWrites = pending, updatedAtMillis = clock()) }
        }
    }

    private fun failLatestWrite(feature: SoundbarFeature, seq: Long, previous: FeatureSnapshot?, message: String) {
        synchronized(pendingLock) {
            if (pendingSeq[feature] != seq) return // a newer tap superseded this attempt
            pendingSeq.remove(feature)
            pendingRaw.remove(feature)
            val pending = pendingSeq.keys.toSet()
            _state.update { st ->
                val features = if (previous == null) st.features - feature else st.features + (feature to previous)
                st.copy(features = features, pendingWrites = pending, lastError = message, updatedAtMillis = clock())
            }
        }
    }

    /**
     * Selects a Voice zoom option as one combined change: null turns Voice zoom off;
     * 0/1/2 turns it on and sets the device level. Both features update optimistically
     * together and roll back together if either command is refused.
     */
    suspend fun setVoiceZoom(level: Int?): Boolean {
        if (level == null) return set(SoundbarFeature.VOICE_ZOOM, FeatureValue.Toggle(false))
        return setCombined(
            listOf(
                SoundbarFeature.VOICE_ZOOM to FeatureValue.Toggle(true),
                SoundbarFeature.VOICE_ZOOM_LEVEL to FeatureValue.Level(level.coerceIn(0, 2)),
            ),
        )
    }

    private suspend fun setCombined(requests: List<Pair<SoundbarFeature, FeatureValue>>): Boolean {
        if (requests.isEmpty()) return false
        val encoded = requests.map { (feature, value) ->
            if (!feature.writable) return false
            val json = FeatureCodec.encodeJson(feature, value) ?: return false
            val raw = FeatureCodec.encodeRaw(feature.spec, value) ?: return false
            Triple(feature, value, json to raw)
        }
        val now = clock()
        val seq: Long
        val previous: Map<SoundbarFeature, FeatureSnapshot?>
        synchronized(pendingLock) {
            if (transport == null) return false
            nextSeq += 1
            seq = nextSeq
            previous = encoded.associate { (feature, _, _) -> feature to _state.value.features[feature] }
            encoded.forEach { (feature, value, pair) ->
                pendingSeq[feature] = seq
                pendingRaw[feature] = pair.second
                _state.update { st ->
                    st.copy(
                        features = st.features + (feature to FeatureSnapshot(pair.second, value, FeatureAvailability.AVAILABLE, now)),
                        pendingWrites = pendingSeq.keys.toSet(),
                        lastError = null,
                        updatedAtMillis = now,
                    )
                }
            }
        }
        return writeMutex.withLock {
            val latest = synchronized(pendingLock) { encoded.any { (feature, _, _) -> pendingSeq[feature] == seq } }
            if (!latest) return@withLock true
            val t = transport ?: run {
                failCombined(encoded.map { it.first }, previous, seq, "Not connected to the soundbar")
                return@withLock false
            }
            try {
                for ((feature, _, pair) in encoded) {
                    val reply = t.set(feature.wireKey, pair.first)
                    if (!reply.equals("ACK", ignoreCase = true)) {
                        // If the first command turned Voice zoom on, best-effort turn it back off.
                        val wasOff = previous[SoundbarFeature.VOICE_ZOOM]?.value?.toggleOnOrNull != true
                        if (wasOff && encoded.any { it.first == SoundbarFeature.VOICE_ZOOM }) {
                            runCatching { t.set(SoundbarFeature.VOICE_ZOOM.wireKey, JsonPrimitive("off")) }
                        }
                        failCombined(encoded.map { it.first }, previous, seq, "The soundbar refused to change ${feature.wireKey} ($reply)")
                        return@withLock false
                    }
                }
                encoded.forEach { (feature, _, _) ->
                    if (!feature.notifies) {
                        runCatching { putSnapshot(feature, t.get(feature.wireKey)) }
                    }
                }
                finishCombined(encoded.map { it.first }, seq)
                true
            } catch (e: CancellationException) {
                failCombined(encoded.map { it.first }, previous, seq, "Change cancelled")
                throw e
            } catch (e: Exception) {
                failCombined(encoded.map { it.first }, previous, seq, friendlyMessage(e))
                false
            }
        }
    }

    private fun finishCombined(features: List<SoundbarFeature>, seq: Long) {
        synchronized(pendingLock) {
            var any = false
            features.forEach { feature ->
                if (pendingSeq[feature] == seq) {
                    pendingSeq.remove(feature)
                    pendingRaw.remove(feature)
                    any = true
                }
            }
            if (!any) return
            val pending = pendingSeq.keys.toSet()
            _state.update { it.copy(pendingWrites = pending, updatedAtMillis = clock()) }
        }
    }

    private fun failCombined(
        features: List<SoundbarFeature>,
        previous: Map<SoundbarFeature, FeatureSnapshot?>,
        seq: Long,
        message: String,
    ) {
        synchronized(pendingLock) {
            val matching = features.filter { pendingSeq[it] == seq }
            if (matching.isEmpty()) return
            matching.forEach { pendingSeq.remove(it); pendingRaw.remove(it) }
            val pending = pendingSeq.keys.toSet()
            _state.update { st ->
                val restored = LinkedHashMap(st.features)
                matching.forEach { feature ->
                    val prev = previous[feature]
                    if (prev == null) restored.remove(feature) else restored[feature] = prev
                }
                st.copy(
                    features = restored,
                    pendingWrites = pending,
                    lastError = message,
                    updatedAtMillis = clock(),
                )
            }
        }
    }

    /** Records a user-visible error without changing the session state. */
    fun reportError(message: String?) {
        _state.update { it.copy(lastError = message) }
    }

    suspend fun toggle(feature: SoundbarFeature): Boolean {
        if (feature.spec !is dev.sebastiano.bravissima.protocol.model.ValueSpec.Toggle) return false
        val current = _state.value.snapshot(feature).value?.toggleOnOrNull ?: return false
        return set(feature, FeatureValue.Toggle(!current))
    }

    private suspend fun handleEvent(event: TransportEvent) {
        when (event) {
            is TransportEvent.Notification -> {
                val feature = SoundbarFeature.byWireKey[event.feature] ?: return
                val pendingTarget = synchronized(pendingLock) { pendingRaw[feature] }
                // While a newer local intent is pending, ignore intermediate notify values
                // from an older queued write so the UI never flashes back.
                if (pendingTarget != null && pendingTarget != event.value) return
                val snapshot = snapshotFromRaw(feature, event.value, clock())
                _state.update { st ->
                    st.copy(
                        features = st.features + (feature to snapshot),
                        updatedAtMillis = clock(),
                    )
                }
            }
            is TransportEvent.Closed -> {
                if (closingIntentionally) return
                pollJob?.cancel()
                pollJob = null
                synchronized(pendingLock) {
                    pendingSeq.clear()
                    pendingRaw.clear()
                }
                _state.update { st ->
                    st.copy(
                        link = LinkPhase.DISCONNECTED,
                        lastError = event.cause?.let(::friendlyMessage) ?: "Connection to the soundbar was lost",
                        pendingWrites = emptySet(),
                        updatedAtMillis = clock(),
                    )
                }
            }
        }
    }

    private fun putSnapshot(feature: SoundbarFeature, raw: String) {
        val snapshot = snapshotFromRaw(feature, raw, clock())
        _state.update { st ->
            st.copy(
                features = st.features + (feature to snapshot),
                updatedAtMillis = snapshot.updatedAtMillis,
            )
        }
    }

    private fun snapshotFromRaw(feature: SoundbarFeature, raw: String, now: Long): FeatureSnapshot =
        if (FeatureCodec.isRefusal(raw)) {
            FeatureSnapshot(raw = raw, value = null, availability = FeatureAvailability.REFUSED, updatedAtMillis = now)
        } else {
            FeatureSnapshot(
                raw = raw,
                value = FeatureCodec.parse(feature, raw),
                availability = FeatureAvailability.AVAILABLE,
                updatedAtMillis = now,
            )
        }

    /** Clears the transient error banner without touching the connection. */
    fun clearError() {
        _state.update { it.copy(lastError = null) }
    }

    suspend fun disconnect() {
        lifecycleMutex.withLock { closeInternal() }
    }

    private suspend fun closeInternal() {
        closingIntentionally = true
        pollJob?.cancel()
        pollJob = null
        val eJob = eventsJob
        eventsJob = null
        eJob?.cancelAndJoin()
        val t = transport
        transport = null
        runCatching { t?.close() }
        closingIntentionally = false
        synchronized(pendingLock) {
            pendingSeq.clear()
            pendingRaw.clear()
        }
        _state.update {
            it.copy(
                link = LinkPhase.DISCONNECTED,
                pendingWrites = emptySet(),
                updatedAtMillis = clock(),
            )
        }
    }

    private fun friendlyMessage(e: Throwable): String = when (e) {
        is SoundbarTimeoutException -> "The soundbar did not respond in time"
        is SoundbarConnectionException -> e.message ?: "Could not reach the soundbar"
        is TransportException -> e.message ?: "Connection error"
        else -> listOfNotNull(
            e::class.simpleName?.takeIf { it.isNotBlank() },
            e.message?.takeIf { it.isNotBlank() },
        ).joinToString(": ").ifBlank { "Unable to talk to the soundbar" }
    }
}
