package dev.sebastiano.bravissima

import dev.sebastiano.bravissima.data.DeviceStore
import org.junit.Assert.assertFalse
import org.junit.Test

class RedesignDefaultsTest {
    @Test
    fun brandPaletteIsDefaultAndWallpaperColourIsOptIn() {
        assertFalse(DeviceStore.DEFAULT_DYNAMIC_COLOR)
    }
}
