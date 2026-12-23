package dev.sebastiano.bravissima

import android.service.quicksettings.Tile
import android.view.KeyEvent
import dev.sebastiano.bravissima.protocol.model.FeatureValue
import dev.sebastiano.bravissima.protocol.model.FeatureAvailability
import dev.sebastiano.bravissima.protocol.model.FeatureSnapshot
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.protocol.model.SoundbarState
import dev.sebastiano.bravissima.quick.QuickSurfaceProjector
import dev.sebastiano.bravissima.quick.SurfaceSnapshot
import dev.sebastiano.bravissima.quick.VolumeKeyStepper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SurfaceLogicTest {
    private fun connectedState(
        power: Boolean = true,
        volume: Int = 22,
        night: Boolean = false,
        soundField: Boolean = true,
    ): SoundbarState {
        fun snap(value: FeatureValue) = FeatureSnapshot(raw = value.toString(), value = value, availability = FeatureAvailability.AVAILABLE) // raw irrelevant
        return SoundbarState(
            link = LinkPhase.CONNECTED,
            features = mapOf(
                SoundbarFeature.POWER to snap(FeatureValue.Toggle(power)),
                SoundbarFeature.VOLUME to snap(FeatureValue.Level(volume)),
                SoundbarFeature.MUTE to snap(FeatureValue.Toggle(false)),
                SoundbarFeature.NIGHT_MODE to snap(FeatureValue.Toggle(night)),
                SoundbarFeature.SOUND_FIELD to snap(FeatureValue.Toggle(soundField)),
                SoundbarFeature.VOICE_ENHANCER to snap(FeatureValue.Toggle(false)),
                SoundbarFeature.DEVICE_NAME to snap(FeatureValue.Text("Example Soundbar")),
            ),
        )
    }

    @Test
    fun warmLiveStateProjectsWithoutConnectingFlash() {
        val snap = QuickSurfaceProjector.fromState(connectedState())
        assertTrue(snap.live)
        assertTrue(snap.available)
        assertEquals("Example Soundbar", snap.name)
        assertEquals(22, snap.volume)
        assertEquals("On · Volume 22", QuickSurfaceProjector.statusLine(snap))
        assertEquals("On · Volume 22", QuickSurfaceProjector.statusLine(QuickSurfaceProjector.display(connectedState(), snap)))
    }

    @Test
    fun cachedStateStaysWarmWhenRepositoryIsConnectingOrCold() {
        val cache = QuickSurfaceProjector.fromState(connectedState(power = true, volume = 31))
        val cachedOnly = cache.copy(live = false, link = LinkPhase.DISCONNECTED)
        val cold = QuickSurfaceProjector.display(SoundbarState(), cachedOnly)
        assertTrue(cold.available)
        assertEquals(31, cold.volume)
        assertEquals("On · Volume 31", QuickSurfaceProjector.statusLine(cold))
        assertEquals("On", QuickSurfaceProjector.widgetStatus(cold))
        assertTrue(!cold.unreachable && !cold.reconnecting)

        val connecting = SoundbarState(link = LinkPhase.CONNECTING)
        val warm = QuickSurfaceProjector.display(connecting, cachedOnly)
        assertEquals(31, warm.volume)
        assertEquals(
            "age alone never changes the confirmed state",
            "On · Volume 31",
            QuickSurfaceProjector.statusLine(warm),
        )
        assertEquals("On", QuickSurfaceProjector.widgetStatus(warm))
    }

    @Test
    fun toggleTilesMapSupportedStateToQsTileStates() {
        val snap = QuickSurfaceProjector.fromState(connectedState(night = true, soundField = false))
        assertEquals(Tile.STATE_ACTIVE, QuickSurfaceProjector.tileState(SoundbarFeature.NIGHT_MODE, snap))
        assertEquals(Tile.STATE_INACTIVE, QuickSurfaceProjector.tileState(SoundbarFeature.SOUND_FIELD, snap))
        assertEquals(Tile.STATE_ACTIVE, QuickSurfaceProjector.tileState(SoundbarFeature.POWER, snap))
        assertEquals("On", QuickSurfaceProjector.tileSubtitle(SoundbarFeature.NIGHT_MODE, snap))
        assertEquals("Off", QuickSurfaceProjector.tileSubtitle(SoundbarFeature.SOUND_FIELD, snap))

        val unsupported = snap.copy(supportsSoundField = false)
        assertEquals(Tile.STATE_UNAVAILABLE, QuickSurfaceProjector.tileState(SoundbarFeature.SOUND_FIELD, unsupported))

        val stale = snap.copy(live = false, link = LinkPhase.DISCONNECTED)
        assertEquals("On", QuickSurfaceProjector.tileSubtitle(SoundbarFeature.NIGHT_MODE, stale))

        // Checking keeps last confirmed state; a failed attempt or deadline makes toggles unavailable.
        assertEquals(Tile.STATE_ACTIVE, QuickSurfaceProjector.tileState(SoundbarFeature.NIGHT_MODE, stale))
        assertEquals(Tile.STATE_UNAVAILABLE, QuickSurfaceProjector.tileState(SoundbarFeature.NIGHT_MODE, stale, failed = true))
        assertEquals("Unreachable", QuickSurfaceProjector.tileSubtitle(SoundbarFeature.NIGHT_MODE, stale, failed = true))

        // Before setup all toggles are unavailable; sound toggles are unavailable in standby.
        val unconfigured = SurfaceSnapshot(available = false)
        assertEquals(Tile.STATE_UNAVAILABLE, QuickSurfaceProjector.tileState(SoundbarFeature.POWER, unconfigured))
        val standby = snap.copy(powerOn = false)
        assertEquals(Tile.STATE_UNAVAILABLE, QuickSurfaceProjector.tileState(SoundbarFeature.NIGHT_MODE, standby))
        assertEquals("Standby", QuickSurfaceProjector.tileSubtitle(SoundbarFeature.NIGHT_MODE, standby))
        assertEquals(Tile.STATE_INACTIVE, QuickSurfaceProjector.tileState(SoundbarFeature.POWER, standby))
    }

    @Test
    fun widgetStatesUseOneVocabularyAndNoLastSeen() {
        val on = QuickSurfaceProjector.fromState(connectedState(power = true, volume = 34))
        assertEquals("On", QuickSurfaceProjector.widgetStatus(on))
        assertEquals("On · Volume 34", QuickSurfaceProjector.statusLine(on))
        assertEquals("Muted", QuickSurfaceProjector.widgetStatus(on.copy(muted = true)))
        assertEquals("Standby", QuickSurfaceProjector.widgetStatus(on.copy(powerOn = false)))
        assertEquals("Reconnecting…", QuickSurfaceProjector.widgetStatus(on.copy(reconnecting = true)))
        assertEquals("Unreachable", QuickSurfaceProjector.widgetStatus(on.copy(unreachable = true)))
        assertEquals("Unreachable", QuickSurfaceProjector.statusLine(on.copy(unreachable = true)))
        assertTrue(!QuickSurfaceProjector.statusLine(on).contains("Last seen"))
        assertTrue(!QuickSurfaceProjector.statusLine(on).contains("Connected"))
    }

    @Test
    fun volumeActionPolicyClampsAndRespectsStandby() {
        assertEquals(27, QuickSurfaceProjector.adjustVolume(22, 5, true))
        assertEquals(100, QuickSurfaceProjector.adjustVolume(98, 5, true))
        assertEquals(0, QuickSurfaceProjector.adjustVolume(2, -5, true))
        assertNull(QuickSurfaceProjector.adjustVolume(22, 5, false))
        assertNull(QuickSurfaceProjector.adjustVolume(null, 5, true))
    }

    @Test
    fun hardwareVolumeKeysStepByOneOnlyWhenControllable() {
        val state = connectedState(volume = 22)
        assertEquals(23, VolumeKeyStepper.targetLevel(KeyEvent.KEYCODE_VOLUME_UP, state))
        assertEquals(21, VolumeKeyStepper.targetLevel(KeyEvent.KEYCODE_VOLUME_DOWN, state))
        assertEquals(100, VolumeKeyStepper.targetLevel(KeyEvent.KEYCODE_VOLUME_UP, connectedState(volume = 100)))
        assertNull(VolumeKeyStepper.targetLevel(KeyEvent.KEYCODE_VOLUME_UP, connectedState(power = false)))
        assertNull(VolumeKeyStepper.targetLevel(KeyEvent.KEYCODE_VOLUME_UP, SoundbarState()))
        assertNull(VolumeKeyStepper.targetLevel(KeyEvent.KEYCODE_BACK, state))
    }
}
