package dev.sebastiano.bravissima

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.sebastiano.bravissima.data.GrpcUiState
import dev.sebastiano.bravissima.data.OnboardingConnectProbe
import dev.sebastiano.bravissima.data.StoredDevice
import dev.sebastiano.bravissima.protocol.discovery.DiscoveredSoundbar
import dev.sebastiano.bravissima.protocol.discovery.ScannedSoundbar
import dev.sebastiano.bravissima.protocol.discovery.SubnetScanner
import dev.sebastiano.bravissima.protocol.model.FeatureValue
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.protocol.model.SoundbarState
import dev.sebastiano.bravissima.protocol.grpc.GrpcValue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class BravissimaViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as BravissimaApplication).container
    private val repository = container.repository
    private val grpcRepository = container.grpcRepository

    val state: StateFlow<SoundbarState> = repository.state
    val storedDevice: StateFlow<StoredDevice?> = repository.stored
    val loaded: StateFlow<Boolean> = repository.loaded
    val noticeAccepted: StateFlow<Boolean> = repository.noticeAccepted
    val addressNotice: StateFlow<String?> = repository.addressNotice
    val forgetNotice: StateFlow<String?> = repository.forgetNotice
    val discovered: StateFlow<List<DiscoveredSoundbar>> = container.discovery.found
    val discoveryActive: StateFlow<Boolean> = container.discovery.active
    val dynamicColor = container.deviceStore.dynamicColor

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    data class PendingConnection(val host: String, val device: DiscoveredSoundbar?)

    private val _pendingConsent = MutableStateFlow<PendingConnection?>(null)
    val pendingConsent: StateFlow<PendingConnection?> = _pendingConsent.asStateFlow()

    private val _commandPulse = MutableStateFlow(0)
    val commandPulse: StateFlow<Int> = _commandPulse.asStateFlow()

    private fun pulseCommand() {
        _commandPulse.value = _commandPulse.value + 1
    }

    private val _scanRunning = MutableStateFlow(false)
    val scanRunning: StateFlow<Boolean> = _scanRunning.asStateFlow()

    private val _scanResults = MutableStateFlow<List<ScannedSoundbar>>(emptyList())
    val scanResults: StateFlow<List<ScannedSoundbar>> = _scanResults.asStateFlow()

    private val _scanError = MutableStateFlow<String?>(null)
    val scanError: StateFlow<String?> = _scanError.asStateFlow()

    val grpcState: StateFlow<GrpcUiState> = grpcRepository.state

    private val _btPairingBusy = MutableStateFlow(false)
    val btPairingBusy: StateFlow<Boolean> = _btPairingBusy.asStateFlow()
    private val _btPairingTcpActive = MutableStateFlow(false)
    val btPairingTcpActive: StateFlow<Boolean> = _btPairingTcpActive.asStateFlow()
    private val _btPairingError = MutableStateFlow<String?>(null)
    val btPairingError: StateFlow<String?> = _btPairingError.asStateFlow()
    private var btPairingTimeoutJob: Job? = null

    private val _managementInfo = MutableStateFlow<Map<String, String>?>(null)
    val managementInfo: StateFlow<Map<String, String>?> = _managementInfo.asStateFlow()
    private val _managementError = MutableStateFlow<String?>(null)
    val managementError: StateFlow<String?> = _managementError.asStateFlow()
    private var managementJob: Job? = null

    private val _routeRequest = MutableStateFlow<String?>(null)
    val routeRequest: StateFlow<String?> = _routeRequest.asStateFlow()

    private val _managementLoading = MutableStateFlow(false)
    val managementLoading: StateFlow<Boolean> = _managementLoading.asStateFlow()

    private val _pendingInput = MutableStateFlow<String?>(null)
    val pendingInput: StateFlow<String?> = _pendingInput.asStateFlow()

    init {
        viewModelScope.launch {
            val stored = repository.stored.filterNotNull().firstOrNull()
            val state = repository.state.value
            if (stored != null && state.link != LinkPhase.CONNECTED && state.link != LinkPhase.CONNECTING) {
                _busy.value = true
                try {
                    repository.connectStored()
                } finally {
                    _busy.value = false
                }
            }
        }
    }

    fun startDiscovery() = container.discovery.start()

    fun stopDiscovery() = container.discovery.stop()

    fun acceptNotice() {
        viewModelScope.launch { repository.acceptNotice() }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { container.deviceStore.setDynamicColor(enabled) }
    }

    fun dismissAddressNotice() = repository.dismissAddressNotice()

    fun dismissForgetNotice() = repository.dismissForgetNotice()

    fun requestRoute(route: String?) {
        if (route != null) _routeRequest.value = route
    }

    fun consumeRoute() {
        _routeRequest.value = null
    }

    fun connect(host: String, discovered: DiscoveredSoundbar?, acceptNoticeOnSuccess: Boolean = false) {
        viewModelScope.launch {
            _busy.value = true
            try {
                repository.connectAndSave(host, discovered, acceptNoticeOnSuccess)
            } finally {
                _busy.value = false
            }
        }
    }

    /**
     * Onboarding connect: if the user already accepted the External Control disclosure,
     * connect directly. Otherwise probe read-only first and only ask to enable when the bar
     * actually reports External Control off.
     */
    fun connectFromOnboarding(host: String, discovered: DiscoveredSoundbar?) {
        if (noticeAccepted.value) {
            connect(host, discovered, acceptNoticeOnSuccess = false)
            return
        }
        viewModelScope.launch {
            _busy.value = true
            try {
                when (repository.probeOnboardingConnect(host, discovered)) {
                    OnboardingConnectProbe.CONNECTED -> Unit
                    OnboardingConnectProbe.NEEDS_CONSENT -> {
                        _pendingConsent.value = PendingConnection(host, discovered)
                    }
                    OnboardingConnectProbe.FAILED -> Unit
                }
            } finally {
                _busy.value = false
            }
        }
    }

    fun confirmPendingConnect() {
        val pending = _pendingConsent.value ?: return
        _pendingConsent.value = null
        connect(pending.host, pending.device, acceptNoticeOnSuccess = true)
    }

    fun cancelPendingConnect() {
        _pendingConsent.value = null
    }

    fun clearScanResults() {
        _scanResults.value = emptyList()
        _scanError.value = null
    }

    fun dismissScanError() {
        _scanError.value = null
    }

    fun scanSubnet(prefix: String) {
        if (_scanRunning.value) return
        _scanError.value = null
        if (SubnetScanner.hostsFor(prefix) == null) {
            _scanResults.value = emptyList()
            _scanError.value = "Enter a valid IPv4 address and range (/${SubnetScanner.MIN_PREFIX}–/${SubnetScanner.MAX_PREFIX})"
            return
        }
        viewModelScope.launch {
            _scanRunning.value = true
            try {
                _scanResults.value = repository.scanSubnet(prefix.trim())
            } catch (e: Exception) {
                _scanError.value = e.message ?: "Subnet scan failed"
            } finally {
                _scanRunning.value = false
            }
        }
    }

    fun retry() {
        viewModelScope.launch {
            _busy.value = true
            try {
                if (repository.state.value.link == LinkPhase.DISCONNECTED) {
                    repository.connectStored()
                } else {
                    repository.refreshAll()
                }
            } finally {
                _busy.value = false
            }
        }
    }

    /** Foreground and page-open refresh: reconnect when cold, otherwise reload device state. */
    fun refreshSilently() {
        if (_busy.value) return
        viewModelScope.launch {
            when (repository.state.value.link) {
                LinkPhase.CONNECTED -> repository.refreshAll()
                LinkPhase.DISCONNECTED -> repository.connectStored()
                LinkPhase.CONNECTING -> Unit
            }
        }
    }

    fun dismissError() = repository.dismissError()

    fun startSpeakerLink(mode: String) { pulseCommand(); grpcRepository.startSpeakerLink(mode) }

    fun completeSpeakerLink() { pulseCommand(); grpcRepository.completeSpeakerLink() }

    fun cancelSpeakerLink() { pulseCommand(); grpcRepository.cancelSpeakerLink() }

    fun forgetDevice(turnOffExternalControl: Boolean = true) {
        viewModelScope.launch {
            repository.forgetDevice(turnOffExternalControl)
            _managementInfo.value = null
            _managementError.value = null
        }
    }

    fun startGrpcSignIn(): String? = grpcRepository.startSignIn()

    fun cancelGrpcSignIn(message: String? = null) = grpcRepository.cancelSignIn(message)

    fun handleGrpcAuthRedirect(uri: String) {
        grpcRepository.completeSignIn(uri)
        // After the browser handoff, kick the accountless LAN session if Android paused it
        // so a stale "can't reach soundbar" notice clears as soon as we return.
        if (state.value.link == LinkPhase.DISCONNECTED) {
            retry()
        } else if (grpcRepository.state.value.configured) {
            refreshManagement()
        }
    }

    fun importGrpcKeys(json: String): String? = grpcRepository.importKeys(json)

    fun removeGrpcKeys() = grpcRepository.removeKeys()

    fun refreshGrpc() = grpcRepository.refresh()

    fun setGrpcValue(path: String, value: GrpcValue) {
        pulseCommand()
        grpcRepository.setValue(path, value)
    }

    fun sendGrpcTransport(command: String) {
        pulseCommand()
        grpcRepository.sendTransport(command)
    }

    /**
     * Starts soundbar Bluetooth pairing mode. Uses authenticated gRPC when connected
     * (`bluetooth_setting.pairing_mode`) and falls back to the accountless TCP sequence.
     * [onReady] runs on the main thread after the bar accepted the request.
     */
    fun startBluetoothPairing(onReady: () -> Unit = {}) {
        viewModelScope.launch {
            if (_btPairingBusy.value) return@launch
            _btPairingBusy.value = true
            _btPairingError.value = null
            val grpcConnected = grpcRepository.state.value.connected
            var ok = false
            var viaGrpc = false
            if (grpcConnected) {
                ok = grpcRepository.setBluetoothPairing(true)
                viaGrpc = ok
            }
            if (!ok) {
                ok = runCatching { repository.startBluetoothPairing() }.getOrDefault(false)
                viaGrpc = false
                if (ok) grpcRepository.clearError()
            }
            _btPairingBusy.value = false
            if (ok) {
                btPairingTimeoutJob?.cancel()
                _btPairingTcpActive.value = !viaGrpc
                if (!viaGrpc) {
                    btPairingTimeoutJob = viewModelScope.launch {
                        delay(180_000)
                        _btPairingTcpActive.value = false
                    }
                }
                runCatching { onReady() }
            } else {
                _btPairingError.value =
                    "Couldn't start pairing mode. Press Bluetooth / PAIRING on the soundbar and try again."
            }
        }
    }

    fun stopBluetoothPairing() {
        viewModelScope.launch {
            if (_btPairingBusy.value) return@launch
            _btPairingBusy.value = true
            _btPairingError.value = null
            if (grpcRepository.state.value.connected) {
                if (!grpcRepository.setBluetoothPairing(false)) {
                    _btPairingError.value = "Couldn't turn off pairing mode."
                }
            }
            btPairingTimeoutJob?.cancel()
            _btPairingTcpActive.value = false
            _btPairingBusy.value = false
        }
    }

    fun dismissBluetoothPairingError() {
        _btPairingError.value = null
        grpcRepository.clearError()
    }

    fun dismissBluetoothPairingTcpActive() {
        btPairingTimeoutJob?.cancel()
        _btPairingTcpActive.value = false
    }

    fun refreshManagement() {
        if (managementJob?.isActive == true) return
        managementJob = viewModelScope.launch {
            _managementLoading.value = true
            _managementError.value = null
            try {
                repository.fetchManagementDetails()
                    .onSuccess { _managementInfo.value = it }
                    .onFailure { _managementError.value = it.message ?: "Network details unavailable" }
            } finally {
                _managementLoading.value = false
            }
        }
    }

    fun toggle(feature: SoundbarFeature) {
        pulseCommand()
        viewModelScope.launch { repository.toggle(feature) }
    }

    fun setToggle(feature: SoundbarFeature, on: Boolean) {
        pulseCommand()
        viewModelScope.launch {
            val before = state.value
            val ok = repository.set(feature, FeatureValue.Toggle(on))
            if (feature == SoundbarFeature.POWER) {
                val after = state.value
                Log.i(
                    "BravissimaPower",
                    "set power=$on ok=$ok before=${before.powerOn} after=${after.powerOn} " +
                        "link=${after.link} pending=${after.pendingWrites.contains(SoundbarFeature.POWER)} error=${after.lastError}",
                )
            }
        }
    }

    fun setLevel(feature: SoundbarFeature, level: Int) {
        pulseCommand()
        viewModelScope.launch { repository.set(feature, FeatureValue.Level(level)) }
    }

    fun setChoice(feature: SoundbarFeature, value: String) {
        pulseCommand()
        if (feature == SoundbarFeature.INPUT && state.value.powerOn == false) {
            viewModelScope.launch {
                _pendingInput.value = value
                try {
                    repository.selectInputFromStandby(value)
                } finally {
                    _pendingInput.value = null
                }
            }
            return
        }
        viewModelScope.launch { repository.set(feature, FeatureValue.Choice(value)) }
    }

    fun renameDevice(name: String) {
        pulseCommand()
        viewModelScope.launch { repository.rename(name) }
    }
}
