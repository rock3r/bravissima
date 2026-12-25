package dev.sebastiano.bravissima.prototype

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.protocol.model.SoundbarState
import kotlin.math.roundToInt

private data class SignalPalette(
    val bg: Color,
    val panel: Color,
    val ink: Color,
    val sub: Color,
    val line: Color,
    val accent: Color,
    val onAccent: Color,
)

private fun signalPalette(dark: Boolean, standby: Boolean, night: Boolean): SignalPalette {
    if (standby) {
        return SignalPalette(
            bg = Color(0xFF0A0C0A),
            panel = Color(0xFF151815),
            ink = Color(0xFF8F9189),
            sub = Color(0xFF62665E),
            line = Color(0xFF2B2F2A),
            accent = Color(0xFFFF4D00),
            onAccent = Color(0xFF0A0C0A),
        )
    }
    return if (dark) {
        SignalPalette(
            bg = Color(0xFF0B0D0B),
            panel = Color(0xFF171A17),
            ink = Color(0xFFF0EBDC),
            sub = Color(0xFF9B9D8F),
            line = Color(0xFF343930),
            accent = if (night) Color(0xFFE09A2B) else Color(0xFFFFB000),
            onAccent = Color(0xFF131108),
        )
    } else {
        SignalPalette(
            bg = Color(0xFFDCDCD5),
            panel = Color(0xFFCBCBC2),
            ink = Color(0xFF121511),
            sub = Color(0xFF60645A),
            line = Color(0xFFAEADA3),
            accent = if (night) Color(0xFFB54A12) else Color(0xFFFF4D00),
            onAccent = Color(0xFF101109),
        )
    }
}

@Composable
fun SignalDirection(
    state: SoundbarState,
    dark: Boolean,
    screen: ProtoScreen,
    actions: ProtoActions,
    onScreen: (ProtoScreen) -> Unit,
) {
    val standby = state.isStandby()
    val night = state.nightNow()
    val pal = signalPalette(dark, standby, night)
    SystemBarsEffect(lightIconsBackground = !dark && !standby)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(pal.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        SignalTopBar(state, pal, actions)
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                state.link != LinkPhase.CONNECTED -> SignalLinkBanner(state, pal, actions)
                screen == ProtoScreen.REMOTE -> SignalRemote(state, pal, actions)
                else -> SignalSound(state, pal, actions)
            }
        }
        SignalBank(screen, pal, onScreen)
    }
}

@Composable
private fun SignalTopBar(state: SoundbarState, pal: SignalPalette, actions: ProtoActions) {
    val standby = state.isStandby()
    Row(
        modifier = Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(9.dp).background(if (standby) pal.sub else pal.accent)) {}
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            PText(
                "BRAVISSIMA",
                color = pal.ink,
                size = 14.sp,
                weight = FontWeight.Black,
                letterSpacing = 2.6.sp,
                fontFeatureSettings = "tnum",
            )
            PText(
                state.deviceLabel().uppercase(),
                color = pal.sub,
                size = 9.sp,
                weight = FontWeight.Bold,
                family = FontFamily.Monospace,
                letterSpacing = 1.1.sp,
            )
        }
        HoldPower(
            description = if (standby) "Hold to turn soundbar on" else "Hold to turn soundbar off",
            enabled = state.link == LinkPhase.CONNECTED,
            onTrigger = actions::togglePower,
            modifier = Modifier.width(88.dp).height(48.dp),
        ) { progress ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(1.dp, pal.line)
                    .background(
                        if (progress > 0f) pal.accent.copy(alpha = 0.18f + progress * 0.5f) else pal.panel,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    PText("POWER", color = pal.ink, size = 10.sp, weight = FontWeight.Bold, family = FontFamily.Monospace, letterSpacing = 1.1.sp)
                    PText(
                        if (standby) "HOLD" else "HOLD OFF",
                        color = if (standby) pal.accent else pal.sub,
                        size = 7.sp,
                        weight = FontWeight.Bold,
                        family = FontFamily.Monospace,
                    )
                }
            }
        }
    }
}

