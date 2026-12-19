package dev.sebastiano.bravissima.ui.screens

import android.app.ActivityManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.runtime.mutableFloatStateOf
import kotlin.math.roundToInt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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
import dev.sebastiano.bravissima.ui.components.ConnectedChoiceGrid
import dev.sebastiano.bravissima.ui.components.BravissimaTopBar
import dev.sebastiano.bravissima.ui.components.ContextStrip
import dev.sebastiano.bravissima.ui.components.FeatureChoiceRow
import dev.sebastiano.bravissima.ui.components.FeatureSlider
import dev.sebastiano.bravissima.ui.components.FeatureToggleRow
import dev.sebastiano.bravissima.ui.components.InfoRow
import dev.sebastiano.bravissima.ui.components.dismissOnEscape
import dev.sebastiano.bravissima.ui.motion.AppMotion
import dev.sebastiano.bravissima.ui.soundbarStatusLine
import dev.sebastiano.bravissima.ui.theme.LightColorScheme
import dev.sebastiano.bravissima.ui.theme.DarkColorScheme
import dev.sebastiano.bravissima.widget.SoundbarWidgetReceiver

private data class SystemCategory(
    val id: String,
    val title: String,
    val icon: ImageVector,
)

private val systemCategories = listOf(
    SystemCategory("app", "App", Icons.Rounded.Palette),
    SystemCategory("soundbar", "Soundbar", Icons.Rounded.Speaker),
    SystemCategory("network", "Network & diagnostics", Icons.Rounded.Wifi),
    SystemCategory("extended", "Authenticated extras", Icons.Rounded.AutoAwesome),
    SystemCategory("about", "About & forget", Icons.Rounded.Info),
)

private val hdmiFeatures = listOf(
    SoundbarFeature.HDMI_CEC,
    SoundbarFeature.HDMI_PASSTHROUGH,
    SoundbarFeature.HDMI_STANDBY_LINK,
    SoundbarFeature.HDMI_ARC,
)

private val bluetoothFeatures = listOf(
    SoundbarFeature.BT_CONNECTION_QUALITY,
)

private val generalFeatures = listOf(
    SoundbarFeature.AUTO_STANDBY,
    SoundbarFeature.NETWORK_BT_STANDBY,
    SoundbarFeature.AUTO_UPDATE,
    SoundbarFeature.DEVICE_NAME,
)

