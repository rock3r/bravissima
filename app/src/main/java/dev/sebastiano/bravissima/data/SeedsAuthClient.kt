package dev.sebastiano.bravissima.data

import dev.sebastiano.bravissima.protocol.grpc.GrpcKeyMaterial
import dev.sebastiano.bravissima.protocol.grpc.GrpcProtocol
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.Locale
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/**
 * Sony Seeds OAuth 2 + PKCE and session-key client, implementing the flow observed in the
 * official BRAVIA Connect app (see docs/protocol/grpc.md). Talks to Sony Seeds endpoints only
 * during an explicit user-initiated sign-in/refresh; no credentials are logged.
 */
class SeedsAuthClient(
    private val authBase: String = AUTH_BASE,
    private val iotBase: String = IOT_BASE,
    private val timeoutMs: Int = 12_000,
) {
    data class Pkce(val verifier: String, val state: String, val challenge: String)
    data class Tokens(val accessToken: String, val refreshToken: String?, val expiresInSeconds: Long?)
    data class DeviceRef(val deviceId: String, val deviceType: String?, val uniqueId: String?, val label: String?)

    private val json = Json { ignoreUnknownKeys = true }

    fun createPkce(): Pkce {
        val verifier = randomUrlSafe(32)
        val challenge = Base64.getUrlEncoder().withoutPadding().encodeToString(
            MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII)),
        )
        return Pkce(verifier = verifier, state = randomUrlSafe(32), challenge = challenge)
    }

    fun buildAuthorizeUrl(pkce: Pkce): String {
        val claims = """{"id_token":{"idp_identifier":null},"userinfo":{"idp_identifier":null}}"""
        val params = linkedMapOf(
            "client_id" to CLIENT_ID,
            "redirect_uri" to REDIRECT_URI,
            "response_mode" to "query",
            "response_type" to "code",
            "scope" to "openid",
            "claims" to claims,
            "country" to countryCode(),
            "prompt" to "login",
            "state" to pkce.state,
            "nonce" to randomUrlSafe(32),
            "code_challenge" to pkce.challenge,
            "code_challenge_method" to "S256",
        )
        val query = params.entries.joinToString("&") { (k, v) ->
            "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}"
        }
        return "$authBase/user/authorize?$query"
    }

    fun parseRedirect(uri: String): Pair<String, String?>? {
        val query = uri.substringAfter("?", "")
        if (query.isBlank()) return null
        val params = query.split("&").mapNotNull { part ->
            val i = part.indexOf('=')
            if (i <= 0) null else {
                java.net.URLDecoder.decode(part.substring(0, i), "UTF-8") to
                    java.net.URLDecoder.decode(part.substring(i + 1), "UTF-8")
            }
        }.toMap()
        val code = params["code"]?.takeIf { it.isNotBlank() } ?: params["authorization_code"]?.takeIf { it.isNotBlank() }
            ?: if (uri.startsWith("ssh-app://")) null else uri.trim().takeIf { it.isNotBlank() && !it.contains("://") }
        return code?.let { it to params["state"] }
    }

    fun exchangeCode(code: String, verifier: String): Tokens {
        val body = form(mapOf(
            "grant_type" to "authorization_code",
            "code" to code,
            "redirect_uri" to REDIRECT_URI,
            "client_id" to CLIENT_ID,
            "code_verifier" to verifier,
        ))
        return parseTokens(postForm("$authBase/token", body, tokenHeaders()))
    }

    fun refreshTokens(refreshToken: String): Tokens {
        val body = form(mapOf(
            "grant_type" to "refresh_token",
            "refresh_token" to refreshToken,
            "client_id" to CLIENT_ID,
        ))
        return parseTokens(postForm("$authBase/token", body, tokenHeaders()))
    }

    fun listDevices(accessToken: String): List<DeviceRef> {
        val text = request("GET", "$iotBase/devices", iotHeaders(accessToken), null)
        val root = runCatching { json.parseToJsonElement(text) as? JsonObject }.getOrNull()
            ?: throw IOException("Unexpected devices response")
        val devices = root["devices"] as? JsonArray ?: return emptyList()
        return devices.mapNotNull { element ->
            val obj = element as? JsonObject ?: return@mapNotNull null
            val id = obj["device_id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val attrs = obj["attributes"] as? JsonObject
            val infos = obj["device_infos"] as? JsonObject
            DeviceRef(
                deviceId = id,
                deviceType = obj["device_type"]?.jsonPrimitive?.contentOrNull,
                uniqueId = attrs?.get("device_unique_id")?.jsonPrimitive?.contentOrNull,
                label = infos?.get("model_name")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    ?: attrs?.get("identified_model_name")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    ?: obj["name"]?.jsonPrimitive?.contentOrNull,
            )
        }
    }

    fun fetchSessionKeys(accessToken: String, deviceId: String, tokens: Tokens, previousRefreshToken: String? = null): GrpcKeyMaterial {
        val text = request("POST", "$iotBase/devices/${URLEncoder.encode(deviceId, "UTF-8")}/session_keys", iotHeaders(accessToken), ByteArray(0))
        val root = runCatching { json.parseToJsonElement(text) as? JsonObject }.getOrNull()
            ?: throw IOException("Unexpected session keys response")
        fun str(vararg keys: String): String? = keys.firstNotNullOfOrNull { k ->
            (root[k] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
        }
        val resolvedDevice = str("device_id") ?: deviceId
        val keyId = str("key_id") ?: throw IOException("Session keys response missing key_id")
        val hmacKey = str("hmac_key") ?: throw IOException("Session keys response missing hmac_key")
        val sessionKey = str("session_key")
        val expiresIn = (root["expires_in"] as? JsonPrimitive)?.contentOrNull?.toLongOrNull()
        val now = System.currentTimeMillis()
        val bundle = buildJsonObject {
            put("device_id", JsonPrimitive(resolvedDevice))
            put("key_id", JsonPrimitive(keyId))
            put("hmac_key", JsonPrimitive(hmacKey))
            sessionKey?.let { put("session_key", JsonPrimitive(it)) }
            expiresIn?.let { put("expires_at", JsonPrimitive((now / 1000L) + it)) }
            tokens.accessToken.let { put("access_token", JsonPrimitive(it)) }
            (tokens.refreshToken ?: previousRefreshToken)?.let { put("refresh_token", JsonPrimitive(it)) }
            tokens.expiresInSeconds?.let { put("access_token_expires_at", JsonPrimitive((now / 1000L) + it)) }
        }
        return GrpcProtocol.parseKeyMaterial(bundle.toString())
    }

    fun selectSpeaker(devices: List<DeviceRef>, expectedUniqueId: String?): DeviceRef {
        val speakers = devices.filter { it.deviceType.equals("Speaker", ignoreCase = true) }
        if (!expectedUniqueId.isNullOrBlank()) {
            speakers.firstOrNull { it.uniqueId.equals(expectedUniqueId, ignoreCase = true) }?.let { return it }
        }
        if (speakers.size == 1) return speakers.single()
        if (speakers.isEmpty()) throw IOException("No soundbar found on this Sony account")
        throw IOException("Multiple soundbars on this Sony account — cannot select one automatically")
    }

    private fun parseTokens(text: String): Tokens {
        val root = runCatching { json.parseToJsonElement(text) as? JsonObject }.getOrNull()
            ?: throw IOException("Unexpected token response")
        val access = root["access_token"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: throw IOException("Token response missing access_token")
        return Tokens(
            accessToken = access,
            refreshToken = root["refresh_token"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() },
            expiresInSeconds = (root["expires_in"] as? JsonPrimitive)?.contentOrNull?.toLongOrNull(),
        )
    }

    private fun tokenHeaders() = mapOf(
        "Content-Type" to "application/x-www-form-urlencoded",
        "Connection" to "close",
        "User-Agent" to TOKEN_UA,
        "Accept-Encoding" to "gzip",
    )

    private fun iotHeaders(accessToken: String) = mapOf(
        "User-Agent" to IOT_UA,
        "x-api-key" to API_KEY,
        "Accept-Encoding" to "gzip",
        "Authorization" to "Bearer $accessToken",
    )

    private fun postForm(url: String, body: String, headers: Map<String, String>): String =
        request("POST", url, headers, body.toByteArray(Charsets.UTF_8))

    private fun request(method: String, url: String, headers: Map<String, String>, body: ByteArray?): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            instanceFollowRedirects = false
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
            if (body != null) {
                doOutput = true
                setFixedLengthStreamingMode(body.size)
            }
        }
        return try {
            if (body != null) conn.outputStream.use { it.write(body) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.let { raw ->
                val encoding = conn.contentEncoding
                if (encoding.equals("gzip", ignoreCase = true)) {
                    java.util.zip.GZIPInputStream(raw).bufferedReader(Charsets.UTF_8).use { it.readText() }
                } else {
                    raw.bufferedReader(Charsets.UTF_8).use { it.readText() }
                }
            }.orEmpty()
            if (code !in 200..299) throw IOException("Sony Seeds request failed (HTTP $code)")
            text
        } finally {
            conn.disconnect()
        }
    }

    private fun form(params: Map<String, String>): String =
        params.entries.joinToString("&") { (k, v) -> "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}" }

    private fun randomUrlSafe(bytes: Int): String {
        val data = ByteArray(bytes)
        SecureRandom().nextBytes(data)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(data)
    }

    private fun countryCode(): String = Locale.getDefault().country.takeIf { it.length == 2 } ?: "US"

    companion object {
        // Public BRAVIA Connect OAuth client identifiers observed from the official app APK
        // analysis (also documented in community prior art). These are not user credentials.
        const val CLIENT_ID = "4f97b8e2-0bb3-45ef-be91-b68e85ca7ee1"
        const val API_KEY = "4wTuTmXg3p41yIqIa1TdfMtyejb6s2Mz83Dxv"
        const val AUTH_BASE = "https://v1.api.auth.seeds.services"
        const val IOT_BASE = "https://v1.api.iot.seeds.services"
        const val REDIRECT_URI = "ssh-app://signin"
        private const val TOKEN_UA = "Dalvik/2.1.0 (Linux; U; Android 16; Bravissima Build/1.1.0)"
        private const val IOT_UA = "Phone (Android 16; Bravissima) jp.co.sony.hes.home/3.11.0 (bravissima)"
    }
}