@Composable
private fun SignalRemote(state: SoundbarState, pal: SignalPalette, actions: ProtoActions) {
    val standby = state.isStandby()
    val muted = state.isMutedNow()
    val volume = state.volumeNow()
    val input = state.inputNow()
    val night = state.nightNow()
    val enabled = state.link == LinkPhase.CONNECTED && !standby
    Row(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(start = 18.dp, end = 10.dp, top = 6.dp, bottom = 8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PText("MASTER VOLUME", color = pal.sub, size = 10.sp, weight = FontWeight.Bold, family = FontFamily.Monospace, letterSpacing = 1.5.sp)
                Spacer(Modifier.weight(1f))
                PText("0—100", color = pal.sub, size = 9.sp, weight = FontWeight.Bold, family = FontFamily.Monospace)
            }
            PText(
                text = volume.toString(),
                color = if (standby) pal.ink.copy(alpha = 0.5f) else pal.ink,
                size = 108.sp,
                weight = FontWeight.Bold,
                family = FontFamily.Monospace,
                lineHeight = 106.sp,
                fontFeatureSettings = "tnum",
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(if (standby) pal.sub else if (muted) pal.sub else pal.accent),
                ) {}
                Spacer(Modifier.width(8.dp))
                PText(
                    if (standby) "STANDBY / SAVED LEVEL" else state.statusHeadline(),
                    color = if (standby || muted) pal.sub else pal.accent,
                    size = 11.sp,
                    weight = FontWeight.Bold,
                    family = FontFamily.Monospace,
                    letterSpacing = 1.2.sp,
                )
            }
            Spacer(Modifier.weight(1f))
            PText("INPUT", color = pal.sub, size = 10.sp, weight = FontWeight.Bold, family = FontFamily.Monospace, letterSpacing = 1.5.sp)
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SignalKey("TV", input == "tv", enabled, pal, Modifier.weight(1f)) { actions.setInput("tv") }
                    SignalKey("HDMI", input == "hdmi1", enabled, pal, Modifier.weight(1f)) { actions.setInput("hdmi1") }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SignalKey("SPOTIFY", input == "spotify", enabled, pal, Modifier.weight(1f)) { actions.setInput("spotify") }
                    SignalKey("BLUETOOTH", input == "bluetooth", enabled, pal, Modifier.weight(1f)) { actions.setInput("bluetooth") }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SignalKey(
                    label = "MUTE",
                    active = muted,
                    enabled = enabled,
                    pal = pal,
                    modifier = Modifier.weight(1f).height(62.dp),
                    sublabel = if (muted) "ON" else "OFF",
                ) { actions.toggle(SoundbarFeature.MUTE) }
                SignalKey(
                    label = "NIGHT",
                    active = night,
                    enabled = enabled,
                    pal = pal,
                    modifier = Modifier.weight(1f).height(62.dp),
                    sublabel = if (night) "ON" else "OFF",
                ) { actions.toggle(SoundbarFeature.NIGHT_MODE) }
            }
        }
        Box(Modifier.width(1.dp).fillMaxHeight().background(pal.line))
        Column(
            modifier = Modifier.width(126.dp).fillMaxHeight().padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PText("FADER ±1", color = pal.sub, size = 9.sp, weight = FontWeight.Bold, family = FontFamily.Monospace, letterSpacing = 1.4.sp)
            SignalFader(
                value = volume,
                enabled = enabled,
                pal = pal,
                onCommit = actions::setVolume,
                modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 8.dp),
            )
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SignalStepKey("−", enabled && volume > 0, pal, Modifier.weight(1f).height(48.dp)) {
                    actions.setVolume((volume - 1).coerceIn(0, 100))
                }
                SignalStepKey("+", enabled && volume < 100, pal, Modifier.weight(1f).height(48.dp)) {
                    actions.setVolume((volume + 1).coerceIn(0, 100))
                }
            }
        }
    }
}

