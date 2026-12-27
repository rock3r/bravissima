package dev.sebastiano.bravissima

import dev.sebastiano.bravissima.protocol.discovery.DiscoveredSoundbar
import dev.sebastiano.bravissima.protocol.discovery.DiscoveryParser
import dev.sebastiano.bravissima.protocol.discovery.ModelSupport
import dev.sebastiano.bravissima.protocol.discovery.ScannedSoundbar
import dev.sebastiano.bravissima.ui.DiscoveryMerger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiscoveryMergerTest {
    private fun mdns(address: String, name: String = "HT-A9000", fw: String = "001.441") =
        DiscoveryParser.fromNsd(
            instanceName = "BRAVIA Theatre Bar 9-0123456789abcdef0123456789abcdef01234567",
            host = "sonyaudio.local",
            port = 55051,
            attributes = mapOf("imName" to name, "mNumber" to "0x2602", "fwVer" to fw, "ipAddr" to address),
        )!!

    @Test
    fun mergesSameAddressFromMdnsAndSubnetScanIntoOneCanonicalHit() {
        val hits = DiscoveryMerger.merge(
            discovered = listOf(mdns("192.0.2.10")),
            scanned = listOf(ScannedSoundbar("192.0.2.10", "HT-A9000")),
        )
        assertEquals(1, hits.size)
        val hit = hits.single()
        assertEquals("192.0.2.10", hit.address)
        assertTrue(hit.supported)
        assertEquals("HT-A9000", hit.identifiedModel)
        assertEquals("001.441", hit.firmware)
        assertEquals("0123456789abcdef0123456789abcdef01234567", hit.uniqueId)
        assertEquals("HT-A9000", hit.mdnsDevice?.identifiedModelName)
    }

    @Test
    fun keepsDistinctAddressesAndSortsVerifiedThenExperimentalThenUnsupported() {
        val hits = DiscoveryMerger.merge(
            discovered = listOf(mdns("192.0.2.10")),
            scanned = listOf(
                ScannedSoundbar("192.0.2.11", "HT-A8000"),
                ScannedSoundbar("192.0.2.12", "HT-B600"),
                ScannedSoundbar("192.0.2.13", "HT-A9000"),
            ),
        )
        assertEquals(4, hits.size)
        assertTrue(hits[0].supported)
        assertEquals(ModelSupport.VERIFIED, hits[0].support)
        assertTrue(hits[1].supported)
        assertEquals(ModelSupport.VERIFIED, hits[1].support)
        assertTrue(hits[2].supported)
        assertEquals(ModelSupport.EXPERIMENTAL, hits[2].support)
        assertEquals("BRAVIA Theatre Bar 8", hits[2].displayName)
        assertEquals("HT-A8000", hits[2].identifiedModel)
        assertFalse(hits[3].supported)
        assertEquals(ModelSupport.BLUETOOTH_ONLY, hits[3].support)
    }

    @Test
    fun scanHitOfExperimentalModelIsConnectableAndMergesWithMdns() {
        val mdnsBar8 = DiscoveryParser.fromNsd(
            instanceName = "BRAVIA Theatre Bar 8-0123456789abcdef0123456789abcdef01234567",
            host = "sonyaudio.local",
            port = 55051,
            attributes = mapOf("imName" to "HT-A8000", "fwVer" to "001.100", "ipAddr" to "192.0.2.11"),
        )
        val hits = DiscoveryMerger.merge(
            discovered = listOfNotNull(mdnsBar8),
            scanned = listOf(ScannedSoundbar("192.0.2.11", "HT-A8000")),
        )
        assertEquals(1, hits.size)
        val hit = hits.single()
        assertEquals("BRAVIA Theatre Bar 8", hit.displayName)
        assertEquals("HT-A8000", hit.identifiedModel)
        assertEquals(ModelSupport.EXPERIMENTAL, hit.support)
        assertTrue(hit.supported)
        assertEquals("001.100", hit.firmware)
    }

    @Test
    fun scanHitAloneUsesCanonicalBar9TitleAndSupportsConnect() {
        val hits = DiscoveryMerger.merge(
            discovered = emptyList(),
            scanned = listOf(ScannedSoundbar("192.0.2.10", "HT-A9000")),
        )
        val hit = hits.single()
        assertEquals("BRAVIA Theatre Bar 9", hit.displayName)
        assertTrue(hit.supported)
        assertEquals("HT-A9000", hit.identifiedModel)
    }
}
