package dev.sebastiano.bravissima.protocol

import dev.sebastiano.bravissima.protocol.model.FeatureValue
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.protocol.transport.DeviceEndpoint
import dev.sebastiano.bravissima.protocol.transport.TcpSoundbarTransport
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * Opt-in live smoke test against a real soundbar:
 * `BRAVISSIMA_LIVE_HOST=192.168.x.y ./gradlew :protocol:test --tests '*LiveDeviceSmokeTest*'`
 *
 * Reads the Bar 9 catalogue, verifies identity, then toggles night mode and restores it.
 */
class LiveDeviceSmokeTest {
    @Test
    fun connectProbeAndToggleAgainstRealBar9() = runBlocking {
        val host = System.getenv("BRAVISSIMA_LIVE_HOST")?.takeIf { it.isNotBlank() }
        assumeTrue("Set BRAVISSIMA_LIVE_HOST to run the live smoke test", host != null)
        val controller = SoundbarController(
            scope = this,
            transportFactory = { endpoint -> TcpSoundbarTransport(endpoint, this) },
            pollIntervalMs = 5_000,
        )
        try {
            assertTrue("connect should succeed", controller.connect(DeviceEndpoint(host!!), enableExternalControl = true))
            val state = controller.state.value
            assertEquals("HT-A9000", state.text(SoundbarFeature.MODEL))
            assertTrue(state.text(SoundbarFeature.FIRMWARE)?.startsWith("001.") == true)
            assertNotNull(state.powerOn)
            assertNotNull(state.level(SoundbarFeature.VOLUME))
            assertTrue(state.supports(SoundbarFeature.NIGHT_MODE))
            // Toggle night mode through the real device and restore it.
            val original = state.toggle(SoundbarFeature.NIGHT_MODE)
            assertNotNull(original)
            assertTrue(controller.set(SoundbarFeature.NIGHT_MODE, FeatureValue.Toggle(!original!!)))
            delay(400)
            assertEquals(!original, controller.state.value.toggle(SoundbarFeature.NIGHT_MODE))
            assertTrue(controller.set(SoundbarFeature.NIGHT_MODE, FeatureValue.Toggle(original)))
            delay(400)
            assertEquals(original, controller.state.value.toggle(SoundbarFeature.NIGHT_MODE))
        } finally {
            controller.disconnect()
        }
    }
}
