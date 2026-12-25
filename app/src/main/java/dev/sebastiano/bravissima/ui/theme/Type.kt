package dev.sebastiano.bravissima.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.sebastiano.bravissima.R

// Configured with res/values/font_certs.xml and androidx.compose.ui:ui-text-google-fonts
private val fontProvider = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.com_google_android_gms_fonts_certs,
)

private val displayGoogleFont = GoogleFont("Schibsted Grotesk")

val DisplayFontFamily = FontFamily(
    Font(googleFont = displayGoogleFont, fontProvider = fontProvider, weight = FontWeight.Normal),
    Font(googleFont = displayGoogleFont, fontProvider = fontProvider, weight = FontWeight.Medium),
    Font(googleFont = displayGoogleFont, fontProvider = fontProvider, weight = FontWeight.SemiBold),
    Font(googleFont = displayGoogleFont, fontProvider = fontProvider, weight = FontWeight.Bold),
    Font(googleFont = displayGoogleFont, fontProvider = fontProvider, weight = FontWeight.ExtraBold),
)

val BodyFontFamily = DisplayFontFamily

/** Technical labels and numerals: system monospace, no bundled third-party font. */
val MonoFontFamily = FontFamily.Monospace

private val BaseTypography = Typography()

// One sans voice for language, with a deliberately restrained scale; instrument readouts
// and terse labels opt into MonoFontFamily through the signal kit.
val AppTypography = Typography(
    displayLarge = BaseTypography.displayLarge.copy(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, letterSpacing = (-0.03).sp),
    displayMedium = BaseTypography.displayMedium.copy(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, letterSpacing = (-0.025).sp),
    displaySmall = BaseTypography.displaySmall.copy(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, letterSpacing = (-0.02).sp),
    headlineLarge = BaseTypography.headlineLarge.copy(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, letterSpacing = (-0.02).sp),
    headlineMedium = BaseTypography.headlineMedium.copy(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, letterSpacing = (-0.015).sp),
    headlineSmall = BaseTypography.headlineSmall.copy(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, letterSpacing = (-0.01).sp),
    titleLarge = BaseTypography.titleLarge.copy(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, letterSpacing = (-0.015).sp),
    titleMedium = BaseTypography.titleMedium.copy(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
    titleSmall = BaseTypography.titleSmall.copy(fontFamily = BodyFontFamily, fontWeight = FontWeight.SemiBold),
    bodyLarge = BaseTypography.bodyLarge.copy(fontFamily = BodyFontFamily, fontWeight = FontWeight.Normal),
    bodyMedium = BaseTypography.bodyMedium.copy(fontFamily = BodyFontFamily, fontWeight = FontWeight.Normal),
    bodySmall = BaseTypography.bodySmall.copy(fontFamily = BodyFontFamily, fontWeight = FontWeight.Normal),
    labelLarge = BaseTypography.labelLarge.copy(fontFamily = BodyFontFamily, fontWeight = FontWeight.SemiBold),
    labelMedium = BaseTypography.labelMedium.copy(fontFamily = BodyFontFamily, fontWeight = FontWeight.Medium),
    labelSmall = BaseTypography.labelSmall.copy(fontFamily = BodyFontFamily, fontWeight = FontWeight.Medium),
)

// Console corners: flat at rest, no giant pills or material capsules on general surfaces.
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(3.dp),
    small = RoundedCornerShape(5.dp),
    medium = RoundedCornerShape(7.dp),
    large = RoundedCornerShape(9.dp),
    extraLarge = RoundedCornerShape(12.dp),
)
