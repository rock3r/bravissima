package dev.sebastiano.bravissima.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.animation.core.animateFloatAsState
import dev.sebastiano.bravissima.ui.motion.AppMotion
import des.c5inco.torph.compose.TextMorph
import des.c5inco.torph.plugins.odometer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.sebastiano.bravissima.protocol.model.FeatureValue
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.protocol.model.SoundbarState
import dev.sebastiano.bravissima.protocol.model.ValueSpec
import dev.sebastiano.bravissima.protocol.model.choiceOrNull
import dev.sebastiano.bravissima.protocol.model.levelOrNull
import dev.sebastiano.bravissima.protocol.model.toggleOnOrNull
import dev.sebastiano.bravissima.ui.FeatureLabels
import kotlin.math.roundToInt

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
                modifier = Modifier.padding(bottom = 8.dp),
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
    onToggle: (Boolean) -> Unit,
) {
    val snapshot = state.snapshot(feature)
    if (!snapshot.isAvailable) return
    val checked = snapshot.value?.toggleOnOrNull ?: return
    val hint = FeatureLabels.hint(feature)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(18.dp))
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onToggle,
            )
            .padding(vertical = 6.dp),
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

@Composable
fun FeatureSlider(
    feature: SoundbarFeature,
    state: SoundbarState,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    unit: String = "",
    prominent: Boolean = false,
    showLabel: Boolean = true,
    headerAction: (@Composable () -> Unit)? = null,
    onSet: (Int) -> Unit,
) {
    val snapshot = state.snapshot(feature)
    if (!snapshot.isAvailable) return
    val spec = feature.spec as? ValueSpec.Level ?: return
    val current = snapshot.value?.levelOrNull ?: spec.min
    val bipolar = spec.min < 0 && spec.max > 0
    val steps = if (spec.max - spec.min <= 15) ((spec.max - spec.min) - 1).coerceAtLeast(0) else 0
    val range = spec.min.toFloat()..spec.max.toFloat()
    val sliderState = rememberSliderState(current.toFloat(), steps, range)
    var dragging by remember(feature) { mutableStateOf(false) }
    val pendingWrite = feature in state.pendingWrites
    LaunchedEffect(current, dragging, pendingWrite) {
        if (!dragging && !pendingWrite) sliderState.value = current.toFloat()
    }
    fun commit(value: Int) {
        val coerced = value.coerceIn(spec.min, spec.max)
        sliderState.value = coerced.toFloat()
        onSet(coerced)
    }
    val label = FeatureLabels.label(feature)
    val cs = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showLabel) {
                Text(
                    text = label,
                    style = if (prominent) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
                    color = cs.onSurface,
                )
            }
            Spacer(Modifier.weight(1f))
            if (headerAction != null) {
                headerAction()
                Spacer(Modifier.width(8.dp))
            }
            // Text motion: digits slide/roll by place value as the level changes, snapping
            // when system animations are disabled (Torph observes reduced motion; drags stay direct).
            TextMorph(
                text = "${sliderState.value.roundToInt()}$unit",
                style = (if (prominent) MaterialTheme.typography.displaySmall else MaterialTheme.typography.titleMedium)
                    .copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                color = cs.onSurface,
                duration = AppMotion.textMorphDuration,
                maxLines = 1,
                disabled = dragging,
                plugins = if (feature == SoundbarFeature.VOLUME) {
                    listOf(odometer())
                } else {
                    listOf(des.c5inco.torph.plugins.numbers(), des.c5inco.torph.plugins.groups(), des.c5inco.torph.plugins.fade())
                },
                modifier = Modifier,
            )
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
            FilledTonalIconButton(
                onClick = { commit(sliderState.value.roundToInt() - spec.step) },
                enabled = enabled && sliderState.value.roundToInt() > spec.min,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "Decrease $label")
            }
            Slider(
                state = sliderState,
                onValueChange = { value ->
                    dragging = true
                    sliderState.value = value
                },
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 6.dp)
                    .semantics {
                        contentDescription = label
                        stateDescription = "${sliderState.value.roundToInt()}$unit"
                        customActions = listOf(
                            androidx.compose.ui.semantics.CustomAccessibilityAction("Increase $label by 1") {
                                commit(sliderState.value.roundToInt() + 1)
                                true
                            },
                            androidx.compose.ui.semantics.CustomAccessibilityAction("Decrease $label by 1") {
                                commit(sliderState.value.roundToInt() - 1)
                                true
                            },
                            androidx.compose.ui.semantics.CustomAccessibilityAction("Increase $label by 5") {
                                commit(sliderState.value.roundToInt() + 5)
                                true
                            },
                            androidx.compose.ui.semantics.CustomAccessibilityAction("Decrease $label by 5") {
                                commit(sliderState.value.roundToInt() - 5)
                                true
                            },
                        )
                    },
                enabled = enabled,
                onValueChangeFinished = {
                    dragging = false
                    commit(sliderState.value.roundToInt())
                },
                track = { st ->
                    val rawFraction = st.coercedValueAsFraction
                    val animatedFraction by animateFloatAsState(
                        targetValue = rawFraction,
                        animationSpec = AppMotion.fastEffects(),
                        label = "level-track-fill",
                    )
                    val fraction = if (st.isDragging) rawFraction else animatedFraction
                    androidx.compose.foundation.Canvas(
                        Modifier.fillMaxWidth().height(24.dp),
                    ) {
                        val trackHeight = 8.dp.toPx()
                        val y = size.height / 2f
                        val radius = androidx.compose.ui.geometry.CornerRadius(trackHeight / 2f)
                        val active = if (enabled) cs.primary else cs.onSurface.copy(alpha = 0.38f)
                        val inactive = if (enabled) cs.outline else cs.outline.copy(alpha = 0.38f)
                        drawRoundRect(
                            color = inactive,
                            topLeft = androidx.compose.ui.geometry.Offset(0f, y - trackHeight / 2f),
                            size = androidx.compose.ui.geometry.Size(size.width, trackHeight),
                            cornerRadius = radius,
                        )
                        if (bipolar) {
                            val center = size.width / 2f
                            val x = size.width * fraction
                            val left = minOf(center, x)
                            val right = maxOf(center, x)
                            drawRoundRect(
                                color = active,
                                topLeft = androidx.compose.ui.geometry.Offset(left, y - trackHeight / 2f),
                                size = androidx.compose.ui.geometry.Size(right - left, trackHeight),
                                cornerRadius = radius,
                            )
                            drawLine(
                                color = inactive,
                                start = androidx.compose.ui.geometry.Offset(center, y - trackHeight),
                                end = androidx.compose.ui.geometry.Offset(center, y + trackHeight),
                                strokeWidth = 2.dp.toPx(),
                            )
                        } else {
                            drawRoundRect(
                                color = active,
                                topLeft = androidx.compose.ui.geometry.Offset(0f, y - trackHeight / 2f),
                                size = androidx.compose.ui.geometry.Size(size.width * fraction, trackHeight),
                                cornerRadius = radius,
                            )
                        }
                    }
                },
            )
            FilledTonalIconButton(
                onClick = { commit(sliderState.value.roundToInt() + spec.step) },
                enabled = enabled && sliderState.value.roundToInt() < spec.max,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Increase $label")
            }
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
