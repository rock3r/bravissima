package dev.sebastiano.bravissima.data

import dev.sebastiano.bravissima.protocol.discovery.DiscoveredSoundbar
import dev.sebastiano.bravissima.protocol.discovery.ScannedSoundbar
import dev.sebastiano.bravissima.protocol.discovery.SubnetScanner
import dev.sebastiano.bravissima.protocol.http.HttpManagementClient
import dev.sebastiano.bravissima.ui.ManagementFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import dev.sebastiano.bravissima.protocol.model.FeatureCodec
import dev.sebastiano.bravissima.protocol.model.FeatureValue
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.protocol.model.SoundbarState
import dev.sebastiano.bravissima.protocol.transport.DeviceEndpoint
import dev.sebastiano.bravissima.protocol.SoundbarController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class OnboardingConnectProbe { CONNECTED, NEEDS_CONSENT, FAILED }

/**
 * App-facing owner of the soundbar session: stored device, connection bootstrap, optimistic
 * actions and automatic reconnect with bounded backoff while the process is alive.
 */
class DeviceRepository(
    private val scope: CoroutineScope,
    private val store: DeviceStore,
    val controller: SoundbarController,
    private val healLookup: suspend (StoredDevice) -> DiscoveredSoundbar? = { null },
    private val nowMillis: () -> Long = System::currentTimeMillis,
    private val onForgetCleanup: suspend () -> Unit = {},
) {
    val state: StateFlow<SoundbarState> = controller.state

    private val _stored = MutableStateFlow<StoredDevice?>(null)
    val stored: StateFlow<StoredDevice?> = _stored.asStateFlow()

    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    private val _noticeAccepted = MutableStateFlow(false)
    val noticeAccepted: StateFlow<Boolean> = _noticeAccepted.asStateFlow()

    private val _addressNotice = MutableStateFlow<String?>(null)
    val addressNotice: StateFlow<String?> = _addressNotice.asStateFlow()

    private val _forgetNotice = MutableStateFlow<String?>(null)
    val forgetNotice: StateFlow<String?> = _forgetNotice.asStateFlow()

    private var manualDisconnect = false
    private var lastHealAttemptAt = 0L
    private val connectMutex = Mutex()
    private var reconnectJob: Job? = null

    init {
        scope.launch {
            store.device.collect {
                _stored.value = it
                _loaded.value = true
                if (it != null && !manualDisconnect && controller.state.value.link == LinkPhase.DISCONNECTED) {
                    ensureReconnectLoop()
                }
            }
        }
        scope.launch { store.noticeAccepted.collect { _noticeAccepted.value = it } }
        scope.launch {
            controller.state.collect { snapshot ->
                when (snapshot.link) {
                    LinkPhase.CONNECTED -> {
                        // Connection is up; stop any pending backoff loop. Safe: reconnect
                        // coroutines only own the CONNECTING->CONNECTED transition, and this
                        // collector never cancels a connect that is still in progress.
                        reconnectJob?.cancel()
                        reconnectJob = null
                    }
                    LinkPhase.DISCONNECTED -> {
                        if (!manualDisconnect && _stored.value != null) ensureReconnectLoop()
                    }
                    LinkPhase.CONNECTING -> Unit
                }
            }
        }
    }

    /**
     * Owns the reconnect backoff in a dedicated job. It must live outside the state-flow
     * collector: a collector using collectLatest would cancel connectStored() the moment its
     * own CONNECTING emission arrives, leaving the session stuck in CONNECTING forever.
     */
    private fun ensureReconnectLoop() {
        if (reconnectJob?.isActive == true) return
        val device = _stored.value ?: return
        reconnectJob = scope.launch {
            var attempt = 0
            try {
                while (isActive && !manualDisconnect && _stored.value?.host == device.host) {
                    val delayMs = minOf(30_000L, 1_000L shl minOf(attempt, 5))
                    attempt += 1
                    delay(delayMs)
                    if (manualDisconnect || _stored.value?.host != device.host) break
                    when (controller.state.value.link) {
                        LinkPhase.CONNECTED -> break
                        LinkPhase.CONNECTING -> continue
                        LinkPhase.DISCONNECTED -> {
                            connectStored(allowHeal = true)
                            if (controller.state.value.link == LinkPhase.CONNECTED) break
                        }
                    }
                }
            } finally {
                reconnectJob = null
            }
        }
    }

    /** Connect to a host from onboarding; saves it only once the bar is reachable and usable. */
    suspend fun connectAndSave(
        host: String,
        discovered: DiscoveredSoundbar? = null,
        acceptNoticeOnSuccess: Boolean = false,
    ): Boolean {
        val trimmed = host.trim()
        if (trimmed.isEmpty()) return false
        manualDisconnect = false
        reconnectJob?.cancel()
        reconnectJob = null
        return connectMutex.withLock {
            val ok = controller.connect(DeviceEndpoint(trimmed), enableExternalControl = true)
            val snapshot = controller.state.value
            if (snapshot.link == LinkPhase.CONNECTED && snapshot.lastError == null) {
                saveConnectedDevice(trimmed, discovered, snapshot, acceptNoticeOnSuccess)
            }
            ok
        }
    }

    /**
     * First-connect probe for onboarding. Reads External Control without changing it:
     * already-on bars connect and save immediately; off bars return NEEDS_CONSENT so the
     * enable disclosure is only shown when enabling actually changes the soundbar.
     */
    suspend fun probeOnboardingConnect(
        host: String,
        discovered: DiscoveredSoundbar? = null,
    ): OnboardingConnectProbe {
        val trimmed = host.trim()
        if (trimmed.isEmpty()) return OnboardingConnectProbe.FAILED
        manualDisconnect = false
        reconnectJob?.cancel()
        reconnectJob = null
        return connectMutex.withLock {
            controller.connect(DeviceEndpoint(trimmed), enableExternalControl = false)
            val snapshot = controller.state.value
            when {
                snapshot.link == LinkPhase.CONNECTED && snapshot.lastError == null -> {
                    saveConnectedDevice(trimmed, discovered, snapshot, acceptNoticeOnSuccess = false)
                    OnboardingConnectProbe.CONNECTED
                }
                snapshot.externalControlOn == false -> {
                    controller.disconnect()
                    controller.clearError()
                    OnboardingConnectProbe.NEEDS_CONSENT
                }
                else -> OnboardingConnectProbe.FAILED
            }
        }
    }

    private suspend fun saveConnectedDevice(
        host: String,
        discovered: DiscoveredSoundbar?,
        snapshot: SoundbarState,
        acceptNoticeOnSuccess: Boolean,
    ) {
        val model = snapshot.text(SoundbarFeature.MODEL) ?: discovered?.identifiedModelName
        val friendly = snapshot.text(SoundbarFeature.DEVICE_NAME) ?: discovered?.friendlyName
        store.saveDevice(
            StoredDevice(
                host = host,
                uniqueId = discovered?.uniqueId,
                modelName = model ?: discovered?.modelName,
                displayName = friendly?.takeIf { it.isNotBlank() } ?: discovered?.displayName,
            ),
        )
        if (acceptNoticeOnSuccess) store.setNoticeAccepted(true)
    }

    suspend fun connectStored(allowHeal: Boolean = true) {
        val device = _stored.value ?: store.device.firstOrNull() ?: return
        manualDisconnect = false
        connectMutex.withLock {
            if (controller.state.value.link == LinkPhase.CONNECTED) return
            // Never silently re-enable External Control on reconnect/refresh: if the user turned
            // it off on the soundbar, surface that instead of reversing their choice.
            var ok = controller.connect(DeviceEndpoint(device.host), enableExternalControl = false)
            if (!ok && allowHeal && !manualDisconnect && !device.uniqueId.isNullOrBlank() &&
                nowMillis() - lastHealAttemptAt >= HEAL_COOLDOWN_MS
            ) {
                lastHealAttemptAt = nowMillis()
                val healed = runCatching { healLookup(device) }.getOrNull()
                val newHost = healed?.address?.takeIf { it.isNotBlank() }
                if (newHost != null && newHost != device.host) {
                    val updated = device.copy(
                        host = newHost,
                        modelName = healed.identifiedModelName ?: healed.modelName.ifBlank { device.modelName },
                        displayName = healed.friendlyName?.takeIf { it.isNotBlank() } ?: device.displayName,
                    )
                    ok = controller.connect(DeviceEndpoint(newHost), enableExternalControl = false)
                    if (ok) {
                        store.saveDevice(updated)
                        _stored.value = updated
                        _addressNotice.value = "Soundbar address updated to $newHost after its IP changed on your network."
                    }
                }
            }
            val snapshot = controller.state.value
            if (snapshot.link == LinkPhase.CONNECTED) {
                snapshot.text(SoundbarFeature.DEVICE_NAME)?.takeIf { it.isNotBlank() }?.let { name ->
                    if (name != _stored.value?.displayName) store.updateDisplayName(name)
                }
            }
        }
    }

    fun dismissAddressNotice() {
        _addressNotice.value = null
    }

    fun dismissForgetNotice() {
        _forgetNotice.value = null
    }

    suspend fun acceptNotice() = store.setNoticeAccepted(true)

    /** User-initiated cross-VLAN probe of a /24 subnet for soundbars on TCP 33336. */
    suspend fun scanSubnet(prefix: String): List<ScannedSoundbar> = SubnetScanner.scan(prefix)

    /** Read-only HTTP 54545 management diagnostics (Wi-Fi, IPv4, MACs, AirPlay). */
    suspend fun fetchManagementDetails(): Result<Map<String, String>> {
        val device = _stored.value ?: return Result.failure(IllegalStateException("No saved soundbar"))
        return withContext(Dispatchers.IO) {
            HttpManagementClient(device.host, timeoutMs = 2_200).get(ManagementFormatter.keys)
        }
    }

    suspend fun set(feature: SoundbarFeature, value: FeatureValue): Boolean {
        // Raising the level while muted unmutes at the new level; lowering stays silent.
        if (feature == SoundbarFeature.VOLUME && value is FeatureValue.Level &&
            controller.state.value.toggle(SoundbarFeature.MUTE) == true
        ) {
            val current = controller.state.value.level(SoundbarFeature.VOLUME) ?: 0
            if (value.value > current) {
                controller.set(SoundbarFeature.MUTE, FeatureValue.Toggle(false))
            }
        }
        return controller.set(feature, value)
    }

    suspend fun toggle(feature: SoundbarFeature): Boolean = controller.toggle(feature)

    /**
     * In standby, selecting an input wakes the soundbar first and then applies the input.
     * If either command fails, the session returns to standby and keeps the error notice.
     */
    suspend fun selectInputFromStandby(input: String): Boolean {
        val snapshot = controller.state.value
        if (snapshot.link != LinkPhase.CONNECTED) return false
        if (snapshot.powerOn != false) return set(SoundbarFeature.INPUT, FeatureValue.Choice(input))
        val previousInput = snapshot.choice(SoundbarFeature.INPUT)
        if (!controller.set(SoundbarFeature.POWER, FeatureValue.Toggle(true))) return false
        val inputOk = controller.set(SoundbarFeature.INPUT, FeatureValue.Choice(input))
        if (inputOk) return true
        val error = controller.state.value.lastError ?: "Could not change input"
        controller.set(SoundbarFeature.POWER, FeatureValue.Toggle(false))
        if (previousInput != null) controller.set(SoundbarFeature.INPUT, FeatureValue.Choice(previousInput))
        controller.reportError(error)
        return false
    }

    suspend fun rename(name: String): Boolean {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return false
        val ok = controller.set(SoundbarFeature.DEVICE_NAME, FeatureValue.Text(trimmed))
        if (ok) store.updateDisplayName(trimmed)
        return ok
    }

    suspend fun refreshAll() {
        val snapshot = controller.state.value
        if (snapshot.link == LinkPhase.DISCONNECTED) connectStored() else controller.refreshAll()
    }

    suspend fun startBluetoothPairing(): Boolean = controller.startBluetoothPairing()

    suspend fun forgetDevice(turnOffExternalControl: Boolean = true) {
        manualDisconnect = true
        reconnectJob?.cancel()
        reconnectJob = null
        // Best-effort: stop accepting unauthenticated LAN control before dropping the session.
        val wasOn = controller.state.value.externalControlOn == true
        var turnedOff = !wasOn || !turnOffExternalControl
        if (wasOn && turnOffExternalControl) {
            turnedOff = runCatching {
                controller.set(SoundbarFeature.EXTERNAL_CONTROL, FeatureValue.Toggle(false))
            }.getOrDefault(false)
        }
        controller.disconnect()
        store.clearDevice()
        // Forget means forget: reset the one-time consent and wipe the optional authenticated
        // credentials, background renewal work and cached widget/Quick Settings surfaces.
        store.setNoticeAccepted(false)
        _stored.value = null
        runCatching { onForgetCleanup() }
        _forgetNotice.value = if (wasOn && turnOffExternalControl && !turnedOff) {
            "External Control may still be on. Turn it off in the soundbar's advanced settings " +
                "(Setup → Advanced Settings → External Control) to prevent other devices on your " +
                "network from controlling it."
        } else {
            null
        }
    }

    fun dismissError() = controller.clearError()

    private companion object {
        const val HEAL_COOLDOWN_MS = 30_000L
    }
}
