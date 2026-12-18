package dev.sebastiano.bravissima.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Theme-aware palette for the original soundbar illustration (keeps dark-mode hardware obsidian). */
data class HardwareIllustrationColors(
    val body: Color,
    val sheen: Color,
    val grille: Color,
    val backdrop: Color,
    val waveActive: Color,
    val waveIdle: Color,
    val ledActive: Color,
    val ledMuted: Color,
    val ledOff: Color,
    val stand: Color,
)

object HardwareIllustrationTokens {
    private val ObsidianBody = Color(0xFF1F1F23)
    private val ObsidianSheen = Color(0xFF3A3A40)
    private val DarkGrille = Color(0xFFC9C7D1)
    private val DarkStand = Color(0xFF5A5A62)

    @Composable
    fun colors(): HardwareIllustrationColors {
        val cs = MaterialTheme.colorScheme
        return if (isSystemInDarkTheme()) {
            HardwareIllustrationColors(
                body = ObsidianBody,
                sheen = ObsidianSheen,
                grille = DarkGrille,
                backdrop = cs.surfaceContainerHigh,
                waveActive = cs.tertiary,
                waveIdle = cs.outlineVariant,
                ledActive = cs.tertiary,
                ledMuted = cs.error,
                ledOff = cs.outline,
                stand = DarkStand,
            )
        } else {
            HardwareIllustrationColors(
                body = cs.primary,
                sheen = cs.onPrimary,
                grille = cs.onPrimary,
                backdrop = cs.primaryContainer,
                waveActive = cs.tertiary,
                waveIdle = cs.outlineVariant,
                ledActive = cs.tertiary,
                ledMuted = cs.error,
                ledOff = cs.outline,
                stand = cs.onPrimaryContainer,
            )
        }
    }
}
