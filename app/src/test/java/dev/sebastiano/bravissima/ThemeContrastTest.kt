package dev.sebastiano.bravissima

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import dev.sebastiano.bravissima.ui.theme.DarkColorScheme
import dev.sebastiano.bravissima.ui.theme.LightColorScheme
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeContrastTest {
    private fun ratio(foreground: Color, background: Color): Double {
        val a = foreground.luminance().toDouble()
        val b = background.luminance().toDouble()
        return (maxOf(a, b) + 0.05) / (minOf(a, b) + 0.05)
    }

    private fun checkScheme(name: String, scheme: ColorScheme) {
        val corePairs = listOf(
            "onSurface/surface" to (scheme.onSurface to scheme.surface),
            "onSurface/surfaceContainerLow" to (scheme.onSurface to scheme.surfaceContainerLow),
            "onSurface/surfaceContainerHigh" to (scheme.onSurface to scheme.surfaceContainerHigh),
            "onSurfaceVariant/surface" to (scheme.onSurfaceVariant to scheme.surface),
            "onSurfaceVariant/surfaceContainerHighest (disabled CTA)" to (scheme.onSurfaceVariant to scheme.surfaceContainerHighest),
            "onSecondaryContainer/secondaryContainer" to (scheme.onSecondaryContainer to scheme.secondaryContainer),
            "onPrimary/primary" to (scheme.onPrimary to scheme.primary),
            "onErrorContainer/errorContainer" to (scheme.onErrorContainer to scheme.errorContainer),
            "error/surface" to (scheme.error to scheme.surface),
        )
        for ((label, pair) in corePairs) {
            val r = ratio(pair.first, pair.second)
            assertTrue("$name $label contrast $r < 4.5", r >= 4.5)
        }
        assertTrue("$name outline contrast", ratio(scheme.outline, scheme.surface) >= 3.0)
    }

    @Test
    fun fixedApricotGlazePaletteMeetsWcagContrast() {
        checkScheme("light", LightColorScheme)
        checkScheme("dark", DarkColorScheme)
    }
}
