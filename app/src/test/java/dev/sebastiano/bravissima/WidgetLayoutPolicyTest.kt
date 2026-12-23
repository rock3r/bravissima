package dev.sebastiano.bravissima

import dev.sebastiano.bravissima.widget.WidgetLayoutPolicy
import dev.sebastiano.bravissima.widget.WidgetVariant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetLayoutPolicyTest {
    private fun choose(width: Float, height: Float, fontScale: Float = 1f, configured: Boolean = true, unreachable: Boolean = false) =
        WidgetLayoutPolicy.choose(width, height, fontScale, configured, unreachable)

    @Test
    fun supportsOnlySizesThatFit48dpControls() {
        assertEquals(WidgetVariant.TOO_SMALL, choose(110f, 110f))
        assertEquals(WidgetVariant.TOO_SMALL, choose(250f, 56f))
        assertEquals(WidgetVariant.TOO_SMALL, choose(139f, 150f))
    }

    @Test
    fun picksLayoutsFromSpaceAndTextSize() {
        assertEquals(WidgetVariant.COMPACT_150, choose(148f, 165f))
        assertEquals(WidgetVariant.LAUNCHER_2X2, choose(148f, 180f))
        assertEquals(WidgetVariant.COMPACT_150, choose(150f, 150f, fontScale = 2f))
        assertEquals(WidgetVariant.COMPACT_150, choose(150f, 150f))
        assertEquals(WidgetVariant.TALL, choose(250f, 180f))
        assertEquals(WidgetVariant.TALL, choose(276f, 204f))
        assertEquals(WidgetVariant.STRIP, choose(250f, 72f))
        assertEquals(WidgetVariant.NARROW_STRIP, choose(170f, 90f))
    }

    @Test
    fun setupAndUnreachableOverrideSizes() {
        assertEquals(WidgetVariant.SETUP, choose(150f, 150f, configured = false))
        assertEquals(WidgetVariant.SETUP, choose(250f, 180f, configured = false))
        assertEquals(WidgetVariant.UNREACHABLE, choose(250f, 180f, unreachable = true))
    }

    @Test
    fun stripDropsMuteBeforeGettingNarrowOrLargeText() {
        assertFalse(WidgetLayoutPolicy.stripShowsMute(250f, 1f))
        assertTrue(WidgetLayoutPolicy.stripShowsMute(340f, 1f))
        assertFalse(WidgetLayoutPolicy.stripShowsMute(340f, 2f))
    }
}
