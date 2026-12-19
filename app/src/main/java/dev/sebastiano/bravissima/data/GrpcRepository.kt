package dev.sebastiano.bravissima.data

import dev.sebastiano.bravissima.protocol.grpc.GrpcClient
import dev.sebastiano.bravissima.protocol.grpc.GrpcKeyMaterial
import dev.sebastiano.bravissima.protocol.grpc.GrpcProtocol
import dev.sebastiano.bravissima.protocol.grpc.GrpcValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GrpcUiState(
    val configured: Boolean = false,
    val connecting: Boolean = false,
    val connected: Boolean = false,
    val error: String? = null,
    val deviceId: String? = null,
    val keyId: String? = null,
    val expiresAtMillis: Long? = null,
    val values: Map<String, GrpcValue> = emptyMap(),
)

/**
 * Optional authenticated gRPC session. Keys are imported by the user, encrypted at rest with
 * Android Keystore, and only ever used against the soundbar's local port 55051.
 */
class GrpcRepository(
    private val scope: CoroutineScope,
    private val keyStore: GrpcKeyStore,
) {
    private val _state = MutableStateFlow(GrpcUiState())
    val state: StateFlow<GrpcUiState> = _state.asStateFlow()

    private var host: String? = null
    private var client: GrpcClient? = null
    private var connectionJob: Job? = null
    private var pollJob: Job? = null

    init {
        scope.launch(Dispatchers.IO) {
            val material = keyStore.load()
            if (material != null) {
                _state.update {
                    it.copy(
                        configured = true,
                        deviceId = material.deviceId,
                        keyId = material.keyId,
                        expiresAtMillis = material.expiresAtMillis,
                    )
                }
                if (host != null) connect(host!!)
            }
        }
    }

    /** Validates and saves user-supplied keys; returns null on success or an error message. */
    fun importKeys(json: String): String? {
        val material = runCatching { GrpcProtocol.parseKeyMaterial(json) }
            .getOrElse { return it.message ?: "Invalid key JSON" }
        if (material.isExpired()) return "These session keys are already expired — import fresh keys."
        val saved = runCatching { keyStore.save(json) }
            .getOrElse { return it.message ?: "Could not store keys securely" }
        _state.value = GrpcUiState(
            configured = true,
            deviceId = material.deviceId,
            keyId = material.keyId,
            expiresAtMillis = material.expiresAtMillis,
        )
        host?.let { connect(it) }
        return null
    }

    fun removeKeys() {
        connectionJob?.cancel()
        pollJob?.cancel()
        client?.close()
        client = null
        keyStore.clear()
        _state.value = GrpcUiState()
    }

    fun onDeviceConnected(deviceHost: String) {
        host = deviceHost
        connect(deviceHost)
    }

    fun onDeviceDisconnected() {
        connectionJob?.cancel()
        pollJob?.cancel()
        client?.close()
        client = null
        _state.update { it.copy(connecting = false, connected = false, error = null) }
    }

    private fun connect(deviceHost: String) {
        connectionJob?.cancel()
        pollJob?.cancel()
        client?.close()
        client = null
        connectionJob = scope.launch(Dispatchers.IO) {
            val material = keyStore.load()
            if (material == null) {
                _state.update { it.copy(configured = false, connecting = false, connected = false) }
                return@launch
            }
            _state.update {
                it.copy(
                    configured = true,
                    connecting = true,
                    connected = false,
                    error = null,
                    deviceId = material.deviceId,
                    keyId = material.keyId,
                    expiresAtMillis = material.expiresAtMillis,
                )
            }
            if (material.isExpired()) {
                _state.update { it.copy(connecting = false, error = "Session keys expired — import fresh keys.") }
                return@launch
            }
            val newClient = GrpcClient(deviceHost)
            try {
                newClient.connect(material)
                client = newClient
                _state.update { it.copy(connecting = false, connected = true, error = null) }
                refreshInternal(newClient)
                newClient.startNotify(
                    scope = scope,
                    onDelta = { path, value ->
                        if (path in GrpcCatalog.allPaths) {
                            _state.update { st -> st.copy(values = st.values + (path to value)) }
                        }
                    },
                    onClosed = { error ->
                        if (client === newClient) {
                            client = null
                            _state.update {
                                it.copy(
                                    connected = false,
                                    connecting = false,
                                    error = error ?: "Authenticated gRPC stream closed",
                                )
                            }
                        }
                    },
                )
                pollJob = scope.launch(Dispatchers.IO) {
                    while (isActive && client === newClient) {
                        delay(3_000)
                        if (client === newClient) runCatching { refreshInternal(newClient) }
                    }
                }
            } catch (e: Exception) {
                runCatching { newClient.close() }
                _state.update {
                    it.copy(
                        connecting = false,
                        connected = false,
                        error = e.message ?: "Could not connect with these keys",
                    )
                }
            }
        }
    }

    private suspend fun refreshInternal(c: GrpcClient) {
        val values = c.getStates(GrpcCatalog.allPaths)
        if (client === c) {
            _state.update { it.copy(values = it.values + values, error = null) }
        }
    }

    fun refresh() {
        val c = client ?: return
        scope.launch(Dispatchers.IO) {
            runCatching { refreshInternal(c) }.onFailure { e ->
                _state.update { it.copy(error = e.message ?: "gRPC refresh failed") }
            }
        }
    }

    fun setValue(path: String, value: GrpcValue) {
        val setting = GrpcCatalog.setting(path) ?: return
        if (setting.kind == GrpcCatalog.Kind.READONLY) return
        val previous = _state.value.values[path]
        _state.update { it.copy(values = it.values + (path to value), error = null) }
        scope.launch(Dispatchers.IO) {
            val c = client
            if (c == null) {
                _state.update {
                    it.copy(
                        values = if (previous == null) it.values - path else it.values + (path to previous),
                        error = "Not connected to the authenticated session",
                    )
                }
                return@launch
            }
            val ok = runCatching { c.execCommand(path, value) }.getOrDefault(false)
            if (!ok) {
                if (previous != null) _state.update { it.copy(values = it.values + (path to previous)) }
                _state.update { it.copy(error = "The soundbar refused that authenticated setting") }
            } else {
                runCatching { refreshInternal(c) }
            }
        }
    }

    fun sendTransport(command: String) {
        scope.launch(Dispatchers.IO) {
            val c = client ?: return@launch
            val ok = runCatching { c.execCommand(GrpcCatalog.TRANSPORT_PATH, GrpcValue.Text(command)) }.getOrDefault(false)
            if (!ok) {
                _state.update { it.copy(error = "Transport command failed") }
            } else {
                delay(350)
                runCatching { refreshInternal(c) }
            }
        }
    }
}
