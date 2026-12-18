package dev.sebastiano.bravissima.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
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

private val BaseTypography = Typography()

val AppTypography = Typography(
    displayLarge = BaseTypography.displayLarge.copy(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold),
    displayMedium = BaseTypography.displayMedium.copy(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold),
    displaySmall = BaseTypography.displaySmall.copy(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold),
    headlineLarge = BaseTypography.headlineLarge.copy(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold),
    headlineMedium = BaseTypography.headlineMedium.copy(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold),
    headlineSmall = BaseTypography.headlineSmall.copy(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold),
    titleLarge = BaseTypography.titleLarge.copy(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold),
    titleMedium = BaseTypography.titleMedium.copy(fontFamily = BodyFontFamily, fontWeight = FontWeight.SemiBold),
    titleSmall = BaseTypography.titleSmall.copy(fontFamily = BodyFontFamily, fontWeight = FontWeight.Medium),
    bodyLarge = BaseTypography.bodyLarge.copy(fontFamily = BodyFontFamily),
    bodyMedium = BaseTypography.bodyMedium.copy(fontFamily = BodyFontFamily),
    bodySmall = BaseTypography.bodySmall.copy(fontFamily = BodyFontFamily),
    labelLarge = BaseTypography.labelLarge.copy(fontFamily = BodyFontFamily, fontWeight = FontWeight.Medium),
    labelMedium = BaseTypography.labelMedium.copy(fontFamily = BodyFontFamily, fontWeight = FontWeight.Medium),
    labelSmall = BaseTypography.labelSmall.copy(fontFamily = BodyFontFamily, fontWeight = FontWeight.Medium),
)
