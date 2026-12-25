package dev.sebastiano.bravissima.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import des.c5inco.torph.compose.TextMorph
import des.c5inco.torph.plugins.odometer
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.protocol.model.SoundbarState
import dev.sebastiano.bravissima.protocol.model.ValueSpec
import dev.sebastiano.bravissima.protocol.model.choiceOrNull
import dev.sebastiano.bravissima.protocol.model.levelOrNull
import dev.sebastiano.bravissima.protocol.model.toggleOnOrNull
import dev.sebastiano.bravissima.ui.FeatureLabels
import dev.sebastiano.bravissima.ui.motion.AppMotion
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun SectionCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val pal = signalColors(SoundbarState())
    ElevatedCardSurface(modifier = modifier) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            if (title.isNotBlank()) {
                SignalSectionLabel(title, pal, modifier = Modifier.padding(bottom = 10.dp).headingSemantics())
            }
            content()
        }
    }
}

@Composable
fun ElevatedCardSurface(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val pal = signalColors(SoundbarState())
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(5.dp))
            .background(pal.panel)
            .border(1.dp, pal.line, RoundedCornerShape(5.dp)),
    ) { content() }
}

/** Shared top-anchored disclosure card used by Technical details and Advanced. */
@Composable
fun DisclosureCard(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    content: @Composable () -> Unit,
) {
    val pal = signalColors(SoundbarState())
    val source = remember { MutableInteractionSource() }
    val bring = remember { BringIntoViewRequester() }
    LaunchedEffect(expanded) {
        if (expanded) {
            delay(80)
            runCatching { bring.bringIntoView() }
        }
    }
    val fast = AppMotion.fastEffects<Float>()
    val fastSize = AppMotion.fastEffects<IntSize>()
    Box(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(5.dp))
            .background(pal.panel).border(1.dp, pal.line, RoundedCornerShape(5.dp)),
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth()
                    .bravissimaFocusRing(source, 5.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .clickable(
                        interactionSource = source,
                        indication = LocalIndication.current,
                        role = Role.Button,
                        onClick = onToggle,
                    )
                    .padding(vertical = 6.dp)
                    .semantics { stateDescription = if (expanded) "Expanded" else "Collapsed" },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    SignalText(title, pal.ink, 16.sp, FontWeight.Medium, maxLines = 2, modifier = Modifier.headingSemantics())
                    if (!summary.isNullOrBlank()) {
                        Spacer(Modifier.height(2.dp))
                        SignalText(summary, pal.sub, 13.sp, FontWeight.Normal, maxLines = 2)
                    }
                }
                Spacer(Modifier.width(12.dp))
                SignalText(if (expanded) "Close" else "Open", pal.ink, 13.sp, FontWeight.Medium, maxLines = 1)
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(expandFrom = Alignment.Top, animationSpec = fastSize) +
                    fadeIn(animationSpec = fast),
                exit = shrinkVertically(shrinkTowards = Alignment.Top, animationSpec = fastSize) +
                    fadeOut(animationSpec = fast),
            ) {
                Column(Modifier.padding(top = 10.dp).bringIntoViewRequester(bring)) { content() }
            }
        }
    }
}

