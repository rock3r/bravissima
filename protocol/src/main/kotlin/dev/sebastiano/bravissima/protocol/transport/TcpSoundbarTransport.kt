package dev.sebastiano.bravissima.protocol.transport

import dev.sebastiano.bravissima.protocol.wire.DeviceMessage
import dev.sebastiano.bravissima.protocol.wire.DeviceMessageParser
import dev.sebastiano.bravissima.protocol.wire.JsonObjectStreamDecoder
import dev.sebastiano.bravissima.protocol.wire.TcpRequestEncoder
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonElement

/**
 * TCP port 33336 transport for the Bar 9 (HT-A9000).
 *
 * Wire behavior implemented from docs/protocol/lan-tcp.md:
 * - requests are single-line JSON objects terminated by `\n`;
 * - replies are concatenated JSON objects with no guaranteed delimiter (handled by
 *   [JsonObjectStreamDecoder]);
 * - requests are serialized with a small minimum interval between writes, matching the
 *   bar's one-request-at-a-time handling and community-observed pacing.
 */
class TcpSoundbarTransport(
    private val endpoint: DeviceEndpoint,
    private val scope: CoroutineScope,
    private val connectTimeoutMs: Int = 3_000,
    private val requestTimeoutMs: Long = 2_500,
    private val minRequestIntervalMs: Long = 15,
    private val clock: () -> Long = System::currentTimeMillis,
) : SoundbarTransport {

    private val _events = MutableSharedFlow<TransportEvent>(extraBufferCapacity = 256)
    override val events: Flow<TransportEvent> = _events.asSharedFlow()

    private val connectMutex = Mutex()
    private val writeMutex = Mutex()
    private val nextId = AtomicInteger(1)
    private val pending = ConcurrentHashMap<Int, CompletableDeferred<String>>()
    private val closing = AtomicBoolean(false)

    @Volatile private var socket: Socket? = null

    @Volatile private var output: BufferedOutputStream? = null

    private var readJob: Job? = null
    private var lastRequestAtMillis: Long = 0

    override suspend fun connect() = connectMutex.withLock {
        if (socket != null) return@withLock
        closing.set(false)
        val s = Socket()
        val input: BufferedInputStream
        try {
            input = withContext(Dispatchers.IO) {
                s.tcpNoDelay = true
                s.connect(InetSocketAddress(endpoint.host, endpoint.port), connectTimeoutMs)
                output = BufferedOutputStream(s.getOutputStream())
                BufferedInputStream(s.getInputStream())
            }
        } catch (e: IOException) {
            runCatching { s.close() }
            throw SoundbarConnectionException("Could not reach the soundbar at ${endpoint.host}:${endpoint.port}", e)
        }
        socket = s
        readJob = scope.launch(Dispatchers.IO) { readLoop(s, input) }
    }

    override suspend fun get(feature: String): String = exchange(feature) { id ->
        TcpRequestEncoder.get(id, feature)
    }

    override suspend fun set(feature: String, value: JsonElement): String = exchange(feature) { id ->
        TcpRequestEncoder.set(id, feature, value)
    }

    private suspend fun exchange(featureForError: String, buildLine: (Int) -> String): String =
        withContext(Dispatchers.IO) {
            if (socket == null || closing.get()) {
                throw SoundbarConnectionException("Not connected to the soundbar")
            }
            val id = nextId.getAndIncrement().let { if (it <= 0) nextId.set(2).let { 1 } else it }
            val deferred = CompletableDeferred<String>()
            pending[id] = deferred
            try {
                // Pipelined requests are allowed: writes are paced and serialized, while each
                // caller awaits its own id-correlated reply outside the lock. The Bar 9
                // queues pipelined reads and answers them much faster than one round trip per
                // feature (full probe ~0.6s instead of 2-4s).
                writeMutex.withLock {
                    if (socket == null || closing.get()) {
                        throw SoundbarConnectionException("Not connected to the soundbar")
                    }
                    val wait = minRequestIntervalMs - (clock() - lastRequestAtMillis)
                    if (wait > 0) delay(wait)
                    if (socket == null || closing.get()) {
                        throw SoundbarConnectionException("Not connected to the soundbar")
                    }
                    val out = output ?: throw SoundbarConnectionException("Not connected to the soundbar")
                    val line = buildLine(id)
                    try {
                        out.write((line + "\n").toByteArray(Charsets.UTF_8))
                        out.flush()
                    } catch (e: IOException) {
                        throw SoundbarConnectionException("Could not write to the soundbar", e)
                    }
                    lastRequestAtMillis = clock()
                }
                val result = withTimeoutOrNull(requestTimeoutMs) { deferred.await() }
                    ?: throw SoundbarTimeoutException("The soundbar did not answer $featureForError in time")
                result
            } finally {
                pending.remove(id)
            }
        }

    private suspend fun readLoop(s: Socket, input: BufferedInputStream) {
        val decoder = JsonObjectStreamDecoder()
        val buffer = ByteArray(8 * 1024)
        var cause: Throwable? = null
        try {
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                if (read == 0) continue
                for (obj in decoder.feed(buffer, 0, read)) handle(obj)
            }
        } catch (e: IOException) {
            if (!closing.get()) cause = e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            if (!closing.get()) cause = e
        } finally {
            val wasClosing = closing.get()
            socket = null
            output = null
            failPending(SoundbarConnectionException("Connection to the soundbar closed", cause))
            runCatching { s.close() }
            if (!wasClosing) {
                _events.tryEmit(TransportEvent.Closed(cause))
            }
        }
    }

    private fun handle(obj: kotlinx.serialization.json.JsonObject) {
        when (val msg = DeviceMessageParser.parse(obj)) {
            is DeviceMessage.GetResult -> pending.remove(msg.id)?.complete(msg.value)
            is DeviceMessage.SetResult -> pending.remove(msg.id)?.complete(msg.value)
            is DeviceMessage.Notify -> {
                _events.tryEmit(TransportEvent.Notification(msg.feature, msg.value))
            }
            is DeviceMessage.Unknown -> Unit
        }
    }

    private fun failPending(error: SoundbarConnectionException) {
        val entries = pending.values.toList()
        pending.clear()
        for (d in entries) d.completeExceptionally(error)
    }

    override suspend fun close() = withContext(NonCancellable + Dispatchers.IO) {
        closing.set(true)
        val s = socket
        socket = null
        output = null
        runCatching { s?.close() }
        val job = readJob
        readJob = null
        job?.cancelAndJoin()
        failPending(SoundbarConnectionException("Disconnected"))
    }
}
