package dev.sebastiano.bravissima.protocol

import dev.sebastiano.bravissima.protocol.wire.DeviceMessage
import dev.sebastiano.bravissima.protocol.wire.DeviceMessageParser
import dev.sebastiano.bravissima.protocol.wire.TcpRequestEncoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceMessagesTest {
    private fun parse(s: String) = DeviceMessageParser.parse(Json.parseToJsonElement(s) as JsonObject)

    @Test
    fun encodesGetAsNewlineFreeJsonObject() {
        val line = TcpRequestEncoder.get(3, "main.power")
        val obj = Json.parseToJsonElement(line) as JsonObject
        assertEquals("3", obj["id"]?.jsonPrimitive?.content)
        assertEquals("get", obj["type"]?.jsonPrimitive?.content)
        assertEquals("main.power", obj["feature"]?.jsonPrimitive?.content)
        assertTrue(!line.contains('\n'))
    }

    @Test
    fun encodesSetWithNumericAndStringValues() {
        val num = Json.parseToJsonElement(TcpRequestEncoder.set(4, "main.volumestep", JsonPrimitive(42))) as JsonObject
        assertTrue(num["value"] is JsonPrimitive)
        assertEquals("42", num["value"]?.jsonPrimitive?.content)
        assertEquals(false, (num["value"] as JsonPrimitive).isString)

        val str = Json.parseToJsonElement(TcpRequestEncoder.set(5, "audio.nightmode", JsonPrimitive("on"))) as JsonObject
        assertEquals(true, (str["value"] as JsonPrimitive).isString)
        assertEquals("on", str["value"]?.jsonPrimitive?.content)
    }

    @Test
    fun parsesGetResultSetResultAndNotify() {
        val get = parse("""{"feature":"main.power","id":1,"type":"result","value":"on"}""")
        assertEquals(DeviceMessage.GetResult(1, "main.power", "on"), get)

        val set = parse("""{"id":2,"type":"result","value":"ACK"}""")
        assertEquals(DeviceMessage.SetResult(2, "ACK"), set)

        val notify = parse("""{"feature":"audio.nightmode","type":"notify","value":"on"}""")
        assertEquals(DeviceMessage.Notify("audio.nightmode", "on"), notify)
    }

    @Test
    fun parsesNumericValuesAsStringsAndUnknownTypesSafely() {
        val numeric = parse("""{"feature":"main.volumestep","id":7,"type":"result","value":24}""")
        assertEquals(DeviceMessage.GetResult(7, "main.volumestep", "24"), numeric)

        val weird = parse("""{"type":"something-else"}""")
        assertTrue(weird is DeviceMessage.Unknown)
    }
}
