package dev.sebastiano.bravissima.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.graphics.lerp
import androidx.core.view.WindowCompat

// Accent silhouette token selected in UX Studio: MaterialShapes.Cookie12Sided
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BravissimaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    lightStatusBarIconsOverride: Boolean? = null,
    content: @Composable () -> Unit,
) {
    val baseScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val ctx = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }
    // Deterministic surface ladder: one tonal step per surface role so cards, sections and
    // controls stay perceptibly distinct (>=1.15:1 per step) across dynamic and fixed palettes.
    val colorScheme = baseScheme.withSurfaceLadder()
    val isLightBackground = colorScheme.background.luminance() > 0.45f
    SystemBarsAppearanceEffect(isLightBackground = lightStatusBarIconsOverride ?: isLightBackground)
    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        motionScheme = MotionScheme.expressive(),
        content = content,
    )
}

internal fun androidx.compose.material3.ColorScheme.withSurfaceLadder(): androidx.compose.material3.ColorScheme {
    val base = surface
    val ink = onSurface
    fun tone(fraction: Float) = lerp(base, ink, fraction)
    return copy(
        surfaceContainerLowest = base,
        surfaceContainerLow = tone(0.11f),
        surfaceContainer = tone(0.14f),
        surfaceContainerHigh = tone(0.17f),
        surfaceContainerHighest = tone(0.22f),
        surfaceVariant = tone(0.14f),
    )
}

/** Keeps status/navigation bar icons readable against the active light or dark surface. */
@Composable
fun BravissimaSystemBarsEffect(isLightBackground: Boolean) {
    SystemBarsAppearanceEffect(isLightBackground)
}

@Composable
private fun SystemBarsAppearanceEffect(isLightBackground: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    val activity = view.context.findActivity() ?: return
    SideEffect {
        WindowCompat.getInsetsController(activity.window, view).apply {
            isAppearanceLightStatusBars = isLightBackground
            isAppearanceLightNavigationBars = isLightBackground
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
