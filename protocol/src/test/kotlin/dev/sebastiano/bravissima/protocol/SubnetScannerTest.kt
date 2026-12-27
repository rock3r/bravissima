package dev.sebastiano.bravissima.protocol

import dev.sebastiano.bravissima.protocol.discovery.SubnetScanner
import dev.sebastiano.bravissima.protocol.wire.TcpRequestEncoder
import java.net.InetAddress
import java.net.ServerSocket
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SubnetScannerTest {
    @Test
    fun parsesSubnetPrefixesAndRejectsInvalidOnes() {
        val hosts = SubnetScanner.hostsFor("192.0.2")!!
        assertEquals(254, hosts.size)
        assertEquals("192.0.2.1", hosts.first())
        assertEquals("192.0.2.254", hosts.last())
        assertEquals(hosts, SubnetScanner.hostsFor("192.0.2.0/24"))
        assertEquals(hosts, SubnetScanner.hostsFor(" 192.0.2.0 "))
        assertNull(SubnetScanner.hostsFor("192.0.2.999"))
        assertNull(SubnetScanner.hostsFor("192.168"))
        assertNull(SubnetScanner.hostsFor("example.com"))
        assertNull(SubnetScanner.hostsFor("192.0.2.0/16"))
    }

    @Test
    fun scanFindsOnlyResponsiveSoundbarOnPrefix() = runBlocking {
        ServerSocket(0, 8, InetAddress.getByName("127.0.0.1")).use { server ->
            val job = launch(Dispatchers.IO) {
                try {
                    while (true) {
                        val client = server.accept()
                        client.use { c ->
                            val line = c.getInputStream().bufferedReader().readLine()
                            if (line.contains("system.modeltype")) {
                                c.getOutputStream().write(
                                    """{"feature":"system.modeltype","id":1,"type":"result","value":"HT-A9000"}"""
                                        .toByteArray(),
                                )
                                c.getOutputStream().flush()
                            }
                        }
                    }
                } catch (_: Exception) {
                    // server socket closed at end of test
                }
            }
            try {
                val found = withTimeout(8_000) {
                    SubnetScanner.scan("127.0.0", port = server.localPort, timeoutMs = 200, concurrency = 32)
                }
                assertEquals(1, found.size)
                assertEquals("127.0.0.1", found.single().host)
                assertEquals("HT-A9000", found.single().modelName)
                assertTrue(found.single().supported)
            } finally {
                job.cancel()
            }
        }
    }

    @Test
    fun scanUsesInjectedProbeAndIgnoresNonSoundbars() = runBlocking {
        val found = SubnetScanner.scan("192.0.2", probe = { host ->
            when (host) {
                "192.0.2.7" -> "HT-A9000"
                "192.0.2.9" -> "OTHER-DEVICE"
                else -> null
            }
        })
        assertEquals(listOf("192.0.2.7", "192.0.2.9"), found.map { it.host })
        assertTrue(found[0].supported)
        assertTrue(!found[1].supported)
    }

    @Test
    fun masksHostBitsAndSupportsPrefixSelection() {
        val slash24 = SubnetScanner.hostsFor("192.168.2.99/24")!!
        assertEquals(254, slash24.size)
        assertEquals("192.168.2.1", slash24.first())
        assertEquals("192.168.2.254", slash24.last())
        val slash30 = SubnetScanner.hostsFor("192.168.2.6/30")!!
        assertEquals(listOf("192.168.2.5", "192.168.2.6"), slash30)
        val slash22 = SubnetScanner.hostsFor("192.168.0.0/22")!!
        assertEquals(1022, slash22.size)
        assertNull(SubnetScanner.hostsFor("192.168.0.0/16"))
        assertNull(SubnetScanner.hostsFor("192.168.0.0/31"))
    }

    @Test
    fun scanAcceptsCidrWithSelectedPrefix() = runBlocking {
        val found = SubnetScanner.scan("192.168.2.4/30", probe = { host ->
            if (host == "192.168.2.6") "HT-A9000" else null
        })
        assertEquals(listOf("192.168.2.6"), found.map { it.host })
    }
}
