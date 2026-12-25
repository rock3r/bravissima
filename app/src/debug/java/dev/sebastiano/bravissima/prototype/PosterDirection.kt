package dev.sebastiano.bravissima.prototype

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.protocol.model.SoundbarState
import kotlin.math.roundToInt

private data class PosterPalette(
    val bg: Color,
    val ink: Color,
    val sub: Color,
    val accent: Color,
    val line: Color,
    val onAccent: Color,
)

private fun posterPalette(dark: Boolean, standby: Boolean, night: Boolean): PosterPalette {
    if (standby) return PosterPalette(
        bg = Color(0xFF080808),
        ink = Color(0xFFA39B8D),
        sub = Color(0xFF5E584E),
        accent = Color(0xFFB8341F),
        line = Color(0xFF2B2824),
        onAccent = Color(0xFFFFF4E5),
    )
    if (dark) return PosterPalette(
        bg = if (night) Color(0xFF0A0E12) else Color(0xFF0C1218),
        ink = Color(0xFFF2E7D4),
        sub = Color(0xFF8D949D),
        accent = if (night) Color(0xFFC79B64) else Color(0xFFF2A65A),
        line = Color(0xFF2A343D),
        onAccent = Color(0xFF1A1208),
    )
    return PosterPalette(
        bg = if (night) Color(0xFFE7DFCE) else Color(0xFFF3EBDD),
        ink = Color(0xFF1B1713),
        sub = Color(0xFF6E6456),
        accent = if (night) Color(0xFFA65C1F) else Color(0xFFD6381F),
        line = Color(0xFFC9BBA5),
        onAccent = Color(0xFFFFF7EC),
    )
}

@Composable
fun PosterDirection(
    state: SoundbarState,
    dark: Boolean,
    screen: ProtoScreen,
    actions: ProtoActions,
    onScreen: (ProtoScreen) -> Unit,
) {
    val standby = state.isStandby()
    val night = state.nightNow()
    val pal = posterPalette(dark, standby, night)
    SystemBarsEffect(lightIconsBackground = !dark && !standby)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(pal.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        PosterArtwork(state, pal, quiet = screen == ProtoScreen.SOUND, modifier = Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().padding(horizontal = 22.dp)) {
            PosterTop(state, pal)
            if (state.link != LinkPhase.CONNECTED) {
                PosterLink(state, pal, actions, Modifier.weight(1f).fillMaxWidth())
            } else {
                Crossfade(
                    targetState = screen,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    animationSpec = tween(280),
                    label = "poster-screen",
                ) { current ->
                    Box(Modifier.fillMaxSize()) {
                        if (current == ProtoScreen.REMOTE) {
                            PosterRemote(state, pal, actions)
                        } else {
                            PosterSound(state, pal, actions)
                        }
                    }
                }
            }
            PosterNav(screen, pal, onScreen)
        }
    }
}

@Composable
private fun PosterArtwork(state: SoundbarState, pal: PosterPalette, quiet: Boolean = false, modifier: Modifier = Modifier) {
    val standby = state.isStandby()
    val muted = state.isMutedNow()
    val targetRadius = if (standby) 18f else 46f + state.volumeNow() * 0.95f
    val radius by animateFloatAsState(targetValue = targetRadius, animationSpec = tween(260), label = "poster-radius")
    Canvas(modifier) {
        val horizon = size.height * 0.52f
        val cx = size.width * 0.74f
        // Horizon rule — the floor of the listening room.
        drawLine(
            color = pal.line,
            start = Offset(0f, horizon),
            end = Offset(size.width, horizon),
            strokeWidth = 1.dp.toPx(),
        )
        if (standby) {
            drawCircle(color = pal.accent, radius = 4.dp.toPx(), center = Offset(cx, horizon))
            return@Canvas
        }
        val r = radius * density
        val accent = if (muted) pal.sub.copy(alpha = 0.35f) else pal.accent
        val quietFactor = if (quiet) 0.38f else 1f
        // Low sun / lamp rising over the horizon.
        drawArc(
            color = accent.copy(alpha = 0.11f * quietFactor),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(cx - r, horizon - r),
            size = Size(r * 2f, r * 2f),
        )
        // Sound-field arcs: actual gate is the real volume.
        for (i in 1..3) {
            val rr = r * (1f + i * 0.34f)
            val alpha = (0.34f - i * 0.08f) * (if (muted) 0.4f else 1f) * quietFactor
            drawArc(
                color = accent.copy(alpha = alpha),
                startAngle = 196f,
                sweepAngle = 148f,
                useCenter = false,
                topLeft = Offset(cx - rr, horizon - rr),
                size = Size(rr * 2f, rr * 2f),
                style = Stroke(width = (1.4f - i * 0.2f).dp.toPx()),
            )
        }
    }
}

