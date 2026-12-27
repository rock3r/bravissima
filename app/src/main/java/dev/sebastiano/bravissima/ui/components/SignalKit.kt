package dev.sebastiano.bravissima.ui.components

import android.util.Log
import android.graphics.Bitmap
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.StrokeJoin
import kotlin.random.Random
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.focusable
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import kotlinx.coroutines.delay
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarState
import dev.sebastiano.bravissima.ui.motion.AppMotion
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.math.sin

/** The working palette of the signal-console surface, derived from MaterialTheme + state. */
data class SignalColors(
    val bg: Color,
    val panel: Color,
    val panelHigh: Color,
    val ink: Color,
    val sub: Color,
    val line: Color,
    val accent: Color,
    val onAccent: Color,
    val hot: Color,
    val onHot: Color,
    val accentInk: Color,
    val dark: Boolean,
    val standby: Boolean,
)

@Composable
fun signalColors(state: SoundbarState): SignalColors {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < 0.35f
    val connected = state.link == LinkPhase.CONNECTED
    val standby = connected && state.powerOn == false
    val night = connected && !standby && state.toggle(dev.sebastiano.bravissima.protocol.model.SoundbarFeature.NIGHT_MODE) == true
    val muted = connected && !standby && state.toggle(dev.sebastiano.bravissima.protocol.model.SoundbarFeature.MUTE) == true
    return if (dark) {
        val accent = if (night) Color(0xFFD8AC68) else scheme.primary
        val activeAccent = if (muted) Color(0xFFC6B9A9) else accent
        val onAccent = if (muted) Color(0xFF2F251B) else Color(0xFF1F1407)
        SignalColors(
            bg = if (night) Color(0xFF0E0E0C) else scheme.surface,
            panel = if (night) Color(0xFF181613) else scheme.surfaceContainerLow,
            panelHigh = scheme.surfaceContainerHigh,
            ink = scheme.onSurface,
            sub = scheme.onSurfaceVariant,
            line = scheme.outlineVariant,
            accent = activeAccent,
            onAccent = onAccent,
            hot = Color(0xFFF2A64B),
            onHot = Color(0xFF1F1407),
            accentInk = Color(0xFFF2A64B),
            dark = true,
            standby = standby,
        )
    } else {
        val accent = when {
            muted -> Color(0xFF6A6458)
            night -> Color(0xFF9A4710)
            else -> Color(0xFFE35514)
        }
        SignalColors(
            bg = if (night) Color(0xFFE5E0D5) else scheme.surface,
            panel = if (night) Color(0xFFDBD5C8) else scheme.surfaceContainerLow,
            panelHigh = scheme.surfaceContainerHigh,
            ink = scheme.onSurface,
            sub = scheme.onSurfaceVariant,
            line = scheme.outlineVariant,
            accent = accent,
            onAccent = if (muted || night) Color(0xFFFFF7EE) else Color(0xFF1A110B),
            hot = Color(0xFFB93F10),
            onHot = Color(0xFFFFF7EE),
            accentInk = Color(0xFF9F340D),
            dark = false,
            standby = standby,
        )
    }
}

/** Palette cross-fade for whole-screen atmosphere changes; reduced motion snaps. */
@Composable
fun animatedSignalColors(state: SoundbarState): SignalColors {
    val target = signalColors(state)
    val spec = AppMotion.defaultEffects<Color>()
    val bg by animateColorAsState(target.bg, spec, label = "palette-bg")
    val panel by animateColorAsState(target.panel, spec, label = "palette-panel")
    val panelHigh by animateColorAsState(target.panelHigh, spec, label = "palette-panel-high")
    val ink by animateColorAsState(target.ink, spec, label = "palette-ink")
    val sub by animateColorAsState(target.sub, spec, label = "palette-sub")
    val line by animateColorAsState(target.line, spec, label = "palette-line")
    val accent by animateColorAsState(target.accent, spec, label = "palette-accent")
    val onAccent by animateColorAsState(target.onAccent, spec, label = "palette-on-accent")
    val hot by animateColorAsState(target.hot, spec, label = "palette-hot")
    val onHot by animateColorAsState(target.onHot, spec, label = "palette-on-hot")
    val accentInk by animateColorAsState(target.accentInk, spec, label = "palette-accent-ink")
    return target.copy(
        bg = bg,
        panel = panel,
        panelHigh = panelHigh,
        ink = ink,
        sub = sub,
        line = line,
        accent = accent,
        onAccent = onAccent,
        hot = hot,
        onHot = onHot,
        accentInk = accentInk,
    )
}

