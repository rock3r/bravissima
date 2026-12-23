package dev.sebastiano.bravissima.widget

/** Responsive widget layout selection by available dp space and text size. */
enum class WidgetVariant { SETUP, UNREACHABLE, TOO_SMALL, COMPACT_150, LAUNCHER_2X2, TALL, STRIP, NARROW_STRIP }

object WidgetLayoutPolicy {
    fun choose(
        widthDp: Float,
        heightDp: Float,
        fontScale: Float = 1f,
        configured: Boolean,
        unreachable: Boolean,
    ): WidgetVariant {
        if (!configured) return WidgetVariant.SETUP
        if (unreachable) return WidgetVariant.UNREACHABLE
        if (widthDp < 140f || heightDp < 64f) return WidgetVariant.TOO_SMALL
        if (widthDp >= 200f && heightDp < 150f) return WidgetVariant.STRIP
        if (widthDp >= 200f) return WidgetVariant.TALL
        if (heightDp < 150f) return WidgetVariant.NARROW_STRIP
        // Launcher 2×2 cells are taller than the custom host's 150×150 square; keep the
        // taller three-row layout only when it can hold three 48 dp rows.
        if (heightDp >= 172f) return WidgetVariant.LAUNCHER_2X2
        return WidgetVariant.COMPACT_150
    }

    fun stripShowsMute(widthDp: Float, fontScale: Float): Boolean = widthDp >= 320f && fontScale < 1.5f
}
