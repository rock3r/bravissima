package dev.sebastiano.bravissima.protocol

import dev.sebastiano.bravissima.protocol.http.ManagementCodec
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ManagementCodecTest {
    @Test
    fun buildsHttpGetPacketWithFeatureGroup() {
        val req = Json.parseToJsonElement(ManagementCodec.buildGetRequest(listOf("network.connectiontype", "wlan.strength"))) as JsonObject
        assertEquals("http_get", req["type"]?.jsonPrimitive?.content)
        val groups = req["packet"]?.jsonArray
        assertNotNull(groups)
        assertEquals(1, groups!!.size)
        val keys = (groups[0] as JsonArray).map { it.jsonPrimitive.content }
        assertEquals(listOf("network.connectiontype", "wlan.strength"), keys)
    }

    @Test
    fun buildsHttpSetPacket() {
        val req = Json.parseToJsonElement(ManagementCodec.buildSetRequest(7, "network.devicename", "Study")) as JsonObject
        assertEquals("http_set", req["type"]?.jsonPrimitive?.content)
        val item = req["packet"]!!.jsonArray[0].jsonObject
        assertEquals("7", item["id"]?.jsonPrimitive?.content)
        assertEquals("network.devicename", item["feature"]?.jsonPrimitive?.content)
        assertEquals("Study", item["value"]?.jsonPrimitive?.content)
    }

    @Test
    fun parsesHttpGetResultGroupsAndRefusals() {
        val body = """
            {"type":"http_get_result","packet":[[
              {"feature":"network.connectiontype","id":0,"value":"wireless"},
              {"feature":"wlan.strength","id":0,"value":"Excellent"},
              {"feature":"system.modelname","id":0,"value":"BRAVIA Theatre Bar 9"}
            ]],"event_available":[0,0,0,0,0,0,0,0,0,0,0]}
        """.trimIndent()
        val map = ManagementCodec.parseGetResponse(body)
        assertNotNull(map)
        assertEquals("wireless", map!!["network.connectiontype"])
        assertEquals("Excellent", map["wlan.strength"])
        assertEquals("BRAVIA Theatre Bar 9", map["system.modelname"])
        assertTrue(ManagementCodec.isRefusal("ERR"))
        assertTrue(ManagementCodec.isRefusal("NAK"))
        assertFalse(ManagementCodec.isRefusal("on"))
    }

    @Test
    fun rejectsNonHttpGetResultBodies() {
        assertNull(ManagementCodec.parseGetResponse("""{"type":"http_set_result","packet":[]}"""))
        assertNull(ManagementCodec.parseGetResponse("not json"))
        assertNull(ManagementCodec.parseGetResponse("{}"))
    }
}
