package dev.sebastiano.bravissima.data

import dev.sebastiano.bravissima.protocol.grpc.GrpcClient
import dev.sebastiano.bravissima.protocol.grpc.GrpcKeyMaterial
import dev.sebastiano.bravissima.protocol.grpc.GrpcProtocol
import dev.sebastiano.bravissima.protocol.grpc.GrpcValue
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put

enum class SignInStage { IDLE, WAITING_FOR_BROWSER, VERIFYING, LINKING }

data class GrpcUiState(
    val configured: Boolean = false,
    val accountBacked: Boolean = false,
    val signingIn: Boolean = false,
    val signInStage: SignInStage = SignInStage.IDLE,
    val connecting: Boolean = false,
    val connected: Boolean = false,
    val reauthRequired: Boolean = false,
    val error: String? = null,
    val deviceId: String? = null,
    val keyId: String? = null,
    val expiresAtMillis: Long? = null,
    val lastRefreshedAtMillis: Long? = null,
    val lastRefreshFailed: Boolean = false,
    val values: Map<String, GrpcValue> = emptyMap(),
)

/**
 * Optional authenticated gRPC session.
 * - Primary path: Sony Seeds OAuth (PKCE) via browser + automatic token/key refresh.
 * - Advanced fallback: manual import of session-keys JSON.
 * All credentials live encrypted in Android Keystore-backed storage and never leave the
 * device except as authenticated requests to the soundbar (and explicit Sony sign-in calls).
 */
