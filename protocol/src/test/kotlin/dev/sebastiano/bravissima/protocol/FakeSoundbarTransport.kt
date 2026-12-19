package dev.sebastiano.bravissima.protocol

import dev.sebastiano.bravissima.protocol.transport.SoundbarTransport
import dev.sebastiano.bravissima.protocol.transport.TransportEvent
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.serialization.json.JsonElement

/** Scriptable in-memory soundbar for controller tests. */
class FakeSoundbarTransport : SoundbarTransport {
    val responses = ConcurrentHashMap<String, String>()
    val getCalls = CopyOnWriteArrayList<String>()
    val setCalls = CopyOnWriteArrayList<Pair<String, JsonElement>>()
    var connectFailure: Exception? = null
    var getFailure: ((String) -> Exception?)? = null
    var setHandler: ((String, JsonElement) -> String)? = null
    var setGate: CompletableDeferred<Unit>? = null
    var closed = false
    var connected = false

    private val _events = MutableSharedFlow<TransportEvent>(extraBufferCapacity = 64)
    override val events: Flow<TransportEvent> = _events.asSharedFlow()
    val eventSubscribers: Int get() = _events.subscriptionCount.value

    override suspend fun connect() {
        connectFailure?.let { throw it }
        connected = true
    }

    override suspend fun get(feature: String): String {
        getCalls += feature
        getFailure?.invoke(feature)?.let { throw it }
        return responses[feature] ?: "ERR"
    }

    override suspend fun set(feature: String, value: JsonElement): String {
        setCalls += feature to value
        setGate?.await()
        return setHandler?.invoke(feature, value) ?: "ACK"
    }

    override suspend fun close() {
        closed = true
        connected = false
    }

    fun notify(feature: String, value: String) {
        _events.tryEmit(TransportEvent.Notification(feature, value))
    }

    fun drop(cause: Throwable? = null) {
        _events.tryEmit(TransportEvent.Closed(cause))
    }
}