@Composable
fun FeatureToggleRow(
    feature: SoundbarFeature,
    state: SoundbarState,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    showHint: Boolean = true,
    onToggle: (Boolean) -> Unit,
) {
    val snapshot = state.snapshot(feature)
    if (!snapshot.isAvailable) return
    val checked = snapshot.value?.toggleOnOrNull ?: return
    val hint = FeatureLabels.hint(feature)?.takeIf { showHint }
    val source = remember { MutableInteractionSource() }
    val pal = signalColors(state)
    val dimension = MaterialTheme.colorScheme.onSurface
    val latestToggle by rememberUpdatedState(onToggle)
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .bravissimaFocusRing(source, 6.dp)
            .clip(RoundedCornerShape(6.dp))
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                interactionSource = source,
                onValueChange = { next ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    latestToggle(next)
                },
            )
            .clearAndSetSemantics {
                role = Role.Switch
                contentDescription = FeatureLabels.label(feature)
                stateDescription = if (checked) "On" else "Off"
                if (!enabled) disabled()
                onClick(label = FeatureLabels.label(feature)) {
                    if (enabled) latestToggle(!checked)
                    enabled
                }
            }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            SignalText(
                FeatureLabels.label(feature),
                if (enabled) dimension else dimension.copy(alpha = 0.5f),
                16.sp,
                FontWeight.Medium,
                maxLines = 2,
            )
            if (hint != null) {
                Spacer(Modifier.height(2.dp))
                SignalText(
                    hint,
                    pal.sub.copy(alpha = if (enabled) 1f else 0.5f),
                    13.sp,
                    FontWeight.Normal,
                    maxLines = 2,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        BravissimaSwitch(checked = checked, enabled = enabled)
    }
}

/** Constant-label mute key, matching the console key family. */
@Composable
fun MuteToggle(
    muted: Boolean,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pal = signalColors(SoundbarState())
    ConsoleKey(
        label = "MUTE",
        sublabel = if (muted) "ON" else "OFF",
        active = muted,
        enabled = enabled,
        colors = pal,
        modifier = modifier,
        semanticLabel = "Mute soundbar",
    ) { onToggle(!muted) }
}

/** Hold-safe power key used in headers and the quick sheet. */
@Composable
fun PowerActionButton(
    powerOn: Boolean?,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    colors: SignalColors? = null,
) {
    val pal = colors ?: signalColors(SoundbarState())
    val standby = powerOn == false
    HoldPowerKey(
        description = if (standby) "Turn soundbar on" else "Hold to turn soundbar off",
        enabled = enabled,
        standby = standby,
        colors = pal,
        onTrigger = onClick,
        modifier = modifier.widthIn(min = 112.dp),
        label = if (standby) "WAKE" else "HOLD",
    )
}