@Composable
private fun PosterTop(state: SoundbarState, pal: PosterPalette) {
    Row(
        modifier = Modifier.fillMaxWidth().height(56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PText("BRAVISSIMA", color = pal.ink, size = 11.sp, weight = FontWeight.Black, letterSpacing = 3.2.sp)
        Spacer(Modifier.weight(1f))
        PText(
            state.deviceLabel().uppercase(),
            color = pal.sub,
            size = 10.sp,
            weight = FontWeight.Bold,
            letterSpacing = 1.6.sp,
            maxLines = 1,
            modifier = Modifier.weight(1f, fill = false),
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun PosterRemote(state: SoundbarState, pal: PosterPalette, actions: ProtoActions) {
    val standby = state.isStandby()
    val muted = state.isMutedNow()
    val enabled = state.link == LinkPhase.CONNECTED && !standby
    val night = state.nightNow()
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            PText("VOLUME", color = pal.sub, size = 10.sp, weight = FontWeight.Bold, letterSpacing = 2.6.sp)
            Spacer(Modifier.weight(1f))
            PText("/ 100", color = pal.sub, size = 10.sp, weight = FontWeight.Bold, letterSpacing = 1.4.sp)
        }
        if (standby) {
            PText(
                "Standby",
                color = pal.ink,
                size = 82.sp,
                weight = FontWeight.Bold,
                family = FontFamily.Serif,
                fontStyle = FontStyle.Italic,
                lineHeight = 78.sp,
            )
            PText(
                "Volume ${state.volumeNow()} saved · Hold power",
                color = pal.sub,
                size = 11.sp,
                weight = FontWeight.Medium,
                letterSpacing = 1.2.sp,
                modifier = Modifier.padding(top = 2.dp),
            )
        } else {
            PText(
                state.volumeNow().toString(),
                color = if (muted) pal.sub else pal.ink,
                size = 172.sp,
                weight = FontWeight.Black,
                family = FontFamily.Serif,
                lineHeight = 156.sp,
                fontFeatureSettings = "tnum",
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).background(if (muted) pal.sub else pal.accent)) {}
                Spacer(Modifier.width(8.dp))
                PText(
                    state.statusHeadline(),
                    color = if (muted) pal.sub else pal.accent,
                    size = 12.sp,
                    weight = FontWeight.Bold,
                    letterSpacing = 1.8.sp,
                )
            }
        }
        Spacer(Modifier.weight(1f))
        if (!standby) {
            PosterRibbon(
                value = state.volumeNow(),
                enabled = enabled,
                pal = pal,
                onCommit = actions::setVolume,
                modifier = Modifier.fillMaxWidth().height(86.dp),
            )
            Spacer(Modifier.height(2.dp))
        }
        PosterInputRow(state.inputNow(), enabled, pal, actions)
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth().height(60.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            PosterKey("MUTE", muted, enabled, pal) { actions.toggle(SoundbarFeature.MUTE) }
            PosterKey("NIGHT", night, enabled, pal) { actions.toggle(SoundbarFeature.NIGHT_MODE) }
            Spacer(Modifier.weight(1f))
            PosterPower(state, pal, actions)
        }
    }
}

