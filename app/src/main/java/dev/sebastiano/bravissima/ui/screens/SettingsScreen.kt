package dev.sebastiano.bravissima.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.sebastiano.bravissima.BuildConfig
import dev.sebastiano.bravissima.data.GrpcCatalog
import dev.sebastiano.bravissima.data.GrpcUiState
import dev.sebastiano.bravissima.protocol.grpc.GrpcValue
import dev.sebastiano.bravissima.protocol.model.FeatureValue
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.protocol.model.SoundbarState
import dev.sebastiano.bravissima.ui.FeatureLabels
import dev.sebastiano.bravissima.ui.ManagementFormatter
import dev.sebastiano.bravissima.ui.SoundbarPresentationFormatter
import dev.sebastiano.bravissima.ui.components.BravissimaSwitch
import dev.sebastiano.bravissima.ui.components.BravissimaTopBar
import dev.sebastiano.bravissima.ui.components.FeatureChoiceRow
import dev.sebastiano.bravissima.ui.components.FeatureSlider
import dev.sebastiano.bravissima.ui.components.FeatureToggleRow
import dev.sebastiano.bravissima.ui.components.GrpcSettingsGroupCard
import dev.sebastiano.bravissima.ui.components.InfoRow
import dev.sebastiano.bravissima.ui.components.SonyAccountSection
import dev.sebastiano.bravissima.ui.components.dismissOnEscape
import dev.sebastiano.bravissima.ui.components.sonyAccountSummary
import dev.sebastiano.bravissima.ui.soundbarStatusLine
import dev.sebastiano.bravissima.ui.theme.DarkColorScheme
import dev.sebastiano.bravissima.ui.theme.LightColorScheme
import dev.sebastiano.bravissima.widget.SoundbarWidgetReceiver

private data class SettingsDestination(
    val id: String,
    val title: String,
    val icon: ImageVector,
)

private val destinations = listOf(
    SettingsDestination("soundbar", "Soundbar", Icons.Rounded.Speaker),
    SettingsDestination("hdmi", "TV & HDMI", Icons.Rounded.Tv),
    SettingsDestination("bluetooth", "Bluetooth", Icons.Rounded.Bluetooth),
    SettingsDestination("power", "Power & standby", Icons.Rounded.PowerSettingsNew),
    SettingsDestination("account", "Sony account", Icons.Rounded.AutoAwesome),
    SettingsDestination("app", "App colors & widgets", Icons.Rounded.Palette),
    SettingsDestination("diagnostics", "Connection & diagnostics", Icons.Rounded.Wifi),
    SettingsDestination("about", "About Bravissima", Icons.Rounded.Info),
)

private val hdmiFeatures = listOf(
    SoundbarFeature.HDMI_CEC,
    SoundbarFeature.HDMI_PASSTHROUGH,
    SoundbarFeature.HDMI_STANDBY_LINK,
    SoundbarFeature.HDMI_ARC,
)

private val powerFeatures = listOf(
    SoundbarFeature.AUTO_STANDBY,
    SoundbarFeature.NETWORK_BT_STANDBY,
    SoundbarFeature.AUTO_UPDATE,
)

