package dev.sebastiano.bravissima.protocol.wire

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put

/** Messages the soundbar sends on TCP 33336. */
sealed interface DeviceMessage {
    data class GetResult(val id: Int, val feature: String, val value: String) : DeviceMessage
    data class SetResult(val id: Int, val value: String) : DeviceMessage
    data class Notify(val feature: String, val value: String) : DeviceMessage
    data class Unknown(val raw: String) : DeviceMessage
}

/** Encodes outbound request objects as single-line JSON (newline-terminated on the wire). */
object TcpRequestEncoder {
    private val json = Json

    fun get(id: Int, feature: String): String = buildJsonObject {
        put("id", id)
        put("type", "get")
        put("feature", feature)
    }.toString()

    /**
     * @param value JSON value for `set`: [JsonPrimitive] number for level features, string for
     * toggles/choices/text.
     */
    fun set(id: Int, feature: String, value: JsonElement): String = buildJsonObject {
        put("id", id)
        put("type", "set")
        put("feature", feature)
        put("value", value)
    }.toString()
}

/** Parses inbound JSON objects into [DeviceMessage]s; never throws on malformed input. */
object DeviceMessageParser {
    fun parse(obj: JsonObject): DeviceMessage {
        val type = obj.stringOrNull("type")
        val id = obj.intOrNull("id")
        return when (type?.lowercase()) {
            "result" -> {
                val feature = obj.stringOrNull("feature")
                val value = obj.stringOrNull("value") ?: ""
                if (feature != null && id != null) {
                    DeviceMessage.GetResult(id, feature, value)
                } else if (id != null) {
                    DeviceMessage.SetResult(id, value)
                } else {
                    DeviceMessage.Unknown(obj.toString())
                }
            }
            "notify" -> {
                val feature = obj.stringOrNull("feature")
                if (feature != null) {
                    DeviceMessage.Notify(feature, obj.stringOrNull("value") ?: "")
                } else {
                    DeviceMessage.Unknown(obj.toString())
                }
            }
            else -> DeviceMessage.Unknown(obj.toString())
        }
    }

    private fun JsonObject.stringOrNull(key: String): String? = (this[key] as? JsonPrimitive)?.let {
        if (it.isString || it.contentOrNull != null) it.contentOrNull else null
    }

    private fun JsonObject.intOrNull(key: String): Int? = (this[key] as? JsonPrimitive)?.contentOrNull?.toIntOrNull()
}
