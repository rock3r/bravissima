package dev.sebastiano.bravissima

import dev.sebastiano.bravissima.data.DeviceStore
import dev.sebastiano.bravissima.data.GrpcCatalog
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RedesignDefaultsTest {
    @Test
    fun brandPaletteIsDefaultAndWallpaperColourIsOptIn() {
        assertFalse(DeviceStore.DEFAULT_DYNAMIC_COLOR)
    }

    @Test
    fun voiceZoomIsNotOffered() {
        assertTrue(GrpcCatalog.settings.none { it.path.contains("voice_zoom") })
    }

    @Test
    fun verticalSurroundIsNotOfferedAsAToggle() {
        assertFalse(SoundbarFeature.VIRTUALIZER.writable)
    }
}