@Composable
private fun SignalKey(
    label: String,
    active: Boolean,
    enabled: Boolean,
    pal: SignalPalette,
    modifier: Modifier = Modifier,
    sublabel: String? = null,
    onClick: () -> Unit,
) {
    val bg = when {
        active -> pal.accent
        else -> pal.panel
    }
    val fg = when {
        !enabled -> pal.sub.copy(alpha = 0.55f)
        active -> pal.onAccent
        else -> pal.ink
    }
    Box(
        modifier = modifier
            .height(52.dp)
            .background(bg)
            .border(1.dp, if (enabled) pal.line else pal.line.copy(alpha = 0.55f))
            .semantics {
                role = Role.Button
                contentDescription = if (sublabel != null) "$label, ${if (active) "on" else "off"}" else label
                stateDescription = if (active) "Selected" else "Not selected"
            }
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            PText(label, color = fg, size = 11.sp, weight = FontWeight.Bold, family = FontFamily.Monospace, letterSpacing = 1.0.sp)
            if (sublabel != null) {
                PText(sublabel, color = fg.copy(alpha = 0.75f), size = 8.sp, weight = FontWeight.Bold, family = FontFamily.Monospace, letterSpacing = 0.8.sp)
            }
        }
    }
}

@Composable
private fun SignalFader(
    value: Int,
    enabled: Boolean,
    pal: SignalPalette,
    onCommit: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var preview by remember { mutableStateOf<Int?>(null) }
    var startValue by remember { mutableIntStateOf(value) }
    var startY by remember { mutableFloatStateOf(0f) }
    var lastHapticStep by remember { mutableIntStateOf(value / 5) }
    val haptic = LocalHapticFeedback.current
    val display = preview ?: value
    Box(
        modifier = modifier
            .semantics {
                contentDescription = "Volume fader"
                stateDescription = "$display of 100"
                progressBarRangeInfo = ProgressBarRangeInfo(display.toFloat(), 0f..100f, 99)
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectVerticalDragGestures(
                    onDragStart = { offset ->
                        startValue = value
                        startY = offset.y
                        preview = value
                        lastHapticStep = value / 5
                    },
                    onVerticalDrag = { change, _ ->
                        val height = size.height.toFloat().coerceAtLeast(1f)
                        val delta = (startY - change.position.y) / height * 100f
                        val next = (startValue + delta.roundToInt()).coerceIn(0, 100)
                        if (preview != next) {
                            preview = next
                            val step = next / 5
                            if (step != lastHapticStep) {
                                lastHapticStep = step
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
            val density = this.density
            val pad = 18.dp.toPx()
            val railX = size.width * 0.58f
            val top = pad
            val bottom = size.height - pad
            val activeColor = if (enabled) pal.accent else pal.sub.copy(alpha = 0.4f)
            val dimColor = pal.line
            val yFor = { v: Int -> bottom - (v / 100f) * (bottom - top) }
            // Tick scale: every 5, longer every 10.
            for (i in 0..20) {
                val y = yFor(i * 5)
                val major = i % 2 == 0
                val tickStart = if (major) 4.dp.toPx() else 11.dp.toPx()
                drawLine(
                    color = if (i <= display / 5 && enabled) activeColor.copy(alpha = 0.8f) else dimColor,
                    start = Offset(tickStart, y),
                    end = Offset(railX - 16.dp.toPx(), y),
                    strokeWidth = if (major) 1.6.dp.toPx() else 1.dp.toPx(),
                )
            }
            // Rail
            drawLine(
                color = dimColor,
                start = Offset(railX, top),
                end = Offset(railX, bottom),
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Butt,
            )
            val knobY = yFor(display)
            drawLine(
                color = activeColor,
                start = Offset(railX, bottom),
                end = Offset(railX, knobY),
                strokeWidth = 8.dp.toPx(),
                cap = StrokeCap.Butt,
            )
            // Knob: wide physical bar with two grip lines.
            val knobW = 56.dp.toPx()
            val knobH = 24.dp.toPx()
            drawRoundRect(
                color = if (enabled) pal.ink else pal.sub.copy(alpha = 0.55f),
                topLeft = Offset(railX - knobW / 2f, knobY - knobH / 2f),
                size = Size(knobW, knobH),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            )
            if (enabled) {
                drawLine(
                    color = pal.bg,
                    start = Offset(railX - 8.dp.toPx(), knobY),
                    end = Offset(railX - 8.dp.toPx(), knobY),
                    strokeWidth = 2.dp.toPx(),
                )
            }
            drawRoundRect(
                color = if (preview != null) pal.accent else pal.bg,
                topLeft = Offset(railX - knobW / 2f, knobY - knobH / 2f),
                size = Size(knobW, knobH),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                style = Stroke(width = 2.dp.toPx()),
            )
            drawLine(
                color = if (enabled) pal.bg else pal.bg.copy(alpha = 0.4f),
                start = Offset(railX - 10.dp.toPx(), knobY - 4.dp.toPx()),
                end = Offset(railX + 10.dp.toPx(), knobY - 4.dp.toPx()),
                strokeWidth = 1.5.dp.toPx(),
            )
            drawLine(
                color = if (enabled) pal.bg else pal.bg.copy(alpha = 0.4f),
                start = Offset(railX - 10.dp.toPx(), knobY + 4.dp.toPx()),
                end = Offset(railX + 10.dp.toPx(), knobY + 4.dp.toPx()),
                strokeWidth = 1.5.dp.toPx(),
            )
        }
    }
}

@Composable
private fun SignalSound(state: SoundbarState, pal: SignalPalette, actions: ProtoActions) {
    val standby = state.isStandby()
    val enabled = state.link == LinkPhase.CONNECTED && !standby
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 6.dp),
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            PText("TUNE", color = pal.ink, size = 44.sp, weight = FontWeight.Bold, family = FontFamily.Monospace, letterSpacing = 1.5.sp)
            Spacer(Modifier.weight(1f))
            PText("CH 02 / SOUND", color = pal.sub, size = 10.sp, weight = FontWeight.Bold, family = FontFamily.Monospace, letterSpacing = 1.2.sp, modifier = Modifier.padding(bottom = 8.dp))
        }
        Spacer(Modifier.height(10.dp))
        SignalSectionLabel("01 / DECODE", pal)
        SignalToggleRow("Sound field", state.soundFieldNow(), enabled, pal) { actions.toggle(SoundbarFeature.SOUND_FIELD) }
        SignalToggleRow("Night mode", state.nightNow(), enabled, pal) { actions.toggle(SoundbarFeature.NIGHT_MODE) }
        SignalToggleRow("Voice enhancer", state.voiceEnhancerNow(), enabled, pal) { actions.toggle(SoundbarFeature.VOICE_ENHANCER) }
        SignalToggleRow("Auto volume", state.autoVolumeNow(), enabled, pal) { actions.toggle(SoundbarFeature.AUTO_VOLUME) }
        Spacer(Modifier.height(16.dp))
        SignalSectionLabel("02 / TRIM", pal)
        SignalTrimRow("Bass", state.bassNow(), -10, 10, 1, enabled, pal) { actions.setLevel(SoundbarFeature.BASS, it) }
        SignalTrimRow("Rear speaker", state.rearNow(), -10, 10, 1, enabled, pal) { actions.setLevel(SoundbarFeature.REAR_VOLUME, it) }
        SignalTrimRow("A/V sync", state.avSyncNow(), 0, 300, 10, enabled, pal) { actions.setLevel(SoundbarFeature.AV_SYNC, it) }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun SignalSectionLabel(text: String, pal: SignalPalette) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        PText(text, color = pal.sub, size = 10.sp, weight = FontWeight.Bold, family = FontFamily.Monospace, letterSpacing = 1.5.sp)
        Spacer(Modifier.width(10.dp))
        Box(Modifier.height(1.dp).weight(1f).background(pal.line))
    }
}

@Composable
private fun SignalToggleRow(label: String, on: Boolean, enabled: Boolean, pal: SignalPalette, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().height(64.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PText(label, color = if (enabled) pal.ink else pal.sub.copy(alpha = 0.6f), size = 18.sp, weight = FontWeight.Medium, modifier = Modifier.weight(1f))
        Box(
            modifier = Modifier
                .width(112.dp)
                .height(48.dp)
                .background(if (on) pal.accent else pal.panel)
                .border(1.dp, pal.line)
                .semantics {
                    role = Role.Button
                    contentDescription = label
                    stateDescription = if (on) "On" else "Off"
                }
                .clickable(enabled = enabled, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(7.dp).background(if (on) pal.onAccent else pal.sub.copy(alpha = 0.6f)))
                Spacer(Modifier.width(8.dp))
                PText(if (on) "ON" else "OFF", color = if (on) pal.onAccent else pal.sub, size = 11.sp, weight = FontWeight.Bold, family = FontFamily.Monospace, letterSpacing = 1.2.sp)
            }
        }
    }
}