@Composable
private fun PosterRibbon(
    value: Int,
    enabled: Boolean,
    pal: PosterPalette,
    onCommit: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var preview by remember { mutableStateOf<Int?>(null) }
    var startValue by remember { mutableIntStateOf(value) }
    var startX by remember { mutableFloatStateOf(0f) }
    var lastHaptic by remember { mutableIntStateOf(value / 5) }
    val haptic = LocalHapticFeedback.current
    val display = preview ?: value
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        PosterStep("−", enabled && value > 0, "Decrease volume by 1", pal) { onCommit((value - 1).coerceIn(0, 100)) }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .semantics {
                    contentDescription = "Volume"
                    stateDescription = "$display of 100"
                    role = Role.Button
                    progressBarRangeInfo = ProgressBarRangeInfo(display.toFloat(), 0f..100f, 99)
                }
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            startValue = value
                            startX = offset.x
                            preview = value
                            lastHaptic = value / 5
                        },
                        onHorizontalDrag = { change, _ ->
                            val width = size.width.toFloat().coerceAtLeast(1f)
                            val delta = ((change.position.x - startX) / width * 100f).roundToInt()
                            val next = (startValue + delta).coerceIn(0, 100)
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
                val y = size.height * 0.54f
                val inset = 18.dp.toPx()
                val usable = size.width - inset * 2
                val x = inset + usable * (display / 100f)
                for (i in 0..10) {
                    val tx = inset + usable * (i / 10f)
                    val major = i % 5 == 0
                    drawLine(
                        color = pal.line,
                        start = Offset(tx, y - if (major) 10.dp.toPx() else 5.dp.toPx()),
                        end = Offset(tx, y + if (major) 10.dp.toPx() else 5.dp.toPx()),
                        strokeWidth = if (major) 1.4.dp.toPx() else 1.dp.toPx(),
                    )
                }
                drawLine(
                    color = pal.line,
                    start = Offset(inset, y),
                    end = Offset(size.width - inset, y),
                    strokeWidth = 2.dp.toPx(),
                )
                if (enabled) {
                    drawLine(
                        color = pal.accent,
                        start = Offset(inset, y),
                        end = Offset(x, y),
                        strokeWidth = 4.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
                val handleColor = if (enabled) pal.accent else pal.sub.copy(alpha = 0.45f)
                drawCircle(color = pal.bg, radius = 19.dp.toPx(), center = Offset(x, y))
                drawCircle(color = handleColor, radius = 17.dp.toPx(), center = Offset(x, y))
                drawCircle(color = pal.bg, radius = 9.dp.toPx(), center = Offset(x, y))
                drawCircle(color = handleColor, radius = 4.dp.toPx(), center = Offset(x, y))
            }
        }
        PosterStep("+", enabled && value < 100, "Increase volume by 1", pal) { onCommit((value + 1).coerceIn(0, 100)) }
    }
}

@Composable
private fun PosterStep(label: String, enabled: Boolean, description: String, pal: PosterPalette, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .semantics { role = Role.Button; contentDescription = description }
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        PText(
            label,
            color = if (enabled) pal.ink else pal.sub.copy(alpha = 0.4f),
            size = 30.sp,
            weight = FontWeight.Normal,
            family = FontFamily.Serif,
        )
    }
}

@Composable
private fun PosterInputRow(input: String, enabled: Boolean, pal: PosterPalette, actions: ProtoActions) {
    Row(
        modifier = Modifier.fillMaxWidth().height(54.dp),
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
                PText(
                    label.uppercase(),
                    color = when {
                        !enabled -> pal.sub.copy(alpha = 0.4f)
                        active -> pal.ink
                        else -> pal.sub
                    },
                    size = if (label.length > 6) 9.sp else 10.sp,
                    weight = if (active) FontWeight.Black else FontWeight.Medium,
                    letterSpacing = if (label.length > 6) 0.8.sp else 1.4.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    Modifier
                        .width(if (active) 32.dp else 14.dp)
                        .height(2.dp)
                        .background(if (active) pal.accent else pal.line.copy(alpha = if (enabled) 1f else 0.4f)),
                )
            }
        }
    }
}

@Composable
private fun PosterKey(label: String, on: Boolean, enabled: Boolean, pal: PosterPalette, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .height(48.dp)
            .semantics {
                role = Role.Button
                contentDescription = label
                stateDescription = if (on) "On" else "Off"
            }
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(9.dp)
                .background(if (on) pal.accent else Color.Transparent)
                .border(1.dp, if (enabled) pal.ink else pal.sub.copy(alpha = 0.4f)),
        )
        Spacer(Modifier.width(7.dp))
        Column {
            PText(label, color = if (enabled) pal.ink else pal.sub.copy(alpha = 0.4f), size = 12.sp, weight = FontWeight.Bold, letterSpacing = 1.4.sp)
            PText(if (on) "ON" else "OFF", color = if (on && enabled) pal.accent else pal.sub.copy(alpha = if (enabled) 1f else 0.4f), size = 8.sp, weight = FontWeight.Bold, letterSpacing = 1.sp)
        }
    }
}