@Composable
fun SystemScreen(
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
    onForget: () -> Unit,
    managementInfo: Map<String, String>?,
    managementError: String?,
    onRefreshManagement: () -> Unit,
    grpcState: GrpcUiState,
    onStartGrpcSignIn: () -> String?,
    onCancelGrpcSignIn: (String?) -> Unit,
    onImportGrpcKeys: (String) -> String?,
    onRemoveGrpcKeys: () -> Unit,
    onRefreshGrpc: () -> Unit,
    onSetGrpcValue: (String, GrpcValue) -> Unit,
    onSendGrpcTransport: (String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val connected = state.link == LinkPhase.CONNECTED
    val enabled = connected && state.powerOn != false
    var selectedCategory by rememberSaveable { mutableStateOf("app") }
    var diagnosticsExpanded by rememberSaveable { mutableStateOf(false) }
    var confirmForget by remember { mutableStateOf(false) }
    val externalOn = state.externalControlOn == true
    val target = deviceHost ?: "your soundbar"

    LaunchedEffect(state.link) {
        if (state.link == LinkPhase.CONNECTED && managementInfo == null) onRefreshManagement()
    }

    if (confirmForget) {
        AlertDialog(
            onDismissRequest = { confirmForget = false },
            modifier = Modifier.dismissOnEscape { confirmForget = false },
            icon = { Icon(Icons.Rounded.Info, contentDescription = null) },
            title = { Text(if (externalOn) "Turn off External Control & forget?" else "Forget this soundbar?") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                ) {
                    Text(
                        if (externalOn) {
                            "Bravissima will try to turn off External Control on the soundbar, disconnect, " +
                                "and remove the saved address. Until External Control is off, any device that can " +
                                "reach $target on your Wi-Fi or VLANs can control it without a password over " +
                                "unencrypted TCP port 33336. The soundbar's other settings are not changed — you " +
                                "can also turn External Control off in the soundbar's own settings."
                        } else {
                            "Bravissima will disconnect and remove the saved address ($target). " +
                                "The soundbar's own settings are not changed."
                        },
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmForget = false
                        onForget()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cs.error,
                        contentColor = cs.onError,
                    ),
                ) { Text(if (externalOn) "Turn off & forget" else "Forget") }
            },
            dismissButton = {
                TextButton(onClick = { confirmForget = false }) { Text("Cancel") }
            },
        )
    }

    Scaffold(
        containerColor = cs.surface,
        topBar = {
            BravissimaTopBar(title = "System", subtitle = null, onRefresh = onRefresh)
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            ContextStrip(deviceName = deviceName, statusLine = soundbarStatusLine(state))
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val wide = maxWidth >= 600.dp
                if (wide) {
                    Row(Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        Column(
                            Modifier.width(220.dp).fillMaxHeight().verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            systemCategories.forEach { category ->
                                SystemNavItem(
                                    category = category,
                                    selected = category.id == selectedCategory,
                                    onClick = { selectedCategory = category.id },
                                )
                            }
                        }
                        val enterSpec = AppMotion.defaultEffects<Float>()
                        val exitSpec = AppMotion.fastEffects<Float>()
                        AnimatedContent(
                            targetState = selectedCategory,
                            transitionSpec = {
                                fadeIn(animationSpec = enterSpec) togetherWith fadeOut(animationSpec = exitSpec)
                            },
                            label = "system-detail",
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        ) { categoryId ->
                            Column(
                                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                SystemCategoryContent(
                                    categoryId = categoryId,
                                    state = state,
                                    enabled = enabled,
                                    dynamicColor = dynamicColor,
                                    autoDiscovery = autoDiscovery,
                                    diagnosticsExpanded = diagnosticsExpanded,
                                    onToggleDiagnostics = { diagnosticsExpanded = !diagnosticsExpanded },
                                    onSetDynamicColor = onSetDynamicColor,
                                    onSetAutoDiscovery = onSetAutoDiscovery,
                                    onSetToggle = onSetToggle,
                                    onSetLevel = onSetLevel,
                                    onSetChoice = onSetChoice,
                                    onRename = onRename,
                                    onForgetClick = { confirmForget = true },
                                    externalOn = externalOn,
                                    target = target,
                                    managementInfo = managementInfo,
                                    managementError = managementError,
                                    onRefreshManagement = onRefreshManagement,
                                    grpcState = grpcState,
                                    onStartGrpcSignIn = onStartGrpcSignIn,
                                    onCancelGrpcSignIn = onCancelGrpcSignIn,
                                    onImportGrpcKeys = onImportGrpcKeys,
                                    onRemoveGrpcKeys = onRemoveGrpcKeys,
                                    onRefreshGrpc = onRefreshGrpc,
                                    onSetGrpcValue = onSetGrpcValue,
                                    onSendGrpcTransport = onSendGrpcTransport,
                                )
                            }
                        }
                    }
                } else {
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 8.dp).padding(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        SystemCategoryContent(
                            categoryId = "all",
                            state = state,
                            enabled = enabled,
                            dynamicColor = dynamicColor,
                            autoDiscovery = autoDiscovery,
                            diagnosticsExpanded = diagnosticsExpanded,
                            onToggleDiagnostics = { diagnosticsExpanded = !diagnosticsExpanded },
                            onSetDynamicColor = onSetDynamicColor,
                            onSetAutoDiscovery = onSetAutoDiscovery,
                            onSetToggle = onSetToggle,
                            onSetLevel = onSetLevel,
                            onSetChoice = onSetChoice,
                            onRename = onRename,
                            onForgetClick = { confirmForget = true },
                            externalOn = externalOn,
                            target = target,
                            managementInfo = managementInfo,
                            managementError = managementError,
                            onRefreshManagement = onRefreshManagement,
                            grpcState = grpcState,
                            onStartGrpcSignIn = onStartGrpcSignIn,
                            onCancelGrpcSignIn = onCancelGrpcSignIn,
                            onImportGrpcKeys = onImportGrpcKeys,
                            onRemoveGrpcKeys = onRemoveGrpcKeys,
                            onRefreshGrpc = onRefreshGrpc,
                            onSetGrpcValue = onSetGrpcValue,
                            onSendGrpcTransport = onSendGrpcTransport,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SystemNavItem(
    category: SystemCategory,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) cs.secondaryContainer else Color.Transparent)
            .clickable(role = Role.Tab, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            category.icon,
            contentDescription = null,
            tint = if (selected) cs.onSecondaryContainer else cs.onSurfaceVariant,
        )
        Text(
            category.title,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) cs.onSecondaryContainer else cs.onSurface,
        )
    }
}

@Composable
private fun SystemCategoryContent(
    categoryId: String,
    state: SoundbarState,
    enabled: Boolean,
    dynamicColor: Boolean,
    autoDiscovery: Boolean,
    diagnosticsExpanded: Boolean,
    onToggleDiagnostics: () -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
    onSetAutoDiscovery: (Boolean) -> Unit,
    onSetToggle: (SoundbarFeature, Boolean) -> Unit,
    onSetLevel: (SoundbarFeature, Int) -> Unit,
    onSetChoice: (SoundbarFeature, String) -> Unit,
    onRename: (String) -> Unit,
    onForgetClick: () -> Unit,
    externalOn: Boolean,
    target: String,
    managementInfo: Map<String, String>?,
    managementError: String?,
    onRefreshManagement: () -> Unit,
    grpcState: GrpcUiState,
    onStartGrpcSignIn: () -> String?,
    onCancelGrpcSignIn: (String?) -> Unit,
    onImportGrpcKeys: (String) -> String?,
    onRemoveGrpcKeys: () -> Unit,
    onRefreshGrpc: () -> Unit,
    onSetGrpcValue: (String, GrpcValue) -> Unit,
    onSendGrpcTransport: (String) -> Unit,
) {
    val showAll = categoryId == "all"
    if (showAll || categoryId == "app") {
        AppCard(
            dynamicColor = dynamicColor,
            autoDiscovery = autoDiscovery,
            onSetDynamicColor = onSetDynamicColor,
            onSetAutoDiscovery = onSetAutoDiscovery,
        )
    }
    if (showAll || categoryId == "extended") {
        GrpcExtendedCard(
            grpcState = grpcState,
            onStartGrpcSignIn = onStartGrpcSignIn,
            onCancelGrpcSignIn = onCancelGrpcSignIn,
            onImportGrpcKeys = onImportGrpcKeys,
            onRemoveGrpcKeys = onRemoveGrpcKeys,
            onRefreshGrpc = onRefreshGrpc,
            onSetGrpcValue = onSetGrpcValue,
            onSendGrpcTransport = onSendGrpcTransport,
        )
    }
    if (showAll || categoryId == "soundbar") {
        SoundbarSection(
            state = state,
            enabled = enabled,
            onSetToggle = onSetToggle,
            onSetLevel = onSetLevel,
            onSetChoice = onSetChoice,
            onRename = onRename,
        )
    }
    if (showAll || categoryId == "network") {
        DiagnosticsCard(
            state = state,
            expanded = if (showAll) diagnosticsExpanded else true,
            onToggleExpanded = if (showAll) onToggleDiagnostics else null,
            managementInfo = managementInfo,
            managementError = managementError,
            onRefreshManagement = onRefreshManagement,
        )
    }
    if (showAll || categoryId == "about") {
        AboutCard(
            externalOn = externalOn,
            target = target,
            onForgetClick = onForgetClick,
        )
    }
}

@Composable
private fun AppCard(
    dynamicColor: Boolean,
    autoDiscovery: Boolean,
    onSetDynamicColor: (Boolean) -> Unit,
    onSetAutoDiscovery: (Boolean) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val widgetManager = AppWidgetManager.getInstance(context)
    BravissimaGroupCard("App") {
        PalettePreview()
        PreferenceRow(
            title = "Match wallpaper colors",
            hint = "On uses Android dynamic color. Off uses Bravissima's Apricot Glaze palette.",
            checked = dynamicColor,
            onToggle = onSetDynamicColor,
        )
        PreferenceRow(
            title = "Search nearby soundbars automatically",
            hint = "Off skips local multicast on first launch; you can still search, enter an IP or scan a subnet.",
            checked = autoDiscovery,
            onToggle = onSetAutoDiscovery,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "Hardware volume keys step the soundbar volume by ±1 while Bravissima is open. Saving a device never changes your soundbar's other settings.",
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant,
        )
        if (widgetManager.isRequestPinAppWidgetSupported) {
            Spacer(Modifier.height(10.dp))
            FilledTonalButton(
                onClick = {
                    widgetManager.requestPinAppWidget(
                        ComponentName(context, SoundbarWidgetReceiver::class.java),
                        null,
                        null,
                    )
                },
                modifier = Modifier.widthIn(max = 320.dp).fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text("Add home-screen widget")
            }
        }
    }
}

@Composable
private fun PalettePreview() {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf(
            LightColorScheme.primary,
            LightColorScheme.secondary,
            LightColorScheme.tertiary,
            DarkColorScheme.primary,
            DarkColorScheme.tertiary,
        ).forEach { color ->
            Box(
                Modifier.size(20.dp).clip(CircleShape).background(color)
                    .then(Modifier),
            )
        }
        Spacer(Modifier.weight(1f))
        Text("Apricot Glaze palette", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
    }
}

@Composable
private fun PreferenceRow(
    title: String,
    hint: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .toggleable(value = checked, role = Role.Switch, onValueChange = onToggle)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = cs.onSurface)
            Text(hint, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        BravissimaSwitch(checked = checked, enabled = true)
    }
}

