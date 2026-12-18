package dev.sebastiano.bravissima.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalDensity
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
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = FeatureLabels.label(feature),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (hint != null) {
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
fun FeatureSlider(
    feature: SoundbarFeature,
    state: SoundbarState,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    unit: String = "",
    onSet: (Int) -> Unit,
) {
    val snapshot = state.snapshot(feature)
    if (!snapshot.isAvailable) return
    val spec = feature.spec as? ValueSpec.Level ?: return
    val current = snapshot.value?.levelOrNull ?: spec.min
    var dragging by remember(feature) { mutableStateOf(false) }
    var local by remember(feature) { mutableFloatStateOf(current.toFloat()) }
    LaunchedEffect(current, dragging) {
        if (!dragging) local = current.toFloat()
    }
    fun commit(value: Int) {
        val coerced = value.coerceIn(spec.min, spec.max)
        local = coerced.toFloat()
        onSet(coerced)
    }
    val label = FeatureLabels.label(feature)
    Column(modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "${local.roundToInt()}$unit",
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
            )
        }
        FeatureLabels.hint(feature)?.let { hint ->
            Text(
                text = hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = { commit(local.roundToInt() - spec.step) },
                enabled = enabled && local.roundToInt() > spec.min,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "Decrease $label")
            }
            Slider(
                value = local,
                onValueChange = {
                    dragging = true
                    local = it
                },
                onValueChangeFinished = {
                    dragging = false
                    commit(local.roundToInt())
                },
                valueRange = spec.min.toFloat()..spec.max.toFloat(),
                // Clean track for wide numeric ranges; ticks only where few discrete stops exist.
                steps = if (spec.max - spec.min <= 15) ((spec.max - spec.min) - 1).coerceAtLeast(0) else 0,
                enabled = enabled,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = { commit(local.roundToInt() + spec.step) },
                enabled = enabled && local.roundToInt() < spec.max,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Increase $label")
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "${spec.min}$unit",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "${spec.max}$unit",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FeatureChoiceRow(
    feature: SoundbarFeature,
    state: SoundbarState,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    maxPerRow: Int? = null,
    onSelect: (String) -> Unit,
) {
    val snapshot = state.snapshot(feature)
    if (!snapshot.isAvailable) return
    val spec = feature.spec as? ValueSpec.Choice ?: return
    val current = snapshot.value?.choiceOrNull
    val cs = MaterialTheme.colorScheme
    // At large fonts, 4+ option pickers reflow to a balanced 2×2 grid instead of orphaning one chip.
    val fontScale = LocalDensity.current.fontScale
    val perRow = maxPerRow ?: if (fontScale >= 1.5f && spec.selectable.size >= 4) {
        2
    } else {
        spec.selectable.size.coerceAtLeast(1)
    }
    Column(modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(
            text = FeatureLabels.label(feature),
            style = MaterialTheme.typography.bodyLarge,
            color = cs.onSurface,
        )
        FeatureLabels.hint(feature)?.let { hint ->
            Text(
                text = hint,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            maxItemsInEachRow = perRow,
        ) {
            spec.selectable.forEach { option ->
                val selected = current == option
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (selected) cs.secondaryContainer else cs.surfaceContainerHigh,
                    contentColor = if (selected) cs.onSecondaryContainer else cs.onSurfaceVariant,
                    border = if (selected) null else BorderStroke(1.dp, cs.outlineVariant),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .selectable(
                            selected = selected,
                            enabled = enabled,
                            role = Role.RadioButton,
                            onClick = { onSelect(option) },
                        ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (selected) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.width(18.dp))
                        }
                        Text(
                            text = FeatureLabels.choice(feature, option),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
        if (current != null && current !in spec.selectable) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Current: ${FeatureLabels.choice(feature, current)}",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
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
