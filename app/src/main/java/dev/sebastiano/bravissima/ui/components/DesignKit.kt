package dev.sebastiano.bravissima.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.WindowInsets
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.protocol.model.SoundbarState
import dev.sebastiano.bravissima.protocol.model.ValueSpec
import dev.sebastiano.bravissima.protocol.model.choiceOrNull
import dev.sebastiano.bravissima.protocol.model.toggleOnOrNull
import dev.sebastiano.bravissima.ui.FeatureLabels
import dev.sebastiano.bravissima.ui.motion.AppMotion

/** Shared M3 switch with non-colour ✓/× thumb glyphs so state never relies on colour alone. */
@Composable
fun BravissimaSwitch(
    checked: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onCheckedChange: ((Boolean) -> Unit)? = null,
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        modifier = modifier,
        thumbContent = {
            Icon(
                imageVector = if (checked) Icons.Rounded.Check else Icons.Rounded.Close,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
        },
    )
}

/** One top-bar pattern for all main tabs: title, live status region and an overflow refresh. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BravissimaTopBar(
    title: String,
    subtitle: String?,
    onRefresh: (() -> Unit)?,
    modifier: Modifier = Modifier,
    actions: @Composable () -> Unit = {},
) {
    var menuOpen by remember { mutableStateOf(false) }
    TopAppBar(
        modifier = modifier,
        windowInsets = WindowInsets(0, 0, 0, 0),
        title = {
            Column {
                Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 2)
                if (!subtitle.isNullOrBlank()) {
                    Box(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
                        Crossfade(
                            targetState = subtitle,
                            animationSpec = AppMotion.fastEffects(),
                            label = "topbar-status",
                        ) { text ->
                            Text(
                                text = text,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        actions = {
            actions()
            if (onRefresh != null) {
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "More options")
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Refresh soundbar state") },
                            leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onRefresh()
                            },
                        )
                    }
                }
            }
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
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

/** Daily quick toggle tile: label + state sublabel + switch glyph; no helper prose. */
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
    val container by animateColorAsState(
        targetValue = if (on) cs.secondaryContainer else cs.surfaceContainer,
        animationSpec = AppMotion.fastEffects(),
        label = "tile-container",
    )
    val content by animateColorAsState(
        targetValue = if (on) cs.onSecondaryContainer else cs.onSurface,
        animationSpec = AppMotion.fastEffects(),
        label = "tile-content",
    )
    val borderColor by animateColorAsState(
        targetValue = if (on) cs.primary else cs.outlineVariant,
        animationSpec = AppMotion.fastEffects(),
        label = "tile-border",
    )
    val border = BorderStroke(if (on) 1.5.dp else 1.dp, borderColor)
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = container,
        contentColor = content,
        border = border,
        modifier = modifier
            .heightIn(min = if (compact) 56.dp else 68.dp)
            .toggleable(
                value = on,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onToggle,
            )
            .semantics { stateDescription = if (on) "On" else "Off" },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = FeatureLabels.shortLabel(feature),
                    style = MaterialTheme.typography.labelLarge,
                    color = content.copy(alpha = if (enabled) 1f else 0.45f),
                    maxLines = 2,
                )
                if (!compact) {
                    Text(
                        text = if (on) "On" else "Off",
                        style = MaterialTheme.typography.labelSmall,
                        color = (if (on) cs.primary else cs.onSurfaceVariant).copy(
                            alpha = if (enabled) 1f else 0.45f,
                        ),
                    )
                }
            }
            if (!compact) {
                BravissimaSwitch(checked = on, enabled = enabled)
            } else {
                Icon(
                    imageVector = if (on) Icons.Rounded.Check else Icons.Rounded.Close,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp).alpha(if (enabled) 1f else 0.45f),
                )
            }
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
                    val on = state.toggle(feature) ?: false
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

/** Connected single-select group with fixed-width segments and stable inline check slot. */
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
    val fontScale = LocalDensity.current.fontScale
    val options = spec.selectable
    // Four-option groups wrap to a balanced 2×2 grid so long labels never hyphenate;
    // smaller groups stay on one row unless a large font requires stacking.
    val columns = maxPerRow ?: when {
        options.size >= 4 -> 2
        fontScale >= 1.3f && options.size >= 3 -> 2
        else -> options.size.coerceAtLeast(1)
    }
    Column(modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(
            text = FeatureLabels.label(feature),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        FeatureLabels.hint(feature)?.let { hint ->
            Text(
                text = hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.size(8.dp))
        ConnectedChoiceGrid(
            labels = options.map { FeatureLabels.choice(feature, it) },
            selectedIndex = options.indexOf(current),
            enabled = enabled,
            columns = columns.coerceAtLeast(1),
            onSelectIndex = { index -> options.getOrNull(index)?.let(onSelect) },
        )
        if (current != null && current !in options) {
            Spacer(Modifier.size(4.dp))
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
    columns: Int = labels.size.coerceAtLeast(1),
    onSelectIndex: (Int) -> Unit,
) {
    if (labels.isEmpty()) return
    val cs = MaterialTheme.colorScheme
    val cols = columns.coerceIn(1, labels.size)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = cs.surfaceContainer,
        border = BorderStroke(1.dp, cs.outlineVariant),
    ) {
        Column {
            labels.chunked(cols).forEachIndexed { rowIndex, row ->
                if (rowIndex > 0) {
                    Box(Modifier.fillMaxWidth().heightIn(min = 1.dp).background(cs.outlineVariant))
                }
                Row(Modifier.fillMaxWidth()) {
                    row.forEachIndexed { colIndex, label ->
                        if (colIndex > 0) {
                            Box(
                                Modifier.width(1.dp).heightIn(min = 48.dp)
                                    .background(cs.outlineVariant),
                            )
                        }
                        val index = rowIndex * cols + colIndex
                        val selected = index == selectedIndex
                        val bg by animateColorAsState(
                            targetValue = if (selected) cs.primary else Color.Transparent,
                            animationSpec = AppMotion.fastEffects(),
                            label = "choice-fill",
                        )
                        val fg by animateColorAsState(
                            targetValue = if (selected) cs.onPrimary else cs.onSurface,
                            animationSpec = AppMotion.fastEffects(),
                            label = "choice-ink",
                        )
                        val checkScale by animateFloatAsState(
                            targetValue = if (selected) 1f else 0f,
                            animationSpec = AppMotion.fastEffects(),
                            label = "choice-check",
                        )
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .drawBehind { drawRect(bg) }
                                .selectable(
                                    selected = selected,
                                    enabled = enabled,
                                    role = Role.RadioButton,
                                    onClick = { onSelectIndex(index) },
                                )
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Box(Modifier.size(18.dp), contentAlignment = Alignment.Center) {
                                if (selected) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = fg.copy(alpha = if (enabled) 1f else 0.45f),
                                        modifier = Modifier
                                            .size(16.dp)
                                            .graphicsLayer {
                                                scaleX = checkScale
                                                scaleY = checkScale
                                                alpha = checkScale
                                            },
                                    )
                                }
                            }
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = fg.copy(alpha = if (enabled) 1f else 0.45f),
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                            )
                        }
                    }
                    if (row.size < cols) {
                        repeat(cols - row.size) {
                            Box(
                                Modifier.width(1.dp).heightIn(min = 48.dp)
                                    .background(cs.outlineVariant),
                            )
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}
