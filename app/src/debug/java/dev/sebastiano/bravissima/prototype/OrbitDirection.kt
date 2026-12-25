package dev.sebastiano.bravissima.prototype

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.protocol.model.SoundbarState
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private data class OrbitPalette(
    val bg: Color,
    val ink: Color,
    val sub: Color,
    val accent: Color,
    val line: Color,
    val panel: Color,
    val onAccent: Color,
)

private fun orbitPalette(dark: Boolean, standby: Boolean, night: Boolean): OrbitPalette {
    if (standby) return OrbitPalette(
        bg = Color(0xFF07110D),
        ink = Color(0xFF9AAEA3),
        sub = Color(0xFF5A6D63),
        accent = Color(0xFFD7E467),
        line = Color(0xFF20342C),
        panel = Color(0xFF10211B),
        onAccent = Color(0xFF0B140D),
    )
    return if (dark) {
        OrbitPalette(
            bg = if (night) Color(0xFF091410) else Color(0xFF0C1714),
            ink = Color(0xFFF0E8D2),
            sub = Color(0xFF8D9D94),
            accent = if (night) Color(0xFFD1BE73) else Color(0xFFD7E467),
            line = Color(0xFF283A33),
            panel = Color(0xFF14251F),
            onAccent = Color(0xFF12180B),
        )
    } else {
        OrbitPalette(
            bg = if (night) Color(0xFFE7E3D8) else Color(0xFFF0EEE7),
            ink = Color(0xFF13211C),
            sub = Color(0xFF5C6B64),
            accent = if (night) Color(0xFFA5651D) else Color(0xFF007D70),
            line = Color(0xFFC7C4B7),
            panel = Color(0xFFE4E1D8),
            onAccent = Color(0xFFF4FFFC),
        )
    }
}

@Composable
fun OrbitDirection(
    state: SoundbarState,
    dark: Boolean,
    screen: ProtoScreen,
    actions: ProtoActions,
    onScreen: (ProtoScreen) -> Unit,
) {
    val standby = state.isStandby()
    val night = state.nightNow()
    val pal = orbitPalette(dark, standby, night)
    SystemBarsEffect(lightIconsBackground = !dark && !standby)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(pal.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 18.dp),
    ) {
        OrbitTop(state, pal, actions)
        if (state.link != LinkPhase.CONNECTED) {
            OrbitLink(state, pal, actions, Modifier.weight(1f).fillMaxWidth())
        } else if (screen == ProtoScreen.REMOTE) {
            OrbitRemote(state, pal, actions, Modifier.weight(1f).fillMaxWidth())
        } else {
            OrbitSound(state, pal, actions, Modifier.weight(1f).fillMaxWidth())
        }
        OrbitNav(screen, pal, onScreen)
    }
}

