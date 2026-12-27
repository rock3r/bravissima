package dev.sebastiano.bravissima.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Hardware light, independent of the console's theme or wallpaper palette.
internal val SoundbarLed = Color(0xFF48F573)
internal val SoundbarLedCore = Color(0xFFD9FFE2)
internal val SoundbarPowerLed = Color(0xFFF5F1E6)
internal val SoundbarPowerLedCore = Color(0xFFFFFFFF)

/** The bar's RGB command LED: white for commands, green when paired, red for errors, blue for pairing. */
internal enum class CommandLedTone(val glow: Color, val core: Color) {
    White(Color(0xFFF5F1E6), Color(0xFFFFFFFF)),
    Green(SoundbarLed, SoundbarLedCore),
    Red(Color(0xFFFF4B3E), Color(0xFFFFD6D0)),
    Blue(Color(0xFF3F8CFF), Color(0xFFD6E8FF)),
}

// Foundation: warm aluminium / graphite instrument.
// Signal orange is reserved for live state and action; amber is the dark-room lamp.
val LightColorScheme = lightColorScheme(
    primary = Color(0xFFB93F10),
    onPrimary = Color(0xFFFFF7EE),
    primaryContainer = Color(0xFFFFD8C5),
    onPrimaryContainer = Color(0xFF3D1302),
    secondary = Color(0xFF6A6458),
    onSecondary = Color(0xFFFFF7EE),
    secondaryContainer = Color(0xFFE2DED3),
    onSecondaryContainer = Color(0xFF221F19),
    tertiary = Color(0xFF386B61),
    onTertiary = Color(0xFFFFF7EE),
    tertiaryContainer = Color(0xFFB2DED3),
    onTertiaryContainer = Color(0xFF0A2520),
    error = Color(0xFFA8241B),
    onError = Color(0xFFFFF7EE),
    errorContainer = Color(0xFFFFD8D2),
    onErrorContainer = Color(0xFF410A06),
    background = Color(0xFFECEAE3),
    onBackground = Color(0xFF171510),
    surface = Color(0xFFECEAE3),
    surfaceVariant = Color(0xFFDAD6CB),
    surfaceContainerLowest = Color(0xFFF5F3EC),
    surfaceContainerLow = Color(0xFFE4E1D8),
    surfaceContainer = Color(0xFFDDD9CE),
    surfaceContainerHigh = Color(0xFFD5D0C4),
    surfaceContainerHighest = Color(0xFFCCC7BA),
    onSurface = Color(0xFF171510),
    onSurfaceVariant = Color(0xFF4A453D),
    outline = Color(0xFF7D7669),
    outlineVariant = Color(0xFFC4BEB1),
    surfaceDim = Color(0xFFD8D4C9),
    surfaceBright = Color(0xFFF5F3EC),
    inverseSurface = Color(0xFF2E2B25),
    inverseOnSurface = Color(0xFFF4F0E7),
    inversePrimary = Color(0xFFF2A64B),
    scrim = Color(0xFF000000),
)

val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFF2A64B),
    onPrimary = Color(0xFF211407),
    primaryContainer = Color(0xFF4C3118),
    onPrimaryContainer = Color(0xFFFFDFC0),
    secondary = Color(0xFFC6B9A9),
    onSecondary = Color(0xFF2F251B),
    secondaryContainer = Color(0xFF2E2821),
    onSecondaryContainer = Color(0xFFEFE6D8),
    tertiary = Color(0xFF80BCAA),
    onTertiary = Color(0xFF08211B),
    tertiaryContainer = Color(0xFF1D3D34),
    onTertiaryContainer = Color(0xFFB8F0E0),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    background = Color(0xFF12110F),
    onBackground = Color(0xFFF4EEE2),
    surface = Color(0xFF12110F),
    surfaceVariant = Color(0xFF29251F),
    surfaceContainerLowest = Color(0xFF0B0A09),
    surfaceContainerLow = Color(0xFF1C1A16),
    surfaceContainer = Color(0xFF24211C),
    surfaceContainerHigh = Color(0xFF2D2923),
    surfaceContainerHighest = Color(0xFF37322B),
    onSurface = Color(0xFFF4EEE2),
    onSurfaceVariant = Color(0xFFBDB4A5),
    outline = Color(0xFF968D7F),
    outlineVariant = Color(0xFF3D3830),
    surfaceDim = Color(0xFF12110F),
    surfaceBright = Color(0xFF3A352E),
    inverseSurface = Color(0xFFF4EEE2),
    inverseOnSurface = Color(0xFF2E2922),
    inversePrimary = Color(0xFFB93F10),
    scrim = Color(0xFF000000),
)
