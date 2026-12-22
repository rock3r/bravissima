package dev.sebastiano.bravissima.protocol

import dev.sebastiano.bravissima.protocol.transport.DeviceEndpoint
import dev.sebastiano.bravissima.protocol.transport.SoundbarTimeoutException
import dev.sebastiano.bravissima.protocol.transport.TcpSoundbarTransport
import dev.sebastiano.bravissima.protocol.transport.TransportEvent
import java.net.InetAddress
import java.net.ServerSocket
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class TcpSoundbarTransportTest {

    @Test
    fun sendsLineDelimitedRequestsAndParsesConcatenatedRepliesAndNotifications() {
        runBlocking {
        ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { server ->
            val transport = TcpSoundbarTransport(
                DeviceEndpoint("127.0.0.1", server.localPort),
                scope = this,
                requestTimeoutMs = 2_000,
                minRequestIntervalMs = 0,
            )
            val serverJob = launch(Dispatchers.IO) {
                server.accept().use { client ->
                    val reader = client.getInputStream().bufferedReader()
                    val out = client.getOutputStream()
                    val first = reader.readLine()
                    assertTrue(first.contains("\"type\":\"get\""))
                    assertTrue(first.contains("\"feature\":\"main.power\""))
                    // Reply and an unsolicited notification arrive concatenated and split mid-object.
                    val reply = """{"feature":"main.power","id":1,"type":"result","value":"on"}""" +
                        """{"feature":"audio.nightmode","type":"notify","value":"on"}"""
                    val bytes = reply.toByteArray()
                    out.write(bytes, 0, 27)
                    out.flush()
                    delay(30)
                    out.write(bytes, 27, bytes.size - 27)
                    out.flush()

                    val second = reader.readLine()
                    assertTrue(second.contains("\"type\":\"set\""))
                    assertTrue(second.contains("\"value\":42"))
                    out.write("""{"id":2,"type":"result","value":"ACK"}""".toByteArray())
                    out.flush()
                    // Hold the socket open until the client closes it.
                    while (true) {
                        if (reader.read() == -1) break
                    }
                }
            }
            try {
                transport.connect()
                val notify = async(start = CoroutineStart.UNDISPATCHED) {
                    withTimeout(3_000) {
                        transport.events.filterIsInstance<TransportEvent.Notification>().first()
                    }
                }
                assertEquals("on", transport.get("main.power"))
                assertEquals("ACK", transport.set("main.volumestep", JsonPrimitive(42)))
                val event = notify.await()
                assertEquals("audio.nightmode", event.feature)
                assertEquals("on", event.value)
            } finally {
                transport.close()
                serverJob.cancel()
            }
        }
        }
    }

    @Test
    fun pipelinesConcurrentRequestsAndMatchesOutOfOrderRepliesById() {
        runBlocking {
            ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { server ->
                val transport = TcpSoundbarTransport(
                    DeviceEndpoint("127.0.0.1", server.localPort),
                    scope = this,
                    requestTimeoutMs = 2_000,
                    minRequestIntervalMs = 0,
                )
                val serverJob = launch(Dispatchers.IO) {
                    server.accept().use { client ->
                        val reader = client.getInputStream().bufferedReader()
                        val out = client.getOutputStream()
                        val requests = (1..3).map { reader.readLine() }
                        // Reply in reverse order, each correlated by id.
                        for (line in requests.reversed()) {
                            val id = Regex("\"id\":(\\d+)").find(line)!!.groupValues[1].toInt()
                            val feature = Regex("\"feature\":\"([^\"]+)\"").find(line)!!.groupValues[1]
                            out.write("""{"feature":"$feature","id":$id,"type":"result","value":"ok-$feature"}""".toByteArray())
                        }
                        out.flush()
                        while (true) {
                            if (reader.read() == -1) break
                        }
                    }
                }
                try {
                    transport.connect()
                    val results = listOf("main.power", "main.volumestep", "main.mute").map { feature ->
                        async { transport.get(feature) }
                    }.awaitAll()
                    assertEquals(listOf("ok-main.power", "ok-main.volumestep", "ok-main.mute"), results)
                } finally {
                    transport.close()
                    serverJob.cancel()
                }
            }
        }
    }

    @Test
    fun emitsClosedWhenServerDropsConnection() {
        runBlocking {
        ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { server ->
            val transport = TcpSoundbarTransport(
                DeviceEndpoint("127.0.0.1", server.localPort),
                scope = this,
                requestTimeoutMs = 1_000,
                minRequestIntervalMs = 0,
            )
            val serverJob = launch(Dispatchers.IO) {
                server.accept().use { client ->
                    client.getInputStream().bufferedReader().readLine()
                    client.getOutputStream().write("""{"feature":"main.power","id":1,"type":"result","value":"on"}""".toByteArray())
                    client.getOutputStream().flush()
                }
            }
            try {
                transport.connect()
                val closed = async(start = CoroutineStart.UNDISPATCHED) {
                    withTimeout(3_000) {
                        transport.events.filterIsInstance<TransportEvent.Closed>().first()
                    }
                }
                assertEquals("on", transport.get("main.power"))
                closed.await()
            } finally {
                transport.close()
                serverJob.cancel()
            }
        }
        }
    }

    @Test
    fun timesOutWhenDeviceNeverAnswers() {
        runBlocking {
        ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { server ->
            val transport = TcpSoundbarTransport(
                DeviceEndpoint("127.0.0.1", server.localPort),
                scope = this,
                requestTimeoutMs = 150,
                minRequestIntervalMs = 0,
            )
            val serverJob = launch(Dispatchers.IO) {
                server.accept().use { client ->
                    client.getInputStream().bufferedReader().readLine()
                    Thread.sleep(1_000)
                }
            }
            try {
                transport.connect()
                try {
                    transport.get("main.power")
                    fail("expected timeout")
                } catch (expected: SoundbarTimeoutException) {
                    assertTrue(expected.message!!.contains("main.power"))
                }
            } finally {
                transport.close()
                serverJob.cancel()
            }
        }
        }
    }
}
