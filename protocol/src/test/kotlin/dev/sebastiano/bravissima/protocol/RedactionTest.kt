package dev.sebastiano.bravissima.protocol

import dev.sebastiano.bravissima.protocol.util.Redaction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RedactionTest {
    @Test
    fun redactsIpsMacsAndLongHex() {
        val input = "host 192.0.2.10 mac 02:00:00:00:00:01 id 0123456789abcdef0123456789abcdef01234567"
        val out = Redaction.redactText(input)
        assertFalse(out.contains("192.0.2.10"))
        assertFalse(out.contains("02:00:00:00:00:01"))
        assertFalse(out.contains("0123456789abcdef0123456789abcdef01234567"))
        assertTrue(out.contains("host"))
        assertTrue(out.contains("mac"))
    }

    @Test
    fun sensitiveFeatureValuesAreBlankedByKey() {
        assertEquals("‹redacted›", Redaction.valueForLog("system.serialnumber", "1234567"))
        assertEquals("‹redacted›", Redaction.valueForLog("system.devicename", "Example Soundbar"))
        assertEquals("‹redacted›", Redaction.valueForLog("network.macaddress", "02:00:00:00:00:01"))
        assertEquals("‹redacted›", Redaction.valueForLog("network.ipaddress", "192.0.2.10"))
        assertEquals("on", Redaction.valueForLog("main.power", "on"))
    }

    @Test
    fun redactsJsonDiagnosticFields() {
        val json = """{"power":"on","serial":"1234567","deviceName":"Example Soundbar","ip":"192.0.2.10"}"""
        val out = Redaction.redactDiagnostic(json)
        assertFalse(out.contains("1234567"))
        assertFalse(out.contains("Example Soundbar"))
        assertFalse(out.contains("192.0.2.10"))
        assertTrue(out.contains("\"power\":\"on\""))
    }
}