@Composable
private fun OrbitTop(state: SoundbarState, pal: OrbitPalette, actions: ProtoActions) {
    val standby = state.isStandby()
    Row(
        modifier = Modifier.fillMaxWidth().height(64.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            PText(
                state.deviceLabel(),
                color = pal.ink,
                size = 19.sp,
                weight = FontWeight.ExtraBold,
                maxLines = 1,
            )
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(if (standby) pal.sub else pal.accent)) {}
                Spacer(Modifier.width(6.dp))
                PText(
                    state.statusHeadline(),
                    color = if (standby) pal.sub else pal.ink,
                    size = 10.sp,
                    weight = FontWeight.Bold,
                    family = FontFamily.Monospace,
                    letterSpacing = 1.2.sp,
                )
            }
        }
        HoldPower(
            description = if (standby) "Hold to turn soundbar on" else "Hold to turn soundbar off",
            enabled = state.link == LinkPhase.CONNECTED,
            onTrigger = actions::togglePower,
            modifier = Modifier.size(56.dp),
        ) { progress ->
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 2.dp.toPx()
                val r = size.minDimension / 2f - stroke
                drawCircle(color = pal.line, radius = r, style = Stroke(width = stroke))
                if (progress > 0f) {
                    drawArc(
                        color = pal.accent,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
                val powerColor = if (standby) pal.accent else pal.ink
                val cx = size.width / 2f
                val cy = size.height / 2f
                val pr = 9.dp.toPx()
                drawArc(
                    color = powerColor,
                    startAngle = 128f,
                    sweepAngle = 284f,
                    useCenter = false,
                    topLeft = Offset(cx - pr, cy - pr + 1.dp.toPx()),
                    size = Size(pr * 2f, pr * 2f),
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round),
                )
                drawLine(
                    color = powerColor,
                    start = Offset(cx, cy - pr - 3.dp.toPx()),
                    end = Offset(cx, cy - 1.dp.toPx()),
                    strokeWidth = 2.4.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}

@Composable
private fun OrbitRemote(state: SoundbarState, pal: OrbitPalette, actions: ProtoActions, modifier: Modifier = Modifier) {
    val standby = state.isStandby()
    val muted = state.isMutedNow()
    val enabled = state.link == LinkPhase.CONNECTED && !standby
    val volume = state.volumeNow()
    val input = state.inputNow()
    val night = state.nightNow()
    Column(modifier = modifier) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            val dialSize = minOf(maxWidth, maxHeight, 348.dp)
            OrbitDial(
                value = volume,
                standby = standby,
                muted = muted,
                enabled = enabled,
                status = state.statusHeadline(),
                pal = pal,
                onCommit = actions::setVolume,
                modifier = Modifier.size(dialSize),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().height(48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            OrbitRoundStep("−", enabled && volume > 0, "Decrease volume by 1", pal) { actions.setVolume((volume - 1).coerceIn(0, 100)) }
            Spacer(Modifier.width(18.dp))
            PText("TURN DIAL · ±1", color = pal.sub, size = 8.sp, weight = FontWeight.Bold, family = FontFamily.Monospace, letterSpacing = 1.2.sp)
            Spacer(Modifier.width(18.dp))
            OrbitRoundStep("+", enabled && volume < 100, "Increase volume by 1", pal) { actions.setVolume((volume + 1).coerceIn(0, 100)) }
        }
        Spacer(Modifier.height(6.dp))
        PText("INPUT BAND", color = pal.sub, size = 9.sp, weight = FontWeight.Bold, family = FontFamily.Monospace, letterSpacing = 1.4.sp)
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth().height(52.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProtoInputOptions.forEach { (key, label) ->
                val active = input == key
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .semantics {
                            role = Role.Tab
                            contentDescription = "Input $label"
                            stateDescription = if (active) "Selected" else "Not selected"
                        }
                        .clickable(enabled = enabled) { actions.setInput(key) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        Modifier
                            .size(if (active) 10.dp else 7.dp)
                            .clip(CircleShape)
                            .background(if (active) pal.accent else Color.Transparent)
                            .border(1.dp, if (active) pal.accent else pal.line, CircleShape),
                    )
                    Spacer(Modifier.height(5.dp))
                    PText(
                        label.uppercase(),
                        color = when {
                            !enabled -> pal.sub.copy(alpha = 0.4f)
                            active -> pal.ink
                            else -> pal.sub
                        },
                        size = if (label.length > 6) 8.sp else 9.sp,
                        weight = if (active) FontWeight.Black else FontWeight.Bold,
                        family = FontFamily.Monospace,
                        letterSpacing = 0.7.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth().height(56.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OrbitKey("MUTE", muted, enabled, pal, Modifier.weight(1f)) { actions.toggle(SoundbarFeature.MUTE) }
            OrbitKey("NIGHT", night, enabled, pal, Modifier.weight(1f)) { actions.toggle(SoundbarFeature.NIGHT_MODE) }
        }
    }
}

@Composable
private fun OrbitDial(
    value: Int,
    standby: Boolean,
    muted: Boolean,
    enabled: Boolean,
    status: String,
    pal: OrbitPalette,
    onCommit: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var preview by remember { mutableStateOf<Int?>(null) }
    var startValue by remember { mutableIntStateOf(value) }
    var startAngle by remember { mutableFloatStateOf(0f) }
    var lastHaptic by remember { mutableIntStateOf(value / 5) }
    val haptic = LocalHapticFeedback.current
    val display = preview ?: value
    val animatedValue by animateFloatAsState(
        targetValue = value.toFloat(),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
        label = "orbit-value",
    )
    val shown = if (preview != null) display.toFloat() else animatedValue
    Box(
        modifier = modifier
            .semantics {
                contentDescription = "Volume dial"
                stateDescription = "$display of 100"
                progressBarRangeInfo = ProgressBarRangeInfo(display.toFloat(), 0f..100f, 99)
                customActions = listOf(
                    CustomAccessibilityAction("Increase volume by 5") {
                        onCommit((value + 5).coerceIn(0, 100)); true
                    },
                    CustomAccessibilityAction("Decrease volume by 5") {
                        onCommit((value - 5).coerceIn(0, 100)); true
                    },
                )
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectDragGestures(
                    onDragStart = { offset ->
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        startAngle = Math.toDegrees(atan2((offset.y - cy).toDouble(), (offset.x - cx).toDouble())).toFloat()
                        startValue = value
                        preview = value
                        lastHaptic = value / 5
                    },
                    onDrag = { change, _ ->
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val angle = Math.toDegrees(atan2((change.position.y - cy).toDouble(), (change.position.x - cx).toDouble())).toFloat()
                        var delta = angle - startAngle
                        while (delta > 180f) delta -= 360f
                        while (delta < -180f) delta += 360f
                        val next = (startValue + (delta / 270f * 100f).roundToInt()).coerceIn(0, 100)
                        if (preview != next) {
                            preview = next
                            val step = next / 5
                            if (step != lastHaptic) {
                                lastHaptic = step
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    },
                    onDragEnd = {
                        preview?.let(onCommit)
                        preview = null
                    },
                    onDragCancel = { preview = null },
                )
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val outer = size.minDimension / 2f - 4.dp.toPx()
            val arcR = outer - 30.dp.toPx()
            val startAngle = 135f
            val sweep = 270f
            val accent = when {
                muted -> pal.sub
                standby -> pal.sub.copy(alpha = 0.55f)
                else -> pal.accent
            }
            // Outer calibration ticks.
            for (i in 0..40) {
                val a = Math.toRadians((startAngle + sweep * i / 40f).toDouble())
                val major = i % 4 == 0
                val tickOuter = outer - 2.dp.toPx()
                val tickInner = tickOuter - if (major) 12.dp.toPx() else 6.dp.toPx()
                val lit = !standby && i / 40f <= shown / 100f
                drawLine(
                    color = if (lit) accent.copy(alpha = if (muted) 0.55f else 1f) else pal.line,
                    start = Offset(cx + cos(a).toFloat() * tickOuter, cy + sin(a).toFloat() * tickOuter),
                    end = Offset(cx + cos(a).toFloat() * tickInner, cy + sin(a).toFloat() * tickInner),
                    strokeWidth = if (major) 2.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
            // Dial track and active sweep.
            drawArc(
                color = pal.line,
                startAngle = startAngle,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(cx - arcR, cy - arcR),
                size = Size(arcR * 2f, arcR * 2f),
                style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round),
            )
            if (!standby) {
                drawArc(
                    color = accent,
                    startAngle = startAngle,
                    sweepAngle = sweep * (shown / 100f),
                    useCenter = false,
                    topLeft = Offset(cx - arcR, cy - arcR),
                    size = Size(arcR * 2f, arcR * 2f),
                    style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round),
                )
                val knobAngle = Math.toRadians((startAngle + sweep * shown / 100f).toDouble())
                val kx = cx + cos(knobAngle).toFloat() * arcR
                val ky = cy + sin(knobAngle).toFloat() * arcR
                drawCircle(color = pal.bg, radius = 23.dp.toPx(), center = Offset(kx, ky))
                drawCircle(color = accent, radius = 19.dp.toPx(), center = Offset(kx, ky))
                drawCircle(color = pal.bg, radius = 7.dp.toPx(), center = Offset(kx, ky))
            }
        }
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (standby) {
                PText("Standby", color = pal.ink, size = 28.sp, weight = FontWeight.ExtraBold)
                Spacer(Modifier.height(4.dp))
                PText("SAVED / $value", color = pal.sub, size = 10.sp, weight = FontWeight.Bold, family = FontFamily.Monospace, letterSpacing = 1.1.sp)
            } else {
                PText("VOLUME", color = if (muted) pal.sub else pal.accent, size = 9.sp, weight = FontWeight.Bold, family = FontFamily.Monospace, letterSpacing = 1.6.sp)
                PText(
                    display.toString(),
                    color = if (muted) pal.sub else pal.ink,
                    size = 92.sp,
                    weight = FontWeight.Black,
                    lineHeight = 88.sp,
                    fontFeatureSettings = "tnum",
                )
                PText(status, color = pal.sub, size = 9.sp, weight = FontWeight.Bold, family = FontFamily.Monospace, letterSpacing = 1.3.sp)
            }
        }
    }
}

@Composable
private fun OrbitRoundStep(label: String, enabled: Boolean, description: String, pal: OrbitPalette, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .border(1.dp, if (enabled) pal.line else pal.line.copy(alpha = 0.5f), CircleShape)
            .semantics { role = Role.Button; contentDescription = description }
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        PText(
            label,
            color = if (enabled) pal.ink else pal.sub.copy(alpha = 0.35f),
            size = 22.sp,
            weight = FontWeight.ExtraBold,
        )
    }
}

@Composable
private fun OrbitKey(label: String, on: Boolean, enabled: Boolean, pal: OrbitPalette, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = CutCornerShape(topStart = 14.dp, bottomEnd = 14.dp)
    Row(
        modifier = modifier
            .fillMaxHeight()
            .clip(shape)
            .background(if (on && enabled) pal.accent else pal.panel)
            .border(1.dp, if (enabled) pal.line else pal.line.copy(alpha = 0.5f), shape)
            .semantics {
                role = Role.Button
                contentDescription = label
                stateDescription = if (on) "On" else "Off"
            }
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(
                    when {
                        !enabled -> pal.sub.copy(alpha = 0.3f)
                        on -> pal.onAccent
                        else -> pal.sub.copy(alpha = 0.55f)
                    },
                ),
        )
        Spacer(Modifier.width(9.dp))
        PText(
            label,
            color = when {
                !enabled -> pal.sub.copy(alpha = 0.4f)
                on -> pal.onAccent
                else -> pal.ink
            },
            size = 12.sp,
            weight = FontWeight.Black,
            family = FontFamily.Monospace,
            letterSpacing = 1.2.sp,
            modifier = Modifier.weight(1f),
        )
        PText(
            if (on) "ON" else "OFF",
            color = when {
                !enabled -> pal.sub.copy(alpha = 0.4f)
                on -> pal.onAccent
                else -> pal.sub
            },
            size = 8.sp,
            weight = FontWeight.Bold,
            family = FontFamily.Monospace,
        )
    }
}

@Composable
private fun OrbitSound(state: SoundbarState, pal: OrbitPalette, actions: ProtoActions, modifier: Modifier = Modifier) {
    val standby = state.isStandby()
    val enabled = state.link == LinkPhase.CONNECTED && !standby
    Column(modifier = modifier.verticalScroll(rememberScrollState())) {
        Row(Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 6.dp), verticalAlignment = Alignment.Bottom) {
            PText("SOUND", color = pal.ink, size = 42.sp, weight = FontWeight.Black, letterSpacing = 1.5.sp)
            Spacer(Modifier.weight(1f))
            PText("TUNE / 02", color = pal.sub, size = 9.sp, weight = FontWeight.Bold, family = FontFamily.Monospace, letterSpacing = 1.4.sp, modifier = Modifier.padding(bottom = 8.dp))
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(pal.line))
        OrbitToggleRow("Sound field", state.soundFieldNow(), enabled, pal) { actions.toggle(SoundbarFeature.SOUND_FIELD) }
        OrbitToggleRow("Night mode", state.nightNow(), enabled, pal) { actions.toggle(SoundbarFeature.NIGHT_MODE) }
        OrbitToggleRow("Voice enhancer", state.voiceEnhancerNow(), enabled, pal) { actions.toggle(SoundbarFeature.VOICE_ENHANCER) }
        OrbitToggleRow("Auto volume", state.autoVolumeNow(), enabled, pal) { actions.toggle(SoundbarFeature.AUTO_VOLUME) }
        Spacer(Modifier.height(14.dp))
        PText("TRIM / CALIBRATION", color = pal.sub, size = 9.sp, weight = FontWeight.Bold, family = FontFamily.Monospace, letterSpacing = 1.4.sp, modifier = Modifier.padding(bottom = 4.dp))
        OrbitLevelRow("Bass", state.bassNow(), -10, 10, 1, enabled, pal) { actions.setLevel(SoundbarFeature.BASS, it) }
        OrbitLevelRow("Rear speaker", state.rearNow(), -10, 10, 1, enabled, pal) { actions.setLevel(SoundbarFeature.REAR_VOLUME, it) }
        OrbitLevelRow("A/V sync", state.avSyncNow(), 0, 300, 10, enabled, pal) { actions.setLevel(SoundbarFeature.AV_SYNC, it) }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun OrbitToggleRow(label: String, on: Boolean, enabled: Boolean, pal: OrbitPalette, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
        PText(
            label,
            color = if (enabled) pal.ink else pal.sub.copy(alpha = 0.5f),
            size = 18.sp,
            weight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )
        PText(
            if (on) "ON" else "OFF",
            color = when {
                !enabled -> pal.sub.copy(alpha = 0.35f)
                on -> pal.accent
                else -> pal.sub
            },
            size = 9.sp,
            weight = FontWeight.Bold,
            family = FontFamily.Monospace,
            letterSpacing = 1.0.sp,
        )
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .width(60.dp)
                .height(48.dp)
                .semantics {
                    role = Role.Switch
                    contentDescription = label
                    stateDescription = if (on) "On" else "Off"
                }
                .clickable(enabled = enabled, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.width(56.dp).height(30.dp)) {
                val trackW = size.width
                val trackH = size.height
                val radius = trackH / 2f
                drawRoundRect(
                    color = when {
                        !enabled -> pal.line.copy(alpha = 0.5f)
                        on -> pal.accent
                        else -> pal.panel
                    },
                    cornerRadius = CornerRadius(radius, radius),
                    size = Size(trackW, trackH),
                )
                drawRoundRect(
                    color = pal.line,
                    cornerRadius = CornerRadius(radius, radius),
                    size = Size(trackW, trackH),
                    style = Stroke(width = 1.dp.toPx()),
                )
                val knobR = radius - 4.dp.toPx()
                val knobX = if (on) trackW - radius else radius
                drawCircle(
                    color = when {
                        !enabled -> pal.sub.copy(alpha = 0.45f)
                        on -> pal.onAccent
                        else -> pal.ink
                    },
                    radius = knobR,
                    center = Offset(knobX, trackH / 2f),
                )
                drawLine(
                    color = if (on) pal.accent else pal.bg,
                    start = Offset(knobX - 3.dp.toPx(), trackH / 2f),
                    end = Offset(knobX + 3.dp.toPx(), trackH / 2f),
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(pal.line.copy(alpha = 0.75f)))
}

@Composable
private fun OrbitLevelRow(
    label: String,
    value: Int,
    min: Int,
    max: Int,
    step: Int,
    enabled: Boolean,
    pal: OrbitPalette,
    onChange: (Int) -> Unit,
) {
    Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            PText(label, color = if (enabled) pal.ink else pal.sub.copy(alpha = 0.5f), size = 17.sp, weight = FontWeight.Bold)
            Spacer(Modifier.height(5.dp))
            Canvas(Modifier.width(110.dp).height(6.dp)) {
                val count = 12
                for (i in 0..count) {
                    val x = size.width * i / count
                    val active = (i.toFloat() / count) <= ((value - min).toFloat() / (max - min))
                    drawLine(
                        color = if (active && enabled) pal.accent else pal.line,
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = if (i == 0 || i == count) 1.6.dp.toPx() else 1.dp.toPx(),
                    )
                }
            }
        }
        PText(
            if (value > 0 && max <= 100) "+$value" else value.toString(),
            color = if (enabled) pal.ink else pal.sub.copy(alpha = 0.4f),
            size = 20.sp,
            weight = FontWeight.ExtraBold,
            fontFeatureSettings = "tnum",
            modifier = Modifier.width(54.dp),
            textAlign = TextAlign.End,
        )
        Spacer(Modifier.width(8.dp))
        OrbitRoundStep("−", enabled && value > min, "Decrease $label", pal) { onChange((value - step).coerceIn(min, max)) }
        Spacer(Modifier.width(4.dp))
        OrbitRoundStep("+", enabled && value < max, "Increase $label", pal) { onChange((value + step).coerceIn(min, max)) }
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(pal.line.copy(alpha = 0.75f)))
}

@Composable
private fun OrbitNav(screen: ProtoScreen, pal: OrbitPalette, onScreen: (ProtoScreen) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().height(56.dp).padding(bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OrbitNavItem("LISTEN", "01", screen == ProtoScreen.REMOTE, pal, Modifier.weight(1f)) { onScreen(ProtoScreen.REMOTE) }
        OrbitNavItem("SOUND", "02", screen == ProtoScreen.SOUND, pal, Modifier.weight(1f)) { onScreen(ProtoScreen.SOUND) }
    }
}

@Composable
private fun OrbitNavItem(label: String, index: String, active: Boolean, pal: OrbitPalette, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .semantics { role = Role.Tab; contentDescription = label; stateDescription = if (active) "Selected" else "Not selected" }
            .clickable(onClick = onClick)
            .padding(top = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(if (active) 6.dp else 4.dp)
                    .clip(CircleShape)
                    .background(if (active) pal.accent else pal.line),
            )
            Spacer(Modifier.width(6.dp))
            PText(label, color = if (active) pal.ink else pal.sub, size = 11.sp, weight = if (active) FontWeight.Black else FontWeight.Bold, family = FontFamily.Monospace, letterSpacing = 1.8.sp)
            Spacer(Modifier.width(6.dp))
            PText(index, color = if (active) pal.accent else pal.sub.copy(alpha = 0.7f), size = 8.sp, weight = FontWeight.Bold, family = FontFamily.Monospace)
        }
        Spacer(Modifier.height(5.dp))
        Box(Modifier.width(if (active) 44.dp else 0.dp).height(2.dp).background(if (active) pal.accent else Color.Transparent))
    }
}

@Composable
private fun OrbitLink(state: SoundbarState, pal: OrbitPalette, actions: ProtoActions, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        PText(
            if (state.link == LinkPhase.CONNECTING) "Connecting" else "Out of range",
            color = pal.ink, size = 34.sp, weight = FontWeight.ExtraBold,
        )
        Spacer(Modifier.height(8.dp))
        PText(
            if (state.link == LinkPhase.CONNECTING) "Finding the soundbar on your local network."
            else "The soundbar isn't answering right now.",
            color = pal.sub, size = 13.sp, weight = FontWeight.Medium, textAlign = TextAlign.Center, maxLines = 2,
        )
        Spacer(Modifier.height(20.dp))
        Box(
            modifier = Modifier
                .height(48.dp)
                .clip(CutCornerShape(topStart = 14.dp, bottomEnd = 14.dp))
                .border(1.dp, pal.line, CutCornerShape(topStart = 14.dp, bottomEnd = 14.dp))
                .clickable(enabled = state.link != LinkPhase.CONNECTING) { actions.retry() }
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            PText("RETRY", color = pal.ink, size = 11.sp, weight = FontWeight.Black, family = FontFamily.Monospace, letterSpacing = 1.6.sp)
        }
    }
}
