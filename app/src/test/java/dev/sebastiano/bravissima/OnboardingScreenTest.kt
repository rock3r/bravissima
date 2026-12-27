package dev.sebastiano.bravissima

import dev.sebastiano.bravissima.ui.screens.LinkState
import dev.sebastiano.bravissima.ui.screens.localLinkState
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
}
