package dev.sebastiano.bravissima.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.coroutines.coroutineContext
import kotlin.math.roundToInt

/**
 * One shared keyboard/D-pad focus indicator: a 3 dp primary ring drawn 2 dp outside the
 * control, following its corner radius. It is driven only by FocusInteraction, so touch
 * presses never show it, and it is never animated. Cards keep at least 4 dp inner padding
 * on interactive children so the ring is never clipped.
 */
@Composable
fun Modifier.bravissimaFocusRing(
    interactionSource: MutableInteractionSource,
    cornerRadius: Dp,
): Modifier {
    val focused by interactionSource.collectIsFocusedAsState()
    return bravissimaFocusRing(focused, cornerRadius)
}

@Composable
fun Modifier.bravissimaFocusRing(
    focused: Boolean,
    cornerRadius: Dp,
): Modifier {
    val color = MaterialTheme.colorScheme.primary
    return drawWithContent {
        drawContent()
        if (!focused) return@drawWithContent
        val stroke = 3.dp.toPx()
        val gap = 2.dp.toPx()
        val radius = cornerRadius.toPx() + gap
        drawRoundRect(
            color = color,
            topLeft = Offset(-gap, -gap),
            size = Size(size.width + gap * 2f, size.height + gap * 2f),
            cornerRadius = CornerRadius(radius, radius),
            style = Stroke(width = stroke),
        )
    }
}

fun Modifier.headingSemantics(): Modifier = semantics { heading() }

/** Pure stepping policy shared by the level slider, steppers and their unit tests. */
data class LevelRange(val min: Int, val max: Int, val step: Int = 1) {
    fun coerce(value: Int): Int = value.coerceIn(min, max)

    /** One tap moves one step in [direction] (-1 or +1). For step > 1, in-between device values move to the next multiple in that direction. */
    fun stepOnce(current: Int, direction: Int): Int {
        if (direction == 0) return coerce(current)
        val sign = if (direction > 0) 1 else -1
        if (step <= 1) return coerce(current + sign)
        val next = if (sign > 0) {
            if (current < 0) current + step else ((current / step) + 1) * step
        } else {
            if (current <= 0) current - step else ((current - 1) / step) * step
        }
        return coerce(next)
    }

    /** Relative drag from the current value; step > 1 snaps to the nearest multiple. */
    fun dragValue(start: Int, deltaFraction: Float): Int {
        val raw = start + deltaFraction * (max - min).toFloat()
        val snapped = if (step <= 1) {
            raw.roundToInt()
        } else {
            (raw / step).roundToInt() * step
        }
        return coerce(snapped)
    }

    /** Value under the finger for deciding direction on a track tap. */
    fun valueAtFraction(fraction: Float): Int {
        val raw = min + fraction.coerceIn(0f, 1f) * (max - min).toFloat()
        return if (step <= 1) raw.roundToInt().coerceIn(min, max)
        else ((raw / step).roundToInt() * step).coerceIn(min, max)
    }

    fun tapStep(current: Int, fraction: Float): Int {
        val target = valueAtFraction(fraction)
        return when {
            target > current -> stepOnce(current, 1)
            target < current -> stepOnce(current, -1)
            else -> coerce(current)
        }
    }
}

/** True when the system animation scale is zero; motion falls back to a plain fade or snap. */
@Composable
fun rememberReducedMotion(): Boolean {
    val scale = remember { mutableFloatStateOf(1f) }
    LaunchedEffect(Unit) {
        scale.floatValue = coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
    }
    return scale.floatValue == 0f
}