@Composable
fun SignalText(
    text: String,
    color: Color,
    size: androidx.compose.ui.unit.TextUnit = 12.sp,
    weight: FontWeight = FontWeight.Bold,
    mono: Boolean = false,
    letterSpacing: androidx.compose.ui.unit.TextUnit = if (mono) 1.2.sp else 0.sp,
    lineHeight: androidx.compose.ui.unit.TextUnit = androidx.compose.ui.unit.TextUnit.Unspecified,
    maxLines: Int = 1,
    textAlign: TextAlign = TextAlign.Start,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        color = color,
        fontSize = size,
        fontWeight = weight,
        fontFamily = if (mono) dev.sebastiano.bravissima.ui.theme.MonoFontFamily else MaterialTheme.typography.bodyLarge.fontFamily,
        letterSpacing = letterSpacing,
        lineHeight = lineHeight,
        maxLines = maxLines,
        textAlign = textAlign,
        modifier = modifier,
    )
}

/** Flat instrument plate: hairline border, small radius, no tonal cloud. */
@Composable
fun ConsolePanel(
    modifier: Modifier = Modifier,
    colors: SignalColors? = null,
    padding: Dp = 14.dp,
    content: @Composable () -> Unit,
) {
    val pal = colors ?: signalColors(
        dev.sebastiano.bravissima.protocol.model.SoundbarState(),
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(5.dp))
            .background(pal.panel)
            .border(1.dp, pal.line, RoundedCornerShape(5.dp))
            .padding(padding),
    ) { content() }
}

@Composable
fun SignalSectionLabel(
    text: String,
    colors: SignalColors,
    modifier: Modifier = Modifier,
    trailing: String? = null,
) {
    val stacked = LocalDensity.current.fontScale >= 1.5f
    if (stacked) {
        Column(modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SignalText(text.uppercase(), colors.sub, 11.sp, FontWeight.Bold, mono = true, letterSpacing = 1.5.sp, maxLines = 2, lineHeight = 13.sp, modifier = Modifier.weight(1f))
                if (trailing != null) {
                    Spacer(Modifier.width(8.dp))
                    SignalText(trailing, colors.sub, 11.sp, FontWeight.Bold, mono = true, letterSpacing = 1.1.sp, maxLines = 2, lineHeight = 13.sp)
                }
            }
            Spacer(Modifier.height(4.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.line))
        }
    } else {
        Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            SignalText(text.uppercase(), colors.sub, 11.sp, FontWeight.Bold, mono = true, letterSpacing = 1.5.sp)
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f).height(1.dp).background(colors.line))
            if (trailing != null) {
                Spacer(Modifier.width(10.dp))
                SignalText(trailing, colors.sub, 11.sp, FontWeight.Bold, mono = true, letterSpacing = 1.1.sp)
            }
        }
    }
}

private val consoleKeyGrain: ShaderBrush by lazy {
    val size = 64
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val random = Random(0x51A1)
    val pixels = IntArray(size * size) {
        val v = random.nextInt(256)
        val alpha = (kotlin.math.abs(v - 128) * 0.24f).toInt().coerceIn(0, 30)
        val rgb = if (v < 128) 0 else 0xFFFFFF
        (alpha shl 24) or rgb
    }
    bitmap.setPixels(pixels, 0, size, 0, 0, size, size)
    ShaderBrush(ImageShader(bitmap.asImageBitmap(), TileMode.Repeated, TileMode.Repeated))
}

private fun Color.mixWith(other: Color, fraction: Float): Color {
    val f = fraction.coerceIn(0f, 1f)
    return Color(
        red = red + (other.red - red) * f,
        green = green + (other.green - green) * f,
        blue = blue + (other.blue - blue) * f,
        alpha = alpha + (other.alpha - alpha) * f,
    )
}

/**
 * Console key face: matte moulded surface with top light, bottom shade, a soft physical
 * drop shadow and fine grain. Filled keys get the same lighting over their accent/hot fill.
 */