@Composable
fun SettingsScreen(
    state: SoundbarState,
    deviceHost: String?,
    deviceName: String,
    dynamicColor: Boolean,
    autoDiscovery: Boolean,
    onRefresh: () -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
    onSetAutoDiscovery: (Boolean) -> Unit,
    onSetToggle: (SoundbarFeature, Boolean) -> Unit,
    onSetLevel: (SoundbarFeature, Int) -> Unit,
    onSetChoice: (SoundbarFeature, String) -> Unit,
    onRename: (String) -> Unit,
    onForget: (Boolean) -> Unit,
    managementInfo: Map<String, String>?,
    managementError: String?,
    onRefreshManagement: () -> Unit,
    grpcState: GrpcUiState,
    onStartGrpcSignIn: () -> String?,
    onCancelGrpcSignIn: (String?) -> Unit,
    onImportGrpcKeys: (String) -> String?,
    onRemoveGrpcKeys: () -> Unit,
    onSetGrpcValue: (String, GrpcValue) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val connected = state.link == LinkPhase.CONNECTED
    val enabled = connected && state.powerOn != false
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmForget by remember { mutableStateOf(false) }
    var turnOffExternalOnForget by remember { mutableStateOf(true) }
    val externalOn = state.externalControlOn == true

    LaunchedEffect(state.link) {
        if (state.link == LinkPhase.CONNECTED && managementInfo == null) onRefreshManagement()
    }
    BackHandler(enabled = selectedId != null) { selectedId = null }

    if (confirmForget) {
        AlertDialog(
            onDismissRequest = { confirmForget = false },
            modifier = Modifier.dismissOnEscape { confirmForget = false },
            icon = { Icon(Icons.Rounded.Info, contentDescription = null) },
            title = { Text("Forget $deviceName?") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        "This removes the soundbar and its saved sign-in details from this phone. " +
                            "You'll need to set it up again.",
                    )
                    if (externalOn) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .toggleable(
                                    value = turnOffExternalOnForget,
                                    role = Role.Checkbox,
                                    onValueChange = { turnOffExternalOnForget = it },
                                )
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Checkbox(checked = turnOffExternalOnForget, onCheckedChange = null)
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Turn off External Control on the soundbar", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "Other local remote apps may stop working.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    if (externalOn && turnOffExternalOnForget) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Until External Control is off, other devices that can reach the soundbar on your " +
                                "network may control it without a password.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmForget = false
                        onForget(turnOffExternalOnForget)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = cs.error, contentColor = cs.onError),
                ) { Text("Forget soundbar") }
            },
            dismissButton = { TextButton(onClick = { confirmForget = false }) { Text("Cancel") } },
        )
    }

    @Composable
    fun DestinationContent(id: String) {
        when (id) {
            "soundbar" -> SoundbarSettings(
                state = state,
                deviceName = deviceName,
                enabled = enabled,
                onRename = onRename,
                onForgetClick = { confirmForget = true },
            )
            "hdmi" -> FeatureSettings("TV & HDMI", hdmiFeatures, state, enabled, onSetToggle, onSetLevel, onSetChoice)
            "bluetooth" -> BluetoothSettings(state, enabled, onSetToggle, onSetLevel, onSetChoice)
            "power" -> FeatureSettings("Power & standby", powerFeatures, state, enabled, onSetToggle, onSetLevel, onSetChoice)
            "account" -> SonyAccountSection(
                grpcState = grpcState,
                onStartGrpcSignIn = onStartGrpcSignIn,
                onCancelGrpcSignIn = onCancelGrpcSignIn,
                onImportGrpcKeys = onImportGrpcKeys,
                onRemoveGrpcKeys = onRemoveGrpcKeys,
            )
            "app" -> AppearanceSettings(
                dynamicColor = dynamicColor,
                autoDiscovery = autoDiscovery,
                onSetDynamicColor = onSetDynamicColor,
                onSetAutoDiscovery = onSetAutoDiscovery,
            )
            "diagnostics" -> DiagnosticsSettings(
                state = state,
                managementInfo = managementInfo,
                managementError = managementError,
                onRefreshManagement = onRefreshManagement,
                grpcState = grpcState,
                onSetGrpcValue = onSetGrpcValue,
            )
            "about" -> AboutSettings()
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 600.dp
        val selectedTitle = if (wide) {
            destinations.firstOrNull { it.id == selectedId }?.title
        } else {
            destinations.firstOrNull { it.id == selectedId }?.title
        }
        Scaffold(
            containerColor = cs.surface,
            topBar = {
                BravissimaTopBar(
                    title = if (wide) "Settings" else selectedTitle ?: "Settings",
                    subtitle = null,
                    onRefresh = onRefresh,
                    onBack = if (!wide && selectedId != null) {
                        { selectedId = null }
                    } else {
                        null
                    },
                )
            },
        ) { padding ->
            Row(Modifier.fillMaxSize().padding(padding)) {
                if (wide) {
                    Column(
                        Modifier.width(220.dp).fillMaxHeight().verticalScroll(rememberScrollState())
                            .padding(start = 16.dp, top = 8.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        destinations.forEach { destination ->
                            SettingsNavItem(
                                destination = destination,
                                selected = destination.id == (selectedId ?: "soundbar"),
                                badge = if (destination.id == "account") sonyAccountSummary(grpcState) else null,
                                onClick = { selectedId = destination.id },
                            )
                        }
                    }
                }
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    if (wide) {
                        Column(
                            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 8.dp).padding(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            DestinationContent(selectedId ?: "soundbar")
                        }
                    } else if (selectedId == null) {
                        Column(
                            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 8.dp).padding(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            SettingsHome(
                                state = state,
                                deviceName = deviceName,
                                statusLine = soundbarStatusLine(state),
                                grpcState = grpcState,
                                onOpen = { selectedId = it },
                            )
                        }
                    } else {
                        Column(
                            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 8.dp).padding(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            DestinationContent(selectedId!!)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsHome(
    state: SoundbarState,
    deviceName: String,
    statusLine: String,
    grpcState: GrpcUiState,
    onOpen: (String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val model = state.text(SoundbarFeature.MODEL)?.let {
        SoundbarPresentationFormatter.readOnlyValue(SoundbarFeature.MODEL, it)
    }
    val firmware = state.text(SoundbarFeature.FIRMWARE)
    Surface(
        onClick = { onOpen("soundbar") },
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(deviceName, style = MaterialTheme.typography.titleMedium, color = cs.onSurface, maxLines = 2)
                val subtitle = listOfNotNull(
                    model,
                    firmware?.let { "Firmware $it" },
                    statusLine,
                ).joinToString(" · ")
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 2)
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = cs.onSurfaceVariant)
        }
    }
    SettingsGroup("Soundbar") {
        SettingsRow("TV & HDMI", Icons.Rounded.Tv, onClick = { onOpen("hdmi") })
        SettingsRow("Bluetooth", Icons.Rounded.Bluetooth, onClick = { onOpen("bluetooth") })
        SettingsRow("Power & standby", Icons.Rounded.PowerSettingsNew, onClick = { onOpen("power") })
    }
    SettingsGroup("Bravissima") {
        SettingsRow(
            title = "Sony account",
            icon = Icons.Rounded.AutoAwesome,
            subtitle = sonyAccountSummary(grpcState),
            onClick = { onOpen("account") },
        )
        SettingsRow("App colors & widgets", Icons.Rounded.Palette, onClick = { onOpen("app") })
        SettingsRow("Connection & diagnostics", Icons.Rounded.Wifi, onClick = { onOpen("diagnostics") })
    }
    SettingsGroup("About") {
        SettingsRow("About Bravissima", Icons.Rounded.Info, onClick = { onOpen("about") })
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 2.dp),
        )
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(vertical = 4.dp)) { content() }
        }
    }
}

@Composable
private fun SettingsRow(
    title: String,
    icon: ImageVector,
    subtitle: String? = null,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = cs.onSurface)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 2)
            }
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = cs.onSurfaceVariant)
    }
}

