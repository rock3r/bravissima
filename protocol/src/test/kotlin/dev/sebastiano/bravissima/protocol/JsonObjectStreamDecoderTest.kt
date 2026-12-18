package dev.sebastiano.bravissima.protocol

import dev.sebastiano.bravissima.protocol.wire.JsonObjectStreamDecoder
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JsonObjectStreamDecoderTest {
    private fun feedAll(decoder: JsonObjectStreamDecoder, text: String) =
        decoder.feed(text.toByteArray(Charsets.UTF_8))

    @Test
    fun decodesConcatenatedObjectsWithoutDelimiters() {
        val decoder = JsonObjectStreamDecoder()
        val out = feedAll(
            decoder,
            """{"feature":"main.power","id":1,"type":"result","value":"on"}{"id":2,"type":"result","value":"ACK"}{"feature":"audio.nightmode","type":"notify","value":"on"}""",
        )
        assertEquals(3, out.size)
        assertEquals("main.power", out[0]["feature"]?.jsonPrimitive?.content)
        assertEquals("ACK", out[1]["value"]?.jsonPrimitive?.content)
        assertEquals("notify", out[2]["type"]?.jsonPrimitive?.content)
    }

    @Test
    fun handlesObjectsSplitAcrossChunksAndUtf8Boundaries() {
        val decoder = JsonObjectStreamDecoder()
        val json = """{"feature":"x","type":"result","value":"Café 😀 日本語"}"""
        val bytes = json.toByteArray(Charsets.UTF_8)
        val out = ArrayList<kotlinx.serialization.json.JsonObject>()
        for (b in bytes) {
            out += decoder.feed(byteArrayOf(b))
        }
        assertEquals(1, out.size)
        assertEquals("Café 😀 日本語", out[0]["value"]?.jsonPrimitive?.content)
    }

    @Test
    fun handlesEscapedQuotesAndBracesInsideStrings() {
        val decoder = JsonObjectStreamDecoder()
        val out = feedAll(decoder, """{"value":"say \"hi\" } { still string \\","type":"result"}""")
        assertEquals(1, out.size)
        assertEquals("say \"hi\" } { still string \\", out[0]["value"]?.jsonPrimitive?.content)
    }

    @Test
    fun toleratesWhitespaceAndNoiseBetweenObjects() {
        val decoder = JsonObjectStreamDecoder()
        val out = feedAll(decoder, "\r\n  {\"a\":1} \n garbage {\"b\":2}\n")
        assertEquals(2, out.size)
        assertEquals("1", out[0]["a"]?.jsonPrimitive?.content)
        assertEquals("2", out[1]["b"]?.jsonPrimitive?.content)
    }

    @Test
    fun dropsOversizedObjectsAndKeepsStreamUsable() {
        val decoder = JsonObjectStreamDecoder(maxObjectBytes = 32)
        val big = """{"feature":"x","value":"${"a".repeat(100)}"}"""
        val out = feedAll(decoder, big + """{"ok":true}""")
        assertEquals(1, out.size)
        assertEquals("true", out[0]["ok"]?.jsonPrimitive?.content)
    }

    @Test
    fun returnsEmptyForIncompleteObjectAndCompletesLater() {
        val decoder = JsonObjectStreamDecoder()
        assertTrue(feedAll(decoder, """{"a":""").isEmpty())
        val out = feedAll(decoder, """1}""")
        assertEquals(1, out.size)
        assertEquals("1", out[0]["a"]?.jsonPrimitive?.content)
        assertNull(decoder.feed("   ".toByteArray()).firstOrNull())
    }
}
