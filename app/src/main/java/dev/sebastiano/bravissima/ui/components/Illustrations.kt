package dev.sebastiano.bravissima.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.Modifier
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.min
import dev.sebastiano.bravissima.ui.motion.AppMotion
import dev.sebastiano.bravissima.ui.theme.HardwareIllustrationTokens
import kotlin.coroutines.coroutineContext

/**
 * Original abstract soundbar illustration drawn in Compose (no Sony assets): a rounded bar
 * with sound-field waves whose intensity follows the live volume, dims in standby and
 * flattens when muted. Animated with effects-scheme tokens only; snaps to rest when the
 * system animation scale is zero.
 */
@Composable
fun SoundbarHero(
    powerOn: Boolean?,
    volume: Int?,
    muted: Boolean?,
    soundField: Boolean?,
    modifier: Modifier = Modifier,
    connecting: Boolean = false,
) {
    val colors = HardwareIllustrationTokens.colors()
    val active = !connecting && powerOn == true && muted != true
    // Amplify the audible range into the illustration: even low listening levels visibly
    // breathe, and ± volume steps expand/contract the field arcs with the shared spring.
    val target = if (active) (0.18f + 0.82f * ((volume ?: 0) / 100f).coerceIn(0f, 1f)) else 0f
    val animated by animateFloatAsState(
        targetValue = target,
        animationSpec = AppMotion.defaultEffects(),
        label = "soundbar-wave-level",
    )
    val glow by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = AppMotion.defaultEffects(),
        label = "soundbar-power-glow",
    )
    val motionScale = remember { mutableFloatStateOf(1f) }
    LaunchedEffect(Unit) {
        motionScale.floatValue = coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
    }
    val level = if (motionScale.floatValue == 0f) target else animated
    val glowLevel = if (motionScale.floatValue == 0f) if (active) 1f else 0f else glow
    Canvas(modifier.aspectRatio(1.55f)) {
        val w = size.width
        val h = size.height
        val center = Offset(w * 0.5f, h * 0.58f)

        // Tonal backdrop disc grows slightly with the live level.
        drawCircle(
            color = colors.backdrop,
            radius = w * (0.26f + 0.04f * level),
            center = center,
        )
        if (glowLevel > 0.01f) {
            drawCircle(
                color = colors.waveActive.copy(alpha = 0.12f * glowLevel),
                radius = w * (0.30f + 0.05f * level),
                center = center,
            )
        }

        // Sound-field waves above the bar.
        val waveColor = if (active) colors.waveActive else colors.waveIdle
        val waveStrength = if (soundField == true) 1f else 0.55f
        if (active) {
            for (i in 1..3) {
                val radius = w * (0.17f + i * 0.07f) * (0.90f + 0.28f * level)
                val alpha = (0.82f - i * 0.17f) * (0.22f + 0.78f * level) * waveStrength
                if (alpha > 0.02f) {
                    drawArc(
                        color = waveColor.copy(alpha = alpha.coerceIn(0f, 1f)),
                        startAngle = 198f + i * 3f,
                        sweepAngle = 118f + 30f * level - i * 6f,
                        useCenter = false,
                        topLeft = Offset(center.x - radius, center.y - radius),
                        size = Size(radius * 2f, radius * 2f),
                        style = Stroke(width = w * (0.012f + 0.005f * level)),
                    )
                }
            }
        }

        // Stand.
        drawRoundRect(
            color = colors.stand.copy(alpha = 0.55f),
            topLeft = Offset(w * 0.42f, h * 0.70f),
            size = Size(w * 0.16f, h * 0.055f),
            cornerRadius = CornerRadius(w * 0.02f),
        )

        // Soundbar body.
        val barLeft = w * 0.13f
        val barTop = h * 0.52f
        val barWidth = w * 0.74f
        val barHeight = h * 0.16f
        val barColor = if (powerOn == true) colors.body else colors.backdrop
        drawRoundRect(
            color = barColor,
            topLeft = Offset(barLeft, barTop),
            size = Size(barWidth, barHeight),
            cornerRadius = CornerRadius(barHeight * 0.42f),
        )
        // Top sheen.
        drawRoundRect(
            color = colors.sheen.copy(alpha = 0.16f),
            topLeft = Offset(barLeft + barWidth * 0.04f, barTop + barHeight * 0.12f),
            size = Size(barWidth * 0.92f, barHeight * 0.22f),
            cornerRadius = CornerRadius(barHeight * 0.18f),
        )

        // Speaker grille: two clean symmetric banks with a clear centre gap; the LED sits
        // in its own recessed zone to the right of the grille (never overlaps a dot).
        val dotColor = colors.grille.copy(alpha = 0.72f)
        val dotY = barTop + barHeight * 0.56f
        val gap = barWidth * 0.043f
        val startX = barLeft + barWidth * 0.10f
        for (i in 0 until 6) {
            drawCircle(color = dotColor, radius = barHeight * 0.075f, center = Offset(startX + i * gap, dotY))
        }
        val rightEnd = barLeft + barWidth - barWidth * 0.18f
        for (i in 0 until 6) {
            drawCircle(
                color = dotColor,
                radius = barHeight * 0.075f,
                center = Offset(rightEnd - i * gap, dotY),
            )
        }

        // Status LED, separated from the grille dots.
        drawCircle(
            color = when {
                connecting -> colors.waveActive
                powerOn != true -> colors.ledOff
                muted == true -> colors.ledMuted
                else -> colors.ledActive
            },
            radius = barHeight * 0.09f,
            center = Offset(barLeft + barWidth - barHeight * 0.24f, barTop + barHeight * 0.5f),
        )

        // Waking/connecting glyph: calm ring instead of a fault "×".
        if (connecting) {
            val y = h * 0.30f
            drawArc(
                color = colors.waveActive.copy(alpha = 0.8f),
                startAngle = 30f,
                sweepAngle = 250f,
                useCenter = false,
                topLeft = Offset(w * 0.5f - w * 0.045f, y - w * 0.045f),
                size = Size(w * 0.09f, w * 0.09f),
                style = Stroke(width = w * 0.012f),
            )
        }

        // Standby glyph above the bar.
        if (powerOn == false && !connecting) {
            val y = h * 0.30f
            drawLine(colors.waveIdle, Offset(w * 0.47f, y), Offset(w * 0.53f, y), strokeWidth = w * 0.012f)
        }
    }
}


