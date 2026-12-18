package dev.sebastiano.bravissima.data

import dev.sebastiano.bravissima.protocol.discovery.DiscoveredSoundbar
import dev.sebastiano.bravissima.protocol.discovery.ScannedSoundbar
import dev.sebastiano.bravissima.protocol.discovery.SubnetScanner
import dev.sebastiano.bravissima.protocol.model.FeatureCodec
import dev.sebastiano.bravissima.protocol.model.FeatureValue
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.protocol.model.SoundbarState
import dev.sebastiano.bravissima.protocol.transport.DeviceEndpoint
import dev.sebastiano.bravissima.protocol.SoundbarController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

/**
 * App-facing owner of the soundbar session: stored device, connection bootstrap, optimistic
 * actions and automatic reconnect with bounded backoff while the process is alive.
 */
class DeviceRepository(
    private val scope: CoroutineScope,
    private val store: DeviceStore,
    val controller: SoundbarController,
) {
    val state: StateFlow<SoundbarState> = controller.state

    private val _stored = MutableStateFlow<StoredDevice?>(null)
    val stored: StateFlow<StoredDevice?> = _stored.asStateFlow()

    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    private val _noticeAccepted = MutableStateFlow(false)
    val noticeAccepted: StateFlow<Boolean> = _noticeAccepted.asStateFlow()

    private var manualDisconnect = false

    init {
        scope.launch { store.device.collect { _stored.value = it; _loaded.value = true } }
        scope.launch { store.noticeAccepted.collect { _noticeAccepted.value = it } }
        scope.launch {
            var attempt = 0
            controller.state.collectLatest { snapshot ->
                if (snapshot.link == LinkPhase.CONNECTED) {
                    attempt = 0
                    return@collectLatest
                }
                if (snapshot.link != LinkPhase.DISCONNECTED || manualDisconnect) return@collectLatest
                val device = _stored.filterNotNull().firstOrNull() ?: return@collectLatest
                val delayMs = minOf(30_000L, 1_000L shl minOf(attempt, 5))
                attempt += 1
                delay(delayMs)
                if (!manualDisconnect && _stored.value?.host == device.host && controller.state.value.link == LinkPhase.DISCONNECTED) {
                    controller.connect(DeviceEndpoint(device.host), enableExternalControl = true)
                }
            }
        }
    }

    /** Connect to a host from onboarding; saves it only once the bar is reachable and usable. */
    suspend fun connectAndSave(host: String, discovered: DiscoveredSoundbar? = null): Boolean {
        val trimmed = host.trim()
        if (trimmed.isEmpty()) return false
        manualDisconnect = false
        val ok = controller.connect(DeviceEndpoint(trimmed), enableExternalControl = true)
        val snapshot = controller.state.value
        if (snapshot.link == LinkPhase.CONNECTED && snapshot.lastError == null) {
            val model = snapshot.text(SoundbarFeature.MODEL) ?: discovered?.identifiedModelName
            val friendly = snapshot.text(SoundbarFeature.DEVICE_NAME) ?: discovered?.friendlyName
            store.saveDevice(
                StoredDevice(
                    host = trimmed,
                    uniqueId = discovered?.uniqueId,
                    modelName = model ?: discovered?.modelName,
                    displayName = friendly?.takeIf { it.isNotBlank() } ?: discovered?.displayName,
                ),
            )
        }
        return ok
    }

    suspend fun connectStored() {
        val device = _stored.value ?: store.device.firstOrNull() ?: return
        manualDisconnect = false
        controller.connect(DeviceEndpoint(device.host), enableExternalControl = true)
        val snapshot = controller.state.value
        if (snapshot.link == LinkPhase.CONNECTED) {
            snapshot.text(SoundbarFeature.DEVICE_NAME)?.takeIf { it.isNotBlank() }?.let { name ->
                if (name != _stored.value?.displayName) store.updateDisplayName(name)
            }
        }
    }

    suspend fun acceptNotice() = store.setNoticeAccepted(true)

    /** User-initiated cross-VLAN probe of a /24 subnet for soundbars on TCP 33336. */
    suspend fun scanSubnet(prefix: String): List<ScannedSoundbar> = SubnetScanner.scan(prefix)

    suspend fun set(feature: SoundbarFeature, value: FeatureValue): Boolean =
        controller.set(feature, value)

    suspend fun toggle(feature: SoundbarFeature): Boolean = controller.toggle(feature)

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

    suspend fun forgetDevice() {
        manualDisconnect = true
        // Best-effort: stop accepting unauthenticated LAN control before dropping the session.
        if (controller.state.value.externalControlOn == true) {
            runCatching { controller.set(SoundbarFeature.EXTERNAL_CONTROL, FeatureValue.Toggle(false)) }
        }
        controller.disconnect()
        store.clearDevice()
        _stored.value = null
    }

    fun dismissError() = controller.clearError()
}
