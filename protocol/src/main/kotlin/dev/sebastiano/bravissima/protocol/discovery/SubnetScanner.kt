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

/** A soundbar found by probing a subnet's TCP control port. */
data class ScannedSoundbar(val host: String, val modelName: String) {
    val model: SoundbarModel? get() = SoundbarModels.identify(modelName)
    val modelSupport: ModelSupport get() = model?.support ?: ModelSupport.UNKNOWN
    val supported: Boolean get() = modelSupport.connectable
}

/**
 * Cross-VLAN discovery fallback: mDNS multicast does not cross VLANs, so when the user
 * supplies an IPv4 subnet and prefix (e.g. `192.168.0.0/24`) we probe port 33336
 * on each host and identify soundbars by their unauthenticated `system.modeltype` reply.
 *
 * Calls are user-initiated only, run concurrently off the main thread, and are bounded by
 * a short per-host timeout. Default scan is ~1 s on the reference network.
 */
object SubnetScanner {
    const val MIN_PREFIX = 22
    const val MAX_PREFIX = 30
    const val DEFAULT_PREFIX = 24

    private val prefixRegex = Regex(
        """^(\d{1,3})\.(\d{1,3})\.(\d{1,3})(?:\.(\d{1,3}))?(?:/(\d{1,2}))?$""",
    )

    /**
     * Returns the host addresses for an IPv4 subnet, or null if [raw] is invalid or its
     * prefix length is unsupported. Accepts a full dotted IPv4 address with an optional
     * `/prefix` and defaults to /24; the legacy three-octet shorthand also implies /24.
     * Host bits are masked off, and very large ranges are intentionally capped at /22.
     */
    fun hostsFor(raw: String): List<String>? {
        val match = prefixRegex.matchEntire(raw.trim()) ?: return null
        val octets = (1..4).map { index ->
            val group = match.groupValues[index]
            if (group.isEmpty()) 0 else group.toIntOrNull() ?: return null
        }
        if (octets.any { it !in 0..255 }) return null
        val prefix = match.groupValues[5].takeIf { it.isNotEmpty() }?.toIntOrNull() ?: DEFAULT_PREFIX
        if (prefix !in MIN_PREFIX..MAX_PREFIX) return null
        val address = octets.fold(0L) { acc, octet -> (acc shl 8) or octet.toLong() }
        val mask = ((1L shl 32) - 1) xor ((1L shl (32 - prefix)) - 1)
        val network = address and mask
        val broadcast = network or mask.inv().and((1L shl 32) - 1)
        if (broadcast - network < 2) return emptyList()
        return (network + 1 until broadcast).map(::formatIpv4)
    }

    private fun formatIpv4(value: Long): String =
        "${(value shr 24) and 0xFF}.${(value shr 16) and 0xFF}.${(value shr 8) and 0xFF}.${value and 0xFF}"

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
