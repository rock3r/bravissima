package dev.sebastiano.bravissima.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import dev.sebastiano.bravissima.protocol.model.FeatureValue
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.protocol.model.SoundbarState
import dev.sebastiano.bravissima.protocol.model.choiceOrNull
import dev.sebastiano.bravissima.ui.FeatureLabels
import dev.sebastiano.bravissima.ui.SoundbarPresentationFormatter
import dev.sebastiano.bravissima.ui.components.FeatureChoiceRow
import dev.sebastiano.bravissima.ui.components.FeatureSlider
import dev.sebastiano.bravissima.ui.components.FeatureToggleRow
import dev.sebastiano.bravissima.ui.components.InfoRow

private data class SettingsGroup(
    val id: String,
    val title: String,
    val icon: ImageVector,
    val features: List<SoundbarFeature>,
)

private val settingsGroups = listOf(
    SettingsGroup(
        id = "hdmi",
        title = "HDMI",
        icon = Icons.Rounded.Tv,
        features = listOf(
            SoundbarFeature.HDMI_CEC,
            SoundbarFeature.HDMI_PASSTHROUGH,
            SoundbarFeature.HDMI_STANDBY_LINK,
            SoundbarFeature.HDMI_ARC,
        ),
    ),
    SettingsGroup(
        id = "bluetooth",
        title = "Bluetooth",
        icon = Icons.Rounded.Bluetooth,
        features = listOf(
            SoundbarFeature.BT_CONNECTION_QUALITY,
            SoundbarFeature.BT_MODE,
        ),
    ),
    SettingsGroup(
        id = "general",
        title = "General",
        icon = Icons.Rounded.Settings,
        features = listOf(
            SoundbarFeature.AUTO_STANDBY,
            SoundbarFeature.NETWORK_BT_STANDBY,
            SoundbarFeature.AUTO_UPDATE,
            SoundbarFeature.DEVICE_NAME,
            SoundbarFeature.MODEL,
            SoundbarFeature.FIRMWARE,
        ),
    ),
    SettingsGroup(
        id = "network",
        title = "Network",
        icon = Icons.Rounded.Wifi,
        features = listOf(
            SoundbarFeature.NETWORK_MODE,
            SoundbarFeature.NETWORK_DHCP,
            SoundbarFeature.IP_ADDRESS,
            SoundbarFeature.MAC_ADDRESS,
        ),
    ),
)

@Composable
fun SettingsScreen(
    state: SoundbarState,
    onSetToggle: (SoundbarFeature, Boolean) -> Unit,
    onSetLevel: (SoundbarFeature, Int) -> Unit,
    onSetChoice: (SoundbarFeature, String) -> Unit,
    onRename: (String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val connected = state.link == LinkPhase.CONNECTED
    val enabled = connected && state.powerOn != false
    var selectedGroupId by rememberSaveable { mutableStateOf(settingsGroups.first().id) }

    Scaffold(
        containerColor = cs.surface,
        topBar = { TopAppBar(title = { Text("Settings") }) },
    ) { padding ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(padding)) {
            val wide = maxWidth >= 600.dp
            if (wide) {
                Row(Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = cs.surfaceContainerLow,
                        modifier = Modifier.width(220.dp),
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            settingsGroups.forEach { group ->
                                val selected = group.id == selectedGroupId
                                FilledTonalButton(
                                    onClick = { selectedGroupId = group.id },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(
                                        containerColor = if (selected) cs.secondaryContainer else cs.surfaceContainerLow,
                                        contentColor = if (selected) cs.onSecondaryContainer else cs.onSurfaceVariant,
                                    ),
                                ) {
                                    Icon(group.icon, contentDescription = null)
                                    Spacer(Modifier.width(10.dp))
                                    Text(group.title)
                                }
                            }
                        }
                    }
                    val group = settingsGroups.first { it.id == selectedGroupId }
                    Column(
                        modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())
                            .padding(bottom = 24.dp),
                    ) {
                        GroupCard(group.title) {
                            GroupDetail(
                                group = group,
                                state = state,
                                enabled = enabled,
                                onSetToggle = onSetToggle,
                                onSetLevel = onSetLevel,
                                onSetChoice = onSetChoice,
                                onRename = onRename,
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    settingsGroups.forEach { group ->
                        if (group.features.any { state.supports(it) }) {
                            GroupCard(group.title) {
                                GroupDetail(
                                    group = group,
                                    state = state,
                                    enabled = enabled,
                                    onSetToggle = onSetToggle,
                                    onSetLevel = onSetLevel,
                                    onSetChoice = onSetChoice,
                                    onRename = onRename,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupDetail(
    group: SettingsGroup,
    state: SoundbarState,
    enabled: Boolean,
    onSetToggle: (SoundbarFeature, Boolean) -> Unit,
    onSetLevel: (SoundbarFeature, Int) -> Unit,
    onSetChoice: (SoundbarFeature, String) -> Unit,
    onRename: (String) -> Unit,
) {
    val visible = group.features.filter { state.supports(it) }
    if (visible.isEmpty()) {
        Text(
            "None of these settings are available on this soundbar.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        visible.forEach { feature ->
            val snapshot = state.snapshot(feature)
            when (val value = snapshot.value) {
                is FeatureValue.Toggle -> {
                    if (feature.writable) {
                        FeatureToggleRow(feature, state, enabled) { on -> onSetToggle(feature, on) }
                    } else {
                        InfoRow(FeatureLabels.label(feature), SoundbarPresentationFormatter.formattedValue(feature, value) ?: "")
                    }
                }
                is FeatureValue.Level -> {
                    if (feature.writable) {
                        FeatureSlider(feature, state, enabled, onSet = { onSetLevel(feature, it) })
                    } else {
                        InfoRow(FeatureLabels.label(feature), SoundbarPresentationFormatter.formattedValue(feature, value) ?: "")
                    }
                }
                is FeatureValue.Choice -> {
                    if (feature.writable) {
                        FeatureChoiceRow(feature, state, enabled) { onSetChoice(feature, it) }
                    } else {
                        InfoRow(FeatureLabels.label(feature), SoundbarPresentationFormatter.formattedValue(feature, value) ?: "")
                    }
                }
                is FeatureValue.Text -> {
                    if (feature == SoundbarFeature.DEVICE_NAME) {
                        DeviceNameEditor(current = value.value, enabled = enabled, onRename = onRename)
                    } else {
                        InfoRow(FeatureLabels.label(feature), SoundbarPresentationFormatter.readOnlyValue(feature, value.value))
                    }
                }
                null -> Unit
            }
        }
    }
}

@Composable
private fun DeviceNameEditor(current: String, enabled: Boolean, onRename: (String) -> Unit) {
    var text by rememberSaveable(current) { mutableStateOf(current) }
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it.take(32) },
            label = { Text("Device name") },
            singleLine = true,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        FilledTonalButton(
            onClick = { onRename(text) },
            enabled = enabled && text.isNotBlank() && text.trim() != current,
        ) {
            Text("Save name")
        }
    }
}