@Composable
private fun SettingsNavItem(
    destination: SettingsDestination,
    selected: Boolean,
    badge: String?,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val selectedBg = cs.secondaryContainer
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(if (selected) selectedBg else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            destination.icon,
            contentDescription = null,
            tint = if (selected) cs.onSecondaryContainer else cs.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                destination.title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (selected) cs.onSecondaryContainer else cs.onSurface,
            )
            if (!badge.isNullOrBlank()) {
                Text(
                    badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) cs.onSecondaryContainer else cs.onSurfaceVariant,
                    maxLines = 2,
                )
            }
        }
    }
}

@Composable
private fun FeatureSettings(
    title: String,
    features: List<SoundbarFeature>,
    state: SoundbarState,
    enabled: Boolean,
    onSetToggle: (SoundbarFeature, Boolean) -> Unit,
    onSetLevel: (SoundbarFeature, Int) -> Unit,
    onSetChoice: (SoundbarFeature, String) -> Unit,
) {
    val visible = features.filter { state.supports(it) }
    if (visible.isEmpty()) {
        Text(
            "These controls aren't available on this soundbar.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    SettingsGroup(title) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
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
                        InfoRow(FeatureLabels.label(feature), SoundbarPresentationFormatter.readOnlyValue(feature, value.value))
                    }
                    null -> Unit
                }
            }
        }
    }
}