class GrpcRepository(
    private val scope: CoroutineScope,
    private val keyStore: GrpcKeyStore,
    private val auth: SeedsAuthClient = SeedsAuthClient(),
    private val uniqueIdProvider: () -> String? = { null },
    private val scheduleBackgroundRefresh: () -> Unit = {},
    private val cancelBackgroundRefresh: () -> Unit = {},
) {
    private val _state = MutableStateFlow(GrpcUiState())
    val state: StateFlow<GrpcUiState> = _state.asStateFlow()

    private var host: String? = null
    private var client: GrpcClient? = null
    private var connectionJob: Job? = null
    private var pollJob: Job? = null
    private var signInJob: Job? = null
    private val json = Json { ignoreUnknownKeys = true }

    init {
        scope.launch(Dispatchers.IO) {
            val material = keyStore.load()
            val meta = keyStore.refreshMeta.value
            if (material != null) {
                _state.update {
                    it.copy(
                        configured = true,
                        accountBacked = material.refreshToken != null,
                        deviceId = material.deviceId,
                        keyId = material.keyId,
                        expiresAtMillis = material.expiresAtMillis,
                        lastRefreshedAtMillis = meta.lastRefreshedAtMillis,
                        lastRefreshFailed = meta.lastRefreshFailed,
                        reauthRequired = material.isExpired(),
                    )
                }
                if (host != null && client == null && connectionJob?.isActive != true) {
                    host?.let { connect(it) }
                }
            }
        }
        // The WorkManager worker writes renewal metadata in the same SharedPreferences; keep a
        // live UI (and its "last renewed" / failure state) in sync without reopening the app.
        scope.launch {
            keyStore.refreshMeta.collect { meta ->
                _state.update {
                    it.copy(
                        lastRefreshedAtMillis = meta.lastRefreshedAtMillis,
                        lastRefreshFailed = meta.lastRefreshFailed,
                    )
                }
            }
        }
    }

    // ---- OAuth sign-in ----
    /** Starts PKCE sign-in and returns the browser URL, or null if local state could not be stored. */
    fun startSignIn(): String? {
        val pkce = auth.createPkce()
        val pending = buildJsonObject {
            put("verifier", JsonPrimitive(pkce.verifier))
            put("state", JsonPrimitive(pkce.state))
        }.toString()
        return runCatching {
            keyStore.savePendingAuth(pending)
            auth.buildAuthorizeUrl(pkce)
        }.onSuccess {
            _state.update { it.copy(signingIn = true, signInStage = SignInStage.WAITING_FOR_BROWSER, error = null) }
        }.onFailure { e ->
            _state.update { it.copy(error = e.message ?: "Could not start sign-in") }
        }.getOrNull()
    }

    fun cancelSignIn(message: String? = null) {
        signInJob?.cancel()
        signInJob = null
        keyStore.clearPendingAuth()
        _state.update { it.copy(signingIn = false, signInStage = SignInStage.IDLE, error = message) }
    }

    fun completeSignIn(redirectUri: String) {
        signInJob?.cancel()
        signInJob = scope.launch(Dispatchers.IO) {
            val pendingRaw = keyStore.loadPendingAuth()
            val pending = pendingRaw?.let { raw ->
                runCatching { json.parseToJsonElement(raw) as? JsonObject }.getOrNull()
            }
            val verifier = (pending?.get("verifier") as? JsonPrimitive)?.contentOrNull
            val expectedState = (pending?.get("state") as? JsonPrimitive)?.contentOrNull
            if (verifier.isNullOrBlank() || expectedState.isNullOrBlank()) {
                _state.update { it.copy(signingIn = false, signInStage = SignInStage.IDLE, error = "Sign-in session expired — start again") }
                return@launch
            }
            val parsed = auth.parseRedirect(redirectUri)
            if (parsed == null) {
                _state.update { it.copy(signingIn = false, signInStage = SignInStage.IDLE, error = "Sign-in was cancelled or returned no code") }
                return@launch
            }
            val (code, returnedState) = parsed
            if (returnedState != null && returnedState != expectedState) {
                _state.update { it.copy(signingIn = false, signInStage = SignInStage.IDLE, error = "Sign-in state mismatch — start again") }
                return@launch
            }
            _state.update { it.copy(signingIn = true, signInStage = SignInStage.VERIFYING, error = null) }
            try {
                val tokens = auth.exchangeCode(code, verifier)
                val devices = auth.listDevices(tokens.accessToken)
                currentCoroutineContext().ensureActive()
                _state.update { it.copy(signInStage = SignInStage.LINKING) }
                val device = auth.selectSpeaker(devices, uniqueIdProvider())
                val material = auth.fetchSessionKeys(tokens.accessToken, device.deviceId, tokens, tokens.refreshToken)
                currentCoroutineContext().ensureActive()
                keyStore.save(GrpcProtocol.encodeKeyMaterial(material))
                keyStore.recordRefreshSuccess()
                keyStore.clearPendingAuth()
                val meta = keyStore.refreshMeta.value
                _state.value = GrpcUiState(
                    configured = true,
                    accountBacked = material.refreshToken != null,
                    deviceId = material.deviceId,
                    keyId = material.keyId,
                    expiresAtMillis = material.expiresAtMillis,
                    lastRefreshedAtMillis = meta.lastRefreshedAtMillis,
                    lastRefreshFailed = meta.lastRefreshFailed,
                )
                scheduleBackgroundRefresh()
                host?.let { connect(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                keyStore.clearPendingAuth()
                _state.update {
                    it.copy(
                        signingIn = false,
                        signInStage = SignInStage.IDLE,
                        error = if (GrpcRefreshPolicy.isAuthRefreshRejection(e)) {
                            "Sony sign-in expired — sign in again"
                        } else {
                            e.message ?: "Sony sign-in failed"
                        },
                    )
                }
            }
        }
    }

    /** Validates and saves user-supplied keys (advanced fallback). */
    fun importKeys(jsonText: String): String? {
        val material = runCatching { GrpcProtocol.parseKeyMaterial(jsonText) }
            .getOrElse { return it.message ?: "Invalid key JSON" }
        if (material.isExpired()) return "These session keys are already expired — sign in or import fresh keys."
        runCatching { keyStore.save(jsonText) }
            .getOrElse { return it.message ?: "Could not store keys securely" }
        val meta = keyStore.refreshMeta.value
        _state.value = GrpcUiState(
            configured = true,
            accountBacked = material.refreshToken != null,
            deviceId = material.deviceId,
            keyId = material.keyId,
            expiresAtMillis = material.expiresAtMillis,
            lastRefreshedAtMillis = meta.lastRefreshedAtMillis,
            lastRefreshFailed = meta.lastRefreshFailed,
        )
        if (material.refreshToken != null) scheduleBackgroundRefresh()
        host?.let { connect(it) }
        return null
    }

    fun removeKeys() {
        signInJob?.cancel()
        signInJob = null
        connectionJob?.cancel()
        pollJob?.cancel()
        client?.close()
        client = null
        keyStore.clear()
        cancelBackgroundRefresh()
        _state.value = GrpcUiState()
    }

    // ---- Device session ----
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
            var material = keyStore.load()
            if (material == null) {
                _state.update { it.copy(configured = false, connecting = false, connected = false) }
                return@launch
            }
            _state.update {
                it.copy(
                    configured = true,
                    accountBacked = material.refreshToken != null,
                    connecting = true,
                    connected = false,
                    error = null,
                    deviceId = material.deviceId,
                    keyId = material.keyId,
                    expiresAtMillis = material.expiresAtMillis,
                )
            }
            var refreshedOnce = false
            try {
                // Proactively refresh session keys an hour before expiry only when credentials
                // actually carry a refresh token; imported keys stay valid until they expire.
                if (GrpcRefreshPolicy.shouldRefreshProactively(material)) {
                    material = refreshMaterial(material)
                    refreshedOnce = true
                }
                val newClient = GrpcClient(deviceHost)
                try {
                    newClient.connect(material)
                } catch (first: Exception) {
                    // Reactive refresh: if auth/handshake failed try one OAuth refresh when possible.
                    if (!refreshedOnce && material.refreshToken != null) {
                        runCatching { newClient.close() }
                        material = refreshMaterial(material)
                        refreshedOnce = true
                        val retry = GrpcClient(deviceHost)
                        retry.connect(material)
                        attach(retry, deviceHost)
                        return@launch
                    }
                    throw first
                }
                attach(newClient, deviceHost)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val rejection = GrpcRefreshPolicy.isAuthRefreshRejection(e)
                val needsAuth = keyStore.load()?.let { it.isExpired() || e.message?.contains("expired", true) == true } == true ||
                    rejection ||
                    e.message?.contains("INVALID_ARGUMENT", true) == true ||
                    e.message?.contains("UNAUTHENTICATED", true) == true
                _state.update {
                    it.copy(
                        connecting = false,
                        connected = false,
                        reauthRequired = needsAuth || (material.refreshToken == null && material.isExpired()),
                        error = if (rejection) "Sony sign-in expired — sign in again" else {
                            e.message ?: "Could not connect the authenticated session"
                        },
                    )
                }
            }
        }
    }

    private fun refreshMaterial(material: GrpcKeyMaterial): GrpcKeyMaterial {
        val refreshToken = material.refreshToken
            ?: throw IOException("Sony session expired — sign in again")
        val fresh = try {
            val tokens = auth.refreshTokens(refreshToken)
            auth.fetchSessionKeys(tokens.accessToken, material.deviceId, tokens, refreshToken)
        } catch (e: Exception) {
            keyStore.recordRefreshFailure()
            throw e
        }
        if (!keyStore.saveIfCurrent(material, GrpcProtocol.encodeKeyMaterial(fresh))) {
            throw CancellationException("Sony credentials changed during renewal")
        }
        keyStore.recordRefreshSuccess()
        scheduleBackgroundRefresh()
        val meta = keyStore.refreshMeta.value
        _state.update {
            it.copy(
                configured = true,
                accountBacked = true,
                deviceId = fresh.deviceId,
                keyId = fresh.keyId,
                expiresAtMillis = fresh.expiresAtMillis,
                lastRefreshedAtMillis = meta.lastRefreshedAtMillis,
                lastRefreshFailed = false,
                reauthRequired = false,
            )
        }
        return fresh
    }

    private fun attach(newClient: GrpcClient, deviceHost: String) {
        client = newClient
        _state.update { it.copy(connecting = false, connected = true, error = null, reauthRequired = false) }
        scope.launch(Dispatchers.IO) { runCatching { refreshInternal(newClient) } }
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
                            error = error ?: "Additional controls disconnected",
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
    }

    private suspend fun refreshInternal(c: GrpcClient) {
        val values = c.getStates(GrpcCatalog.allPaths)
        if (client === c) {
            // Do not clear command errors here: the 3-second poll would otherwise erase a
            // refused-setting error while the connection is still perfectly healthy.
            _state.update { it.copy(values = it.values + values) }
        }
    }

    fun refresh() {
        val c = client ?: return
        scope.launch(Dispatchers.IO) {
            runCatching { refreshInternal(c) }
                .onSuccess { _state.update { it.copy(error = null) } }
                .onFailure { e -> _state.update { it.copy(error = e.message ?: "gRPC refresh failed") } }
        }
    }

    /** Suspending command write with optimistic update/rollback, used by the pairing flow. */
    suspend fun setValueAwait(path: String, value: GrpcValue): Boolean {
        val setting = GrpcCatalog.setting(path) ?: return false
        if (setting.kind == GrpcCatalog.Kind.READONLY) return false
        val previous = _state.value.values[path]
        val c = client
        if (c == null) {
            _state.update { it.copy(error = "Not connected") }
            return false
        }
        _state.update { it.copy(values = it.values + (path to value), error = null) }
        val ok = withContext(Dispatchers.IO) {
            runCatching { c.execCommand(path, value) }.getOrDefault(false)
        }
        if (!ok) {
            if (previous != null) _state.update { it.copy(values = it.values + (path to previous)) }
            _state.update { it.copy(error = "Couldn't change ${setting.label}. The soundbar refused that setting.") }
            return false
        }
        withContext(Dispatchers.IO) { runCatching { refreshInternal(c) } }
        _state.update { it.copy(error = null) }
        return true
    }

    suspend fun setBluetoothPairing(enabled: Boolean): Boolean = setValueAwait(
        GrpcCatalog.BLUETOOTH_PAIRING_MODE_PATH,
        GrpcValue.Text(if (enabled) "pairing" else "off"),
    )

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    fun setValue(path: String, value: GrpcValue) {
        val setting = GrpcCatalog.setting(path) ?: return
        if (setting.kind == GrpcCatalog.Kind.READONLY) return
        if (_state.value.values[GrpcCatalog.availabilityPath(path)] == GrpcValue.Bool(false)) return
        val previous = _state.value.values[path]
        _state.update { it.copy(values = it.values + (path to value), error = null) }
        scope.launch(Dispatchers.IO) {
            val c = client
            if (c == null) {
                _state.update {
                    it.copy(
                        values = if (previous == null) it.values - path else it.values + (path to previous),
                        error = "Not connected",
                    )
                }
                return@launch
            }
            val ok = runCatching { c.execCommand(path, value) }.getOrDefault(false)
            if (!ok) {
                if (previous != null) _state.update { it.copy(values = it.values + (path to previous)) }
                _state.update {
                    it.copy(error = "Couldn't change ${setting.label}. The soundbar refused that setting.")
                }
            } else {
                // Keep the optimistic value until a notification or the next poll confirms it.
                // An immediate GetStates can race the bar and return the stale pre-write value,
                // making toggles (e.g. HDMI A/V sync automatic) appear to snap back off.
                _state.update { it.copy(error = null) }
            }
        }
    }

    fun startSpeakerLink(mode: String) {
        runSpeakerLinkCommand(
            GrpcCatalog.SPEAKER_START_LINK_PATH,
            GrpcValue.Text(mode),
            "Couldn't start speaker linking",
        )
    }

    fun completeSpeakerLink() {
        runSpeakerLinkCommand(
            GrpcCatalog.SPEAKER_COMPLETE_LINK_PATH,
            GrpcValue.Void,
            "Couldn't complete speaker linking",
        )
    }

    fun cancelSpeakerLink() {
        runSpeakerLinkCommand(
            GrpcCatalog.SPEAKER_CANCEL_LINK_PATH,
            GrpcValue.Void,
            "Couldn't cancel speaker linking",
        )
    }

    private fun runSpeakerLinkCommand(path: String, value: GrpcValue, errorMessage: String) {
        scope.launch(Dispatchers.IO) {
            val c = client
            if (c == null) {
                _state.update { it.copy(error = "Not connected") }
                return@launch
            }
            val ok = runCatching { c.execCommand(path, value) }.getOrDefault(false)
            if (!ok) {
                _state.update { it.copy(error = errorMessage) }
            } else {
                runCatching { refreshInternal(c) }
                _state.update { it.copy(error = null) }
            }
        }
    }

    fun sendTransport(command: String) {
        scope.launch(Dispatchers.IO) {
            val c = client ?: return@launch
            val ok = runCatching { c.execCommand(GrpcCatalog.TRANSPORT_PATH, GrpcValue.Text(command)) }.getOrDefault(false)
            if (!ok) {
                _state.update { it.copy(error = "Couldn't control playback") }
            } else {
                delay(350)
                runCatching { refreshInternal(c) }
            }
        }
    }

    private companion object {
        const val REFRESH_BUFFER_MS = GrpcRefreshPolicy.REFRESH_BUFFER_MS
    }
}
