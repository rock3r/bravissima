package dev.sebastiano.bravissima.ui.screens

import android.app.StatusBarManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Speaker
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.foundation.LocalIndication
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.sebastiano.bravissima.BuildConfig
import dev.sebastiano.bravissima.R
import dev.sebastiano.bravissima.data.GrpcCatalog
import dev.sebastiano.bravissima.data.GrpcUiState
import dev.sebastiano.bravissima.protocol.grpc.GrpcValue
import dev.sebastiano.bravissima.protocol.model.FeatureValue
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.protocol.model.SoundbarState
import dev.sebastiano.bravissima.quick.QuickTilePrefs
import dev.sebastiano.bravissima.quick.SoundbarTileService
import dev.sebastiano.bravissima.ui.FeatureLabels
import dev.sebastiano.bravissima.ui.ManagementFormatter
import dev.sebastiano.bravissima.ui.SoundbarPresentationFormatter
import dev.sebastiano.bravissima.ui.components.BravissimaSwitch
import dev.sebastiano.bravissima.ui.components.BravissimaTopBar
import dev.sebastiano.bravissima.ui.components.ConnectingHeroCard
import dev.sebastiano.bravissima.ui.components.ConnectingProgressLine
import dev.sebastiano.bravissima.ui.components.ConnectingSkeletonCard
import dev.sebastiano.bravissima.ui.components.FeatureChoiceRow
import dev.sebastiano.bravissima.ui.components.FeatureSlider
import dev.sebastiano.bravissima.ui.components.FeatureToggleRow
import dev.sebastiano.bravissima.ui.components.GrpcSettingsGroupCard
import dev.sebastiano.bravissima.ui.components.InfoRow
import dev.sebastiano.bravissima.ui.components.SonyAccountSection
import dev.sebastiano.bravissima.ui.components.bravissimaFocusRing
import dev.sebastiano.bravissima.ui.components.dismissOnEscape
import dev.sebastiano.bravissima.ui.components.headingSemantics
import dev.sebastiano.bravissima.ui.components.rememberBravissimaTopBarScrollBehavior
import dev.sebastiano.bravissima.ui.components.rememberReducedMotion
import dev.sebastiano.bravissima.ui.components.sonyAccountSummary
import dev.sebastiano.bravissima.ui.motion.AppMotion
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
    SettingsDestination("soundbar", "Soundbar", Icons.Outlined.Speaker),
    SettingsDestination("hdmi", "TV & HDMI", Icons.Outlined.Tv),
    SettingsDestination("bluetooth", "Bluetooth", Icons.Outlined.Bluetooth),
    SettingsDestination("power", "Power & standby", Icons.Outlined.PowerSettingsNew),
    SettingsDestination("account", "Sony account", Icons.Outlined.AutoAwesome),
    SettingsDestination("spotify", "Spotify Connect", Icons.Outlined.MusicNote),
    SettingsDestination("app", "App colors & widgets", Icons.Outlined.Palette),
    SettingsDestination("diagnostics", "Connection & diagnostics", Icons.Outlined.Wifi),
    SettingsDestination("about", "About Bravissima", Icons.Outlined.Info),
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
)

