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
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonPrimitive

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
        // flash a half-populated ("Connected" with missing controls) state.
        _state.update { st ->
            if (st.link == LinkPhase.CONNECTING) {
                st.copy(
                    link = LinkPhase.CONNECTED,
                    connectedAtMillis = clock(),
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
        val probed = LinkedHashMap<SoundbarFeature, FeatureSnapshot>()
        try {
            for (feature in SoundbarFeature.probeOrder) {
                if (feature == SoundbarFeature.EXTERNAL_CONTROL) continue
                if (_state.value.link == LinkPhase.DISCONNECTED) break
                try {
                    val raw = t.get(feature.wireKey)
                    probed[feature] = snapshotFromRaw(feature, raw, clock())
                } catch (e: SoundbarTimeoutException) {
                    // Leave UNKNOWN; a single slow feature must not abort the whole sync.
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (_state.value.link == LinkPhase.DISCONNECTED) break
                    _state.update { it.copy(lastError = friendlyMessage(e), updatedAtMillis = clock()) }
                    break
                }
            }
        } finally {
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
            val externalOk = bootstrapExternalControl(t, allowEnable = true)
            if (externalOk) {
                probeFeatures(t)
                if (_state.value.link == LinkPhase.CONNECTED) {
                    _state.update { it.copy(lastError = null) }
                    startPolling(t)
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
     * Optimistically applies [value], sends it to the device, and rolls back if the bar
     * refuses or the request fails. Serialized so previous-state rollback stays correct.
     */
    suspend fun set(feature: SoundbarFeature, value: FeatureValue): Boolean = writeMutex.withLock {
        val t = transport ?: return false
        if (!feature.writable) return false
        val jsonValue = FeatureCodec.encodeJson(feature, value) ?: return false
        val previous = _state.value.features[feature]
        val now = clock()
        val raw = FeatureCodec.encodeRaw(feature.spec, value)
        _state.update { st ->
            st.copy(
                features = st.features + (feature to FeatureSnapshot(raw, value, FeatureAvailability.AVAILABLE, now)),
                pendingWrites = st.pendingWrites + feature,
                lastError = null,
                updatedAtMillis = now,
            )
        }
        try {
            val reply = t.set(feature.wireKey, jsonValue)
            if (reply.equals("ACK", ignoreCase = true)) {
                if (!feature.notifies) {
                    // No push for these; confirm by reading after the ACK.
                    try {
                        putSnapshot(feature, t.get(feature.wireKey))
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        // Keep the optimistic value; polling will reconcile.
                    }
                }
                _state.update {
                    it.copy(pendingWrites = it.pendingWrites - feature, updatedAtMillis = clock())
                }
                true
            } else {
                rollback(feature, previous, "The soundbar refused to change ${feature.wireKey} ($reply)")
                false
            }
        } catch (e: CancellationException) {
            rollback(feature, previous, "Change cancelled")
            throw e
        } catch (e: Exception) {
            rollback(feature, previous, friendlyMessage(e))
            false
        }
    }

    suspend fun toggle(feature: SoundbarFeature): Boolean {
        if (feature.spec !is dev.sebastiano.bravissima.protocol.model.ValueSpec.Toggle) return false
        val current = _state.value.snapshot(feature).value?.toggleOnOrNull ?: return false
        return set(feature, FeatureValue.Toggle(!current))
    }

    private fun rollback(feature: SoundbarFeature, previous: FeatureSnapshot?, message: String) {
        _state.update { st ->
            val features = if (previous == null) st.features - feature else st.features + (feature to previous)
            st.copy(
                features = features,
                pendingWrites = st.pendingWrites - feature,
                lastError = message,
                updatedAtMillis = clock(),
            )
        }
    }

    private suspend fun handleEvent(event: TransportEvent) {
        when (event) {
            is TransportEvent.Notification -> {
                val feature = SoundbarFeature.byWireKey[event.feature] ?: return
                val snapshot = snapshotFromRaw(feature, event.value, clock())
                _state.update { st ->
                    st.copy(
                        features = st.features + (feature to snapshot),
                        pendingWrites = st.pendingWrites - feature,
                        updatedAtMillis = clock(),
                    )
                }
            }
            is TransportEvent.Closed -> {
                if (closingIntentionally) return
                pollJob?.cancel()
                pollJob = null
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
