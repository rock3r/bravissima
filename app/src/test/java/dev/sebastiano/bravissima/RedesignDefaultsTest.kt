package dev.sebastiano.bravissima

import dev.sebastiano.bravissima.data.DeviceStore
import dev.sebastiano.bravissima.data.GrpcCatalog
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RedesignDefaultsTest {
    @Test
    fun brandPaletteIsDefaultAndWallpaperColourIsOptIn() {
        assertFalse(DeviceStore.DEFAULT_DYNAMIC_COLOR)
    }

    @Test
    fun voiceZoomUsesSignedInGrpcWithAvailabilityAndRange() {
        val toggle = GrpcCatalog.setting(GrpcCatalog.VOICE_ZOOM_ON_OFF_PATH)
        val level = GrpcCatalog.setting(GrpcCatalog.VOICE_ZOOM_LEVEL_PATH)
        assertEquals(GrpcCatalog.Kind.TOGGLE, toggle?.kind)
        assertEquals(GrpcCatalog.Kind.LEVEL, level?.kind)
        assertEquals(-15, level?.min)
        assertEquals(15, level?.max)
        assertTrue(GrpcCatalog.allPaths.containsAll(GrpcCatalog.VOICE_ZOOM_PATHS))
        assertTrue(GrpcCatalog.allPaths.contains(GrpcCatalog.VIRTUALIZER_PATH))
        assertTrue(GrpcCatalog.allPaths.contains(GrpcCatalog.availabilityPath(GrpcCatalog.AV_SYNC_HDMI_AUTO_PATH)))
        assertTrue(GrpcCatalog.allPaths.contains(GrpcCatalog.unavailableReasonPath(GrpcCatalog.AV_SYNC_HDMI_AUTO_PATH)))
        assertTrue(GrpcCatalog.setting(GrpcCatalog.AV_SYNC_HDMI_AUTO_PATH)?.kind == GrpcCatalog.Kind.TOGGLE)
        assertTrue(GrpcCatalog.allPaths.contains(GrpcCatalog.SPEAKER_LINK_STATE_PATH))
        assertTrue(GrpcCatalog.allPaths.contains(GrpcCatalog.speakerModelPath("sw")))
        assertTrue(GrpcCatalog.allPaths.contains(GrpcCatalog.speakerVersionPath("rr")))
        assertTrue(GrpcCatalog.groupSettings(GrpcCatalog.Group.SOUND).none { it.path in GrpcCatalog.VOICE_ZOOM_PATHS })
        assertTrue(GrpcCatalog.writablePaths.containsAll(listOf(
            GrpcCatalog.VOICE_ZOOM_ON_OFF_PATH,
            GrpcCatalog.VOICE_ZOOM_LEVEL_PATH,
        )))
        assertFalse(GrpcCatalog.writablePaths.contains(GrpcCatalog.VOICE_ZOOM_AVAILABILITY_PATH))
    }

    @Test
    fun verticalSurroundIsNotOfferedAsAToggle() {
        assertFalse(SoundbarFeature.VIRTUALIZER.writable)
    }
}
