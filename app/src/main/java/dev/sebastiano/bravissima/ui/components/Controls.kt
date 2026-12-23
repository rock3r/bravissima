package dev.sebastiano.bravissima.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.material.icons.rounded.PowerSettingsNew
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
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
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import des.c5inco.torph.compose.TextMorph
import des.c5inco.torph.plugins.odometer
import dev.sebastiano.bravissima.protocol.model.FeatureValue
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
    ElevatedCardSurface(modifier = modifier) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 8.dp).headingSemantics(),
            )
            content()
        }
    }
}

@Composable
fun ElevatedCardSurface(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        content = content,
    )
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
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .bravissimaFocusRing(source, 18.dp)
            .clip(RoundedCornerShape(18.dp))
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                interactionSource = source,
                onValueChange = onToggle,
            )
            .padding(vertical = 6.dp)
            .semantics {
                contentDescription = FeatureLabels.label(feature)
                stateDescription = if (checked) "On" else "Off"
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = FeatureLabels.label(feature),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.55f),
            )
            if (hint != null) {
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.55f),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        BravissimaSwitch(checked = checked, enabled = enabled)
    }
}

/** Constant-label mute toggle shared by Remote, Sound and the Quick Controls sheet. */
@Composable
fun MuteToggle(
    muted: Boolean,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val bg = when {
        !enabled -> cs.surfaceContainerHighest
        muted -> cs.primary
        else -> cs.secondaryContainer
    }
    val fg = when {
        !enabled -> cs.onSurfaceVariant.copy(alpha = 0.55f)
        muted -> cs.onPrimary
        else -> cs.onSecondaryContainer
    }
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .bravissimaFocusRing(source, 24.dp)
            .clip(RoundedCornerShape(50))
            .background(bg)
            .toggleable(
                value = muted,
                enabled = enabled,
                role = Role.Switch,
                interactionSource = source,
                onValueChange = onToggle,
            )
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .semantics { contentDescription = "Mute" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.AutoMirrored.Rounded.VolumeOff, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text("Mute", style = MaterialTheme.typography.labelLarge, color = fg, maxLines = 1)
    }
}