@Composable
fun FeatureSlider(
    feature: SoundbarFeature,
    state: SoundbarState,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    unit: String = "",
    prominent: Boolean = false,
    expanded: Boolean = false,
    showLabel: Boolean = true,
    muted: Boolean = false,
    headerAction: (@Composable () -> Unit)? = null,
    onSet: (Int) -> Unit,
) {
    val snapshot = state.snapshot(feature)
    if (!snapshot.isAvailable) return
    val spec = feature.spec as? ValueSpec.Level ?: return
    val current = snapshot.value?.levelOrNull ?: spec.min
    val range = remember(spec) { LevelRange(spec.min, spec.max, spec.step) }
    val pendingWrite = feature in state.pendingWrites
    var value by remember(feature) { mutableIntStateOf(current) }
    var dragging by remember(feature) { mutableStateOf(false) }
    var holding by remember(feature) { mutableStateOf(false) }
    var direct by remember(feature) { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(current, dragging, holding, pendingWrite, feature) {
        if (!dragging && !holding && !pendingWrite) value = current
    }
    fun commit(next: Int, roll: Boolean = true) {
        val coerced = range.coerce(next)
        value = coerced
        if (!roll) direct = true
        onSet(coerced)
    }
    fun step(direction: Int) {
        val next = range.stepOnce(value, direction)
        if (next != value) {
            haptic.performHapticFeedback(
                if (next == range.min || next == range.max) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove,
            )
            commit(next, roll = true)
        }
    }
    val label = FeatureLabels.label(feature)
    val cs = MaterialTheme.colorScheme
    val fontScale = LocalDensity.current.fontScale
    val stackedHeader = headerAction != null && fontScale >= 1.5f
    val valueColor = when {
        !enabled -> cs.onSurfaceVariant.copy(alpha = 0.55f)
        muted -> cs.onSurfaceVariant
        else -> cs.onSurface
    }
    val valueStyle = (when {
        expanded -> MaterialTheme.typography.displayMedium
        prominent -> MaterialTheme.typography.displaySmall
        else -> MaterialTheme.typography.titleMedium
    }).copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum")
    val reserveText = if (feature == SoundbarFeature.VOLUME) "100$unit" else "${range.max}$unit"
    val spokenUnit = if (feature == SoundbarFeature.AV_SYNC) " milliseconds" else unit
    val stepSize: Dp = if (expanded) 56.dp else 48.dp
    val trackHeight: Dp = if (expanded) 56.dp else 48.dp

    @Composable
    fun ValueReadout() {
        Box(contentAlignment = Alignment.CenterEnd) {
            Text(
                text = reserveText,
                style = valueStyle,
                modifier = Modifier.alpha(0f).clearAndSetSemantics {},
            )
            TextMorph(
                text = "${value}$unit",
                style = valueStyle,
                color = valueColor,
                duration = AppMotion.textMorphDuration,
                maxLines = 1,
                disabled = dragging || holding || direct,
                plugins = if (feature == SoundbarFeature.VOLUME) {
                    listOf(odometer())
                } else {
                    listOf(
                        des.c5inco.torph.plugins.numbers(),
                        des.c5inco.torph.plugins.groups(),
                        des.c5inco.torph.plugins.fade(),
                    )
                },
                modifier = Modifier,
            )
        }
    }

    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = if (expanded) 8.dp else 6.dp),
        verticalArrangement = Arrangement.spacedBy(if (expanded) 12.dp else 8.dp),
    ) {
        if (stackedHeader) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showLabel) {
                    SignalText(
                        text = label,
                        color = cs.onSurface,
                        size = 16.sp,
                        weight = FontWeight.Medium,
                        maxLines = 2,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                ValueReadout()
            }
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                headerAction()
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showLabel) {
                    SignalText(
                        text = label,
                        color = cs.onSurface,
                        size = if (prominent) 20.sp else 16.sp,
                        weight = FontWeight.Medium,
                        maxLines = 2,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                if (headerAction != null) {
                    headerAction()
                    Spacer(Modifier.width(8.dp))
                }
                ValueReadout()
            }
        }
        FeatureLabels.hint(feature)?.let { hint ->
            Text(
                text = hint,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
                maxLines = 2,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LevelStepButton(
                direction = -1,
                label = "Decrease $label",
                enabled = enabled && value > range.min,
                size = stepSize,
                onStep = { step(-1) },
                onHoldStart = { holding = true; direct = true },
                onHoldEnd = { holding = false; direct = false },
                onFinal = { onSet(value) },
            )
            Spacer(Modifier.width(8.dp))
            LevelSliderTrack(
                value = value,
                range = range,
                enabled = enabled,
                muted = muted,
                label = label,
                spokenUnit = spokenUnit,
                expanded = expanded,
                onPreview = { next, wasDirect ->
                    if (next != value) {
                        haptic.performHapticFeedback(
                            if (next == range.min || next == range.max) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove,
                        )
                    }
                    value = next
                    direct = wasDirect
                },
                onCommit = { next, wasDirect ->
                    dragging = false
                    direct = wasDirect
                    commit(next, roll = !wasDirect)
                },
                onCancel = {
                    dragging = false
                    direct = false
                    value = current
                },
                onDragChange = { isDragging ->
                    dragging = isDragging
                    if (isDragging) direct = true
                },
                modifier = Modifier.weight(1f).height(trackHeight),
            )
            Spacer(Modifier.width(8.dp))
            LevelStepButton(
                direction = 1,
                label = "Increase $label",
                enabled = enabled && value < range.max,
                size = stepSize,
                onStep = { step(1) },
                onHoldStart = { holding = true; direct = true },
                onHoldEnd = { holding = false; direct = false },
                onFinal = { onSet(value) },
            )
        }
    }
}

