package dev.sebastiano.bravissima

import dev.sebastiano.bravissima.data.GrpcCatalog
import dev.sebastiano.bravissima.protocol.grpc.GrpcValue
import dev.sebastiano.bravissima.protocol.model.FeatureAvailability
import dev.sebastiano.bravissima.protocol.model.FeatureSnapshot
import dev.sebastiano.bravissima.protocol.model.FeatureValue
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.protocol.model.SoundbarState
import dev.sebastiano.bravissima.ui.components.ConnectedSpeakerSystem
import dev.sebastiano.bravissima.ui.components.SceneLedState
import dev.sebastiano.bravissima.ui.components.batteryWhiteLedCount
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SceneLedsTest {
    private fun state(power: Boolean?, link: LinkPhase = LinkPhase.CONNECTED, error: String? = null) =
        SoundbarState(
            link = link,
            lastError = error,
            features = if (power == null) emptyMap() else mapOf(
                SoundbarFeature.POWER to FeatureSnapshot(
                    raw = if (power) "on" else "off",
                    value = FeatureValue.Toggle(power),
                    availability = FeatureAvailability.AVAILABLE,
                ),
            ),
        )

    private val systemWithAccessories = ConnectedSpeakerSystem(
        soundbarModel = "HT-A8000",
        subwoofer = true,
        subwoofer2 = true,
        rearLeft = true,
        rearRight = true,
    )

    @Test
    fun poweredOffKeepsSoundbarDarkAndAccessoriesRed() {
        val leds = SceneLedState.from(
            state = state(false),
            system = systemWithAccessories,
            grpcValues = mapOf(
                "battery.life.rl" to GrpcValue.Integer(80),
                "battery.life.rr" to GrpcValue.Integer(20),
            ),
            shownInput = "tv",
            pairingActive = true,
            commandPulse = 3,
        )
        assertFalse(leds.soundbarOn)
        assertFalse(leds.bluetoothMode)
        assertFalse(leds.pairing)
        assertFalse(leds.subwooferOn)
        assertFalse(leds.subwoofer2On)
        assertFalse(leds.rearLeftOn)
        assertFalse(leds.rearRightOn)
    }

    @Test
    fun poweredOnMapsModePairingAndAccessoryBatteries() {
        val leds = SceneLedState.from(
            state = state(true),
            system = systemWithAccessories,
            grpcValues = mapOf(
                "battery.life.rl" to GrpcValue.Integer(80),
                "battery.life.rr" to GrpcValue.Integer(20),
                "battery.life.sw" to GrpcValue.Integer(50),
            ),
            shownInput = "bluetooth",
            pairingActive = true,
            commandPulse = 7,
        )
        assertTrue(leds.soundbarOn)
        assertTrue(leds.bluetoothMode)
        assertTrue(leds.pairing)
        assertEquals(7, leds.commandPulse)
        assertTrue(leds.subwooferOn && leds.subwoofer2On)
        assertTrue(leds.rearLeftOn && leds.rearRightOn)
        assertEquals(80, leds.rearLeftBattery)
        assertEquals(20, leds.rearRightBattery)
        assertTrue(leds.accessoryBattery)
    }

    @Test
    fun unknownBatteryAndErrorsAreHandled() {
        val values = mapOf(
            "battery.life.rl" to GrpcValue.Integer(-1),
            "battery.life.rr" to GrpcValue.Text("unknown"),
        )
        val leds = SceneLedState.from(
            state = state(true, error = "Refused"),
            system = ConnectedSpeakerSystem(soundbarModel = "HT-A9000"),
            grpcValues = values,
            shownInput = "tv",
            pairingActive = false,
            commandPulse = 0,
        )
        assertTrue(leds.error)
        assertFalse(leds.pairing)
        assertNull(leds.rearLeftBattery)
        assertNull(leds.rearRightBattery)
    }

    @Test
    fun batteryBarsMapToUpToThreeWhiteLeds() {
        assertEquals(0, batteryWhiteLedCount(null))
        assertEquals(0, batteryWhiteLedCount(-1))
        assertEquals(0, batteryWhiteLedCount(0))
        assertEquals(1, batteryWhiteLedCount(1))
        assertEquals(1, batteryWhiteLedCount(33))
        assertEquals(2, batteryWhiteLedCount(34))
        assertEquals(2, batteryWhiteLedCount(66))
        assertEquals(3, batteryWhiteLedCount(67))
        assertEquals(3, batteryWhiteLedCount(100))
    }

    @Test
    fun batteryPathsAreRequestedByGrpcCatalog() {
        assertTrue("battery.life.rl" in GrpcCatalog.allPaths)
        assertTrue("battery.life.rr" in GrpcCatalog.allPaths)
        assertTrue("battery.life.rl.availability" in GrpcCatalog.allPaths)
        assertTrue("battery.life.rr.availability" in GrpcCatalog.allPaths)
    }
}