@Composable
private fun SoundbarSection(
    state: SoundbarState,
    enabled: Boolean,
    onSetToggle: (SoundbarFeature, Boolean) -> Unit,
    onSetLevel: (SoundbarFeature, Int) -> Unit,
    onSetChoice: (SoundbarFeature, String) -> Unit,
    onRename: (String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    data class Group(val title: String, val features: List<SoundbarFeature>)
    val groups = listOf(
        Group("HDMI", hdmiFeatures),
        Group("Bluetooth", bluetoothFeatures),
        Group("General", generalFeatures),
    )
    groups.forEach { group ->
        val visible = group.features.filter { state.supports(it) }
        val bluetoothVisible = group.title == "Bluetooth" && state.supports(SoundbarFeature.BT_MODE)
        if (visible.isEmpty() && !bluetoothVisible) return@forEach
        BravissimaGroupCard(group.title) {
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
            if (group.title == "Bluetooth") {
                if (state.supports(SoundbarFeature.BT_MODE)) {
                    val mode = state.text(SoundbarFeature.BT_MODE)
                    if (mode != null) {
                        InfoRow(
                            FeatureLabels.label(SoundbarFeature.BT_MODE),
                            SoundbarPresentationFormatter.readOnlyValue(SoundbarFeature.BT_MODE, mode),
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "To pair a new phone or tablet, put the soundbar in pairing mode with its Bluetooth / PAIRING button. Remote pairing over TCP 33336 isn't exposed by this soundbar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun DiagnosticsCard(
    state: SoundbarState,
    expanded: Boolean,
    onToggleExpanded: (() -> Unit)?,
    managementInfo: Map<String, String>?,
    managementError: String?,
    onRefreshManagement: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    fun text(feature: SoundbarFeature): String? = when (val value = state.snapshot(feature).value) {
        is FeatureValue.Text -> SoundbarPresentationFormatter.readOnlyValue(feature, value.value)
        is FeatureValue.Choice -> SoundbarPresentationFormatter.formattedValue(feature, value)
        is FeatureValue.Toggle -> SoundbarPresentationFormatter.formattedValue(feature, value)
        is FeatureValue.Level -> SoundbarPresentationFormatter.formattedValue(feature, value)
        null -> null
    }
    BravissimaGroupCard("Network & diagnostics", headerClick = onToggleExpanded, expanded = if (onToggleExpanded != null) expanded else null) {
        if (expanded) {
            listOf(
                SoundbarFeature.MODEL,
                SoundbarFeature.FIRMWARE,
                SoundbarFeature.SERIAL,
                SoundbarFeature.MANUFACTURER,
                SoundbarFeature.DESTINATION,
                SoundbarFeature.LANGUAGE,
                SoundbarFeature.NETWORK_MODE,
                SoundbarFeature.NETWORK_DHCP,
                SoundbarFeature.IP_ADDRESS,
                SoundbarFeature.MAC_ADDRESS,
            ).forEach { feature ->
                text(feature)?.let { InfoRow(FeatureLabels.label(feature), it) }
            }
            val dhcpOn = (state.snapshot(SoundbarFeature.NETWORK_DHCP).value as? FeatureValue.Text)?.value?.equals("on", ignoreCase = true) == true
            if (dhcpOn) {
                Text(
                    "Tip: add a DHCP reservation for this soundbar in your router so its IP does not change and Bravissima keeps reconnecting directly.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            }
            InfoRow("Control port", "TCP 33336 · LAN, unencrypted")
            InfoRow(
                "External Control",
                when (state.externalControlOn) {
                    true -> "On · unauthenticated LAN control"
                    false -> "Off"
                    null -> "Unknown"
                },
            )
            listOf(SoundbarFeature.TIMEZONE, SoundbarFeature.TEMPERATURE).forEach { feature ->
                text(feature)?.let { InfoRow(FeatureLabels.label(feature), it) }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Network management (HTTP 54545)",
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.onSurface,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = onRefreshManagement,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Refresh") }
            }
            val rows = ManagementFormatter.displayRows(managementInfo.orEmpty())
            if (rows.isNotEmpty()) {
                rows.forEach { (label, value) -> InfoRow(label, value) }
            } else if (managementError != null) {
                Text(
                    "Network management details unavailable: $managementError",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
            } else {
                Text(
                    "Reading network details…",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AboutCard(
    externalOn: Boolean,
    target: String,
    onForgetClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    BravissimaGroupCard("About & forget") {
        InfoRow("App version", BuildConfig.VERSION_NAME)
        Spacer(Modifier.height(4.dp))
        Text(
            "Local control only. No Sony account, no cloud service, no telemetry. " +
                "Bravissima talks to the soundbar directly on your LAN over an unencrypted local connection.",
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            if (externalOn) {
                "External Control is on for $target over TCP 33336 (LAN, unencrypted)."
            } else {
                "Saved soundbar: $target"
            },
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onForgetClick,
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = cs.error),
            modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text(if (externalOn) "Turn off External Control & forget" else "Forget soundbar")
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
            modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp),
        ) {
            Text("Save name")
        }
    }
}

@Composable
private fun BravissimaGroupCard(
    title: String,
    headerClick: (() -> Unit)? = null,
    expanded: Boolean? = null,
    content: @Composable () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.6f)),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth()
                    .then(if (headerClick != null) Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = headerClick) else Modifier)
                    .padding(bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = cs.onSurface,
                    modifier = Modifier.weight(1f),
                )
                if (expanded != null) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                        tint = cs.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            content()
        }
    }
}


@Composable
private fun GrpcExtendedCard(
    grpcState: GrpcUiState,
    onStartGrpcSignIn: () -> String?,
    onCancelGrpcSignIn: (String?) -> Unit,
    onImportGrpcKeys: (String) -> String?,
    onRemoveGrpcKeys: () -> Unit,
    onRefreshGrpc: () -> Unit,
    onSetGrpcValue: (String, GrpcValue) -> Unit,
    onSendGrpcTransport: (String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    fun launchSignIn() {
        val url = onStartGrpcSignIn() ?: return
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }.onFailure {
            onCancelGrpcSignIn("Couldn't open a browser for Sony sign-in.")
        }
    }
    var showImport by remember { mutableStateOf(false) }
    var confirmRemove by remember { mutableStateOf(false) }
    if (showImport) {
        ImportGrpcKeysDialog(
            onDismiss = { showImport = false },
            onImport = { text ->
                val error = onImportGrpcKeys(text)
                if (error == null) {
                    showImport = false
                    null
                } else {
                    error
                }
            },
        )
    }
    if (confirmRemove) {
        AlertDialog(
            onDismissRequest = { confirmRemove = false },
            modifier = Modifier.dismissOnEscape { confirmRemove = false },
            icon = { Icon(Icons.Rounded.Info, contentDescription = null) },
            title = { Text("Remove authenticated keys?") },
            text = { Text("Bravissima will delete the stored session keys and disconnect the authenticated extras. Accountless TCP and HTTP features stay available.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmRemove = false
                        onRemoveGrpcKeys()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = cs.error, contentColor = cs.onError),
                ) { Text("Remove keys") }
            },
            dismissButton = { TextButton(onClick = { confirmRemove = false }) { Text("Cancel") } },
        )
    }
    BravissimaGroupCard("Authenticated extras") {
        Text(
            "Optional authenticated gRPC extras (now playing, transport, extended sound and speaker settings). " +
                "Sign in with your Sony account to obtain and refresh session keys automatically (including in the background while this device has network access), " +
                "or import keys manually. Credentials are encrypted on this device and excluded from backups.",
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        if (grpcState.signingIn) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                Text("Complete Sony sign-in in your browser…", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.weight(1f))
                TextButton(onClick = { onCancelGrpcSignIn(null) }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Cancel")
                }
            }
            grpcState.error?.let {
                Spacer(Modifier.height(6.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, color = cs.error)
            }
            TextButton(onClick = { launchSignIn() }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Try again")
            }
        } else if (!grpcState.configured || grpcState.reauthRequired) {
            Button(
                onClick = { launchSignIn() },
                modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text(if (grpcState.reauthRequired) "Sign in with Sony again" else "Sign in with Sony")
            }
            grpcState.error?.let {
                Spacer(Modifier.height(6.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, color = cs.error)
            }
            if (grpcState.configured) {
                OutlinedButton(
                    onClick = { confirmRemove = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = cs.error),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(if (grpcState.accountBacked) "Sign out" else "Remove keys") }
            }
            TextButton(onClick = { showImport = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Advanced: import keys JSON")
            }
            if (!grpcState.configured) return@BravissimaGroupCard
        } else {
            val status = when {
                grpcState.connecting -> "Connecting authenticated session…"
                grpcState.error != null -> grpcState.error
                grpcState.connected -> "Connected"
                else -> "Not connected"
            }
            InfoRow("Status", status)
            InfoRow("Sign-in", if (grpcState.accountBacked) "Sony account (auto-refreshing keys)" else "Imported session keys")
            if (grpcState.accountBacked) {
                BatteryOptimizationStatus()
            }
            grpcState.expiresAtMillis?.let { expires ->
                val remaining = expires - System.currentTimeMillis()
                val expiry = when {
                    remaining <= 0 -> "Expired — sign in again"
                    remaining < 3_600_000 -> "${remaining / 60_000} min remaining (auto-refresh soon)"
                    remaining < 86_400_000 -> "${remaining / 3_600_000} h remaining"
                    else -> "${remaining / 86_400_000} days remaining"
                }
                InfoRow("Key validity", expiry)
            }
            grpcState.deviceId?.let { InfoRow("Device ID", it) }
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (grpcState.connected) {
                    FilledTonalButton(
                        onClick = onRefreshGrpc,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text("Refresh") }
                }
                OutlinedButton(
                    onClick = { launchSignIn() },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(if (grpcState.accountBacked) "Sign in again" else "Switch account") }
                OutlinedButton(
                    onClick = { confirmRemove = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = cs.error),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Sign out") }
            }
            TextButton(onClick = { showImport = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Advanced: import keys JSON")
            }
        }
        if (!grpcState.connected) return@BravissimaGroupCard
        Spacer(Modifier.height(10.dp))
        GrpcNowPlaying(grpcState, onSendGrpcTransport)
        listOf(
            GrpcCatalog.Group.SOUND,
            GrpcCatalog.Group.SPEAKERS,
            GrpcCatalog.Group.SYSTEM,
            GrpcCatalog.Group.STATUS,
        ).forEach { group ->
            val items = GrpcCatalog.settings.filter { it.group == group && grpcState.values.containsKey(it.path) }
            if (items.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text(group.title, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                Spacer(Modifier.height(4.dp))
                items.forEach { setting ->
                    GrpcSettingControl(
                        setting = setting,
                        value = grpcState.values[setting.path],
                        onChange = { onSetGrpcValue(setting.path, it) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ImportGrpcKeysDialog(
    onDismiss: () -> Unit,
    onImport: (String) -> String?,
) {
    var text by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.dismissOnEscape(onDismiss),
        icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null) },
        title = { Text("Import session keys") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "Paste a session-keys JSON object you obtained through your own account or tooling. " +
                        "Required fields: device_id, key_id, hmac_key; optional: session_key, expires_at. " +
                        "No keys are sent anywhere and nothing is fetched from Sony.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it; error = null },
                    label = { Text("Session keys JSON") },
                    placeholder = { Text("{\"device_id\":\"…\",\"key_id\":\"…\",\"hmac_key\":\"…\"}") },
                    minLines = 5,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth(),
                )
                error?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { error = onImport(text) },
                enabled = text.isNotBlank(),
            ) { Text("Import") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun BatteryOptimizationStatus() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    fun ignoring(): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }
    fun restricted(): Boolean {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return false
        return am.isBackgroundRestricted
    }
    var ignoringOptimization by remember { mutableStateOf(ignoring()) }
    var backgroundRestricted by remember { mutableStateOf(restricted()) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                ignoringOptimization = ignoring()
                backgroundRestricted = restricted()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val status = when {
        backgroundRestricted -> "Restricted by system"
        ignoringOptimization -> "Unrestricted"
        else -> "Battery-optimized"
    }
    InfoRow("Background refresh", status)
    if (backgroundRestricted || !ignoringOptimization) {
        Text(
            if (backgroundRestricted) {
                "Background activity is restricted for Bravissima; Android may delay or stop key refresh until you open the app. Allow background activity in app settings."
            } else {
                "Android battery optimization may delay background key refresh. Set Bravissima to Unrestricted battery usage for reliable refresh."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(
            onClick = {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
            },
            modifier = Modifier.heightIn(min = 48.dp),
        ) { Text("Open app battery settings") }
    }
}

@Composable
private fun GrpcNowPlaying(state: GrpcUiState, onSendTransport: (String) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val values = state.values
    fun text(path: String): String? = (values[path] as? GrpcValue.Text)?.value?.takeIf { it.isNotBlank() }
    val title = text("playback_control.title")
    val artist = text("playback_control.artist")
    val album = text("playback_control.album")
    val playbackState = text("playback_control.playback_state")
    val format = text("playback_control.audio_format")
    val service = text("playback_control.service_name")
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainer,
        border = BorderStroke(1.dp, cs.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Now playing", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
            if (title == null && artist == null && service == null) {
                Text("No active media session reported by the soundbar.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            } else {
                if (title != null) Text(title, style = MaterialTheme.typography.titleMedium, color = cs.onSurface, maxLines = 2)
                val subtitle = listOfNotNull(artist, album).joinToString(" · ")
                if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 2)
            }
            val meta = listOfNotNull(
                service?.let { "Service: $it" },
                format?.let { "Format: ${it.replace('_', ' ')}" },
                playbackState?.let { "State: ${it.replaceFirstChar { c -> c.uppercase() }}" },
            ).joinToString(" · ")
            if (meta.isNotBlank()) Text(meta, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = { onSendTransport("prev") }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous track")
                }
                IconButton(onClick = { onSendTransport(if (playbackState == "play") "pause" else "play") }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(
                        if (playbackState == "play") Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playbackState == "play") "Pause" else "Play",
                    )
                }
                IconButton(onClick = { onSendTransport("next") }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next track")
                }
            }
        }
    }
}

@Composable
private fun GrpcSettingControl(
    setting: GrpcCatalog.Setting,
    value: GrpcValue?,
    onChange: (GrpcValue) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    when (setting.kind) {
        GrpcCatalog.Kind.READONLY -> {
            InfoRow(setting.label, GrpcCatalog.displayValue(setting, value).replace('_', ' '))
        }
        GrpcCatalog.Kind.TOGGLE -> {
            val on = (value as? GrpcValue.Bool)?.value ?: false
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(setting.label, style = MaterialTheme.typography.bodyLarge, color = cs.onSurface)
                    setting.hint?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant) }
                }
                BravissimaSwitch(checked = on, enabled = true, onCheckedChange = { onChange(GrpcValue.Bool(it)) })
            }
        }
        GrpcCatalog.Kind.CHOICE -> {
            val current = (value as? GrpcValue.Text)?.value
            Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Text(setting.label, style = MaterialTheme.typography.bodyLarge, color = cs.onSurface)
                setting.hint?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant) }
                Spacer(Modifier.height(8.dp))
                val options = setting.options
                ConnectedChoiceGrid(
                    labels = options.map(setting::labelFor),
                    selectedIndex = options.indexOf(current),
                    enabled = true,
                    columns = if (options.size >= 4) 2 else options.size.coerceAtLeast(1),
                    onSelectIndex = { index -> options.getOrNull(index)?.let { onChange(GrpcValue.Text(it)) } },
                )
            }
        }
        GrpcCatalog.Kind.LEVEL -> {
            var local by remember(setting.path, value) {
                mutableFloatStateOf(((value as? GrpcValue.Integer)?.value ?: setting.min).toFloat())
            }
            Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(setting.label, style = MaterialTheme.typography.bodyLarge, color = cs.onSurface)
                        setting.hint?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant) }
                    }
                    Text(local.roundToInt().toString(), style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalButton(
                        onClick = {
                            val next = (local.roundToInt() - 1).coerceIn(setting.min, setting.max)
                            local = next.toFloat()
                            onChange(GrpcValue.Integer(next))
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text("−") }
                    Slider(
                        value = local,
                        onValueChange = { local = it },
                        onValueChangeFinished = {
                            val next = local.roundToInt().coerceIn(setting.min, setting.max)
                            local = next.toFloat()
                            onChange(GrpcValue.Integer(next))
                        },
                        valueRange = setting.min.toFloat()..setting.max.toFloat(),
                        modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
                    )
                    FilledTonalButton(
                        onClick = {
                            val next = (local.roundToInt() + 1).coerceIn(setting.min, setting.max)
                            local = next.toFloat()
                            onChange(GrpcValue.Integer(next))
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text("+") }
                }
            }
        }
    }
}