@Suppress("LongParameterList")
internal fun Modifier.consoleKeySurface(
    fill: Color,
    colors: SignalColors,
    corner: Dp,
    pressed: Boolean,
    enabled: Boolean,
    borderColor: Color? = null,
    borderWidth: Dp = 1.dp,
    topStart: Dp = corner,
    topEnd: Dp = corner,
    bottomEnd: Dp = corner,
    bottomStart: Dp = corner,
    drawShadow: Boolean = true,
): Modifier = drawBehind {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return@drawBehind
    val lift = when {
        !drawShadow -> 0f
        !enabled -> 0.5.dp.toPx()
        pressed -> 1.dp.toPx()
        else -> 2.dp.toPx()
    }
    val baseH = (h - lift).coerceAtLeast(1f)
    fun radii(shrink: Float = 0f): Array<CornerRadius> = arrayOf(
        CornerRadius((topStart.toPx() - shrink).coerceAtLeast(0f), (topStart.toPx() - shrink).coerceAtLeast(0f)),
        CornerRadius((topEnd.toPx() - shrink).coerceAtLeast(0f), (topEnd.toPx() - shrink).coerceAtLeast(0f)),
        CornerRadius((bottomEnd.toPx() - shrink).coerceAtLeast(0f), (bottomEnd.toPx() - shrink).coerceAtLeast(0f)),
        CornerRadius((bottomStart.toPx() - shrink).coerceAtLeast(0f), (bottomStart.toPx() - shrink).coerceAtLeast(0f)),
    )
    fun keyPath(left: Float, top: Float, right: Float, bottom: Float, shrink: Float = 0f): Path {
        val r = radii(shrink)
        return Path().apply {
            addRoundRect(
                RoundRect(
                    rect = Rect(left, top, right, bottom),
                    topLeft = r[0], topRight = r[1], bottomRight = r[2], bottomLeft = r[3],
                ),
            )
        }
    }
    if (drawShadow && enabled) {
        val shadowA = if (colors.dark) 1f else 0.70f
        drawPath(
            keyPath(0f, lift * 0.55f, w, h),
            color = Color.Black.copy(alpha = 0.22f * shadowA),
        )
        drawPath(
            keyPath(0.5.dp.toPx(), lift * 0.85f, w - 0.5.dp.toPx(), h),
            color = Color.Black.copy(alpha = 0.20f * shadowA),
        )
    }
    val basePath = keyPath(0f, 0f, w, baseH)
    clipPath(basePath) {
        val light = when {
            !enabled -> 0.02f
            pressed -> 0.05f
            colors.dark -> 0.11f
            else -> 0.26f
        }
        val shade = when {
            !enabled -> 0.02f
            pressed -> 0.03f
            colors.dark -> 0.26f
            else -> 0.10f
        }
        drawRect(
            brush = Brush.verticalGradient(
                0f to fill.mixWith(Color.White, light),
                0.42f to fill,
                1f to fill.mixWith(Color.Black, shade),
                startY = 0f,
                endY = baseH,
            ),
            size = Size(w, baseH),
        )
        drawRect(
            brush = Brush.linearGradient(
                0f to Color.White.copy(
                    alpha = when {
                        !enabled -> 0.015f
                        pressed -> 0.025f
                        colors.dark -> 0.05f
                        else -> 0.11f
                    },
                ),
                0.38f to Color.Transparent,
                1f to Color.Black.copy(alpha = if (colors.dark) 0.09f else 0.03f),
                start = Offset(0f, 0f),
                end = Offset(w, baseH * 0.9f),
            ),
            size = Size(w, baseH),
        )
        if (enabled) {
            drawRect(
                brush = consoleKeyGrain,
                alpha = if (colors.dark) 0.26f else 0.22f,
                size = Size(w, baseH),
            )
        }
        if (pressed && enabled) {
            drawRect(
                brush = Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.16f),
                    1f to Color.Transparent,
                    startY = 0f,
                    endY = baseH * 0.45f,
                ),
                size = Size(w, baseH * 0.45f),
            )
        }
    }
    val bevel = 1.dp.toPx()
    drawPath(
        keyPath(bevel * 0.5f, bevel * 0.5f, w - bevel * 0.5f, baseH - bevel * 0.5f, shrink = bevel * 0.5f),
        brush = Brush.verticalGradient(
            0f to Color.White.copy(alpha = if (!enabled) 0.05f else if (colors.dark) 0.20f else 0.46f),
            0.42f to Color.White.copy(alpha = if (colors.dark) 0.04f else 0.07f),
            1f to Color.Black.copy(alpha = if (colors.dark) 0.46f else 0.18f),
            startY = 0f,
            endY = baseH,
        ),
        style = Stroke(width = bevel),
    )
    if (borderColor != null && borderColor != Color.Transparent) {
        val bw = borderWidth.toPx().coerceAtLeast(1f)
        drawPath(
            keyPath(bw * 0.5f, bw * 0.5f, w - bw * 0.5f, baseH - bw * 0.5f, shrink = bw * 0.5f),
            color = borderColor,
            style = Stroke(width = bw),
        )
    }
}

