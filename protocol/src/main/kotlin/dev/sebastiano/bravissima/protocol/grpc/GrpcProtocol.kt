package dev.sebastiano.bravissima.protocol.grpc

import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

/** Typed value on the authenticated gRPC control plane. */
sealed interface GrpcValue {
    data class Bool(val value: Boolean) : GrpcValue
    data class Integer(val value: Int) : GrpcValue
    data class Text(val value: String) : GrpcValue
    data object Void : GrpcValue
}

/** User-supplied Sony Seeds session credentials; never persisted by this module. */
data class GrpcKeyMaterial(
    val deviceId: String,
    val keyId: String,
    val hmacKey: ByteArray,
    val sessionKey: ByteArray? = null,
    val expiresAtMillis: Long? = null,
    val accessToken: String? = null,
    val refreshToken: String? = null,
    val accessTokenExpiresAtMillis: Long? = null,
) {
    fun isExpired(nowMillis: Long = System.currentTimeMillis()): Boolean =
        expiresAtMillis != null && nowMillis >= expiresAtMillis

    override fun toString(): String = "GrpcKeyMaterial(deviceId=$deviceId, keyId=$keyId, expiresAt=$expiresAtMillis)"
}

object GrpcProtocol {
    const val SERVICE = "jp.co.sony.hes.ssh.controldevice.v1.ControlDeviceService"
    const val PORT = 55051

    private val json = Json { ignoreUnknownKeys = true }