/** One stable top-bar power action: tonal when on, filled primary when in standby. */
@Composable
fun PowerActionButton(
    powerOn: Boolean?,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val standby = powerOn == false
    val label = if (standby) "Turn on" else "Turn off"
    val container = when {
        !enabled -> cs.surfaceContainerHighest
        standby -> cs.primary
        else -> cs.secondaryContainer
    }
    val content = when {
        !enabled -> cs.onSurfaceVariant
        standby -> cs.onPrimary
        else -> cs.onSecondaryContainer
    }
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = source,
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content,
            disabledContainerColor = container,
            disabledContentColor = content,
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .bravissimaFocusRing(source, 24.dp),
    ) {
        Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Box(contentAlignment = Alignment.Center) {
            Text("Turn off", style = MaterialTheme.typography.labelLarge, modifier = Modifier.alpha(0f).clearAndSetSemantics {})
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

@Composable
fun FeatureSlider(
    feature: SoundbarFeature,
    state: SoundbarState,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    unit: String = "",
    prominent: Boolean = false,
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
        if (next != value) commit(next, roll = true)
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
    val valueStyle = (if (prominent) MaterialTheme.typography.displaySmall else MaterialTheme.typography.titleMedium)
        .copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum")
    val reserveText = if (feature == SoundbarFeature.VOLUME) "100$unit" else "${range.max}$unit"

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
        modifier = modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (stackedHeader) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showLabel) {
                    Text(
                        text = label,
                        style = if (prominent) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
                        color = cs.onSurface,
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
                    Text(
                        text = label,
                        style = if (prominent) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
                        color = cs.onSurface,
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
                unit = unit,
                onPreview = { next, wasDirect ->
                    value = next
                    direct = wasDirect
                },
                onCommit = { next, wasDirect ->
                    dragging = false
                    direct = wasDirect
                    commit(next, roll = !wasDirect)
                },
                onDragChange = { isDragging ->
                    dragging = isDragging
                    if (isDragging) direct = true
                },
                modifier = Modifier.weight(1f).height(48.dp),
            )
            Spacer(Modifier.width(8.dp))
            LevelStepButton(
                direction = 1,
                label = "Increase $label",
                enabled = enabled && value < range.max,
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
    val bg by animateColorAsState(
        targetValue = when {
            !enabled -> cs.surfaceContainerHighest
            pressed -> cs.primaryContainer
            else -> cs.secondaryContainer
        },
        animationSpec = AppMotion.fastEffects(),
        label = "step-button-bg",
    )
    val fg = when {
        !enabled -> cs.onSurfaceVariant.copy(alpha = 0.55f)
        pressed -> cs.onPrimaryContainer
        else -> cs.onSecondaryContainer
    }
    Box(
        modifier = Modifier
            .size(48.dp)
            .bravissimaFocusRing(focused, 24.dp)
            .clip(CircleShape)
            .drawBehind { drawRect(bg) }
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
        Icon(
            imageVector = if (direction > 0) Icons.Rounded.Add else Icons.Rounded.Remove,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(22.dp),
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
    unit: String,
    onPreview: (Int, Boolean) -> Unit,
    onCommit: (Int, Boolean) -> Unit,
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
    val dragNow by rememberUpdatedState(onDragChange)
    val fraction = ((value - range.min).toFloat() / (range.max - range.min).toFloat()).coerceIn(0f, 1f)
    val activeColor = when {
        !enabled -> cs.outline.copy(alpha = 0.38f)
        muted -> cs.outline
        else -> cs.primary
    }
    val inactiveColor = if (enabled) cs.outline else cs.outline.copy(alpha = 0.38f)
    val handleColor = when {
        !enabled -> cs.outline.copy(alpha = 0.38f)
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
                    var dragging = false
                    var last = startValue
                    val pointerId = down.id
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (!change.pressed) {
                            if (dragging) {
                                dragNow(false)
                                commitNow(last, true)
                            } else {
                                val fractionAtTap = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                val next = rangeNow.tapStep(startValue, fractionAtTap)
                                if (next != startValue) commitNow(next, false)
                            }
                            break
                        }
                        val dx = change.position.x - startX
                        if (!dragging && abs(dx) > viewConfiguration.touchSlop) {
                            dragging = true
                            dragNow(true)
                        }
                        if (dragging) {
                            val next = rangeNow.dragValue(startValue, dx / size.width.toFloat())
                            if (next != last) {
                                last = next
                                previewNow(next, true)
                            }
                            change.consume()
                        }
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
                stateDescription = "$value$unit"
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
        val trackHeight = 14.dp.toPx()
        val handleWidth = 4.dp.toPx()
        val handleHeight = (size.height - 8.dp.toPx()).coerceAtMost(34.dp.toPx())
        val inset = handleWidth / 2f + 2.dp.toPx()
        val trackStart = inset
        val trackEnd = size.width - inset
        val trackWidth = (trackEnd - trackStart).coerceAtLeast(1f)
        val y = size.height / 2f
        val x = trackStart + fraction * trackWidth
        val corner = CornerRadius(trackHeight / 2f)

        // Left and right segments with an expressive gap around the handle.
        val leftEnd = (x - gap).coerceIn(trackStart, trackEnd)
        if (leftEnd > trackStart) {
            drawRoundRect(
                color = if (fraction == 0f) inactiveColor else inactiveColor,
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
        // Active fill toward the handle; bipolar tracks fill from the centre.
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
            // Centre tick.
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
        // Material 3 Expressive vertical handle.
        drawRoundRect(
            color = handleColor,
            topLeft = Offset(x - handleWidth / 2f, y - handleHeight / 2f),
            size = Size(handleWidth, handleHeight),
            cornerRadius = CornerRadius(handleWidth / 2f),
        )
        if (focused) {
            // 3 dp ring drawn 2 dp outside the handle (stroke is centred on the path).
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
        // Large fonts: stack label/value so long values are never squeezed or truncated.
        Column(
            modifier = modifier.fillMaxWidth().padding(vertical = 6.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        return
    }
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 40.dp).padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
        )
    }
}
