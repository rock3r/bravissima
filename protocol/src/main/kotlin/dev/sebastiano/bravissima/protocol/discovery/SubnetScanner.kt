package dev.sebastiano.bravissima.protocol.discovery

import dev.sebastiano.bravissima.protocol.model.FeatureCodec
import dev.sebastiano.bravissima.protocol.wire.DeviceMessage
import dev.sebastiano.bravissima.protocol.wire.DeviceMessageParser
import dev.sebastiano.bravissima.protocol.wire.JsonObjectStreamDecoder
import dev.sebastiano.bravissima.protocol.wire.TcpRequestEncoder
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

/** A soundbar found by probing a /24 subnet's TCP control port. */
data class ScannedSoundbar(val host: String, val modelName: String) {
    /** Only the HT-A9000 / BRAVIA Theatre Bar 9 is enabled in v1. */
    val supported: Boolean get() = modelName.equals("HT-A9000", ignoreCase = true)
}

/**
 * Cross-VLAN discovery fallback: mDNS multicast does not cross VLANs, so when the user
 * supplies a /24 subnet prefix (e.g. `192.168.0` or `192.168.0.0/24`) we probe port 33336
 * on each host and identify soundbars by their unauthenticated `system.modeltype` reply.
 *
 * Calls are user-initiated only, run concurrently off the main thread, and are bounded by
 * a short per-host timeout. Default scan is ~1 s on the reference network.
 */
object SubnetScanner {
    private val prefixRegex = Regex("""^(\d{1,3})\.(\d{1,3})\.(\d{1,3})(?:\.0)?(?:/24)?$""")

    /** Returns the 254 host addresses for a /24 prefix, or null if [rawPrefix] is invalid. */
    fun hostsFor(rawPrefix: String): List<String>? {
        val match = prefixRegex.matchEntire(rawPrefix.trim()) ?: return null
        val octets = (1..3).map { match.groupValues[it].toIntOrNull() ?: return null }
        if (octets.any { it !in 0..255 }) return null
        val base = octets.joinToString(".")
        return (1..254).map { "$base.$it" }
    }

    suspend fun scan(
        rawPrefix: String,
        port: Int = 33336,
        timeoutMs: Int = 350,
        concurrency: Int = 48,
        probe: (suspend (String) -> String?)? = null,
    ): List<ScannedSoundbar> {
        val hosts = hostsFor(rawPrefix) ?: return emptyList()
        val semaphore = Semaphore(concurrency.coerceAtLeast(1))
        return coroutineScope {
            hosts.map { host ->
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        val model = if (probe != null) probe(host) else probeHost(host, port, timeoutMs)
                        model?.let { ScannedSoundbar(host, it) }
                    }
                }
            }.awaitAll().filterNotNull().sortedBy { it.host }
        }
    }

    /** Returns the `system.modeltype` reply (e.g. `HT-A9000`) or null when nothing answers. */
    suspend fun probeHost(host: String, port: Int = 33336, timeoutMs: Int = 350): String? =
        withContext(Dispatchers.IO) {
            val socket = Socket()
            try {
                socket.tcpNoDelay = true
                socket.connect(InetSocketAddress(host, port), timeoutMs)
                socket.soTimeout = timeoutMs
                val request = TcpRequestEncoder.get(1, "system.modeltype") + "\n"
                socket.getOutputStream().apply {
                    write(request.toByteArray(Charsets.UTF_8))
                    flush()
                }
                val decoder = JsonObjectStreamDecoder()
                val input = socket.getInputStream()
                val buffer = ByteArray(512)
                val deadline = System.nanoTime() + timeoutMs.toLong() * 1_000_000L
                while (System.nanoTime() < deadline) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    for (obj in decoder.feed(buffer, 0, count)) {
                        when (val msg = DeviceMessageParser.parse(obj)) {
                            is DeviceMessage.GetResult ->
                                if (msg.feature == "system.modeltype" && !FeatureCodec.isRefusal(msg.value) && msg.value.isNotBlank()) {
                                    return@withContext msg.value
                                }
                            else -> Unit
                        }
                    }
                }
                null
            } catch (_: SocketTimeoutException) {
                null
            } catch (_: Exception) {
                null
            } finally {
                runCatching { socket.close() }
            }
        }
}