@Composable
private fun LevelStepButton(
    direction: Int,
    label: String,
    enabled: Boolean,
    size: Dp,
    onStep: () -> Unit,
    onHoldStart: () -> Unit,
    onHoldEnd: () -> Unit,
    onFinal: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val scope = rememberCoroutineScope()
    var pressed by remember { mutableStateOf(false) }
    var repeatJob by remember { mutableStateOf<Job?>(null) }
    val stepNow by rememberUpdatedState(onStep)
    val holdStartNow by rememberUpdatedState(onHoldStart)
    val holdEndNow by rememberUpdatedState(onHoldEnd)
    val finalNow by rememberUpdatedState(onFinal)
    val pal = signalColors(SoundbarState())
    val bg by animateColorAsState(
        targetValue = when {
            pressed -> pal.accent
            else -> pal.panel
        },
        animationSpec = AppMotion.fastEffects(),
        label = "step-button-bg",
    )
    val fg = when {
        !enabled -> cs.onSurfaceVariant.copy(alpha = 0.45f)
        pressed -> pal.onAccent
        else -> pal.ink
    }
    Box(
        modifier = Modifier
            .size(size)
            .bravissimaFocusRing(focused, 6.dp)
            .clip(RoundedCornerShape(if (pressed) 18.dp else 6.dp))
            .background(bg)
            .border(1.dp, pal.line, RoundedCornerShape(if (pressed) 18.dp else 6.dp))
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onPress = {
                        var repeated = false
                        pressed = true
                        val job = scope.launch {
                            delay(400)
                            repeated = true
                            holdStartNow()
                            while (isActive) {
                                stepNow()
                                delay(125)
                            }
                        }
                        repeatJob = job
                        val released = tryAwaitRelease()
                        pressed = false
                        job.cancel()
                        repeatJob = null
                        if (released) {
                            if (repeated) {
                                holdEndNow()
                                finalNow()
                            } else {
                                stepNow()
                            }
                        } else {
                            holdEndNow()
                        }
                    },
                )
            }
            .focusable(enabled = enabled, interactionSource = source)
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && (
                        event.key == Key.Enter || event.key == Key.Spacebar ||
                            event.key == Key.DirectionCenter || event.key == Key.NumPadEnter
                        )
                ) {
                    stepNow()
                    true
                } else {
                    false
                }
            }
            .semantics {
                role = Role.Button
                contentDescription = label
                if (!enabled) disabled()
                onClick {
                    stepNow()
                    true
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        SignalText(
            if (direction > 0) "+" else "−",
            fg,
            if (size >= 56.dp) 26.sp else 22.sp,
            FontWeight.Bold,
            mono = true,
            letterSpacing = 0.sp,
        )
    }
}