/**
 * Hardware-like console key. One line by default; a second line is used only for stateful
 * ON/OFF legends. Selected state is carried by fill + shape and announced once.
 */
@Composable
fun ConsoleKey(
    label: String,
    sublabel: String? = null,
    active: Boolean,
    enabled: Boolean,
    colors: SignalColors,
    modifier: Modifier = Modifier,
    semanticLabel: String = label,
    role: Role = Role.Button,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val corner by animateDpAsState(
        targetValue = if (pressed || active) 18.dp else 6.dp,
        animationSpec = AppMotion.fastSpatial(),
        label = "console-key-corner",
    )
    val activeVisible = active && enabled && !colors.standby
    val standbySelected = active && enabled && colors.standby
    val bg = when {
        activeVisible -> colors.accent
        standbySelected -> colors.panel
        else -> colors.panel
    }
    val fg = when {
        !enabled -> colors.sub.copy(alpha = 0.45f)
        activeVisible -> colors.onAccent
        standbySelected -> colors.ink
        else -> colors.ink
    }
    val borderColor = when {
        activeVisible -> Color.Transparent
        standbySelected -> colors.accent
        else -> if (enabled) colors.line else colors.line.copy(alpha = 0.55f)
    }
    val borderWidth = if (standbySelected) 2.dp else 1.dp
    val shape = RoundedCornerShape(corner)
    val latestOnClick by rememberUpdatedState(onClick)
    val haptic = LocalHapticFeedback.current
    Box(
        modifier = modifier
            .heightIn(min = 52.dp)
            .bravissimaFocusRing(interaction, corner)
            .consoleKeySurface(
                fill = bg,
                colors = colors,
                corner = corner,
                pressed = pressed,
                enabled = enabled,
                borderColor = if (activeVisible) null else borderColor,
                borderWidth = borderWidth,
            )
            .clip(shape)
            .clickable(
                enabled = enabled,
                role = role,
                interactionSource = interaction,
                indication = LocalIndication.current,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            )
            .clearAndSetSemantics {
                this.role = role
                contentDescription = semanticLabel
                stateDescription = when {
                    role == Role.RadioButton -> if (active) "Selected" else "Not selected"
                    role == Role.Tab -> if (active) "Selected" else "Not selected"
                    else -> if (active) "On" else "Off"
                }
                if (!enabled) disabled()
                onClick(label = semanticLabel) {
                    if (enabled) latestOnClick()
                    enabled
                }
            }
            .padding(horizontal = 10.dp, vertical = if (sublabel == null) 10.dp else 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            SignalText(
                label.uppercase(),
                fg,
                12.sp,
                FontWeight.Bold,
                mono = true,
                letterSpacing = if (label.length > 8) 0.6.sp else 1.1.sp,
                lineHeight = 14.sp,
                maxLines = 2,
                textAlign = TextAlign.Center,
            )
            if (sublabel != null) {
                Spacer(Modifier.height(2.dp))
                SignalText(
                    sublabel.uppercase(),
                    fg,
                    11.sp,
                    FontWeight.Medium,
                    mono = true,
                    letterSpacing = 0.8.sp,
                    lineHeight = 12.sp,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** Neutral outlined action key for one-shot commands (never looks like a selected option). */
@Composable
fun ConsoleActionKey(
    label: String,
    enabled: Boolean,
    colors: SignalColors,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val filled = primary && enabled
    val corner by animateDpAsState(if (pressed || filled) 18.dp else 6.dp, AppMotion.fastSpatial(), label = "action-corner")
    val latestOnClick by rememberUpdatedState(onClick)
    val haptic = LocalHapticFeedback.current
    Box(
        modifier = modifier
            .heightIn(min = 52.dp)
            .bravissimaFocusRing(interaction, corner)
            .consoleKeySurface(
                fill = if (filled) colors.accent else if (pressed) colors.panelHigh else colors.panel,
                colors = colors,
                corner = corner,
                pressed = pressed,
                enabled = enabled,
                borderColor = if (filled) null else if (enabled) colors.ink.copy(alpha = 0.55f) else colors.line,
                borderWidth = 1.dp,
            )
            .clip(RoundedCornerShape(corner))
            .clickable(enabled = enabled, role = Role.Button, interactionSource = interaction, onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            })
            .clearAndSetSemantics {
                role = Role.Button
                contentDescription = label
                if (!enabled) disabled()
                onClick(label = label) { if (enabled) latestOnClick(); enabled }
            }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        SignalText(
            label,
            if (filled) colors.onAccent else if (enabled) colors.ink else colors.sub.copy(alpha = 0.45f),
            15.sp,
            FontWeight.SemiBold,
            maxLines = Int.MAX_VALUE,
            textAlign = TextAlign.Center,
        )
    }
}

/** Power: one tap wakes in standby; turning off requires a 650 ms hold that visibly drains. */
@Composable
fun HoldPowerKey(
    description: String,
    enabled: Boolean,
    standby: Boolean,
    colors: SignalColors,
    onTrigger: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = if (standby) "WAKE" else "HOLD",
) {
    val holdRequired = !standby
    var progress by remember { mutableFloatStateOf(0f) }
    var holding by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val latestTrigger by rememberUpdatedState(onTrigger)
    val interaction = remember { MutableInteractionSource() }
    val gestureScope = rememberCoroutineScope()
    val corner by animateDpAsState(
        targetValue = if (holding && holdRequired) 18.dp else 6.dp,
        animationSpec = AppMotion.fastSpatial(),
        label = "power-corner",
    )
    val shape = RoundedCornerShape(corner)
    val powerFilled = standby && enabled
    val draining = holding && holdRequired && enabled
    val bg = if (powerFilled) colors.hot else colors.panel
    val fg = when {
        !enabled -> colors.sub.copy(alpha = 0.45f)
        powerFilled -> colors.onHot
        else -> colors.ink
    }
    val subFg = when {
        !enabled -> colors.sub.copy(alpha = 0.45f)
        powerFilled -> colors.onHot
        else -> colors.sub
    }
    val latestDescription by rememberUpdatedState(description)
    val latestLabel by rememberUpdatedState(label)
    Box(
        modifier = modifier
            .heightIn(min = 52.dp)
            .bravissimaFocusRing(interaction, 6.dp)
            .consoleKeySurface(
                fill = bg,
                colors = colors,
                corner = corner,
                pressed = holding,
                enabled = enabled,
                borderColor = if (powerFilled || draining) null else colors.line,
                borderWidth = 1.dp,
            )
            .clip(shape)
            .focusable(enabled = enabled, interactionSource = interaction)
            .onKeyEvent { event ->
                if (!enabled || event.type != KeyEventType.KeyDown) return@onKeyEvent false
                if (event.key == Key.Enter || event.key == Key.Spacebar || event.key == Key.DirectionCenter) {
                    latestTrigger(); true
                } else false
            }
            .clearAndSetSemantics {
                role = Role.Button
                contentDescription = latestDescription
                if (!enabled) disabled()
                onClick(label = latestDescription) {
                    if (enabled) latestTrigger()
                    enabled
                }
            }
            .pointerInput(enabled, holdRequired) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (!holdRequired) {
                        var cancelled = false
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change == null || change.isConsumed) {
                                cancelled = true
                                break
                            }
                            if (!change.pressed) break
                        }
                        if (!cancelled) {
                            Log.i("BravissimaPower", "tap wake")
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            latestTrigger()
                        }
                    } else {
                        holding = true
                        progress = 0f
                        var fired = false
                        val start = System.nanoTime()
                        val timer = gestureScope.launch {
                            while (isActive) {
                                val p = ((System.nanoTime() - start) / 1_000_000f / 650f).coerceIn(0f, 1f)
                                progress = p
                                if (p >= 1f) {
                                    fired = true
                                    Log.i("BravissimaPower", "hold complete")
                                    latestTrigger()
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    break
                                }
                                withFrameNanos { }
                            }
                        }
                        var cancelled = false
                        while (!fired) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change == null || change.isConsumed) {
                                cancelled = true
                                break
                            }
                            if (!change.pressed) break
                        }
                        timer.cancel()
                        if (!fired) {
                            Log.i("BravissimaPower", "hold released early at ${(progress * 1000).toInt()} ms")
                        } else if (cancelled) {
                            Log.i("BravissimaPower", "hold completed, gesture cancelled")
                        }
                        holding = false
                        progress = 0f
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        PowerKeyLabel(latestLabel, fg, subFg)
        if (draining) {
            // At press the key is filled with live orange; as the hold progresses the
            // orange drains downward, revealing the neutral key and counting down.
            Box(
                modifier = Modifier.matchParentSize()
                    .drawWithContent {
                        clipRect(top = size.height * progress.coerceIn(0f, 1f)) {
                            this@drawWithContent.drawContent()
                        }
                    }
                    .consoleKeySurface(
                        fill = colors.accent,
                        colors = colors,
                        corner = corner,
                        pressed = false,
                        enabled = true,
                        drawShadow = false,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                PowerKeyLabel(latestLabel, colors.onAccent, colors.onAccent)
            }
        }
    }
}

@Composable
private fun PowerKeyLabel(label: String, fg: Color, subFg: Color) {
    Column(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SignalText("POWER", fg, 12.sp, FontWeight.Bold, mono = true, letterSpacing = 1.2.sp, lineHeight = 14.sp)
        Spacer(Modifier.height(2.dp))
        SignalText(label, subFg, 11.sp, FontWeight.Medium, mono = true, letterSpacing = 0.6.sp, lineHeight = 13.sp, maxLines = 2, textAlign = TextAlign.Center)
    }
}

/** Vertical console fader: direct relative drag after touch slop, no track tap jump. */
@Composable
fun SignalVolumeFader(
    value: Int,
    enabled: Boolean,
    colors: SignalColors,
    onCommit: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onPreviewChange: (Int?) -> Unit = {},
) {
    var preview by remember { mutableStateOf<Int?>(null) }
    var startValue by remember { mutableIntStateOf(value) }
    var startY by remember { mutableFloatStateOf(0f) }
    var lastStep by remember { mutableIntStateOf(value / 5) }
    val haptic = LocalHapticFeedback.current
    val display = preview ?: value
    val latestValue by rememberUpdatedState(value)
    val latestCommit by rememberUpdatedState(onCommit)
    val latestPreview by rememberUpdatedState(onPreviewChange)
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .bravissimaFocusRing(interaction, 5.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(colors.panel)
            .border(1.dp, colors.line, RoundedCornerShape(5.dp))
            .focusable(enabled = enabled, interactionSource = interaction)
            .onKeyEvent { event ->
                if (!enabled || event.type != KeyEventType.KeyDown) return@onKeyEvent false
                when (event.key) {
                    Key.DirectionUp, Key.DirectionRight -> { latestCommit((latestValue + 1).coerceIn(0, 100)); true }
                    Key.DirectionDown, Key.DirectionLeft -> { latestCommit((latestValue - 1).coerceIn(0, 100)); true }
                    Key.PageUp -> { latestCommit((latestValue + 5).coerceIn(0, 100)); true }
                    Key.PageDown -> { latestCommit((latestValue - 5).coerceIn(0, 100)); true }
                    else -> false
                }
            }
            .semantics {
                contentDescription = "Volume"
                if (!enabled) disabled()
                stateDescription = "$display of 100"
                progressBarRangeInfo = ProgressBarRangeInfo(display.toFloat(), 0f..100f, 99)
                setProgress { target ->
                    if (!enabled) return@setProgress false
                    onCommit(target.roundToInt().coerceIn(0, 100))
                    true
                }
                customActions = listOf(
                    CustomAccessibilityAction("Increase volume by 1") { if (enabled) latestCommit((latestValue + 1).coerceIn(0, 100)); enabled },
                    CustomAccessibilityAction("Decrease volume by 1") { if (enabled) latestCommit((latestValue - 1).coerceIn(0, 100)); enabled },
                )
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectVerticalDragGestures(
                    onDragStart = { offset ->
                        startValue = latestValue
                        startY = offset.y
                        preview = latestValue
                        latestPreview(latestValue)
                        lastStep = latestValue / 5
                    },
                    onVerticalDrag = { change, _ ->
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        val delta = (startY - change.position.y) / h * 100f
                        val next = (startValue + delta.roundToInt()).coerceIn(0, 100)
                        if (preview != next) {
                            preview = next
                            latestPreview(next)
                            val step = next / 5
                            if (step != lastStep) {
                                lastStep = step
                                haptic.performHapticFeedback(
                                    if (next == 0 || next == 100) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove,
                                )
                            }
                        }
                    },
                    onDragEnd = {
                        preview?.let { latestCommit(it) }
                        preview = null
                        latestPreview(null)
                    },
                    onDragCancel = {
                        preview = null
                        latestPreview(null)
                    },
                )
            },
    ) {
        Canvas(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 18.dp)) {
            val w = size.width
            val h = size.height
            val railX = w * 0.62f
            val top = 0f
            val bottom = h
            val yFor = { v: Int -> bottom - (v / 100f) * (bottom - top) }
            val activeColor = if (!enabled) colors.sub.copy(alpha = 0.32f) else colors.accent
            // Functional scale: one major tick per 10, minor per 5.
            for (i in 0..20) {
                val y = yFor(i * 5)
                val major = i % 2 == 0
                drawLine(
                    color = if (i <= display / 5 && enabled) activeColor.copy(alpha = 0.9f) else colors.line,
                    start = Offset(0f, y),
                    end = Offset(railX - 15.dp.toPx(), y),
                    strokeWidth = if (major) 1.6.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Square,
                )
            }
            drawLine(colors.line, Offset(railX, top), Offset(railX, bottom), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Butt)
            val knobY = yFor(display)
            drawLine(activeColor, Offset(railX, bottom), Offset(railX, knobY), strokeWidth = 8.dp.toPx(), cap = StrokeCap.Butt)
            val knobW = 58.dp.toPx()
            val knobH = 22.dp.toPx()
            val knobTopLeft = Offset(railX - knobW / 2f, knobY - knobH / 2f)
            val knobSize = Size(knobW, knobH)
            if (enabled) {
                drawRoundRect(
                    color = colors.ink,
                    topLeft = knobTopLeft,
                    size = knobSize,
                    cornerRadius = CornerRadius(if (preview != null) 11.dp.toPx() else 3.dp.toPx()),
                )
                drawLine(colors.bg, Offset(railX - 10.dp.toPx(), knobY - 4.dp.toPx()), Offset(railX + 10.dp.toPx(), knobY - 4.dp.toPx()), strokeWidth = 1.5.dp.toPx())
                drawLine(colors.bg, Offset(railX - 10.dp.toPx(), knobY + 4.dp.toPx()), Offset(railX + 10.dp.toPx(), knobY + 4.dp.toPx()), strokeWidth = 1.5.dp.toPx())
            } else {
                val radius = CornerRadius(3.dp.toPx())
                // Opaque body first: translucent fills let the rail and ticks bleed
                // through the thumb, which reads as broken when the bar is off.
                drawRoundRect(
                    color = colors.panel,
                    topLeft = knobTopLeft,
                    size = knobSize,
                    cornerRadius = radius,
                )
                drawRoundRect(
                    color = colors.sub.copy(alpha = 0.18f),
                    topLeft = knobTopLeft,
                    size = knobSize,
                    cornerRadius = radius,
                )
                drawRoundRect(
                    color = colors.line,
                    topLeft = knobTopLeft,
                    size = knobSize,
                    cornerRadius = radius,
                    style = Stroke(width = 1.dp.toPx()),
                )
                drawLine(
                    colors.sub.copy(alpha = 0.4f),
                    Offset(railX - 8.dp.toPx(), knobY),
                    Offset(railX + 8.dp.toPx(), knobY),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}

/** Compact ±1 key with press-step, hold-to-repeat, keyboard activation and clean semantics. */
@Composable
fun ConsoleStepKey(
    label: String,
    description: String,
    enabled: Boolean,
    colors: SignalColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    holdRepeatIntervalMs: Long = 125L,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scope = rememberCoroutineScope()
    var pressing by remember { mutableStateOf(false) }
    val latestStep by rememberUpdatedState(onClick)
    val corner by animateDpAsState(if (pressed || pressing) 18.dp else 6.dp, AppMotion.fastSpatial(), label = "step-corner")
    val shape = RoundedCornerShape(corner)
    val activeKey = pressing || pressed
    Box(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .bravissimaFocusRing(interaction, 6.dp)
            .consoleKeySurface(
                fill = if (activeKey) colors.accent else colors.panel,
                colors = colors,
                corner = corner,
                pressed = activeKey,
                enabled = enabled,
                borderColor = if (activeKey) null else colors.line,
                borderWidth = 1.dp,
            )
            .clip(shape)
            .clickable(enabled = enabled, role = Role.Button, interactionSource = interaction, indication = LocalIndication.current, onClick = onClick)
            .focusable(enabled = enabled, interactionSource = interaction)
            .onKeyEvent { event ->
                if (!enabled || event.type != KeyEventType.KeyDown) return@onKeyEvent false
                if (event.key == Key.Enter || event.key == Key.Spacebar || event.key == Key.DirectionCenter) {
                    latestStep(); true
                } else false
            }
            .clearAndSetSemantics {
                role = Role.Button
                contentDescription = description
                if (!enabled) disabled()
                onClick(label = description) { if (enabled) latestStep(); enabled }
            }
            .then(
                if (!enabled) Modifier else Modifier.pointerInput(enabled, holdRepeatIntervalMs) {
                    detectTapGestures(
                        onPress = {
                            var repeated = false
                            pressing = true
                            val job = scope.launch {
                                delay(400)
                                repeated = true
                                while (true) {
                                    latestStep()
                                    delay(holdRepeatIntervalMs)
                                }
                            }
                            val released = tryAwaitRelease()
                            pressing = false
                            job.cancel()
                            if (released && !repeated) latestStep()
                        },
                    )
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        SignalText(label, if (enabled) colors.ink else colors.sub.copy(alpha = 0.35f), 22.sp, FontWeight.Bold, mono = true, letterSpacing = 0.sp)
    }
}

/** Original sound-field linework: functional volume rings from a low horizon. */
@Composable
fun SignalFieldArt(
    volume: Int?,
    colors: SignalColors,
    modifier: Modifier = Modifier,
) {
    val target = (volume ?: 0).coerceIn(0, 100).toFloat()
    val animated by animateFloatAsState(target, AppMotion.defaultEffects(), label = "signal-field")
    Canvas(modifier) {
        val horizon = size.height * 0.54f
        drawLine(colors.line, Offset(0f, horizon), Offset(size.width, horizon), strokeWidth = 1.dp.toPx())
        if (colors.standby) {
            drawCircle(colors.accent, radius = 4.dp.toPx(), center = Offset(size.width * 0.74f, horizon))
            return@Canvas
        }
        val cx = size.width * 0.74f
        val r = (36.dp.toPx() + animated / 100f * 110.dp.toPx())
        for (i in 1..3) {
            val rr = r * (1f + i * 0.34f)
            val alpha = (0.26f - i * 0.06f)
            drawArc(
                color = colors.accent.copy(alpha = alpha),
                startAngle = 196f,
                sweepAngle = 148f,
                useCenter = false,
                topLeft = Offset(cx - rr, horizon - rr),
                size = Size(rr * 2f, rr * 2f),
                style = Stroke(width = (1.4f - i * 0.2f).dp.toPx()),
            )
        }
        drawArc(
            color = colors.accent.copy(alpha = 0.09f),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(cx - r, horizon - r),
            size = Size(r * 2f, r * 2f),
        )
        drawLine(colors.accent, Offset(cx - r, horizon), Offset(cx + r, horizon), strokeWidth = 2.dp.toPx())
        // small motes
        drawCircle(colors.accent.copy(alpha = 0.55f), radius = 2.dp.toPx(), center = Offset(size.width * 0.92f, size.height * 0.18f))
        drawCircle(colors.accent.copy(alpha = 0.35f), radius = 1.4.dp.toPx(), center = Offset(size.width * 0.63f, size.height * 0.10f))
    }
}
/** Authored console chevron — one stroke, one weight. */
@Composable
fun ConsoleArrow(
    color: Color,
    modifier: Modifier = Modifier,
    back: Boolean = false,
) {
    Canvas(modifier.size(18.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 2.dp.toPx()
        if (back) {
            drawLine(color, Offset(w * .84f, h * .5f), Offset(w * .18f, h * .5f), strokeWidth = stroke, cap = StrokeCap.Square)
            drawLine(color, Offset(w * .46f, h * .22f), Offset(w * .18f, h * .5f), strokeWidth = stroke, cap = StrokeCap.Square)
            drawLine(color, Offset(w * .18f, h * .5f), Offset(w * .46f, h * .78f), strokeWidth = stroke, cap = StrokeCap.Square)
        } else {
            drawLine(color, Offset(w * .18f, h * .5f), Offset(w * .78f, h * .5f), strokeWidth = stroke, cap = StrokeCap.Square)
            drawLine(color, Offset(w * .54f, h * .22f), Offset(w * .82f, h * .5f), strokeWidth = stroke, cap = StrokeCap.Square)
            drawLine(color, Offset(w * .82f, h * .5f), Offset(w * .54f, h * .78f), strokeWidth = stroke, cap = StrokeCap.Square)
        }
    }
}
