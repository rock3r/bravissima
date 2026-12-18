package dev.sebastiano.bravissima.protocol.http

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonArray
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

/**
 * Codec for the HTTP management plane on port 54545 (docs/protocol/http-management.md):
 * `POST /fcgi-bin/request.fcgi` with `http_get` / `http_set` JSON packets.
 */
object ManagementCodec {
    const val DEFAULT_PORT = 54545
    const val PATH = "/fcgi-bin/request.fcgi"

    private val json = Json { ignoreUnknownKeys = true }

    fun buildGetRequest(keys: List<String>): String = buildJsonObject {
        put("type", "http_get")
        putJsonArray("packet") {
            add(buildJsonArray { keys.forEach { add(JsonPrimitive(it)) } })
        }
    }.toString()

    fun buildSetRequest(id: Int, key: String, value: String): String = buildJsonObject {
        put("type", "http_set")
        putJsonArray("packet") {
            add(buildJsonObject {
                put("id", id)
                put("feature", key)
                put("value", value)
            })
        }
    }.toString()

    /** Parses an `http_get_result`, returning raw feature→value pairs. Null if not that shape. */
    fun parseGetResponse(body: String): Map<String, String>? {
        val root = runCatching { json.parseToJsonElement(body.trim()) as? JsonObject }.getOrNull() ?: return null
        if ((root["type"] as? JsonPrimitive)?.contentOrNull != "http_get_result") return null
        val packet = root["packet"] as? JsonArray ?: return null
        val out = LinkedHashMap<String, String>()
        for (group in packet) {
            val items: List<JsonObject> = when (group) {
                is JsonArray -> group.filterIsInstance<JsonObject>()
                is JsonObject -> listOf(group)
                else -> emptyList()
            }
            for (item in items) {
                val feature = (item["feature"] as? JsonPrimitive)?.contentOrNull ?: continue
                val value = (item["value"] as? JsonPrimitive)?.contentOrNull ?: continue
                out[feature] = value
            }
        }
        return out
    }

    fun isRefusal(value: String): Boolean =
        value.equals("ERR", ignoreCase = true) || value.equals("NAK", ignoreCase = true)
}

/** Blocking HTTP management client. Keep calls off the main thread and timeouts short. */
class HttpManagementClient(
    private val host: String,
    private val port: Int = ManagementCodec.DEFAULT_PORT,
    private val timeoutMs: Int = 2_500,
) {
    fun get(keys: List<String>): Result<Map<String, String>> =
        post(ManagementCodec.buildGetRequest(keys)).mapCatching { body ->
            ManagementCodec.parseGetResponse(body)
                ?: throw IOException("Unexpected management response")
        }

    fun set(id: Int, key: String, value: String): Result<String> =
        post(ManagementCodec.buildSetRequest(id, key, value))

    private fun post(body: String): Result<String> {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL("http://$host:$port${ManagementCodec.PATH}").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "application/json")
            }
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                Result.failure(IOException("Management endpoint returned HTTP $code: ${text.take(160)}"))
            } else {
                Result.success(text)
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }
}
