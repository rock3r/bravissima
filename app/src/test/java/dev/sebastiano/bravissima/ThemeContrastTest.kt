package dev.sebastiano.bravissima

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import dev.sebastiano.bravissima.ui.theme.DarkColorScheme
import dev.sebastiano.bravissima.ui.theme.LightColorScheme
import dev.sebastiano.bravissima.ui.theme.withSurfaceLadder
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
        assertTrue("$name focus ring on surface >=3", ratio(scheme.primary, scheme.surface) >= 3.0)
        assertTrue("$name focus ring on card >=3", ratio(scheme.primary, scheme.surfaceContainerLow) >= 3.0)
    }

    @Test
    fun fixedSignalConsolePaletteMeetsWcagContrast() {
        checkScheme("light", LightColorScheme.withSurfaceLadder())
        checkScheme("dark", DarkColorScheme.withSurfaceLadder())
    }

    @Test
    fun surfaceLadderKeepsPerceptibleTonalStepsAndTextContrast() {
        for ((name, scheme) in listOf("light" to LightColorScheme.withSurfaceLadder(), "dark" to DarkColorScheme.withSurfaceLadder())) {
            val base = scheme.surface
            val low = scheme.surfaceContainerLow
            val high = scheme.surfaceContainerHigh
            assertTrue("$name surface->low >=1.15 was ${ratio(base, low)}", ratio(base, low) >= 1.15)
            assertTrue("$name low->high visible was ${ratio(low, high)}", ratio(low, high) >= 1.04)
            assertTrue("$name onSurface on high >=4.5", ratio(scheme.onSurface, high) >= 4.5)
            assertTrue("$name selected primary contrast >=3", ratio(scheme.primary, low) >= 3.0)
        }
    }
}