@Composable
private fun PosterPower(state: SoundbarState, pal: PosterPalette, actions: ProtoActions) {
    val standby = state.isStandby()
    HoldPower(
        description = if (standby) "Hold to turn soundbar on" else "Hold to turn soundbar off",
        enabled = state.link == LinkPhase.CONNECTED,
        onTrigger = actions::togglePower,
        modifier = Modifier.width(92.dp).height(48.dp),
    ) { progress ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (progress > 0f) pal.accent.copy(alpha = 0.22f + progress * 0.5f) else Color.Transparent)
                .border(1.dp, pal.line),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                PText("POWER", color = pal.ink, size = 11.sp, weight = FontWeight.Bold, letterSpacing = 1.5.sp)
                PText(if (standby) "HOLD TO WAKE" else "HOLD TO OFF", color = if (standby) pal.accent else pal.sub, size = 6.5.sp, weight = FontWeight.Bold, letterSpacing = 0.6.sp)
            }
        }
    }
}

@Composable
private fun PosterNav(screen: ProtoScreen, pal: PosterPalette, onScreen: (ProtoScreen) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().height(62.dp).padding(bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PosterNavItem("01", "Listen", screen == ProtoScreen.REMOTE, pal, Modifier.weight(1f)) { onScreen(ProtoScreen.REMOTE) }
        PosterNavItem("02", "Sound", screen == ProtoScreen.SOUND, pal, Modifier.weight(1f)) { onScreen(ProtoScreen.SOUND) }
    }
}

@Composable
private fun PosterNavItem(number: String, label: String, active: Boolean, pal: PosterPalette, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .semantics {
                role = Role.Tab
                contentDescription = label
                stateDescription = if (active) "Selected" else "Not selected"
            }
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            PText("$number ", color = if (active) pal.accent else pal.sub, size = 9.sp, weight = FontWeight.Bold, letterSpacing = 1.2.sp, modifier = Modifier.padding(bottom = 4.dp))
            PText(
                label,
                color = if (active) pal.ink else pal.sub,
                size = 23.sp,
                weight = if (active) FontWeight.Bold else FontWeight.Normal,
                family = FontFamily.Serif,
                fontStyle = FontStyle.Italic,
                lineHeight = 26.sp,
            )
        }
        Spacer(Modifier.height(2.dp))
        Box(Modifier.width(if (active) 44.dp else 18.dp).height(2.dp).background(if (active) pal.accent else pal.line))
    }
}

@Composable
private fun PosterSound(state: SoundbarState, pal: PosterPalette, actions: ProtoActions) {
    val standby = state.isStandby()
    val enabled = state.link == LinkPhase.CONNECTED && !standby
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            PText("Sound", color = pal.ink, size = 68.sp, weight = FontWeight.Bold, family = FontFamily.Serif, fontStyle = FontStyle.Italic, lineHeight = 66.sp)
            Spacer(Modifier.weight(1f))
            PText("EDIT / 02", color = pal.sub, size = 9.sp, weight = FontWeight.Bold, letterSpacing = 1.5.sp, modifier = Modifier.padding(bottom = 10.dp))
        }
        Spacer(Modifier.height(6.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(pal.line))
        PosterToggleRow("Sound field", state.soundFieldNow(), enabled, pal) { actions.toggle(SoundbarFeature.SOUND_FIELD) }
        PosterToggleRow("Night mode", state.nightNow(), enabled, pal) { actions.toggle(SoundbarFeature.NIGHT_MODE) }
        PosterToggleRow("Voice enhancer", state.voiceEnhancerNow(), enabled, pal) { actions.toggle(SoundbarFeature.VOICE_ENHANCER) }
        PosterToggleRow("Auto volume", state.autoVolumeNow(), enabled, pal) { actions.toggle(SoundbarFeature.AUTO_VOLUME) }
        Spacer(Modifier.height(12.dp))
        PText("LEVELS", color = pal.sub, size = 10.sp, weight = FontWeight.Bold, letterSpacing = 2.4.sp, modifier = Modifier.padding(bottom = 4.dp))
        PosterLevelRow("Bass", state.bassNow(), -10, 10, 1, enabled, pal) { actions.setLevel(SoundbarFeature.BASS, it) }
        PosterLevelRow("Rear speaker", state.rearNow(), -10, 10, 1, enabled, pal) { actions.setLevel(SoundbarFeature.REAR_VOLUME, it) }
        PosterLevelRow("A/V sync", state.avSyncNow(), 0, 300, 10, enabled, pal) { actions.setLevel(SoundbarFeature.AV_SYNC, it) }
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun PosterToggleRow(label: String, on: Boolean, enabled: Boolean, pal: PosterPalette, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().height(62.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PText(
            label,
            color = if (enabled) pal.ink else pal.sub.copy(alpha = 0.5f),
            size = 21.sp,
            weight = FontWeight.Medium,
            family = FontFamily.Serif,
            modifier = Modifier.weight(1f),
        )
        Row(
            modifier = Modifier
                .height(48.dp)
                .semantics {
                    role = Role.Button
                    contentDescription = label
                    stateDescription = if (on) "On" else "Off"
                }
                .clickable(enabled = enabled, onClick = onClick)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PText(
                if (on) "On" else "Off",
                color = when {
                    !enabled -> pal.sub.copy(alpha = 0.4f)
                    on -> pal.accent
                    else -> pal.ink
                },
                size = 23.sp,
                weight = FontWeight.Bold,
                family = FontFamily.Serif,
                fontStyle = if (on) FontStyle.Italic else FontStyle.Normal,
            )
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier
                    .size(18.dp)
                    .background(if (on && enabled) pal.accent else Color.Transparent)
                    .border(1.dp, if (enabled) pal.ink else pal.sub.copy(alpha = 0.4f)),
            )
        }
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(pal.line.copy(alpha = 0.7f)))
}