    fun parseKeyMaterial(rawJson: String): GrpcKeyMaterial {
        val root = runCatching { json.parseToJsonElement(rawJson) as? JsonObject }.getOrNull()
            ?: throw IllegalArgumentException("Keys must be a JSON object")
        fun str(vararg names: String): String? = names.firstNotNullOfOrNull { name ->
            (root[name] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
        }
        val deviceId = str("device_id", "deviceId") ?: throw IllegalArgumentException("Missing device_id")
        val keyId = str("key_id", "keyId", "session_id", "sessionId")
            ?: throw IllegalArgumentException("Missing key_id")
        val hmacRaw = str("hmac_key", "hmacKey")
            ?: throw IllegalArgumentException("Missing hmac_key")
        val sessionRaw = str("session_key", "sessionKey")
        val expiresRaw = str("expires_at", "expiresAt", "session_keys_expires_at")
            ?: (root["expires_at"] as? JsonPrimitive)?.contentOrNull
        val expiresMillis = parseExpiry(expiresRaw, (root["expires_in"] as? JsonPrimitive)?.contentOrNull)
        val accessRaw = str("access_token", "accessToken")
        val refreshRaw = str("refresh_token", "refreshToken")
        val accessExpRaw = (root["access_token_expires_at"] as? JsonPrimitive)?.contentOrNull
        return GrpcKeyMaterial(
            deviceId = deviceId,
            keyId = keyId,
            hmacKey = decodeKey(hmacRaw, "hmac_key"),
            sessionKey = sessionRaw?.let { decodeKey(it, "session_key") },
            expiresAtMillis = expiresMillis,
            accessToken = accessRaw,
            refreshToken = refreshRaw,
            accessTokenExpiresAtMillis = parseExpiry(accessExpRaw, (root["access_token_expires_in"] as? JsonPrimitive)?.contentOrNull),
        )
    }

    /** Serializes credentials for the app's encrypted store; never log the result. */
    fun encodeKeyMaterial(material: GrpcKeyMaterial): String {
        val obj = kotlinx.serialization.json.buildJsonObject {
            put("device_id", JsonPrimitive(material.deviceId))
            put("key_id", JsonPrimitive(material.keyId))
            put("hmac_key", JsonPrimitive(material.hmacKey.joinToString("") { "%02x".format(it) }))
            material.sessionKey?.let { put("session_key", JsonPrimitive(it.joinToString("") { b -> "%02x".format(b) })) }
            material.expiresAtMillis?.let { put("expires_at", JsonPrimitive(it / 1000L)) }
            material.accessToken?.let { put("access_token", JsonPrimitive(it)) }
            material.refreshToken?.let { put("refresh_token", JsonPrimitive(it)) }
            material.accessTokenExpiresAtMillis?.let { put("access_token_expires_at", JsonPrimitive(it / 1000L)) }
        }
        return obj.toString()
    }

    private fun parseExpiry(absolute: String?, relativeSeconds: String?): Long? {
        absolute?.trim()?.takeIf { it.isNotEmpty() }?.let { value ->
            value.toLongOrNull()?.let { n ->
                return if (n > 10_000_000_000L) n else n * 1000L
            }
            return runCatching { java.time.Instant.parse(value).toEpochMilli() }.getOrNull()
        }
        relativeSeconds?.toLongOrNull()?.let { sec ->
            return System.currentTimeMillis() + sec * 1000L
        }
        return null
    }

    private fun decodeKey(raw: String, field: String): ByteArray {
        val trimmed = raw.trim()
        if (trimmed.length == 64 && trimmed.all { it in "0123456789abcdefABCDEF" }) {
            return ByteArray(32) { i -> trimmed.substring(i * 2, i * 2 + 2).toInt(16).toByte() }
        }
        val decoded = runCatching { Base64.getDecoder().decode(trimmed) }.getOrNull()
        if (decoded != null && decoded.size == 32) return decoded
        val utf8 = trimmed.toByteArray(Charsets.UTF_8)
        if (utf8.isNotEmpty() && utf8.size <= 32) return utf8.copyOf(32)
        throw IllegalArgumentException("$field must be 32-byte hex, base64, or short text")
    }

    fun hmacSha256(key: ByteArray, data: ByteArray): ByteArray =
        Mac.getInstance("HmacSHA256").run {
            init(SecretKeySpec(key, "HmacSHA256"))
            doFinal(data)
        }

    fun sha256(data: ByteArray): ByteArray =
        MessageDigest.getInstance("SHA-256").digest(data)

    // ---- protobuf wire helpers ----
    private fun varint(value: Long): ByteArray {
        var v = value
        val out = ByteArrayOutputStream()
        while (v and 0x7FL.inv() != 0L) {
            out.write(((v and 0x7F) or 0x80).toInt())
            v = v ushr 7
        }
        out.write((v and 0x7F).toInt())
        return out.toByteArray()
    }

    private fun bytesField(field: Int, value: ByteArray): ByteArray =
        byteArrayOf(((field shl 3) or 2).toByte()) + varint(value.size.toLong()) + value

    private fun stringField(field: Int, value: String): ByteArray =
        bytesField(field, value.toByteArray(Charsets.UTF_8))

    private fun varintField(field: Int, value: Long): ByteArray =
        byteArrayOf(((field shl 3) or 0).toByte()) + varint(value)

    private fun concat(vararg parts: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        parts.forEach(out::write)
        return out.toByteArray()
    }

    private data class WireField(val number: Int, val wireType: Int, val bytes: ByteArray? = null, val varint: Long = 0)

    private fun readVarint(data: ByteArray, start: Int): Pair<Long, Int> {
        var pos = start
        var result = 0L
        var shift = 0
        while (pos < data.size) {
            val b = data[pos++].toInt() and 0xFF
            result = result or ((b and 0x7F).toLong() shl shift)
            if (b and 0x80 == 0) break
            shift += 7
            if (shift > 63) break
        }
        return result to pos
    }

    private fun fields(data: ByteArray): List<WireField> {
        val out = ArrayList<WireField>()
        var pos = 0
        while (pos < data.size) {
            val tag = data[pos++].toInt() and 0xFF
            val number = tag ushr 3
            val wire = tag and 7
            when (wire) {
                0 -> {
                    val (v, next) = readVarint(data, pos)
                    pos = next
                    out += WireField(number, 0, varint = v)
                }
                2 -> {
                    val (len, next) = readVarint(data, pos)
                    pos = next
                    if (len < 0 || pos + len.toInt() > data.size) return out
                    out += WireField(number, 2, bytes = data.copyOfRange(pos, pos + len.toInt()))
                    pos += len.toInt()
                }
                1 -> pos += 8
                5 -> pos += 4
                else -> return out
            }
        }
        return out
    }

    // Long already carries two's-complement bits for protobuf int64 varints.
    private fun signedLong(v: Long): Long = v

    // ---- handshake ----
    fun confirmSigninRequest(deviceId: String): ByteArray =
        bytesField(1, sha256(deviceId.toByteArray(Charsets.UTF_8)))

    fun confirmKeysRequest(keyId: String, hmacKey: ByteArray): ByteArray =
        concat(
            stringField(1, keyId),
            bytesField(2, hmacSha256(hmacKey, keyId.toByteArray(Charsets.UTF_8))),
        )

    fun getSessionRandomRequest(keyId: String): ByteArray = stringField(1, keyId)

    data class SessionRandom(val sessionRandom: ByteArray, val authToken: ByteArray?, val sessionId: String?)

    fun parseGetSessionRandomResponse(raw: ByteArray): SessionRandom {
        val f = fields(raw)
        val random = f.firstOrNull { it.number == 1 }?.bytes ?: ByteArray(0)
        val token = f.firstOrNull { it.number == 2 }?.bytes
        val sid = f.firstOrNull { it.number == 3 }?.bytes?.toString(Charsets.UTF_8)
        return SessionRandom(random, token, sid)
    }

    // ---- GetStatesWithAuth ----
    private fun embeddedSession(sessionRandom: ByteArray, sessionId: String): ByteArray =
        // Field 2 wrapping (field 1 = session_random, field 3 = session_id).
        bytesField(2, concat(bytesField(1, sessionRandom), stringField(3, sessionId)))

    fun buildGetStatesPreimage(paths: List<String>, sessionRandom: ByteArray, sessionId: String): ByteArray {
        val pathList = ByteArrayOutputStream()
        paths.forEach { path -> pathList.write(stringField(1, path)) }
        val nested = bytesField(1, pathList.toByteArray())
        return concat(nested, embeddedSession(sessionRandom, sessionId))
    }

    fun getStatesWithAuthRequest(
        paths: List<String>,
        sessionRandom: ByteArray,
        sessionId: String,
        hmacKey: ByteArray,
    ): ByteArray {
        val preimage = buildGetStatesPreimage(paths, sessionRandom, sessionId)
        val token = hmacSha256(hmacKey, preimage)
        return concat(bytesField(1, preimage), bytesField(2, token))
    }

    data class StatesResult(
        val values: Map<String, GrpcValue>,
        val sessionRandom: ByteArray?,
        val authToken: ByteArray?,
        val sessionId: String?,
    )

    fun parseGetStatesResponse(raw: ByteArray): StatesResult {
        val values = LinkedHashMap<String, GrpcValue>()
        var random: ByteArray? = null
        var token: ByteArray? = null
        var sid: String? = null
        val top = fields(raw)
        for (field in top) {
            val payload = field.bytes ?: continue
            when (field.number) {
                1 -> parseEntryContainer(payload, values)
                2 -> if (payload.size == 8) random = payload else parseEntryContainer(payload, values)
                3 -> sid = payload.toString(Charsets.UTF_8)
                4 -> if (payload.size == 32) token = payload
                else -> parseEntryContainer(payload, values)
            }
        }
        return StatesResult(values, random, token, sid)
    }

    private fun parseEntryContainer(payload: ByteArray, out: MutableMap<String, GrpcValue>) {
        // Entries can be repeated field-1 chunks in an entry stream, or nested one more level.
        if (payload.isEmpty()) return
        var pos = 0
        var parsedAny = false
        while (pos < payload.size) {
            val tag = payload[pos].toInt() and 0xFF
            if (tag != 0x0A) break
            pos += 1
            val (len, next) = readVarint(payload, pos)
            if (len < 0 || next + len.toInt() > payload.size) break
            val chunk = payload.copyOfRange(next, next + len.toInt())
            val entry = parseEntry(chunk)
            if (entry != null) {
                out[entry.first] = entry.second
                parsedAny = true
            }
            pos = next + len.toInt()
        }
        if (!parsedAny) {
            // Some payloads wrap an extra field 1 around the entry stream.
            val nested = fields(payload).firstOrNull { it.number == 1 }?.bytes
            if (nested != null) parseEntryContainer(nested, out)
            else parseEntry(payload)?.let { out[it.first] = it.second }
        }
    }

    private fun parseEntry(payload: ByteArray): Pair<String, GrpcValue>? {
        val f = fields(payload)
        val path = f.firstOrNull { it.number == 1 }?.bytes?.toString(Charsets.UTF_8) ?: return null
        val value = extractValue(f) ?: return null
        return path to value
    }

    private fun extractValue(f: List<WireField>): GrpcValue? {
        f.firstOrNull { it.number == 4 }?.bytes?.let { b ->
            val nested = fields(b).firstOrNull { it.number == 1 }?.bytes?.toString(Charsets.UTF_8)
            return GrpcValue.Text(nested ?: b.toString(Charsets.UTF_8))
        }
        f.firstOrNull { it.number == 2 }?.let { field ->
            if (field.wireType == 0) return GrpcValue.Integer(signedLong(field.varint).toInt())
            val b = field.bytes
            if (b != null) {
                if (b.isEmpty()) return GrpcValue.Integer(0)
                val nested = fields(b)
                val v = nested.firstOrNull { it.number == 1 }
                if (v != null && v.wireType == 0) return GrpcValue.Integer(signedLong(v.varint).toInt())
                val text = nested.firstOrNull { it.number == 1 && it.wireType == 2 }?.bytes?.toString(Charsets.UTF_8)
                return GrpcValue.Text(text ?: b.toString(Charsets.UTF_8))
            }
        }
        f.firstOrNull { it.number == 3 }?.let { field ->
            val b = field.bytes
            if (b != null) {
                if (b.isEmpty()) return GrpcValue.Bool(false)
                val nested = fields(b).firstOrNull { it.number == 1 }
                return GrpcValue.Bool((nested?.varint ?: 0L) != 0L)
            }
            if (field.wireType == 0) return GrpcValue.Bool(field.varint != 0L)
        }
        f.firstOrNull { it.number == 5 }?.bytes?.let { b ->
            val text = textFromAny(b)
            if (text != null) return GrpcValue.Text(text)
            return GrpcValue.Text(b.toString(Charsets.UTF_8))
        }
        return null
    }

    private fun textFromAny(payload: ByteArray): String? {
        val nested = fields(payload).firstOrNull { it.number == 1 }?.bytes
        if (nested != null) return nested.toString(Charsets.UTF_8)
        return null
    }

    // ---- ExecCommandWithAuth ----
    private fun execValue(v: GrpcValue): ByteArray = when (v) {
        is GrpcValue.Integer -> bytesField(4, varintField(1, v.value.toLong()))
        is GrpcValue.Bool -> bytesField(5, varintField(1, if (v.value) 1L else 0L))
        is GrpcValue.Text -> bytesField(6, stringField(1, v.value))
        // Void commands (manual-link complete/cancel) carry no value variant.
        GrpcValue.Void -> ByteArray(0)
    }

    fun buildExecPreimage(
        path: String,
        value: GrpcValue,
        sessionRandom: ByteArray,
        sessionId: String,
    ): ByteArray {
        val depth3 = concat(
            stringField(1, path),
            varintField(2, 1),
            execValue(value),
        )
        val depth2 = bytesField(1, depth3)
        val depth1 = bytesField(1, depth2)
        return concat(depth1, embeddedSession(sessionRandom, sessionId))
    }

    fun execCommandWithAuthRequest(
        path: String,
        value: GrpcValue,
        sessionRandom: ByteArray,
        sessionId: String,
        hmacKey: ByteArray,
    ): ByteArray {
        val preimage = buildExecPreimage(path, value, sessionRandom, sessionId)
        val token = hmacSha256(hmacKey, preimage)
        // field1(inner command block) + field2(hmac token), wrapped in field1.
        val outer = concat(bytesField(1, preimage), bytesField(2, token))
        return bytesField(1, outer)
    }

    fun parseExecResponse(raw: ByteArray): Boolean {
        if (raw.contentEquals(byteArrayOf(0x08, 0x01))) return true
        val f = fields(raw)
        return f.any { it.number == 1 && it.wireType == 0 && it.varint == 1L }
    }

    // ---- StartNotifyStates ----
    fun startNotifyStatesRequest(sessionId: String): ByteArray = stringField(1, sessionId)

    fun parseNotifyMessage(raw: ByteArray): Pair<String, GrpcValue>? {
        val f = fields(raw)
        val payload = f.firstOrNull { it.number == 2 && it.wireType == 2 }?.bytes ?: return null
        val outer = fields(payload).firstOrNull { it.number == 1 }?.bytes ?: return null
        val inner = fields(outer).firstOrNull { it.number == 1 }?.bytes ?: return null
        val entries = fields(inner)
        val path = entries.firstOrNull { it.number == 1 && it.wireType == 2 }?.bytes?.toString(Charsets.UTF_8) ?: return null
        val value = extractValue(entries) ?: return null
        return path to value
    }
}
