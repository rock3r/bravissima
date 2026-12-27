package dev.sebastiano.bravissima

import dev.sebastiano.bravissima.ui.screens.LinkState
import dev.sebastiano.bravissima.ui.screens.ipv4Groups
import dev.sebastiano.bravissima.ui.screens.isValidIpv4
import dev.sebastiano.bravissima.ui.screens.localLinkState
import dev.sebastiano.bravissima.ui.screens.subnetHostCount
import dev.sebastiano.bravissima.ui.screens.updateIpv4Group
import org.junit.Assert.assertEquals
import org.junit.Test

class OnboardingScreenTest {
    @Test
    fun searchDoesNotReportFailureOrStaleResultsWhileRunning() {
        assertEquals(LinkState.SEARCHING, localLinkState(connecting = false, searching = true, hitCount = 0))
        assertEquals(LinkState.SEARCHING, localLinkState(connecting = false, searching = true, hitCount = 1))
        assertEquals(LinkState.NOT_FOUND, localLinkState(connecting = false, searching = false, hitCount = 0))
        assertEquals(LinkState.FOUND, localLinkState(connecting = false, searching = false, hitCount = 2))
    }

    @Test
    fun directConnectionTakesPrecedenceEvenDuringDiscovery() {
        assertEquals(LinkState.CONNECTING, localLinkState(connecting = true, searching = true, hitCount = 0))
        assertEquals(LinkState.CONNECTING, localLinkState(connecting = true, searching = false, hitCount = 1))
    }

    @Test
    fun ipv4FieldKeepsFourOctetsAndRejectsOutOfRangeValues() {
        assertEquals(listOf("192", "168", "2", "236"), ipv4Groups("192.168.2.236"))
        assertEquals("192...", updateIpv4Group("", 0, "192"))
        assertEquals("192.168.2.236", updateIpv4Group("192.168.2.236", 2, "2"))
        assertEquals("192.255..", updateIpv4Group("192...", 1, "255"))
        assertEquals("192.25..", updateIpv4Group("192.25...", 1, "256"))
        assertEquals(true, isValidIpv4("192.168.2.236"))
        assertEquals(false, isValidIpv4("192.168.2"))
        assertEquals(false, isValidIpv4("192.168.2."))
        assertEquals(false, isValidIpv4("256.168.2.1"))
        assertEquals(254, subnetHostCount(24))
        assertEquals(1022, subnetHostCount(22))
        assertEquals(2, subnetHostCount(30))
    }
}