@Composable
private fun SignalTrimRow(
    label: String,
    value: Int,
    min: Int,
    max: Int,
    step: Int,
    enabled: Boolean,
    pal: SignalPalette,
    onChange: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().height(64.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            PText(label, color = if (enabled) pal.ink else pal.sub.copy(alpha = 0.6f), size = 18.sp, weight = FontWeight.Medium)
            PText(
                when {
                    max > 100 -> "$min—$max ms"
                    else -> "$min…+$max"
                },
                color = pal.sub, size = 9.sp, weight = FontWeight.Bold, family = FontFamily.Monospace,
            )
        }
        PText(
            text = if (value > 0 && max <= 100) "+$value" else value.toString(),
            color = if (enabled) pal.ink else pal.sub.copy(alpha = 0.6f),
            size = 22.sp,
            weight = FontWeight.Bold,
            family = FontFamily.Monospace,
            fontFeatureSettings = "tnum",
            modifier = Modifier.width(58.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.End,
        )
        Spacer(Modifier.width(8.dp))
        SignalStepKey("−", enabled && value > min, pal) { onChange((value - step).coerceIn(min, max)) }
        Spacer(Modifier.width(4.dp))
        SignalStepKey("+", enabled && value < max, pal) { onChange((value + step).coerceIn(min, max)) }
    }
}

