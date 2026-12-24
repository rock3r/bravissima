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
    private val ObsidianBody = Color(0xFF5E5E68)
    private val ObsidianSheen = Color(0xFF8F8F9B)
    private val DarkGrille = Color(0xFFE0DEE8)
    private val DarkStand = Color(0xFF8A8A94)

    @Composable
    fun colors(): HardwareIllustrationColors {
        val cs = MaterialTheme.colorScheme
        return if (isSystemInDarkTheme()) {
            HardwareIllustrationColors(
                body = ObsidianBody,
                sheen = ObsidianSheen,
                grille = DarkGrille,
                backdrop = cs.surfaceContainerHighest,
                waveActive = cs.tertiary,
                waveIdle = cs.outline,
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
                backdrop = cs.surfaceContainerHighest,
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
