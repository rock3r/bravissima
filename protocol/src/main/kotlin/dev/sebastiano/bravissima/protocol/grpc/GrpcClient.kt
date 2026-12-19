package dev.sebastiano.bravissima.protocol.grpc

import io.grpc.CallOptions
import io.grpc.ManagedChannel
import io.grpc.MethodDescriptor
import io.grpc.okhttp.OkHttpChannelBuilder
import io.grpc.stub.ClientCalls
import java.io.ByteArrayInputStream
import java.io.Closeable
import java.io.InputStream
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Authenticated local gRPC client for ControlDeviceService (port 55051), using only
 * user-supplied Sony Seeds session keys. It never contacts Sony cloud services.
 */
class GrpcClient(
    private val host: String,
    private val port: Int = GrpcProtocol.PORT,
    private val timeoutMs: Long = 6_000L,
) : Closeable {
    private var channel: ManagedChannel? = null
    private var keys: GrpcKeyMaterial? = null
    private var sessionId: String = ""
    private var sessionRandom: ByteArray? = null
    private val mutex = Mutex()
    private var notifyJob: Job? = null

    private object ByteMarshaller : MethodDescriptor.Marshaller<ByteArray> {
        override fun stream(value: ByteArray): InputStream = ByteArrayInputStream(value)
        override fun parse(stream: InputStream): ByteArray = stream.readBytes()
    }

    private fun method(name: String, streaming: Boolean = false): MethodDescriptor<ByteArray, ByteArray> =
        MethodDescriptor.newBuilder<ByteArray, ByteArray>()
            .setType(if (streaming) MethodDescriptor.MethodType.SERVER_STREAMING else MethodDescriptor.MethodType.UNARY)
            .setFullMethodName("${GrpcProtocol.SERVICE}/$name")
            .setRequestMarshaller(ByteMarshaller)
            .setResponseMarshaller(ByteMarshaller)
            .build()

    private val confirmSignin = method("ConfirmSignin")
    private val confirmKeys = method("ConfirmKeys")
    private val getSessionRandom = method("GetSessionRandom")
    private val getStates = method("GetStatesWithAuth")
    private val exec = method("ExecCommandWithAuth")
    private val startNotify = method("StartNotifyStates", streaming = true)

    private fun unary(name: MethodDescriptor<ByteArray, ByteArray>, body: ByteArray): ByteArray {
        val ch = channel ?: throw IllegalStateException("gRPC not connected")
        val opts = CallOptions.DEFAULT.withDeadlineAfter(timeoutMs, TimeUnit.MILLISECONDS)
        return ClientCalls.blockingUnaryCall(ch, name, opts, body)
    }

    suspend fun connect(material: GrpcKeyMaterial) = withContext(Dispatchers.IO) {
        mutex.withLock {
            closeLocked()
            if (material.isExpired()) throw IllegalStateException("Session keys expired — import fresh keys")
            val ch = OkHttpChannelBuilder.forAddress(host, port)
                .usePlaintext()
                .keepAliveTime(Int.MAX_VALUE.toLong(), TimeUnit.MILLISECONDS)
                .keepAliveTimeout(20, TimeUnit.SECONDS)
                .keepAliveWithoutCalls(false)
                .maxInboundMessageSize(4 * 1024 * 1024)
                .build()
            channel = ch
            keys = material
            sessionId = material.keyId
            sessionRandom = null
            try {
                unary(confirmSignin, GrpcProtocol.confirmSigninRequest(material.deviceId))
                unary(confirmKeys, GrpcProtocol.confirmKeysRequest(material.keyId, material.hmacKey))
                refreshSessionRandomLocked()
            } catch (e: Exception) {
                runCatching { ch.shutdownNow() }
                channel = null
                keys = null
                throw IllegalStateException(friendlyError(e), e)
            }
        }
    }

    private fun friendlyError(e: Throwable): String {
        val status = (e as? io.grpc.StatusException)?.status ?: (e as? io.grpc.StatusRuntimeException)?.status
        val detail = status?.description?.takeIf { it.isNotBlank() }
        return when {
            status != null -> "gRPC ${status.code}" + (detail?.let { ": $it" } ?: "")
            else -> e.message ?: "gRPC error"
        }
    }

    private fun refreshSessionRandomLocked() {
        val k = keys ?: error("No keys")
        val resp = GrpcProtocol.parseGetSessionRandomResponse(unary(getSessionRandom, GrpcProtocol.getSessionRandomRequest(sessionId)))
        if (resp.sessionRandom.isEmpty()) throw IllegalStateException("Empty session_random")
        sessionRandom = resp.sessionRandom
        resp.sessionId?.takeIf { it.isNotBlank() }?.let { sessionId = it }
    }

    suspend fun getStates(paths: List<String>): Map<String, GrpcValue> = withContext(Dispatchers.IO) {
        mutex.withLock {
            val k = keys ?: throw IllegalStateException("Not connected")
            val random = sessionRandom ?: run {
                refreshSessionRandomLocked()
                sessionRandom!!
            }
            val request = GrpcProtocol.getStatesWithAuthRequest(paths, random, sessionId, k.hmacKey)
            val raw = unary(getStates, request)
            val parsed = GrpcProtocol.parseGetStatesResponse(raw)
            parsed.sessionRandom?.let { if (it.size == 8) sessionRandom = it }
            parsed.sessionId?.takeIf { it.isNotBlank() }?.let { sessionId = it }
            parsed.values
        }
    }

    suspend fun execCommand(path: String, value: GrpcValue): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            val k = keys ?: throw IllegalStateException("Not connected")
            // Fresh session_random before signed writes (matches device expectation).
            refreshSessionRandomLocked()
            val random = sessionRandom!!
            val request = GrpcProtocol.execCommandWithAuthRequest(path, value, random, sessionId, k.hmacKey)
            val raw = unary(exec, request)
            GrpcProtocol.parseExecResponse(raw)
        }
    }

    fun startNotify(scope: CoroutineScope, onDelta: (String, GrpcValue) -> Unit, onClosed: (String?) -> Unit) {
        notifyJob?.cancel()
        notifyJob = scope.launch(Dispatchers.IO) {
            try {
                val ch = channel ?: return@launch
                val opts = CallOptions.DEFAULT.withDeadlineAfter(24, TimeUnit.HOURS)
                val iterator = ClientCalls.blockingServerStreamingCall(
                    ch,
                    startNotify,
                    opts,
                    GrpcProtocol.startNotifyStatesRequest(sessionId),
                )
                while (iterator.hasNext()) {
                    val raw = iterator.next()
                    GrpcProtocol.parseNotifyMessage(raw)?.let { (path, value) -> onDelta(path, value) }
                }
                onClosed(null)
            } catch (e: Exception) {
                if (!Thread.currentThread().isInterrupted) onClosed(friendlyError(e))
            }
        }
    }

    override fun close() {
        synchronized(this) {
            notifyJob?.cancel()
            notifyJob = null
            // shutdown channel off the main thread
            val ch = channel
            channel = null
            if (ch != null) Thread { runCatching { ch.shutdownNow() } }.start()
        }
    }

    private fun closeLocked() {
        notifyJob?.cancel()
        notifyJob = null
        channel?.let { ch -> runCatching { ch.shutdownNow() } }
        channel = null
    }
}