@Composable
private fun SignalStepKey(label: String, enabled: Boolean, pal: SignalPalette, modifier: Modifier = Modifier.size(48.dp), onClick: () -> Unit) {
    Box(
        modifier = modifier
            .background(pal.panel)
            .border(1.dp, pal.line)
            .semantics { role = Role.Button; contentDescription = if (label == "+") "Increase" else "Decrease" }
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        PText(label, color = if (enabled) pal.ink else pal.sub.copy(alpha = 0.45f), size = 22.sp, weight = FontWeight.Bold, family = FontFamily.Monospace)
    }
}

@Composable
private fun SignalBank(screen: ProtoScreen, pal: SignalPalette, onScreen: (ProtoScreen) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .background(pal.panel)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SignalBankKey("LISTEN", "REMOTE", screen == ProtoScreen.REMOTE, pal, Modifier.weight(1f)) { onScreen(ProtoScreen.REMOTE) }
        SignalBankKey("TUNE", "SOUND", screen == ProtoScreen.SOUND, pal, Modifier.weight(1f)) { onScreen(ProtoScreen.SOUND) }
    }
}

@Composable
private fun SignalBankKey(label: String, sub: String, active: Boolean, pal: SignalPalette, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier = modifier
            .fillMaxHeight()
            .background(if (active) pal.ink else Color.Transparent)
            .border(1.dp, if (active) pal.ink else pal.line)
            .semantics { role = Role.Tab; contentDescription = label; stateDescription = if (active) "Selected" else "Not selected" }
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PText(label, color = if (active) pal.bg else pal.ink, size = 13.sp, weight = FontWeight.Black, family = FontFamily.Monospace, letterSpacing = 1.6.sp)
        Spacer(Modifier.weight(1f))
        PText(sub, color = if (active) pal.bg.copy(alpha = 0.6f) else pal.sub, size = 8.sp, weight = FontWeight.Bold, family = FontFamily.Monospace, letterSpacing = 1.sp)
    }
}

@Composable
private fun SignalLinkBanner(state: SoundbarState, pal: SignalPalette, actions: ProtoActions) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        PText(
            if (state.link == LinkPhase.CONNECTING) "TUNING IN…" else "NO SIGNAL",
            color = pal.ink, size = 42.sp, weight = FontWeight.Bold, family = FontFamily.Monospace, letterSpacing = 1.sp,
        )
        Spacer(Modifier.height(8.dp))
        PText(
            if (state.link == LinkPhase.CONNECTING) "Acquiring the soundbar on the local network."
            else "The soundbar is out of reach. Check its power and network.",
            color = pal.sub, size = 13.sp, weight = FontWeight.Medium,
            maxLines = 3,
        )
        Spacer(Modifier.height(18.dp))
        SignalKey("RETRY", active = false, enabled = state.link != LinkPhase.CONNECTING, pal = pal, modifier = Modifier.width(140.dp)) { actions.retry() }
    }
}
