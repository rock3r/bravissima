package dev.sebastiano.bravissima.protocol.transport

import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.JsonElement

/** Where to reach a soundbar's accountless LAN control plane. */
data class DeviceEndpoint(val host: String, val port: Int = DEFAULT_TCP_PORT) {
    companion object {
        const val DEFAULT_TCP_PORT = 33336
    }
}

sealed interface TransportEvent {
    data class Notification(val feature: String, val value: String) : TransportEvent
    data class Closed(val cause: Throwable? = null) : TransportEvent
}

open class TransportException(message: String, cause: Throwable? = null) : Exception(message, cause)

class SoundbarConnectionException(message: String, cause: Throwable? = null) : TransportException(message, cause)

class SoundbarTimeoutException(message: String) : TransportException(message)

/**
 * Raw JSON-over-TCP control transport. Keeps one connection open; replies and unsolicited
 * notifications are read continuously off the socket.
 */
interface SoundbarTransport {
    val events: Flow<TransportEvent>

    suspend fun connect()

    /** Returns the raw value string (`on`, `24`, `tv`, `ERR`, …) or throws on transport error. */
    suspend fun get(feature: String): String

    /** Returns the raw result (`ACK`, `ERR`, `NAK`, …) or throws on transport error. */
    suspend fun set(feature: String, value: JsonElement): String

    suspend fun close()
}
