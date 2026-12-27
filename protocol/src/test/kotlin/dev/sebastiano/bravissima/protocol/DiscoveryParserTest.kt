package dev.sebastiano.bravissima.protocol

import dev.sebastiano.bravissima.protocol.discovery.DiscoveryParser
import dev.sebastiano.bravissima.protocol.discovery.ModelSupport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DiscoveryParserTest {
    private val txt = mapOf(
        "capId" to "0xdeadbeef",
        "dest" to "EU",
        "fwVer" to "001.441",
        "ifVer" to "10380",
        "imName" to "HT-A9000",
        "ipAddr" to "192.0.2.10",
        "mColor" to "Default",
        "mNumber" to "0x2602",
        "protoVer" to "0x10",
        "rCounter" to "0x01",
    )

    @Test
    fun splitsInstanceNameAtUniqueIdSuffix() {
        val parsed = DiscoveryParser.splitInstanceName("BRAVIA Theatre Bar 9-0123456789abcdef0123456789abcdef01234567")
        assertEquals("BRAVIA Theatre Bar 9" to "0123456789abcdef0123456789abcdef01234567", parsed)
        assertNull(DiscoveryParser.splitInstanceName("HT-A9000"))
        assertNull(DiscoveryParser.splitInstanceName("Speaker-not-a-hex-id"))
    }

    @Test
    fun parsesBar9MdnsRecord() {
        val device = DiscoveryParser.fromNsd(
            instanceName = "BRAVIA Theatre Bar 9-0123456789abcdef0123456789abcdef01234567",
            host = "sonyaudio.local",
            port = 55051,
            attributes = txt,
        )!!
        assertEquals("BRAVIA Theatre Bar 9", device.modelName)
        assertEquals("HT-A9000", device.identifiedModelName)
        assertEquals("0x2602", device.modelType)
        assertEquals("001.441", device.firmware)
        assertEquals("192.0.2.10", device.address)
        assertEquals("HT-A9000", device.displayName)
        assertEquals("0xdeadbeef", device.capabilityId)
        assertTrue(device.isSupportedModel)
    }

    @Test
    fun prefersFriendlyNameAndMarksExperimentalAndUnsupportedModels() {
        val experimental = DiscoveryParser.fromNsd(
            instanceName = "BRAVIA Theatre Bar 8-0123456789abcdef0123456789abcdef01234567",
            host = "sonyaudio.local",
            port = 55051,
            attributes = mapOf("mNumber" to "0x2601", "imName" to "HT-A8000", "fName" to "Example Soundbar", "ipAddr" to "192.0.2.10,192.0.2.11"),
        )!!
        assertEquals("Example Soundbar", experimental.displayName)
        assertEquals("192.0.2.10", experimental.address)
        assertEquals("192.0.2.11", experimental.txt["ipAddr"]?.split(',')?.get(1))
        assertTrue(experimental.isSupportedModel)
        assertTrue(experimental.isExperimentalModel)
        assertEquals(ModelSupport.EXPERIMENTAL, experimental.modelSupport)

        val bluetoothOnly = DiscoveryParser.fromNsd(
            instanceName = "BRAVIA Theatre Bar 5-0123456789abcdef0123456789abcdef01234567",
            host = "sonyaudio.local",
            port = 55051,
            attributes = mapOf("imName" to "HT-B500", "ipAddr" to "192.0.2.20"),
        )!!
        assertFalse(bluetoothOnly.isSupportedModel)
        assertEquals(ModelSupport.BLUETOOTH_ONLY, bluetoothOnly.modelSupport)
    }
}
