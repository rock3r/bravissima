package dev.sebastiano.bravissima.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.sp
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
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

/** Console rocker switch: off is a hollow outlined track, on fills and shows the "I". */
@Composable
fun BravissimaSwitch(
    checked: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onCheckedChange: ((Boolean) -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    val pal = signalColors(SoundbarState())
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val corner = if (pressed || checked) 18.dp else 6.dp
    val decorative = onCheckedChange == null
    val latestOnChange by rememberUpdatedState(onCheckedChange)
    var base = modifier
    if (!decorative) {
        base = base
            .size(width = 64.dp, height = 48.dp)
            .semantics(mergeDescendants = true) {
                role = Role.Switch
                stateDescription = if (checked) "On" else "Off"
            }
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                interactionSource = interaction,
                onValueChange = { latestOnChange?.invoke(it) },
            )
            .bravissimaFocusRing(interaction, corner)
            .padding(horizontal = 6.dp, vertical = 8.dp)
    } else {
        base = base.size(width = 64.dp, height = 48.dp).clearAndSetSemantics {}.padding(horizontal = 6.dp, vertical = 8.dp)
    }
    Box(modifier = base, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val trackW = size.width
            val trackH = 28.dp.toPx()
            val top = (size.height - trackH) / 2f
            val r = 6.dp.toPx()
            if (checked) {
                drawRoundRect(
                    color = pal.accent,
                    topLeft = Offset(0f, top),
                    size = Size(trackW, trackH),
                    cornerRadius = CornerRadius(r),
                )
                val knobW = 24.dp.toPx()
                val knobH = 20.dp.toPx()
                val knobX = trackW - knobW - 4.dp.toPx()
                drawRoundRect(
                    color = pal.onAccent,
                    topLeft = Offset(knobX, top + (trackH - knobH) / 2f),
                    size = Size(knobW, knobH),
                    cornerRadius = CornerRadius(3.dp.toPx()),
                )
                val nx = knobX + knobW / 2f
                val ny = top + trackH / 2f
                drawLine(
                    color = pal.accent,
                    start = Offset(nx, ny - 4.dp.toPx()),
                    end = Offset(nx, ny + 4.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            } else {
                val edge = if (enabled) pal.sub else cs.onSurfaceVariant.copy(alpha = 0.45f)
                drawRoundRect(
                    color = pal.panelHigh,
                    topLeft = Offset(0f, top),
                    size = Size(trackW, trackH),
                    cornerRadius = CornerRadius(r),
                )
                drawRoundRect(
                    color = edge,
                    topLeft = Offset(0.75.dp.toPx(), top + 0.75.dp.toPx()),
                    size = Size(trackW - 1.5.dp.toPx(), trackH - 1.5.dp.toPx()),
                    cornerRadius = CornerRadius(r),
                    style = Stroke(width = 1.5.dp.toPx()),
                )
                val knobW = 24.dp.toPx()
                val knobH = 20.dp.toPx()
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = Offset(4.dp.toPx(), top + (trackH - knobH) / 2f),
                    size = Size(knobW, knobH),
                    cornerRadius = CornerRadius(3.dp.toPx()),
                )
                drawRoundRect(
                    color = edge.copy(alpha = if (enabled) 0.65f else 0.35f),
                    topLeft = Offset(4.dp.toPx() + 0.75.dp.toPx(), top + (trackH - knobH) / 2f + 0.75.dp.toPx()),
                    size = Size(knobW - 1.5.dp.toPx(), knobH - 1.5.dp.toPx()),
                    cornerRadius = CornerRadius(2.5.dp.toPx()),
                    style = Stroke(width = 1.5.dp.toPx()),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberBravissimaTopBarScrollBehavior(): TopAppBarScrollBehavior =
    TopAppBarDefaults.pinnedScrollBehavior()

@OptIn(ExperimentalMaterial3Api::class)
@Suppress("UNUSED_PARAMETER")
@Composable
fun BravissimaTopBar(
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    palette: SignalColors? = null,
    actions: @Composable () -> Unit = {},
) {
    val pal = palette ?: signalColors(SoundbarState())
    Column(
        modifier = modifier.fillMaxWidth().background(pal.bg).statusBarsPadding()
            .padding(horizontal = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (onBack != null) {
                val source = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier.size(48.dp)
                        .bravissimaFocusRing(source, 6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(role = Role.Button, interactionSource = source, indication = LocalIndication.current, onClick = onBack)
                        .clearAndSetSemantics {
                            role = Role.Button
                            contentDescription = "Back"
                            onClick(label = "Back") { onBack(); true }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(Modifier.size(20.dp)) {
                        val w = size.width
                        val h = size.height
                        drawLine(pal.ink, Offset(w * .7f, h * .15f), Offset(w * .3f, h * .5f), strokeWidth = 2.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Square)
                        drawLine(pal.ink, Offset(w * .3f, h * .5f), Offset(w * .7f, h * .85f), strokeWidth = 2.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Square)
                    }
                }
            }
            Column(Modifier.weight(1f)) {
                SignalText(title, pal.ink, 21.sp, FontWeight.Bold, maxLines = 2, modifier = Modifier.semantics { heading() })
                if (!subtitle.isNullOrBlank()) {
                    Crossfade(targetState = subtitle, animationSpec = AppMotion.fastEffects(), label = "topbar-status") { text ->
                        SignalText(text, pal.sub, 13.sp, FontWeight.Medium, maxLines = 2)
                    }
                }
            }
            actions()
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(pal.line))
    }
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
    ConsoleKey(
        label = FeatureLabels.shortLabel(feature),
        sublabel = if (on) "ON" else "OFF",
        active = on,
        enabled = enabled,
        colors = signalColors(state),
        modifier = modifier.heightIn(min = if (compact) 52.dp else 60.dp),
        semanticLabel = FeatureLabels.label(feature),
    ) { onToggle(!on) }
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
            SignalText(
                FeatureLabels.label(feature),
                MaterialTheme.colorScheme.onSurface,
                16.sp,
                FontWeight.Medium,
                maxLines = 2,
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
    val pal = signalColors(SoundbarState())
    ConsoleKey(
        label = label,
        active = selected,
        enabled = enabled,
        colors = pal,
        modifier = modifier,
        semanticLabel = label,
        role = Role.RadioButton,
        onClick = onClick,
    )
}
