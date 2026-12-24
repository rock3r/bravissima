package dev.sebastiano.bravissima.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.protocol.model.SoundbarState
import dev.sebastiano.bravissima.protocol.model.ValueSpec
import dev.sebastiano.bravissima.protocol.model.choiceOrNull
import dev.sebastiano.bravissima.protocol.model.toggleOnOrNull
import dev.sebastiano.bravissima.ui.FeatureLabels
import dev.sebastiano.bravissima.ui.motion.AppMotion
import kotlin.math.max

/** Shared M3 switch with explicit state colours, including a visible checked disabled track. */
@Composable
fun BravissimaSwitch(
    checked: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onCheckedChange: ((Boolean) -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        modifier = modifier,
        colors = SwitchDefaults.colors(
            checkedThumbColor = cs.onPrimary,
            checkedTrackColor = cs.primary,
            checkedBorderColor = Color.Transparent,
            checkedIconColor = cs.onPrimary,
            uncheckedThumbColor = cs.outline,
            uncheckedTrackColor = cs.surfaceContainerHighest,
            uncheckedBorderColor = cs.outline,
            uncheckedIconColor = cs.surface,
            disabledCheckedThumbColor = cs.surface,
            disabledCheckedTrackColor = cs.onSurface.copy(alpha = 0.48f),
            disabledCheckedBorderColor = Color.Transparent,
            disabledCheckedIconColor = cs.onSurface,
            disabledUncheckedThumbColor = cs.outline.copy(alpha = 0.55f),
            disabledUncheckedTrackColor = cs.surfaceContainerHighest,
            disabledUncheckedBorderColor = cs.outline.copy(alpha = 0.38f),
            disabledUncheckedIconColor = cs.surface,
        ),
        thumbContent = {
            if (checked) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            } else {
                Box(Modifier.size(16.dp))
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberBravissimaTopBarScrollBehavior(): TopAppBarScrollBehavior =
    TopAppBarDefaults.pinnedScrollBehavior()

/**
 * One Material top app bar for every screen. When there is no subtitle the title,
 * navigation icon and actions share one centred line; with a subtitle the title block
 * stays vertically centred and the bar grows with large text. Header colour runs behind
 * the status bar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BravissimaTopBar(
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    actions: @Composable () -> Unit = {},
) {
    val cs = MaterialTheme.colorScheme
    val backSource = remember { MutableInteractionSource() }
    TopAppBar(
        modifier = modifier,
        scrollBehavior = scrollBehavior,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = cs.surface,
            scrolledContainerColor = cs.surfaceContainer,
        ),
        navigationIcon = {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    interactionSource = backSource,
                    modifier = Modifier.bravissimaFocusRing(backSource, 24.dp),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            }
        },
        title = {
            Column(verticalArrangement = Arrangement.Center) {
                Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 2)
                if (!subtitle.isNullOrBlank()) {
                    Crossfade(
                        targetState = subtitle,
                        animationSpec = AppMotion.fastEffects(),
                        label = "topbar-status",
                    ) { text ->
                        Text(
                            text = text,
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        )
                    }
                }
            }
        },
        actions = {
            Row(
                modifier = Modifier.padding(end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) { actions() }
        },
    )
}

/** Persistent device/volume context row for secondary tabs and wide panes. */
@Composable
fun ContextStrip(
    deviceName: String,
    statusLine: String,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Surface(color = cs.surfaceContainerLow, modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                deviceName,
                style = MaterialTheme.typography.labelLarge,
                color = cs.onSurface,
                modifier = Modifier.weight(1f, fill = false),
                maxLines = 1,
            )
            Text(
                statusLine,
                style = MaterialTheme.typography.labelMedium,
                color = cs.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun QuickToggleTile(
    feature: SoundbarFeature,
    state: SoundbarState,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onToggle: (Boolean) -> Unit,
) {
    val snapshot = state.snapshot(feature)
    if (!snapshot.isAvailable) return
    val on = snapshot.value?.toggleOnOrNull ?: return
    val cs = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val container by animateColorAsState(
        targetValue = if (on) cs.primaryContainer else cs.surfaceContainerHighest,
        animationSpec = AppMotion.fastEffects(),
        label = "tile-container",
    )
    val content by animateColorAsState(
        targetValue = if (on) cs.onPrimaryContainer else cs.onSurface,
        animationSpec = AppMotion.fastEffects(),
        label = "tile-content",
    )
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = container,
        contentColor = content,
        modifier = modifier
            .heightIn(min = if (compact) 56.dp else 68.dp)
            .bravissimaFocusRing(source, 20.dp)
            .clip(RoundedCornerShape(20.dp))
            .toggleable(
                value = on,
                enabled = enabled,
                role = Role.Switch,
                interactionSource = source,
                onValueChange = onToggle,
            ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = FeatureLabels.shortLabel(feature),
                style = MaterialTheme.typography.labelLarge,
                color = content.copy(alpha = if (enabled) 1f else 0.45f),
                modifier = Modifier.weight(1f),
            )
            BravissimaSwitch(checked = on, enabled = enabled)
        }
    }
}

@Composable
fun QuickToggleGrid(
    features: List<SoundbarFeature>,
    state: SoundbarState,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onSetToggle: (SoundbarFeature, Boolean) -> Unit,
) {
    val supported = features.filter { state.supports(it) }
    if (supported.isEmpty()) return
    val fontScale = LocalDensity.current.fontScale
    val columns = if (fontScale >= 1.3f) 1 else 2
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        supported.chunked(columns).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEach { feature ->
                    QuickToggleTile(
                        feature = feature,
                        state = state,
                        enabled = enabled,
                        compact = compact,
                        modifier = Modifier.weight(1f),
                        onToggle = { next -> onSetToggle(feature, next) },
                    )
                }
                if (row.size < columns) {
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/**
 * One shared choice-setting template: title, optional single-line description (4 dp),
 * then the choice group (8 dp). Callers add 24 dp between settings.
 */
@Composable
fun FeatureChoiceRow(
    feature: SoundbarFeature,
    state: SoundbarState,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    showLabel: Boolean = true,
    pendingValue: String? = null,
    tonalSelection: Boolean = false,
    onSelect: (String) -> Unit,
) {
    val snapshot = state.snapshot(feature)
    if (!snapshot.isAvailable) return
    val spec = feature.spec as? ValueSpec.Choice ?: return
    val current = snapshot.value?.choiceOrNull
    // Always put Off first; remaining options keep their protocol order.
    val options = spec.selectable.sortedBy { if (it.equals("off", ignoreCase = true)) 0 else 1 }
    val label = FeatureLabels.label(feature)
    val shown = pendingValue ?: current
    Column(modifier.fillMaxWidth()) {
        if (showLabel) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            FeatureLabels.hint(feature)?.let { hint ->
                Spacer(Modifier.height(4.dp))
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(8.dp))
        }
        ConnectedChoiceGrid(
            labels = options.map { FeatureLabels.choice(feature, it) },
            selectedIndex = options.indexOf(shown),
            enabled = enabled,
            groupLabel = label,
            tonalSelection = tonalSelection || pendingValue != null,
            pending = pendingValue != null,
            onSelectIndex = { index -> options.getOrNull(index)?.let(onSelect) },
        )
        if (current != null && current !in options) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Current: ${FeatureLabels.choice(feature, current)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun ConnectedChoiceGrid(
    labels: List<String>,
    selectedIndex: Int,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    groupLabel: String? = null,
    tonalSelection: Boolean = false,
    pending: Boolean = false,
    onSelectIndex: (Int) -> Unit,
) {
    if (labels.isEmpty()) return
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelLarge
    val gap = 2.dp
    val horizontalPadding = 24.dp
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val available = maxWidth
        val widths = labels.map { label ->
            val px = measurer.measure(
                text = label,
                style = style,
                softWrap = false,
                maxLines = 1,
            ).size.width
            with(density) { px.toDp() } + horizontalPadding
        }
        val gapsOneRow = gap * max(0, labels.size - 1)
        val widest = widths.maxOfOrNull { it } ?: 0.dp
        val oneRow = widest * labels.size + gapsOneRow <= available
        val twoCols = !oneRow && labels.size % 2 == 0 && widest * 2 + gap <= available
        val cols = when {
            oneRow -> labels.size
            twoCols -> 2
            else -> 1
        }
        Column(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            labels.chunked(cols).forEachIndexed { rowIndex, row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    row.forEachIndexed { colIndex, label ->
                        val index = rowIndex * cols + colIndex
                        ChoiceButton(
                            label = label,
                            selected = index == selectedIndex,
                            enabled = enabled,
                            tonalSelection = tonalSelection,
                            pending = pending && index == selectedIndex,
                            onClick = { onSelectIndex(index) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChoiceButton(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    tonalSelection: Boolean,
    pending: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val shape = if (selected) RoundedCornerShape(50) else RoundedCornerShape(10.dp)
    val bg by animateColorAsState(
        targetValue = when {
            !enabled -> cs.surfaceContainerHighest
            selected && tonalSelection -> cs.primaryContainer
            selected -> cs.primary
            else -> cs.surfaceContainerHighest
        },
        animationSpec = AppMotion.fastEffects(),
        label = "choice-fill",
    )
    val fg by animateColorAsState(
        targetValue = when {
            !enabled -> cs.onSurfaceVariant.copy(alpha = 0.62f)
            selected && tonalSelection -> cs.onPrimaryContainer
            selected -> cs.onPrimary
            else -> cs.onSurface
        },
        animationSpec = AppMotion.fastEffects(),
        label = "choice-ink",
    )
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .bravissimaFocusRing(source, if (selected) 28.dp else 14.dp)
            .clip(shape)
            .drawBehind { drawRect(bg) }
            .selectable(
                selected = selected,
                enabled = enabled,
                role = Role.RadioButton,
                interactionSource = source,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .then(
                if (pending) Modifier.semantics { stateDescription = "Pending" } else Modifier,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = fg,
            textAlign = TextAlign.Center,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        )
    }
}