@Composable
fun SettingsScreen(
    state: SoundbarState,
    deviceName: String,
    dynamicColor: Boolean,
    settingsState: SettingsState,
    detailId: String?,
    onOpenDetail: (String) -> Unit,
    onBackDetail: () -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
    onSetToggle: (SoundbarFeature, Boolean) -> Unit,
    onSetLevel: (SoundbarFeature, Int) -> Unit,
    onSetChoice: (SoundbarFeature, String) -> Unit,
    onRename: (String) -> Unit,
    onForget: (Boolean) -> Unit,
    managementInfo: Map<String, String>?,
    managementError: String?,
    managementLoading: Boolean,
    onRefreshManagement: () -> Unit,
    grpcState: GrpcUiState,
    onStartGrpcSignIn: () -> String?,
    onCancelGrpcSignIn: (String?) -> Unit,
    onImportGrpcKeys: (String) -> String?,
    onRemoveGrpcKeys: () -> Unit,
    onSetGrpcValue: (String, GrpcValue) -> Unit,
    btPairingBusy: Boolean,
    btPairingTcpActive: Boolean,
    btPairingError: String?,
    onStartBluetoothPairing: (() -> Unit) -> Unit,
    onStopBluetoothPairing: () -> Unit,
    onDismissBluetoothPairingError: () -> Unit,
    onDismissBluetoothPairingTcpActive: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val connected = state.link == LinkPhase.CONNECTED
    val enabled = connected && state.powerOn != false
    val externalOn = state.externalControlOn == true
    val topBarScroll = rememberBravissimaTopBarScrollBehavior()
    val reducedMotion = rememberReducedMotion()
    val inputMode = LocalInputModeManager.current
    val categoryFastFloat = AppMotion.fastEffects<Float>()
    val categoryDefaultFloat = AppMotion.defaultEffects<Float>()
    var instantCategoryChange by remember { mutableStateOf(false) }

    LaunchedEffect(state.link) {
        if (state.link == LinkPhase.CONNECTED && managementInfo == null) onRefreshManagement()
    }

    if (settingsState.renameOpen) {
        DeviceRenameDialog(
            value = settingsState.renameValue,
            onValueChange = { settingsState.renameValue = it },
            onDismiss = { settingsState.renameOpen = false },
            onRename = {
                settingsState.renameOpen = false
                onRename(it)
            },
        )
    }
    if (settingsState.confirmForget) {
        AlertDialog(
            onDismissRequest = { settingsState.confirmForget = false },
            modifier = Modifier.dismissOnEscape { settingsState.confirmForget = false },
            icon = { Icon(Icons.Outlined.Info, contentDescription = null) },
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
                                    value = settingsState.turnOffExternalOnForget,
                                    role = Role.Checkbox,
                                    onValueChange = { settingsState.turnOffExternalOnForget = it },
                                )
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Checkbox(checked = settingsState.turnOffExternalOnForget, onCheckedChange = null)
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
                    if (externalOn && settingsState.turnOffExternalOnForget) {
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
                        settingsState.confirmForget = false
                        onForget(settingsState.turnOffExternalOnForget)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = cs.error, contentColor = cs.onError),
                ) { Text("Forget soundbar") }
            },
            dismissButton = { TextButton(onClick = { settingsState.confirmForget = false }) { Text("Cancel") } },
        )
    }

    @Composable
    fun DestinationContent(id: String) {
        when (id) {
            "soundbar" -> SoundbarSettings(
                state = state,
                deviceName = deviceName,
                enabled = enabled,
                onRenameClick = { settingsState.beginRename(deviceName) },
                onForgetClick = { settingsState.confirmForget = true },
                onSetToggle = onSetToggle,
            )
            "hdmi" -> FeatureSettings("TV & HDMI", hdmiFeatures, state, enabled, onSetToggle, onSetLevel, onSetChoice)
            "bluetooth" -> BluetoothSettings(
                deviceName = deviceName,
                state = state,
                enabled = enabled,
                pairingTarget = settingsState.pairingTarget,
                onPairingTargetChange = { settingsState.pairingTarget = it },
                onSetChoice = onSetChoice,
                grpcState = grpcState,
                pairingBusy = btPairingBusy,
                pairingTcpActive = btPairingTcpActive,
                pairingError = btPairingError,
                onStartPairing = onStartBluetoothPairing,
                onStopPairing = onStopBluetoothPairing,
                onDismissPairingError = onDismissBluetoothPairingError,
                onDismissTcpActive = onDismissBluetoothPairingTcpActive,
            )
            "power" -> FeatureSettings("Power & standby", powerFeatures, state, enabled, onSetToggle, onSetLevel, onSetChoice)
            "account" -> SonyAccountSection(
                grpcState = grpcState,
                onStartGrpcSignIn = onStartGrpcSignIn,
                onCancelGrpcSignIn = onCancelGrpcSignIn,
                onImportGrpcKeys = onImportGrpcKeys,
                onRemoveGrpcKeys = onRemoveGrpcKeys,
            )
            "spotify" -> SpotifySettings(deviceName = deviceName, grpcState = grpcState)
            "app" -> AppearanceSettings(
                dynamicColor = dynamicColor,
                onSetDynamicColor = onSetDynamicColor,
            )
            "diagnostics" -> DiagnosticsSettings(
                state = state,
                managementInfo = managementInfo,
                managementError = managementError,
                managementLoading = managementLoading,
                technicalExpanded = settingsState.technicalExpanded,
                onTechnicalExpandedChange = { settingsState.technicalExpanded = it },
                onRefreshManagement = onRefreshManagement,
                grpcState = grpcState,
                onSetGrpcValue = onSetGrpcValue,
            )
            "about" -> AboutSettings()
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 600.dp
        val expanded = maxWidth >= 840.dp
        val compactDetail = !wide && detailId != null
        val activeId = when {
            wide -> detailId ?: settingsState.selectedId ?: "soundbar"
            detailId != null -> detailId
            else -> null
        }
        val title = if (wide) "Settings" else activeId?.let { id -> destinations.firstOrNull { it.id == id }?.title } ?: "Settings"
        val scrollModifier = Modifier.nestedScroll(topBarScroll.nestedScrollConnection)
        Scaffold(
            containerColor = cs.surface,
            topBar = {
                BravissimaTopBar(
                    title = title,
                    subtitle = null,
                    scrollBehavior = topBarScroll,
                    onBack = if (compactDetail) onBackDetail else null,
                )
            },
        ) { padding ->
            Row(
                Modifier.fillMaxSize().padding(padding),
                verticalAlignment = Alignment.Top,
            ) {
                if (wide) {
                    val railWidth = if (expanded) 320.dp else 220.dp
                    Column(
                        Modifier.width(railWidth).fillMaxHeight().verticalScroll(rememberScrollState())
                            .padding(start = 12.dp, top = 8.dp, bottom = 16.dp, end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        destinations.forEach { destination ->
                            SettingsNavItem(
                                destination = destination,
                                selected = destination.id == activeId,
                                badge = if (destination.id == "account") sonyAccountSummary(grpcState) else null,
                                onClick = {
                                    if (settingsState.selectedId != destination.id) {
                                        instantCategoryChange = inputMode.inputMode == InputMode.Keyboard
                                        settingsState.selectedId = destination.id
                                    }
                                },
                            )
                        }
                    }
                }
                Box(
                    Modifier.weight(1f).fillMaxHeight(),
                    contentAlignment = Alignment.TopStart,
                ) {
                    if (wide) {
                        AnimatedContent(
                            targetState = activeId ?: "soundbar",
                            transitionSpec = {
                                if (instantCategoryChange) {
                                    EnterTransition.None togetherWith ExitTransition.None
                                } else if (reducedMotion) {
                                    fadeIn(animationSpec = categoryFastFloat) togetherWith
                                        fadeOut(animationSpec = categoryFastFloat)
                                } else {
                                    fadeIn(animationSpec = categoryDefaultFloat) togetherWith
                                        fadeOut(animationSpec = categoryFastFloat)
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopStart,
                            label = "settings-category",
                        ) { idKey ->
                            DetailColumn(
                                id = idKey,
                                settingsState = settingsState,
                                scrollModifier = scrollModifier,
                                maxContentWidth = if (expanded) 640.dp else null,
                            ) {
                                if (state.link != LinkPhase.CONNECTED) ConnectingProgressLine()
                                if (state.link != LinkPhase.CONNECTED && state.features.isEmpty() && idKey !in setOf("account", "app", "about", "spotify")) {
                                    ConnectingHeroCard(
                                        title = "Reconnecting to $deviceName",
                                        subtitle = "Loading soundbar details",
                                    )
                                    ConnectingSkeletonCard("Details", rows = 3)
                                } else {
                                    DestinationContent(idKey)
                                }
                            }
                        }
                    } else if (activeId == null) {
                        Column(
                            Modifier.fillMaxSize().then(scrollModifier).verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 8.dp).padding(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            if (state.link != LinkPhase.CONNECTED) ConnectingProgressLine()
                            if (state.link != LinkPhase.CONNECTED && state.features.isEmpty()) {
                                ConnectingHeroCard(
                                    title = "Reconnecting to $deviceName",
                                    subtitle = "Setting up your local connection",
                                )
                            }
                            SettingsHome(
                                state = state,
                                deviceName = deviceName,
                                grpcState = grpcState,
                                onOpen = onOpenDetail,
                            )
                        }
                    } else {
                        DetailColumn(
                            id = activeId,
                            settingsState = settingsState,
                            scrollModifier = scrollModifier,
                            maxContentWidth = null,
                        ) {
                            if (state.link != LinkPhase.CONNECTED) ConnectingProgressLine()
                            if (state.link != LinkPhase.CONNECTED && state.features.isEmpty() && activeId !in setOf("account", "app", "about", "spotify")) {
                                ConnectingHeroCard(
                                    title = "Reconnecting to $deviceName",
                                    subtitle = "Loading soundbar details",
                                )
                                ConnectingSkeletonCard("Details", rows = 3)
                            } else {
                                DestinationContent(activeId)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailColumn(
    id: String,
    settingsState: SettingsState,
    scrollModifier: Modifier,
    maxContentWidth: Dp?,
    content: @Composable () -> Unit,
) {
    key(id) {
        val scroll = rememberScrollState(initial = settingsState.detailScroll[id] ?: 0)
        DisposableEffect(id) {
            onDispose { settingsState.detailScroll[id] = scroll.value }
        }
        LaunchedEffect(scroll.value) {
            settingsState.detailScroll[id] = scroll.value
        }
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopStart) {
            val targetWidth = if (maxContentWidth != null) {
                (maxWidth - 32.dp).coerceAtMost(maxContentWidth)
            } else {
                maxWidth
            }
            Column(
                modifier = Modifier.width(targetWidth + 32.dp)
                    .fillMaxHeight()
                    .then(scrollModifier).verticalScroll(scroll)
                    .padding(horizontal = 16.dp, vertical = 8.dp).padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsHome(
    state: SoundbarState,
    deviceName: String,
    grpcState: GrpcUiState,
    onOpen: (String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val model = state.text(SoundbarFeature.MODEL)?.let {
        SoundbarPresentationFormatter.readOnlyValue(SoundbarFeature.MODEL, it)
    }
    val cardSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier.fillMaxWidth()
            .bravissimaFocusRing(cardSource, 24.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(cs.surfaceContainerLow)
            .clickable(
                interactionSource = cardSource,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = { onOpen("soundbar") },
            )
            .padding(16.dp)
            .semantics { contentDescription = listOfNotNull(deviceName, model).joinToString(", ") },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(deviceName, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
            if (!model.isNullOrBlank()) {
                Text(model, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
        }
        Spacer(Modifier.width(8.dp))
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = cs.onSurfaceVariant)
    }
    SettingsGroup("Soundbar") {
        SettingsRow("TV & HDMI", Icons.Outlined.Tv, onClick = { onOpen("hdmi") })
        SettingsRow("Bluetooth", Icons.Outlined.Bluetooth, onClick = { onOpen("bluetooth") })
        SettingsRow("Power & standby", Icons.Outlined.PowerSettingsNew, onClick = { onOpen("power") })
    }
    SettingsGroup("Bravissima") {
        SettingsRow(
            title = "Sony account",
            icon = Icons.Outlined.AutoAwesome,
            subtitle = sonyAccountSummary(grpcState),
            onClick = { onOpen("account") },
        )
        SettingsRow(
            title = "Spotify Connect",
            icon = Icons.Outlined.MusicNote,
            subtitle = spotifyStatusSummary(grpcState),
            onClick = { onOpen("spotify") },
        )
        SettingsRow("App colors & widgets", Icons.Outlined.Palette, onClick = { onOpen("app") })
        SettingsRow("Connection & diagnostics", Icons.Outlined.Wifi, onClick = { onOpen("diagnostics") })
    }
    SettingsGroup("About") {
        SettingsRow("About Bravissima", Icons.Outlined.Info, onClick = { onOpen("about") })
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (title.isNotBlank()) {
            Text(
                title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, bottom = 2.dp),
            )
        }
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) { content() }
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
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
            .bravissimaFocusRing(source, 18.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = source,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .semantics { contentDescription = listOfNotNull(title, subtitle).joinToString(", ") },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = cs.onSurface)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
        }
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = cs.onSurfaceVariant)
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
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier.fillMaxWidth()
            .heightIn(min = 48.dp)
            .bravissimaFocusRing(source, 18.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) cs.secondaryContainer else Color.Transparent)
            .selectable(
                selected = selected,
                role = Role.Tab,
                interactionSource = source,
                indication = LocalIndication.current,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .semantics { contentDescription = listOfNotNull(destination.title, badge).joinToString(", ") },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            destination.icon,
            contentDescription = null,
            tint = if (selected) cs.onSurface else cs.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                destination.title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (selected) cs.onSurface else cs.onSurfaceVariant,
            )
            if (!badge.isNullOrBlank()) {
                Text(
                    badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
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
    SettingsGroup(title = "") {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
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

private fun spotifyStatusSummary(grpcState: GrpcUiState): String {
    if (!grpcState.connected) return "Setup guide"
    val status = (grpcState.values[GrpcCatalog.SPOTIFY_STATUS_PATH] as? GrpcValue.Text)?.value ?: return "Setup guide"
    return when (status) {
        "available" -> "Available"
        "disconnected" -> "Not connected"
        "logout" -> "Reconnect in Spotify"
        else -> "Setup guide"
    }
}

@Composable
private fun BluetoothSettings(
    deviceName: String,
    state: SoundbarState,
    enabled: Boolean,
    pairingTarget: String,
    onPairingTargetChange: (String) -> Unit,
    onSetChoice: (SoundbarFeature, String) -> Unit,
    grpcState: GrpcUiState,
    pairingBusy: Boolean,
    pairingTcpActive: Boolean,
    pairingError: String?,
    onStartPairing: (() -> Unit) -> Unit,
    onStopPairing: () -> Unit,
    onDismissPairingError: () -> Unit,
    onDismissTcpActive: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    fun openBluetoothSettings() {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
    val grpcMode = (grpcState.values[GrpcCatalog.BLUETOOTH_PAIRING_MODE_PATH] as? GrpcValue.Text)?.value
    val grpcStatus = (grpcState.values[GrpcCatalog.BLUETOOTH_PAIRING_STATUS_PATH] as? GrpcValue.Text)?.value
    val grpcResult = (grpcState.values[GrpcCatalog.BLUETOOTH_PAIRING_RESULT_PATH] as? GrpcValue.Text)?.value
    val grpcPairingActive = grpcMode == "pairing"
    val pairingActive = grpcPairingActive || pairingTcpActive
    val statusLabel = when (grpcStatus) {
        "connected" -> "Connected"
        "connecting" -> "Connecting…"
        "notconnected" -> "Not connected"
        else -> null
    }
    val resultLabel = when (grpcResult) {
        "success" -> "Pairing succeeded"
        "failed" -> "Pairing failed"
        else -> null
    }
    val errorText = pairingError ?: grpcState.error?.takeIf {
        it.contains("pairing", ignoreCase = true) || it.contains("Bluetooth", ignoreCase = true)
    }
    SettingsGroup(title = "") {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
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
            if (statusLabel != null) InfoRow("Bluetooth connection", statusLabel)
            if (resultLabel != null) InfoRow("Last pairing", resultLabel)
        }
    }
    SettingsGroup("Pair a device") {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Put the soundbar in pairing mode, then pair from this phone or another device.",
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
            )
            if (pairingActive) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = cs.secondaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Pairing mode is on", style = MaterialTheme.typography.titleSmall, color = cs.onSecondaryContainer)
                        Text(
                            if (pairingTarget == "this") {
                                "Open Bluetooth settings on this phone and choose $deviceName."
                            } else {
                                "On the other device, open Bluetooth settings and choose $deviceName."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSecondaryContainer,
                        )
                        if (statusLabel != null) InfoRow("Connection", statusLabel)
                        if (resultLabel != null) InfoRow("Last result", resultLabel)
                        if (grpcPairingActive) {
                            OutlinedButton(
                                onClick = onStopPairing,
                                enabled = !pairingBusy,
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) { Text("Stop pairing") }
                        } else {
                            Text(
                                "Pairing mode ends automatically after a few minutes.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSecondaryContainer,
                            )
                            TextButton(onClick = onDismissTcpActive, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("Done")
                            }
                        }
                        if (pairingTarget == "this") {
                            TextButton(onClick = { openBluetoothSettings() }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("Open Bluetooth settings")
                            }
                        }
                    }
                }
            } else {
                Button(
                    onClick = {
                        onPairingTargetChange("this")
                        onStartPairing { openBluetoothSettings() }
                    },
                    enabled = !pairingBusy,
                    modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    if (pairingBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(if (pairingBusy) "Starting pairing…" else "Pair this phone")
                }
                OutlinedButton(
                    onClick = {
                        onPairingTargetChange("other")
                        onStartPairing {}
                    },
                    enabled = !pairingBusy,
                    modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth().heightIn(min = 48.dp),
                ) { Text("Pair another device") }
            }
            errorText?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = cs.error)
                TextButton(onClick = onDismissPairingError, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Dismiss")
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                "You can also press the Bluetooth / PAIRING button on the soundbar at any time.",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SpotifySettings(deviceName: String, grpcState: GrpcUiState) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val launchIntent = remember {
        context.packageManager.getLaunchIntentForPackage("com.spotify.music")
    }
    val spotifyStatus = if (grpcState.connected) {
        (grpcState.values[GrpcCatalog.SPOTIFY_STATUS_PATH] as? GrpcValue.Text)?.value
    } else {
        null
    }
    val statusLabel = when (spotifyStatus) {
        "available" -> "Available"
        "disconnected" -> "Not connected"
        "logout" -> "Reconnect in Spotify"
        null -> null
        else -> spotifyStatus.replaceFirstChar { it.uppercase() }
    }
    fun openStore() {
        val uri = Uri.parse("market://details?id=com.spotify.music")
        val fallback = Uri.parse("https://play.google.com/store/apps/details?id=com.spotify.music")
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onFailure {
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, fallback).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }
    }
    SettingsGroup(title = "") {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (statusLabel != null) {
                InfoRow("Spotify", statusLabel)
            }
            if (spotifyStatus == "logout" || spotifyStatus == "disconnected") {
                Text(
                    "Spotify needs to reconnect. Open Spotify and choose $deviceName again.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.error,
                )
            } else if (spotifyStatus == "available") {
                Text(
                    "Spotify Connect is ready. Choose $deviceName from the device menu in Spotify.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                )
            } else {
                Text(
                    "Play music from your phone through the soundbar with Spotify Connect.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                )
            }
        }
    }
    SettingsGroup("Setup guide") {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                "Make sure your phone and soundbar are on the same Wi-Fi network.",
                "Open Spotify and start playing something.",
                "Tap the device / Connect button in Spotify and choose $deviceName.",
                "Spotify plays through the soundbar; Bravissima's Input also switches to Spotify.",
            ).forEachIndexed { index, step ->
                Row(Modifier.fillMaxWidth()) {
                    Text(
                        "${index + 1}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.primary,
                        modifier = Modifier.width(32.dp),
                    )
                    Text(step, style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                "Sign in to Spotify inside the Spotify app. Bravissima never sees your Spotify account or password.",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
            )
            if (launchIntent != null) {
                Button(
                    onClick = {
                        runCatching { context.startActivity(launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                            .onFailure { openStore() }
                    },
                    modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth().heightIn(min = 48.dp),
                ) { Text("Open Spotify") }
            } else {
                FilledTonalButton(
                    onClick = { openStore() },
                    modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth().heightIn(min = 48.dp),
                ) { Text("Get Spotify") }
            }
            TextButton(
                onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://spotify.com/connect"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }
                },
                contentPadding = PaddingValues(horizontal = 0.dp, vertical = 8.dp),
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text("Spotify Connect help") }
        }
    }
}

@Composable
private fun SoundbarSettings(
    state: SoundbarState,
    deviceName: String,
    enabled: Boolean,
    onRenameClick: () -> Unit,
    onForgetClick: () -> Unit,
    onSetToggle: (SoundbarFeature, Boolean) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    SettingsGroup(title = "") {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            SettingsRow(
                title = "Soundbar name",
                icon = Icons.Outlined.Speaker,
                subtitle = deviceName,
                onClick = onRenameClick,
            )
            val detailsBefore = listOf(
                SoundbarFeature.MODEL,
                SoundbarFeature.FIRMWARE,
            )
            detailsBefore.forEach { feature ->
                val value = when (val v = state.snapshot(feature).value) {
                    is FeatureValue.Text -> SoundbarPresentationFormatter.readOnlyValue(feature, v.value)
                    is FeatureValue.Choice -> SoundbarPresentationFormatter.formattedValue(feature, v)
                    else -> null
                }
                value?.let { InfoRow(FeatureLabels.label(feature), it) }
            }
            if (state.supports(SoundbarFeature.AUTO_UPDATE)) {
                FeatureToggleRow(
                    feature = SoundbarFeature.AUTO_UPDATE,
                    state = state,
                    enabled = enabled,
                    showHint = false,
                ) { on -> onSetToggle(SoundbarFeature.AUTO_UPDATE, on) }
            }
            val detailsAfter = listOf(
                SoundbarFeature.SERIAL,
                SoundbarFeature.MANUFACTURER,
                SoundbarFeature.DESTINATION,
                SoundbarFeature.LANGUAGE,
            )
            detailsAfter.forEach { feature ->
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
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    onDismiss: () -> Unit,
    onRename: (String) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.dismissOnEscape(onDismiss),
        title = { Text("Rename soundbar") },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { next ->
                    onValueChange(next.copy(text = next.text.take(32)))
                },
                label = { Text("Soundbar name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                onClick = { onRename(value.text) },
                enabled = value.text.isNotBlank(),
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun AppearanceSettings(
    dynamicColor: Boolean,
    onSetDynamicColor: (Boolean) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val widgetManager = AppWidgetManager.getInstance(context)
    val lifecycleOwner = LocalLifecycleOwner.current
    var tileAdded by remember { mutableStateOf(QuickTilePrefs.isSoundbarTileAdded(context)) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                tileAdded = QuickTilePrefs.isSoundbarTileAdded(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    SettingsGroup("App colors") {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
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
    SettingsGroup("Widgets & tiles") {
        Column(
            Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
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
            if (!tileAdded) {
                FilledTonalButton(
                    onClick = {
                        val statusBar = context.getSystemService(StatusBarManager::class.java)
                        if (statusBar != null) {
                            runCatching {
                                statusBar.requestAddTileService(
                                    ComponentName(context, SoundbarTileService::class.java),
                                    context.getString(R.string.tile_soundbar),
                                    Icon.createWithResource(context, R.drawable.ic_tile_soundbar),
                                    context.mainExecutor,
                                ) { result ->
                                    if (result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ||
                                        result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED
                                    ) {
                                        QuickTilePrefs.setSoundbarTileAdded(context, true)
                                        tileAdded = true
                                    }
                                }
                            }
                        }
                    },
                    modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth().heightIn(min = 48.dp),
                ) { Text("Add Quick Settings tile") }
            }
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
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
            .bravissimaFocusRing(source, 18.dp)
            .clip(RoundedCornerShape(18.dp))
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                interactionSource = source,
                indication = LocalIndication.current,
                onClick = onClick,
            )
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
    managementLoading: Boolean,
    technicalExpanded: Boolean,
    onTechnicalExpandedChange: (Boolean) -> Unit,
    onRefreshManagement: () -> Unit,
    grpcState: GrpcUiState,
    onSetGrpcValue: (String, GrpcValue) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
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
    val technicalSource = remember { MutableInteractionSource() }
    SettingsGroup("Connection") {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            mainRows.forEach { (label, value) -> InfoRow(label, value) }
            if (mainRows.isEmpty()) {
                stateText(SoundbarFeature.IP_ADDRESS)?.let { InfoRow("IP address", it) }
            }
            managementError?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = cs.error)
            }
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
                TextButton(
                    onClick = onRefreshManagement,
                    enabled = !managementLoading,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    if (managementLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(if (managementLoading) "Refreshing…" else if (managementError != null) "Retry" else "Refresh")
                }
            }
            if (rows.isEmpty() && managementError == null && !managementLoading) {
                Text("Reading network details…", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
        }
    }
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth()
                    .bravissimaFocusRing(technicalSource, 14.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(
                        interactionSource = technicalSource,
                        indication = LocalIndication.current,
                        role = Role.Button,
                        onClick = { onTechnicalExpandedChange(!technicalExpanded) },
                    )
                    .padding(vertical = 4.dp)
                    .semantics {
                        stateDescription = if (technicalExpanded) "Expanded" else "Collapsed"
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Technical details",
                    style = MaterialTheme.typography.titleMedium,
                    color = cs.onSurface,
                    modifier = Modifier.weight(1f).headingSemantics(),
                )
                Text(if (technicalExpanded) "Hide" else "Show", style = MaterialTheme.typography.labelMedium, color = cs.primary)
            }
            AnimatedVisibility(
                visible = technicalExpanded,
                enter = expandVertically(animationSpec = AppMotion.fastEffects()) + fadeIn(animationSpec = AppMotion.fastEffects()),
                exit = shrinkVertically(animationSpec = AppMotion.fastEffects()) + fadeOut(animationSpec = AppMotion.fastEffects()),
            ) {
                Column(Modifier.padding(top = 6.dp)) {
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
    SettingsGroup(title = "") {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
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