/** Restrained original orb used for search, empty, error and sound-field states. */
enum class OrbStyle { SEARCHING, EMPTY, ERROR, SOUND_FIELD, CONNECTING }

/**
 * Original abstract sound-field orb drawn in Compose (no Sony assets). Static, legible at
 * rest and safe with Remove Animations; the surrounding surface owns any entrance motion.
 */
@Composable
fun SoundFieldOrb(
    style: OrbStyle,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val hw = HardwareIllustrationTokens.colors()
    Canvas(modifier) {
        val radius = min(size.width, size.height) * 0.34f
        val center = Offset(size.width / 2f, size.height / 2f)
        val accent = when (style) {
            OrbStyle.ERROR -> cs.error
            else -> cs.tertiary
        }
        drawCircle(color = hw.backdrop, radius = radius, center = center)
        drawCircle(
            color = accent.copy(alpha = 0.16f),
            radius = radius * 0.78f,
            center = center,
        )
        when (style) {
            OrbStyle.SEARCHING, OrbStyle.EMPTY, OrbStyle.CONNECTING -> {
                for (i in 1..3) {
                    val r = radius * (0.55f + i * 0.17f)
                    drawArc(
                        color = accent.copy(alpha = if (style == OrbStyle.EMPTY) 0.55f - i * 0.12f else 0.68f - i * 0.15f),
                        startAngle = 205f + i * 8f,
                        sweepAngle = 130f - i * 12f,
                        useCenter = false,
                        topLeft = Offset(center.x - r, center.y - r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(width = radius * 0.09f),
                    )
                }
                // Small centered status dot instead of a minus-like bar at icon sizes.
                drawCircle(color = accent.copy(alpha = 0.85f), radius = radius * 0.12f, center = center)
            }
            OrbStyle.SOUND_FIELD -> {
                for (i in 1..4) {
                    val r = radius * (0.42f + i * 0.15f)
                    drawArc(
                        color = accent.copy(alpha = 0.72f - i * 0.13f),
                        startAngle = 194f + i * 4f,
                        sweepAngle = 152f - i * 8f,
                        useCenter = false,
                        topLeft = Offset(center.x - r, center.y - r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(width = radius * 0.075f),
                    )
                }
                drawRoundRect(
                    color = cs.onSurface.copy(alpha = 0.78f),
                    topLeft = Offset(center.x - radius * 0.46f, center.y + radius * 0.22f),
                    size = Size(radius * 0.92f, radius * 0.22f),
                    cornerRadius = CornerRadius(radius * 0.11f),
                )
            }
            OrbStyle.ERROR -> {
                drawCircle(color = accent.copy(alpha = 0.82f), radius = radius * 0.14f, center = Offset(center.x, center.y + radius * 0.34f))
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(center.x - radius * 0.09f, center.y - radius * 0.42f),
                    size = Size(radius * 0.18f, radius * 0.54f),
                    cornerRadius = CornerRadius(radius * 0.09f),
                )
            }
        }
    }
}
