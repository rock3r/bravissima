package dev.sebastiano.bravissima

import com.sun.net.httpserver.HttpServer
import dev.sebastiano.bravissima.data.SeedsAuthClient
import java.net.InetSocketAddress
import java.net.URLDecoder
import java.util.concurrent.atomic.AtomicReference
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SeedsAuthClientTest {
    private lateinit var server: HttpServer
    private val lastApiKey = AtomicReference<String>()
    private val lastAuth = AtomicReference<String>()
    private val base: String get() = "http://127.0.0.1:${server.address.port}"

    @Before
    fun setUp() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/auth/token") { ex ->
            val body = ex.requestBody.bufferedReader().readText()
            val response = when {
                body.contains("grant_type=authorization_code") ->
                    """{"access_token":"access-1","refresh_token":"refresh-1","expires_in":3600}"""
                body.contains("grant_type=refresh_token") ->
                    """{"access_token":"access-2","refresh_token":"refresh-2","expires_in":3600}"""
                else -> """{"error":"bad_grant"}"""
            }.toByteArray()
            ex.sendResponseHeaders(if (response.toString().contains("error")) 400 else 200, response.size.toLong())
            ex.responseBody.use { it.write(response) }
        }
        server.createContext("/iot/devices") { ex ->
            lastApiKey.set(ex.requestHeaders.getFirst("x-api-key"))
            lastAuth.set(ex.requestHeaders.getFirst("Authorization"))
            val path = ex.requestURI.path
            val response = when {
                path.endsWith("/session_keys") ->
                    """{"device_id":"device-1","key_id":"key-2","session_key":"${"11".repeat(32)}","hmac_key":"${"22".repeat(32)}","expires_in":86400}"""
                path == "/iot/devices" ->
                    """{"devices":[{"device_id":"tv-1","device_type":"TV"},{"device_id":"device-1","device_type":"Speaker","attributes":{"device_unique_id":"abc"},"device_infos":{"model_name":"HT-A9000"}}]}"""
                else -> "{}"
            }.toByteArray()
            ex.sendResponseHeaders(200, response.size.toLong())
            ex.responseBody.use { it.write(response) }
        }
        server.start()
    }

    @After
    fun tearDown() {
        server.stop(0)
    }

    private fun client() = SeedsAuthClient(authBase = "$base/auth", iotBase = "$base/iot")

    @Test
    fun buildsPkceAuthorizeUrlAndParsesRedirect() {
        val auth = client()
        val pkce = auth.createPkce()
        assertTrue(pkce.verifier.length >= 43)
        assertTrue(pkce.state.isNotBlank())
        val url = auth.buildAuthorizeUrl(pkce)
        assertTrue(url.startsWith("$base/auth/user/authorize?"))
        val query = url.substringAfter("?").split("&").associate { part ->
            val i = part.indexOf('=')
            URLDecoder.decode(part.substring(0, i), "UTF-8") to URLDecoder.decode(part.substring(i + 1), "UTF-8")
        }
        assertEquals(SeedsAuthClient.CLIENT_ID, query["client_id"])
        assertEquals("ssh-app://signin", query["redirect_uri"])
        assertEquals("S256", query["code_challenge_method"])
        assertEquals(pkce.challenge, query["code_challenge"])
        assertEquals("code", query["response_type"])
        val parsed = auth.parseRedirect("ssh-app://signin?code=abc123&state=st")
        assertNotNull(parsed)
        assertEquals("abc123", parsed!!.first)
        assertEquals("st", parsed.second)
    }

    @Test
    fun exchangesTokensListsDevicesAndFetchesSessionKeys() {
        val auth = client()
        val tokens = auth.exchangeCode("code-1", "verifier-1")
        assertEquals("access-1", tokens.accessToken)
        assertEquals("refresh-1", tokens.refreshToken)
        val refreshed = auth.refreshTokens("refresh-1")
        assertEquals("access-2", refreshed.accessToken)

        val devices = auth.listDevices("access-1")
        assertEquals(2, devices.size)
        assertEquals(SeedsAuthClient.API_KEY, lastApiKey.get())
        assertEquals("Bearer access-1", lastAuth.get())
        val speaker = auth.selectSpeaker(devices, expectedUniqueId = "ABC")
        assertEquals("device-1", speaker.deviceId)
        assertEquals("HT-A9000", speaker.label)

        val material = auth.fetchSessionKeys("access-1", speaker.deviceId, tokens)
        assertEquals("device-1", material.deviceId)
        assertEquals("key-2", material.keyId)
        assertEquals("refresh-1", material.refreshToken)
        assertNotNull(material.expiresAtMillis)
        assertTrue(material.expiresAtMillis!! > System.currentTimeMillis())
        assertTrue(material.hmacKey.all { it == 0x22.toByte() })
    }
}