@Composable
private fun LevelSliderTrack(
    value: Int,
    range: LevelRange,
    enabled: Boolean,
    muted: Boolean,
    label: String,
    spokenUnit: String,
    expanded: Boolean,
    onPreview: (Int, Boolean) -> Unit,
    onCommit: (Int, Boolean) -> Unit,
    onCancel: () -> Unit,
    onDragChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val currentValue by rememberUpdatedState(value)
    val rangeNow by rememberUpdatedState(range)
    val previewNow by rememberUpdatedState(onPreview)
    val commitNow by rememberUpdatedState(onCommit)
    val cancelNow by rememberUpdatedState(onCancel)
    val dragNow by rememberUpdatedState(onDragChange)
    val fraction = ((value - range.min).toFloat() / (range.max - range.min).toFloat()).coerceIn(0f, 1f)
    val pal = signalColors(SoundbarState())
    val activeColor = when {
        !enabled -> cs.outlineVariant
        muted -> cs.outline
        else -> pal.accent
    }
    val inactiveColor = if (enabled) cs.outline.copy(alpha = 0.35f) else cs.outline.copy(alpha = 0.20f)
    val handleColor = when {
        !enabled -> cs.outline.copy(alpha = 0.35f)
        muted -> cs.outline
        else -> cs.primary
    }
    val steps = if (range.step <= 1) 0 else (((range.max - range.min) / range.step) - 1).coerceAtLeast(0)

    Canvas(
        modifier = modifier
            .pointerInput(enabled, range) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startValue = currentValue
                    val startX = down.position.x
                    val startY = down.position.y
                    var dragging = false
                    var last = startValue
                    val pointerId = down.id
                    var cancelled = false
                    var ended = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: run { cancelled = true; break }
                        if (change.isConsumed) {
                            cancelled = true
                            break
                        }
                        if (!change.pressed) {
                            ended = true
                            break
                        }
                        val dx = change.position.x - startX
                        val dy = change.position.y - startY
                        if (!dragging) {
                            if (abs(dy) > viewConfiguration.touchSlop && abs(dy) >= abs(dx)) {
                                // Parent scroll wins; send nothing and leave the value untouched.
                                cancelled = true
                                break
                            }
                            if (abs(dx) > viewConfiguration.touchSlop && abs(dx) > abs(dy)) {
                                dragging = true
                                dragNow(true)
                                change.consume()
                                val next = rangeNow.dragValue(startValue, dx / size.width.toFloat())
                                if (next != last) {
                                    last = next
                                    previewNow(next, true)
                                }
                            }
                        } else {
                            val next = rangeNow.dragValue(startValue, dx / size.width.toFloat())
                            if (next != last) {
                                last = next
                                previewNow(next, true)
                            }
                            change.consume()
                        }
                    }
                    if (cancelled) {
                        if (dragging) {
                            dragNow(false)
                            cancelNow()
                        }
                    } else if (ended && dragging) {
                        dragNow(false)
                        commitNow(last, true)
                    }
                }
            }
            .focusable(enabled = enabled, interactionSource = source)
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown || !enabled) return@onKeyEvent false
                when (event.key) {
                    Key.DirectionLeft, Key.DirectionDown -> {
                        val next = range.stepOnce(currentValue, -1)
                        if (next != currentValue) commitNow(next, false)
                        true
                    }
                    Key.DirectionRight, Key.DirectionUp -> {
                        val next = range.stepOnce(currentValue, 1)
                        if (next != currentValue) commitNow(next, false)
                        true
                    }
                    Key.MoveHome -> {
                        commitNow(range.coerce(range.min), false)
                        true
                    }
                    Key.MoveEnd -> {
                        commitNow(range.coerce(range.max), false)
                        true
                    }
                    else -> false
                }
            }
            .semantics {
                contentDescription = label
                stateDescription = "$value$spokenUnit"
                progressBarRangeInfo = ProgressBarRangeInfo(value.toFloat(), range.min.toFloat()..range.max.toFloat(), steps)
                if (!enabled) disabled()
                setProgress { target ->
                    if (!enabled) return@setProgress false
                    val next = if (range.step <= 1) {
                        target.toInt()
                    } else {
                        ((target / range.step).toInt() * range.step)
                    }
                    commitNow(range.coerce(next), false)
                    true
                }
                customActions = listOf(
                    CustomAccessibilityAction("Increase $label") {
                        if (!enabled) return@CustomAccessibilityAction false
                        val next = range.stepOnce(value, 1)
                        commitNow(next, false)
                        true
                    },
                    CustomAccessibilityAction("Decrease $label") {
                        if (!enabled) return@CustomAccessibilityAction false
                        val next = range.stepOnce(value, -1)
                        commitNow(next, false)
                        true
                    },
                )
            },
    ) {
        val gap = 6.dp.toPx()
        val trackHeight = 8.dp.toPx()
        val handleWidth = 6.dp.toPx()
        val handleHeight = (size.height - 8.dp.toPx()).coerceAtMost((if (expanded) 42.dp else 34.dp).toPx())
        val inset = handleWidth / 2f + 2.dp.toPx()
        val trackStart = inset
        val trackEnd = size.width - inset
        val trackWidth = (trackEnd - trackStart).coerceAtLeast(1f)
        val y = size.height / 2f
        val x = trackStart + fraction * trackWidth
        val corner = CornerRadius(2.dp.toPx())

        val leftEnd = (x - gap).coerceIn(trackStart, trackEnd)
        if (leftEnd > trackStart) {
            drawRoundRect(
                color = inactiveColor,
                topLeft = Offset(trackStart, y - trackHeight / 2f),
                size = Size(leftEnd - trackStart, trackHeight),
                cornerRadius = corner,
            )
        }
        val rightStart = (x + gap).coerceIn(trackStart, trackEnd)
        if (trackEnd > rightStart) {
            drawRoundRect(
                color = inactiveColor,
                topLeft = Offset(rightStart, y - trackHeight / 2f),
                size = Size(trackEnd - rightStart, trackHeight),
                cornerRadius = corner,
            )
        }
        if (range.min < 0 && range.max > 0) {
            val centerX = trackStart + trackWidth / 2f
            if (x > centerX) {
                val fillEnd = x - gap
                if (fillEnd > centerX) {
                    drawRoundRect(
                        color = activeColor,
                        topLeft = Offset(centerX, y - trackHeight / 2f),
                        size = Size(fillEnd - centerX, trackHeight),
                        cornerRadius = corner,
                    )
                }
            } else if (x < centerX) {
                val fillStart = x + gap
                if (centerX > fillStart) {
                    drawRoundRect(
                        color = activeColor,
                        topLeft = Offset(fillStart, y - trackHeight / 2f),
                        size = Size(centerX - fillStart, trackHeight),
                        cornerRadius = corner,
                    )
                }
            }
            drawLine(
                color = inactiveColor,
                start = Offset(centerX, y - trackHeight * 0.9f),
                end = Offset(centerX, y + trackHeight * 0.9f),
                strokeWidth = 2.dp.toPx(),
            )
        } else if (x - gap > trackStart) {
            drawRoundRect(
                color = activeColor,
                topLeft = Offset(trackStart, y - trackHeight / 2f),
                size = Size((x - gap - trackStart).coerceAtLeast(0f), trackHeight),
                cornerRadius = corner,
            )
        }
        drawRoundRect(
            color = handleColor,
            topLeft = Offset(x - handleWidth / 2f, y - handleHeight / 2f),
            size = Size(handleWidth, handleHeight),
            cornerRadius = CornerRadius(2.dp.toPx()),
        )
        if (focused) {
            val stroke = 3.dp.toPx()
            val ringInset = 2.dp.toPx() + stroke / 2f
            val ringWidth = handleWidth + ringInset * 2f
            val ringHeight = handleHeight + ringInset * 2f
            drawRoundRect(
                color = cs.primary,
                topLeft = Offset(x - ringWidth / 2f, y - ringHeight / 2f),
                size = Size(ringWidth, ringHeight),
                cornerRadius = CornerRadius(ringWidth / 2f),
                style = Stroke(width = stroke),
            )
        }
    }
}

@Composable
fun InfoRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val fontScale = LocalDensity.current.fontScale
    if (fontScale >= 1.5f) {
        Column(
            modifier = modifier.fillMaxWidth().padding(vertical = 6.dp),
        ) {
            SignalText(label.uppercase(), MaterialTheme.colorScheme.onSurfaceVariant, 11.sp, FontWeight.Bold, mono = true, letterSpacing = 1.sp, maxLines = 2)
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        return
    }
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.Top,
    ) {
        SignalText(
            text = label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            size = 15.sp,
            weight = FontWeight.Normal,
            maxLines = 2,
            modifier = Modifier.width(132.dp).alignByBaseline(),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Start,
            modifier = Modifier.weight(1f).alignByBaseline(),
        )
    }
}