@Composable
private fun BluetoothSettings(
    state: SoundbarState,
    enabled: Boolean,
    onSetToggle: (SoundbarFeature, Boolean) -> Unit,
    onSetLevel: (SoundbarFeature, Int) -> Unit,
    onSetChoice: (SoundbarFeature, String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    SettingsGroup("Bluetooth") {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            if (state.supports(SoundbarFeature.BT_CONNECTION_QUALITY)) {
                FeatureChoiceRow(SoundbarFeature.BT_CONNECTION_QUALITY, state, enabled) {
                    onSetChoice(SoundbarFeature.BT_CONNECTION_QUALITY, it)
                }
            }
            state.text(SoundbarFeature.BT_MODE)?.let { mode ->
                InfoRow(
                    FeatureLabels.label(SoundbarFeature.BT_MODE),
                    SoundbarPresentationFormatter.readOnlyValue(SoundbarFeature.BT_MODE, mode),
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "To pair a device, use the Bluetooth / PAIRING button on your soundbar.",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SoundbarSettings(
    state: SoundbarState,
    deviceName: String,
    enabled: Boolean,
    onRename: (String) -> Unit,
    onForgetClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    var renameOpen by remember { mutableStateOf(false) }
    if (renameOpen) {
        DeviceRenameDialog(
            current = deviceName,
            onDismiss = { renameOpen = false },
            onRename = {
                renameOpen = false
                onRename(it)
            },
        )
    }
    SettingsGroup("Soundbar") {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            SettingsRow(
                title = "Soundbar name",
                icon = Icons.Rounded.Speaker,
                subtitle = deviceName,
                onClick = { renameOpen = true },
            )
            val details = listOf(
                SoundbarFeature.MODEL,
                SoundbarFeature.FIRMWARE,
                SoundbarFeature.SERIAL,
                SoundbarFeature.MANUFACTURER,
                SoundbarFeature.DESTINATION,
                SoundbarFeature.LANGUAGE,
            )
            details.forEach { feature ->
                val value = when (val v = state.snapshot(feature).value) {
                    is FeatureValue.Text -> SoundbarPresentationFormatter.readOnlyValue(feature, v.value)
                    is FeatureValue.Choice -> SoundbarPresentationFormatter.formattedValue(feature, v)
                    else -> null
                }
                value?.let { InfoRow(FeatureLabels.label(feature), it) }
            }
            InfoRow(
                "External Control",
                when (state.externalControlOn) {
                    true -> "On"
                    false -> "Off"
                    null -> "Unknown"
                },
            )
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onForgetClick,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = cs.error),
                modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth().heightIn(min = 48.dp),
            ) { Text("Forget soundbar") }
        }
    }
}

@Composable
private fun DeviceRenameDialog(
    current: String,
    onDismiss: () -> Unit,
    onRename: (String) -> Unit,
) {
    var text by rememberSaveable(current) { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.dismissOnEscape(onDismiss),
        title = { Text("Rename soundbar") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(32) },
                label = { Text("Soundbar name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                onClick = { onRename(text) },
                enabled = text.isNotBlank() && text.trim() != current,
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun AppearanceSettings(
    dynamicColor: Boolean,
    autoDiscovery: Boolean,
    onSetDynamicColor: (Boolean) -> Unit,
    onSetAutoDiscovery: (Boolean) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val widgetManager = AppWidgetManager.getInstance(context)
    SettingsGroup("App colors") {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            ColorOptionRow(
                title = "Use wallpaper colors",
                selected = dynamicColor,
                onClick = { onSetDynamicColor(true) },
            )
            ColorOptionRow(
                title = "Apricot Glaze",
                selected = !dynamicColor,
                swatches = listOf(
                    LightColorScheme.primary,
                    LightColorScheme.secondary,
                    LightColorScheme.tertiary,
                    DarkColorScheme.primary,
                    DarkColorScheme.tertiary,
                ),
                onClick = { onSetDynamicColor(false) },
            )
        }
    }
    SettingsGroup("Setup & widgets") {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                    .toggleable(value = autoDiscovery, role = Role.Switch, onValueChange = onSetAutoDiscovery)
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Search automatically during setup", style = MaterialTheme.typography.bodyLarge, color = cs.onSurface)
                    Text(
                        "You can still search manually, enter an IP address or scan a subnet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(12.dp))
                BravissimaSwitch(checked = autoDiscovery, enabled = true)
            }
            Spacer(Modifier.height(8.dp))
            if (widgetManager.isRequestPinAppWidgetSupported) {
                FilledTonalButton(
                    onClick = {
                        widgetManager.requestPinAppWidget(
                            ComponentName(context, SoundbarWidgetReceiver::class.java),
                            null,
                            null,
                        )
                    },
                    modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth().heightIn(min = 48.dp),
                ) { Text("Add widget") }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Bravissima also provides Android Quick Settings tiles for power, volume and sound modes. " +
                    "Add them from the Quick Settings edit screen.",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ColorOptionRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    swatches: List<Color> = emptyList(),
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
            .clip(RoundedCornerShape(18.dp))
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(8.dp))
        Text(title, style = MaterialTheme.typography.bodyLarge, color = cs.onSurface, modifier = Modifier.weight(1f))
        if (swatches.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                swatches.forEach { color ->
                    Box(Modifier.size(16.dp).clip(CircleShape).background(color))
                }
            }
        }
    }
}

@Composable
private fun DiagnosticsSettings(
    state: SoundbarState,
    managementInfo: Map<String, String>?,
    managementError: String?,
    onRefreshManagement: () -> Unit,
    grpcState: GrpcUiState,
    onSetGrpcValue: (String, GrpcValue) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    var technicalExpanded by rememberSaveable { mutableStateOf(false) }
    val rows = ManagementFormatter.displayRows(managementInfo.orEmpty())
    val mainLabels = setOf("Connection type", "Wi-Fi name", "Wi-Fi signal", "IPv4 address")
    val mainRows = rows.filter { it.first in mainLabels }
    val technicalRows = rows.filterNot { it.first in mainLabels }
    val stateText: (SoundbarFeature) -> String? = { feature ->
        when (val v = state.snapshot(feature).value) {
            is FeatureValue.Text -> SoundbarPresentationFormatter.readOnlyValue(feature, v.value)
            is FeatureValue.Choice -> SoundbarPresentationFormatter.formattedValue(feature, v)
            else -> null
        }
    }
    SettingsGroup("Connection") {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            mainRows.forEach { (label, value) -> InfoRow(label, value) }
            if (mainRows.isEmpty()) {
                stateText(SoundbarFeature.IP_ADDRESS)?.let { InfoRow("IP address", it) }
            }
            stateText(SoundbarFeature.MODEL)?.let { InfoRow("Model", it) }
            stateText(SoundbarFeature.FIRMWARE)?.let { InfoRow("Firmware", it) }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (managementError != null) "Network details unavailable" else "Network details",
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.onSurface,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onRefreshManagement, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Refresh")
                }
            }
            if (rows.isEmpty() && managementError == null) {
                Text("Reading network details…", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
        }
    }
    Surface(
        onClick = { technicalExpanded = !technicalExpanded },
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Technical details", style = MaterialTheme.typography.titleMedium, color = cs.onSurface, modifier = Modifier.weight(1f))
                Text(if (technicalExpanded) "Hide" else "Show", style = MaterialTheme.typography.labelMedium, color = cs.primary)
            }
            if (technicalExpanded) {
                Spacer(Modifier.height(6.dp))
                technicalRows.forEach { (label, value) -> InfoRow(label, value) }
                listOf(
                    SoundbarFeature.NETWORK_MODE,
                    SoundbarFeature.NETWORK_DHCP,
                    SoundbarFeature.IP_ADDRESS,
                    SoundbarFeature.MAC_ADDRESS,
                    SoundbarFeature.SERIAL,
                    SoundbarFeature.TIMEZONE,
                    SoundbarFeature.TEMPERATURE,
                ).forEach { feature ->
                    stateText(feature)?.let { InfoRow(FeatureLabels.label(feature), it) }
                }
                InfoRow("Control port", "TCP 33336 · LAN, unencrypted")
                InfoRow("External Control", if (state.externalControlOn == true) "On" else if (state.externalControlOn == false) "Off" else "Unknown")
            }
        }
    }
    if (grpcState.connected) {
        GrpcSettingsGroupCard(
            "Authenticated system details",
            GrpcCatalog.settings.filter { it.group == GrpcCatalog.Group.SYSTEM || it.group == GrpcCatalog.Group.STATUS },
            grpcState.values,
            onSetGrpcValue,
        )
    }
}

@Composable
private fun AboutSettings() {
    val cs = MaterialTheme.colorScheme
    SettingsGroup("About Bravissima") {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            InfoRow("App version", BuildConfig.VERSION_NAME)
            Spacer(Modifier.height(6.dp))
            Text(
                "Everyday controls work over your local network without a Sony account. Bravissima collects no analytics.",
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Signing in with a Sony account is optional: it enables additional controls and contacts Sony to " +
                    "obtain and renew access. Credentials stay encrypted on this device and are excluded from backups.",
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Bravissima talks to the soundbar over an unencrypted local connection.",
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
            )
        }
    }
}
