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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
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
) {
    val colors = HardwareIllustrationTokens.colors()
    val active = powerOn == true && muted != true
    val target = if (active) ((volume ?: 0) / 100f).coerceIn(0f, 1f) else 0f
    val animated by animateFloatAsState(
        targetValue = target,
        animationSpec = AppMotion.defaultEffects(),
        label = "soundbar-wave-level",
    )
    val motionScale = remember { mutableFloatStateOf(1f) }
    LaunchedEffect(Unit) {
        motionScale.floatValue = coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
    }
    val level = if (motionScale.floatValue == 0f) target else animated
    Canvas(modifier.aspectRatio(1.55f)) {
        val w = size.width
        val h = size.height
        val center = Offset(w * 0.5f, h * 0.58f)

        // Tonal backdrop disc.
        drawCircle(
            color = colors.backdrop,
            radius = w * 0.28f,
            center = center,
        )

        // Sound-field waves above the bar.
        val waveColor = if (active) colors.waveActive else colors.waveIdle
        val waveStrength = if (soundField == true) 1f else 0.55f
        if (active) {
            for (i in 1..3) {
                val radius = w * (0.17f + i * 0.07f)
                val alpha = (0.62f - i * 0.14f) * (0.35f + 0.65f * level) * waveStrength
                if (alpha > 0.02f) {
                    drawArc(
                        color = waveColor.copy(alpha = alpha),
                        startAngle = 198f + i * 3f,
                        sweepAngle = 144f - i * 6f,
                        useCenter = false,
                        topLeft = Offset(center.x - radius, center.y - radius),
                        size = Size(radius * 2f, radius * 2f),
                        style = Stroke(width = w * 0.014f),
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

        // Speaker grille dots.
        val dotColor = colors.grille.copy(alpha = 0.65f)
        val dotY = barTop + barHeight * 0.56f
        val startX = barLeft + barWidth * 0.16f
        val gap = barWidth * 0.045f
        for (i in 0 until 7) {
            drawCircle(color = dotColor, radius = barHeight * 0.085f, center = Offset(startX + i * gap, dotY))
            drawCircle(
                color = dotColor.copy(alpha = 0.55f),
                radius = barHeight * 0.085f,
                center = Offset(barLeft + barWidth - (barWidth * 0.16f) - i * gap + (barWidth * 0.09f), dotY),
            )
        }

        // Power indicator dot.
        drawCircle(
            color = when {
                powerOn != true -> colors.ledOff
                muted == true -> colors.ledMuted
                else -> colors.ledActive
            },
            radius = barHeight * 0.11f,
            center = Offset(barLeft + barWidth - barHeight * 0.34f, barTop + barHeight * 0.5f),
        )

        // Standby glyph above the bar.
        if (powerOn == false) {
            val y = h * 0.30f
            drawLine(colors.waveIdle, Offset(w * 0.48f, y - h * 0.035f), Offset(w * 0.52f, y + h * 0.035f), strokeWidth = w * 0.012f)
            drawLine(colors.waveIdle, Offset(w * 0.52f, y - h * 0.035f), Offset(w * 0.48f, y + h * 0.035f), strokeWidth = w * 0.012f)
        }
    }
}