@Composable
private fun PosterLevelRow(
    label: String,
    value: Int,
    min: Int,
    max: Int,
    step: Int,
    enabled: Boolean,
    pal: PosterPalette,
    onChange: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().height(62.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PText(
            label,
            color = if (enabled) pal.ink else pal.sub.copy(alpha = 0.5f),
            size = 20.sp,
            weight = FontWeight.Medium,
            family = FontFamily.Serif,
            modifier = Modifier.weight(1f),
        )
        PText(
            if (value > 0 && max <= 100) "+$value" else value.toString(),
            color = if (enabled) pal.ink else pal.sub.copy(alpha = 0.4f),
            size = 24.sp,
            weight = FontWeight.Bold,
            family = FontFamily.Serif,
            fontFeatureSettings = "tnum",
            modifier = Modifier.width(68.dp),
            textAlign = TextAlign.End,
        )
        Spacer(Modifier.width(8.dp))
        PosterSmallStep("−", enabled && value > min, "Decrease $label", pal) { onChange((value - step).coerceIn(min, max)) }
        PosterSmallStep("+", enabled && value < max, "Increase $label", pal) { onChange((value + step).coerceIn(min, max)) }
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(pal.line.copy(alpha = 0.7f)))
}

@Composable
private fun PosterSmallStep(label: String, enabled: Boolean, description: String, pal: PosterPalette, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .semantics { role = Role.Button; contentDescription = description }
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        PText(label, color = if (enabled) pal.ink else pal.sub.copy(alpha = 0.35f), size = 25.sp, weight = FontWeight.Normal, family = FontFamily.Serif)
    }
}

@Composable
private fun PosterLink(state: SoundbarState, pal: PosterPalette, actions: ProtoActions, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
    ) {
        PText(
            if (state.link == LinkPhase.CONNECTING) "Tuning in…" else "Out of reach",
            color = pal.ink, size = 76.sp, weight = FontWeight.Bold, family = FontFamily.Serif, fontStyle = FontStyle.Italic, lineHeight = 74.sp, maxLines = 2,
        )
        Spacer(Modifier.height(8.dp))
        PText(
            if (state.link == LinkPhase.CONNECTING) "Finding the soundbar on your local network."
            else "The soundbar isn't answering. Check power and network.",
            color = pal.sub, size = 13.sp, weight = FontWeight.Medium, maxLines = 3,
        )
        Spacer(Modifier.height(18.dp))
        Box(
            modifier = Modifier
                .height(48.dp)
                .border(1.dp, pal.ink)
                .clickable(enabled = state.link != LinkPhase.CONNECTING) { actions.retry() }
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            PText("TRY AGAIN", color = pal.ink, size = 11.sp, weight = FontWeight.Bold, letterSpacing = 1.6.sp)
        }
    }
}
