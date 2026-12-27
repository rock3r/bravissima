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
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Description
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
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import dev.sebastiano.bravissima.BuildConfig
import dev.sebastiano.bravissima.R
import dev.sebastiano.bravissima.data.GrpcCatalog
import dev.sebastiano.bravissima.data.GrpcUiState
import dev.sebastiano.bravissima.protocol.discovery.SoundbarModels
import dev.sebastiano.bravissima.protocol.grpc.GrpcValue
import dev.sebastiano.bravissima.protocol.discovery.ModelSupport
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
import dev.sebastiano.bravissima.ui.components.ConsoleActionKey
import dev.sebastiano.bravissima.ui.components.ConsoleArrow
import dev.sebastiano.bravissima.ui.components.ConsoleKey
import dev.sebastiano.bravissima.ui.components.SignalColors
import dev.sebastiano.bravissima.ui.components.SignalText
import dev.sebastiano.bravissima.ui.components.animatedSignalColors
import dev.sebastiano.bravissima.ui.components.signalColors
import dev.sebastiano.bravissima.ui.components.ConnectingProgressLine
import dev.sebastiano.bravissima.ui.components.DisclosureCard
import dev.sebastiano.bravissima.ui.components.LocalBottomContentInset
import dev.sebastiano.bravissima.ui.components.FeatureChoiceRow
import dev.sebastiano.bravissima.ui.components.FeatureSlider
import dev.sebastiano.bravissima.ui.components.FeatureToggleRow
import dev.sebastiano.bravissima.ui.components.GrpcSettingsGroupCard
import dev.sebastiano.bravissima.ui.components.GrpcSettingControl
import dev.sebastiano.bravissima.ui.components.SkeletonBlock
import dev.sebastiano.bravissima.ui.components.SkeletonChoiceRow
import dev.sebastiano.bravissima.ui.components.SkeletonFeatureRow
import dev.sebastiano.bravissima.ui.components.SkeletonGrpcRows
import dev.sebastiano.bravissima.ui.components.SkeletonInfoRow
import dev.sebastiano.bravissima.ui.components.SkeletonKey
import dev.sebastiano.bravissima.ui.components.SkeletonPanel
import dev.sebastiano.bravissima.ui.components.SkeletonToggleRow
import dev.sebastiano.bravissima.ui.components.LockedGrpcRows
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
    val icon: ImageVector? = null,
    val iconRes: Int? = null,
)

private val staticSettingsIds = setOf("account", "app", "about", "licenses", "spotify")

private val destinations = listOf(
    SettingsDestination("soundbar", "Soundbar", iconRes = R.drawable.ic_settings_soundbar),
    SettingsDestination("speakers", "Wireless speakers", Icons.Outlined.Speaker),
    SettingsDestination("hdmi", "TV & HDMI", Icons.Outlined.Tv),
    SettingsDestination("bluetooth", "Bluetooth", Icons.Outlined.Bluetooth),
    SettingsDestination("power", "Power & standby", Icons.Outlined.PowerSettingsNew),
    SettingsDestination("account", "Sony account", Icons.Outlined.AccountCircle),
    SettingsDestination("app", "App colors & widgets", Icons.Outlined.Palette),
    SettingsDestination("diagnostics", "Connection & diagnostics", Icons.Outlined.Wifi),
    SettingsDestination("about", "About Bravissima", Icons.Outlined.Info),
    SettingsDestination("licenses", "Open source licenses", Icons.Outlined.Description),
)

private val hdmiFeatures = listOf(
    SoundbarFeature.HDMI_CEC,
    SoundbarFeature.HDMI_STANDBY_LINK,
    SoundbarFeature.HDMI_PASSTHROUGH,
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
    wideLayout: Boolean = false,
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
    onStartSpeakerLink: (String) -> Unit,
    onCompleteSpeakerLink: () -> Unit,
    onCancelSpeakerLink: () -> Unit,
    btPairingBusy: Boolean,
    btPairingTcpActive: Boolean,
    btPairingError: String?,
    onStartBluetoothPairing: (() -> Unit) -> Unit,
    onStopBluetoothPairing: () -> Unit,
    onDismissBluetoothPairingError: () -> Unit,
    onDismissBluetoothPairingTcpActive: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val pal = animatedSignalColors(state)
    val connected = state.link == LinkPhase.CONNECTED
    val enabled = connected && state.powerOn != false
    val externalOn = state.externalControlOn == true
    val topBarScroll = rememberBravissimaTopBarScrollBehavior()
    val reducedMotion = rememberReducedMotion()
    val inputMode = LocalInputModeManager.current
    val categoryFastFloat = AppMotion.fastEffects<Float>()
    val categoryDefaultFloat = AppMotion.defaultEffects<Float>()
    var instantCategoryChange by remember { mutableStateOf(false) }

    // Network details load whenever the diagnostics page opens; failed loads offer Retry in place.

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
    if (settingsState.networkStandbyConfirm) {
        AlertDialog(
            onDismissRequest = { settingsState.networkStandbyConfirm = false },
            modifier = Modifier.dismissOnEscape { settingsState.networkStandbyConfirm = false },
            title = { Text("Turn off network standby?") },
            text = { Text("Bravissima may not be able to turn the soundbar on.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        settingsState.networkStandbyConfirm = false
                        onSetToggle(SoundbarFeature.NETWORK_BT_STANDBY, false)
                    },
                ) { Text("Turn off") }
            },
            dismissButton = {
                TextButton(onClick = { settingsState.networkStandbyConfirm = false }) { Text("Cancel") }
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
            "speakers" -> WirelessSpeakersSettings(
                deviceName = deviceName,
                grpcState = grpcState,
                onSetGrpcValue = onSetGrpcValue,
                onStartSpeakerLink = onStartSpeakerLink,
                onCompleteSpeakerLink = onCompleteSpeakerLink,
                onCancelSpeakerLink = onCancelSpeakerLink,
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
            "power" -> FeatureSettings(
                title = "Power & standby",
                features = powerFeatures,
                state = state,
                enabled = enabled,
                onSetToggle = onSetToggle,
                onSetLevel = onSetLevel,
                onSetChoice = onSetChoice,
                onRequestTurnOffNetworkStandby = { settingsState.networkStandbyConfirm = true },
            )
            "account" -> SonyAccountSection(
                grpcState = grpcState,
                onStartGrpcSignIn = onStartGrpcSignIn,
                onCancelGrpcSignIn = onCancelGrpcSignIn,
                onImportGrpcKeys = onImportGrpcKeys,
                onRemoveGrpcKeys = onRemoveGrpcKeys,
            )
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
                onRetry = onRefreshManagement,
                grpcState = grpcState,
                onSetGrpcValue = onSetGrpcValue,
            )
            "about" -> AboutSettings()
            "licenses" -> LicensesSettings()
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val shellMaxWidth = maxWidth
        val twoPane = wideLayout && shellMaxWidth >= 460.dp
        val expanded = shellMaxWidth >= 840.dp
        val activeId = when {
            wideLayout -> detailId ?: settingsState.selectedId ?: "soundbar"
            detailId != null -> detailId
            else -> null
        }
        val title = when {
            twoPane -> "Settings"
            activeId != null -> destinations.firstOrNull { it.id == activeId }?.title ?: "Settings"
            else -> "Settings"
        }
        val scrollModifier = Modifier.nestedScroll(topBarScroll.nestedScrollConnection)
        LaunchedEffect(activeId) {
            if (activeId == "diagnostics" && state.link == LinkPhase.CONNECTED) onRefreshManagement()
        }
        Scaffold(
            containerColor = pal.bg,
            topBar = {
                BravissimaTopBar(
                    title = title,
                    subtitle = null,
                    scrollBehavior = topBarScroll,
                    palette = pal,
                    onBack = if (!wideLayout && detailId != null && activeId != null) onBackDetail else null,
                )
            },
        ) { padding ->
            val contentBottom = padding.calculateBottomPadding() + LocalBottomContentInset.current + 24.dp
            Row(
                Modifier.fillMaxSize().padding(top = padding.calculateTopPadding()),
                verticalAlignment = Alignment.Top,
            ) {
                if (twoPane) {
                    val baseListWidth = if (expanded) 320.dp else 212.dp
                    val maxListWidth = (shellMaxWidth - 360.dp).coerceAtLeast(200.dp)
                    Column(
                        Modifier.width(IntrinsicSize.Max).widthIn(min = baseListWidth, max = maxListWidth)
                            .fillMaxHeight().verticalScroll(rememberScrollState())
                            .padding(start = 16.dp, top = 8.dp, bottom = contentBottom, end = 8.dp),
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
                    contentAlignment = Alignment.TopCenter,
                ) {
                    if (twoPane) {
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
                            contentAlignment = Alignment.TopCenter,
                            label = "settings-category",
                        ) { idKey ->
                            DetailColumn(
                                id = idKey,
                                settingsState = settingsState,
                                scrollModifier = scrollModifier,
                                maxContentWidth = 640.dp,
                                heading = destinations.firstOrNull { it.id == idKey }?.title,
                                contentBottom = contentBottom,
                            ) {
                                if (state.link != LinkPhase.CONNECTED) ConnectingProgressLine()
                                if (state.link != LinkPhase.CONNECTED && idKey !in staticSettingsIds) {
                                    SettingsConnectingDetail(idKey, pal, grpcState)
                                } else {
                                    DestinationContent(idKey)
                                }
                            }
                        }
                    } else if (activeId == null) {
                        Column(
                            Modifier.fillMaxSize().then(scrollModifier).verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 8.dp).padding(bottom = contentBottom),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            if (state.link != LinkPhase.CONNECTED) ConnectingProgressLine()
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
                            heading = null,
                            contentBottom = contentBottom,
                        ) {
                            if (state.link != LinkPhase.CONNECTED) ConnectingProgressLine()
                            if (state.link != LinkPhase.CONNECTED && activeId !in staticSettingsIds) {
                                SettingsConnectingDetail(activeId, pal, grpcState)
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
    heading: String?,
    contentBottom: Dp,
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
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            val cardWidth = if (maxContentWidth != null) {
                (maxWidth - 32.dp).coerceAtMost(maxContentWidth).coerceAtLeast(0.dp)
            } else {
                (maxWidth - 32.dp).coerceAtLeast(0.dp)
            }
            Column(
                modifier = Modifier.width(cardWidth + 32.dp)
                    .fillMaxHeight()
                    .then(scrollModifier).verticalScroll(scroll)
                    .padding(horizontal = 16.dp, vertical = 8.dp).padding(bottom = contentBottom),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (!heading.isNullOrBlank()) {
                    SignalText(
                        heading.uppercase(),
                        signalColors(SoundbarState()).sub,
                        11.sp,
                        FontWeight.Bold,
                        mono = true,
                        letterSpacing = 1.5.sp,
                        modifier = Modifier.headingSemantics(),
                    )
                }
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
    val modelCode = state.text(SoundbarFeature.MODEL)
    val model = modelCode?.let {
        SoundbarPresentationFormatter.readOnlyValue(SoundbarFeature.MODEL, it)
    }
    val experimentalModel = modelCode?.let { SoundbarModels.identify(it) }?.support == ModelSupport.EXPERIMENTAL
    val context = LocalContext.current
    val spotifyIntent = remember {
        context.packageManager.getLaunchIntentForPackage("com.spotify.music")
    }
    fun openSpotify() {
        val intent = spotifyIntent
        if (intent != null) {
            runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        } else {
            runCatching {
                context.startActivity(
                    Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://play.google.com/store/apps/details?id=com.spotify.music"),
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }
    }
    SettingsGroup(title = "") {
        SettingsRow(
            title = deviceName,
            subtitle = listOfNotNull(model, "Experimental model".takeIf { experimentalModel }).joinToString(" · "),
            onClick = { onOpen("soundbar") },
        )
        SettingsRow("Wireless speakers", onClick = { onOpen("speakers") })
        SettingsRow("TV & HDMI", onClick = { onOpen("hdmi") })
        SettingsRow("Bluetooth", onClick = { onOpen("bluetooth") })
        SettingsRow("Power & standby", onClick = { onOpen("power") })
    }
    SettingsGroup("App") {
        SettingsRow(
            title = "Sony account",
            subtitle = sonyAccountSummary(grpcState),
            onClick = { onOpen("account") },
        )
        SettingsRow(
            title = if (spotifyIntent != null) "Open Spotify" else "Get Spotify",
            onClick = ::openSpotify,
        )
        SettingsRow("App colours & widgets", onClick = { onOpen("app") })
        SettingsRow("Connection & diagnostics", onClick = { onOpen("diagnostics") })
    }
    SettingsGroup("About") {
        SettingsRow("About Bravissima", onClick = { onOpen("about") })
        SettingsRow("Open source licenses", onClick = { onOpen("licenses") })
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    content: @Composable () -> Unit,
) {
    val pal = signalColors(SoundbarState())
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (title.isNotBlank()) {
            SignalText(
                title.uppercase(),
                pal.sub,
                11.sp,
                FontWeight.Bold,
                mono = true,
                letterSpacing = 1.5.sp,
                modifier = Modifier.padding(bottom = 2.dp),
            )
        }
        Column(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(5.dp))
                .background(pal.panel)
                .border(1.dp, pal.line, RoundedCornerShape(5.dp))
                .padding(horizontal = 4.dp, vertical = 2.dp),
        ) { content() }
    }
}

@Composable
private fun SettingsRow(
    title: String,
    icon: ImageVector? = null,
    subtitle: String? = null,
    iconRes: Int? = null,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val pal = signalColors(SoundbarState())
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp)
            .bravissimaFocusRing(source, 5.dp)
            .clip(RoundedCornerShape(5.dp))
            .clickable(
                interactionSource = source,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            SignalText(title, pal.ink, 16.sp, FontWeight.Medium, maxLines = 2)
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                SignalText(subtitle, pal.sub, 13.sp, FontWeight.Normal, maxLines = 2)
            }
        }
        Spacer(Modifier.width(10.dp))
        ConsoleArrow(pal.sub)
    }
}

@Composable
private fun SettingsNavItem(
    destination: SettingsDestination,
    selected: Boolean,
    badge: String?,
    onClick: () -> Unit,
) {
    val pal = signalColors(SoundbarState())
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier.fillMaxWidth()
            .heightIn(min = 52.dp)
            .bravissimaFocusRing(source, 6.dp)
            .clip(RoundedCornerShape(if (selected) 18.dp else 6.dp))
            .background(if (selected) pal.ink else Color.Transparent)
            .border(1.dp, if (selected) Color.Transparent else pal.line, RoundedCornerShape(if (selected) 18.dp else 6.dp))
            .selectable(
                selected = selected,
                role = Role.Tab,
                interactionSource = source,
                indication = LocalIndication.current,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            SignalText(
                destination.title,
                if (selected) pal.bg else pal.ink,
                16.sp,
                FontWeight.Medium,
                maxLines = 2,
            )
            if (!badge.isNullOrBlank()) {
                SignalText(
                    badge,
                    if (selected) pal.bg.copy(alpha = 0.72f) else pal.sub,
                    13.sp,
                    FontWeight.Normal,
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
    onRequestTurnOffNetworkStandby: (() -> Unit)? = null,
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
        Column(
            Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            visible.forEach { feature ->
                val snapshot = state.snapshot(feature)
                when (val value = snapshot.value) {
                    is FeatureValue.Toggle -> {
                        if (feature.writable) {
                            val checked = value.on
                            FeatureToggleRow(feature, state, enabled) { on ->
                                if (feature == SoundbarFeature.NETWORK_BT_STANDBY && checked && !on && onRequestTurnOffNetworkStandby != null) {
                                    onRequestTurnOffNetworkStandby()
                                } else {
                                    onSetToggle(feature, on)
                                }
                            }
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
            val hasChoice = state.supports(SoundbarFeature.BT_CONNECTION_QUALITY)
            if (hasChoice) {
                FeatureChoiceRow(SoundbarFeature.BT_CONNECTION_QUALITY, state, enabled) {
                    onSetChoice(SoundbarFeature.BT_CONNECTION_QUALITY, it)
                }
                Spacer(Modifier.height(24.dp))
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
                iconRes = R.drawable.ic_settings_soundbar,
                subtitle = deviceName,
                onClick = onRenameClick,
            )
            if (state.supports(SoundbarFeature.AUTO_UPDATE)) {
                FeatureToggleRow(
                    feature = SoundbarFeature.AUTO_UPDATE,
                    state = state,
                    enabled = enabled,
                    showHint = false,
                ) { on -> onSetToggle(SoundbarFeature.AUTO_UPDATE, on) }
            }
        }
    }
    SettingsGroup(title = "") {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            val facts = listOf(
                SoundbarFeature.MODEL,
                SoundbarFeature.FIRMWARE,
                SoundbarFeature.SERIAL,
                SoundbarFeature.DESTINATION,
                SoundbarFeature.LANGUAGE,
            )
            facts.forEach { feature ->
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
        }
    }
    SettingsGroup(title = "") {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            OutlinedButton(
                onClick = onForgetClick,
                shape = RoundedCornerShape(5.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = cs.error),
                modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth().heightIn(min = 48.dp),
            ) { Text("Forget soundbar", fontFamily = dev.sebastiano.bravissima.ui.theme.MonoFontFamily, letterSpacing = 1.sp) }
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
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val overLimit = value.text.length > 32
    LaunchedEffect(Unit) {
        delay(120)
        runCatching { focusRequester.requestFocus() }
        keyboard?.show()
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.dismissOnEscape(onDismiss),
        title = { Text("Rename soundbar") },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                label = { Text("Soundbar name") },
                singleLine = true,
                isError = overLimit,
                supportingText = if (overLimit) {
                    { Text("${value.text.length}/32") }
                } else {
                    null
                },
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
            )
        },
        confirmButton = {
            Button(
                onClick = { onRename(value.text) },
                enabled = value.text.isNotBlank() && !overLimit,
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
                title = "Signal Aluminium",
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
            val appearancePalette = signalColors(SoundbarState())
            if (widgetManager.isRequestPinAppWidgetSupported) {
                ConsoleActionKey(
                    label = "Add widget",
                    enabled = true,
                    colors = appearancePalette,
                    modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
                ) {
                    widgetManager.requestPinAppWidget(
                        ComponentName(context, SoundbarWidgetReceiver::class.java),
                        null,
                        null,
                    )
                }
            }
            if (!tileAdded) {
                ConsoleActionKey(
                    label = "Add Quick Settings tile",
                    enabled = true,
                    colors = appearancePalette,
                    modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
                ) {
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
                }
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
    val pal = signalColors(SoundbarState())
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp)
            .bravissimaFocusRing(source, 5.dp)
            .clip(RoundedCornerShape(if (selected) 18.dp else 6.dp))
            .background(if (selected) pal.panelHigh else Color.Transparent)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                interactionSource = source,
                indication = LocalIndication.current,
                onClick = onClick,
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(20.dp).border(2.dp, if (selected) pal.accent else pal.sub, androidx.compose.foundation.shape.CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Box(Modifier.size(10.dp).background(pal.accent, androidx.compose.foundation.shape.CircleShape))
        }
        Spacer(Modifier.width(12.dp))
        SignalText(title, pal.ink, 16.sp, FontWeight.Medium, maxLines = 2, modifier = Modifier.weight(1f))
        if (swatches.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                swatches.forEach { color ->
                    Box(Modifier.size(16.dp).clip(RoundedCornerShape(3.dp)).background(color))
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
    onRetry: () -> Unit,
    grpcState: GrpcUiState,
    onSetGrpcValue: (String, GrpcValue) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val mainLabels = setOf("Connection type", "Wi-Fi name", "Wi-Fi signal", "IPv4 address")
    val rows = ManagementFormatter.displayRows(managementInfo.orEmpty())
    val httpMain = rows.filter { it.first in mainLabels }
    val stateText: (SoundbarFeature) -> String? = { feature ->
        when (val v = state.snapshot(feature).value) {
            is FeatureValue.Text -> SoundbarPresentationFormatter.readOnlyValue(feature, v.value)
            is FeatureValue.Choice -> SoundbarPresentationFormatter.formattedValue(feature, v)
            else -> null
        }
    }
    val connectionRows = buildList {
        addAll(httpMain)
        if (none { it.first == "Connection type" }) {
            stateText(SoundbarFeature.NETWORK_MODE)?.let { add("Connection type" to it) }
        }
        if (none { it.first == "IPv4 address" }) {
            stateText(SoundbarFeature.IP_ADDRESS)?.let { add("IPv4 address" to it) }
        }
    }
    val technicalRows = buildList {
        addAll(rows.filterNot { it.first in mainLabels })
        fun addIfMissing(label: String, value: String?) {
            if (!value.isNullOrBlank() && none { it.first == label }) add(label to value)
        }
        addIfMissing("DHCP", stateText(SoundbarFeature.NETWORK_DHCP))
        val hasMac = any { it.first.contains("MAC address") }
        if (!hasMac) addIfMissing("MAC address", stateText(SoundbarFeature.MAC_ADDRESS))
        addIfMissing(FeatureLabels.label(SoundbarFeature.TIMEZONE), stateText(SoundbarFeature.TIMEZONE))
        addIfMissing(FeatureLabels.label(SoundbarFeature.TEMPERATURE), stateText(SoundbarFeature.TEMPERATURE))
    }
    SettingsGroup("Connection") {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            connectionRows.forEach { (label, value) -> InfoRow(label, value) }
            if (managementError != null) {
                Text(
                    managementError,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.error,
                    modifier = Modifier.padding(top = 6.dp),
                )
                TextButton(
                    onClick = onRetry,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Retry") }
            } else if (rows.isEmpty() || managementLoading) {
                Text(
                    "Reading network details…",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 6.dp),
                )
            }
        }
    }
    DisclosureCard(
        title = "Technical details",
        expanded = technicalExpanded,
        onToggle = { onTechnicalExpandedChange(!technicalExpanded) },
    ) {
        technicalRows.forEach { (label, value) -> InfoRow(label, value) }
        InfoRow("Control port", "TCP 33336 · LAN, unencrypted")
    }
    val extraDetails = GrpcCatalog.settings.filter {
        it.group == GrpcCatalog.Group.SYSTEM || it.group == GrpcCatalog.Group.STATUS
    }
    val accountSignedIn = grpcState.connected ||
        (grpcState.configured && grpcState.accountBacked && !grpcState.reauthRequired)
    if (grpcState.connected) {
        GrpcSettingsGroupCard("Additional details", extraDetails, grpcState.values, onSetGrpcValue)
    } else if (!accountSignedIn && extraDetails.isNotEmpty()) {
        SettingsGroup("Additional details") {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                LockedGrpcRows(extraDetails)
            }
        }
    }
}

@Composable
private fun SettingsConnectingDetail(
    id: String,
    pal: SignalColors,
    grpcState: GrpcUiState,
) {
    when (id) {
        "soundbar" -> {
            SettingsGroup(title = "") {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 58.dp).padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            SignalText("Soundbar name", pal.sub.copy(alpha = 0.7f), 16.sp, FontWeight.Medium)
                            Spacer(Modifier.height(2.dp))
                            SkeletonBlock(Modifier.width(110.dp).height(11.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        ConsoleArrow(pal.sub.copy(alpha = 0.38f))
                    }
                    SkeletonToggleRow(FeatureLabels.label(SoundbarFeature.AUTO_UPDATE), pal)
                    Spacer(Modifier.height(8.dp))
                    listOf(
                        SoundbarFeature.MODEL,
                        SoundbarFeature.FIRMWARE,
                        SoundbarFeature.SERIAL,
                        SoundbarFeature.DESTINATION,
                        SoundbarFeature.LANGUAGE,
                    ).forEach { feature -> SkeletonInfoRow(FeatureLabels.label(feature), pal) }
                    SkeletonInfoRow("External Control", pal)
                }
            }
            SettingsGroup(title = "") {
                Box(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    SkeletonBlock(
                        Modifier.widthIn(max = 360.dp).fillMaxWidth().height(48.dp),
                        pal.line.copy(alpha = 0.35f),
                        RoundedCornerShape(5.dp),
                    )
                }
            }
        }
        "speakers" -> {
            SettingsGroup("Wireless speakers") {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    SkeletonInfoRow("Subwoofer", pal)
                    SkeletonInfoRow("Rear left", pal)
                    SkeletonInfoRow("Rear right", pal)
                }
            }
        }
        "hdmi" -> FeatureSettingsSkeleton(hdmiFeatures, pal)
        "power" -> FeatureSettingsSkeleton(powerFeatures, pal)
        "bluetooth" -> {
            SettingsGroup(title = "") {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    SkeletonChoiceRow(FeatureLabels.label(SoundbarFeature.BT_CONNECTION_QUALITY), pal)
                    Spacer(Modifier.height(16.dp))
                    SkeletonInfoRow(FeatureLabels.label(SoundbarFeature.BT_MODE), pal)
                }
            }
            SettingsGroup("Pair a device") {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SkeletonBlock(Modifier.fillMaxWidth(0.92f).height(11.dp))
                    SkeletonBlock(Modifier.fillMaxWidth(0.74f).height(11.dp))
                    SkeletonKey("Pair device", pal, Modifier.widthIn(max = 360.dp).fillMaxWidth())
                }
            }
        }
        "diagnostics" -> {
            SettingsGroup("Connection") {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    listOf("Connection type", "Wi-Fi name", "Wi-Fi signal", "IPv4 address").forEach {
                        SkeletonInfoRow(it, pal)
                    }
                }
            }
            SkeletonPanel("Technical details") {
                listOf("DHCP", "MAC address", "Control port").forEach { SkeletonInfoRow(it, pal) }
            }
            val extraDetails = GrpcCatalog.settings.filter {
                it.group == GrpcCatalog.Group.SYSTEM || it.group == GrpcCatalog.Group.STATUS
            }
            val signedIn = grpcState.connected ||
                (grpcState.configured && grpcState.accountBacked && !grpcState.reauthRequired)
            if (extraDetails.isNotEmpty()) {
                SettingsGroup("Additional details") {
                    Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                        if (signedIn) SkeletonGrpcRows(extraDetails, pal) else LockedGrpcRows(extraDetails)
                    }
                }
            }
        }
        else -> Unit
    }
}

@Composable
private fun FeatureSettingsSkeleton(
    features: List<SoundbarFeature>,
    pal: SignalColors,
) {
    SettingsGroup(title = "") {
        Column(
            Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            features.forEach { feature -> SkeletonFeatureRow(feature, pal) }
        }
    }
}

@Composable
private fun WirelessSpeakersSettings(
    deviceName: String,
    grpcState: GrpcUiState,
    onSetGrpcValue: (String, GrpcValue) -> Unit,
    onStartSpeakerLink: (String) -> Unit,
    onCompleteSpeakerLink: () -> Unit,
    onCancelSpeakerLink: () -> Unit,
) {
    val pal = signalColors(SoundbarState())
    val cs = MaterialTheme.colorScheme
    val signedIn = grpcState.connected ||
        (grpcState.configured && grpcState.accountBacked && !grpcState.reauthRequired)
    var confirmMode by remember { mutableStateOf<String?>(null) }
    if (confirmMode != null) {
        val mode = confirmMode!!
        AlertDialog(
            onDismissRequest = { confirmMode = null },
            modifier = Modifier.dismissOnEscape { confirmMode = null },
            icon = { Icon(Icons.Outlined.Speaker, contentDescription = null) },
            title = { Text("Link wireless speakers") },
            text = {
                Text(
                    when (mode) {
                        "replace_sw" -> "The soundbar will enter subwoofer linking mode. Its current subwoofer may stop working until the new one is linked."
                        "replace_rear" -> "The soundbar will enter rear-speaker linking mode. Its current rear speakers may stop working until new ones are linked."
                        else -> "The soundbar will enter linking mode for optional speakers. Existing wireless speakers may disconnect until they are linked again."
                    },
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmMode = null
                        onStartSpeakerLink(mode)
                    },
                ) { Text("Start linking") }
            },
            dismissButton = {
                TextButton(onClick = { confirmMode = null }) { Text("Cancel") }
            },
        )
    }
    if (!signedIn) {
        SettingsGroup("Wireless speakers") {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                LockedGrpcRows(GrpcCatalog.settings.filter { it.group == GrpcCatalog.Group.STATUS })
            }
        }
        return
    }
    if (!grpcState.connected) {
        SettingsGroup("Wireless speakers") {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SignalText("Connecting to soundbar…", pal.sub, 15.sp, FontWeight.Medium)
                grpcState.error?.let { SignalText(it, cs.error, 13.sp, FontWeight.Normal) }
            }
        }
        return
    }
    val values = grpcState.values
    fun grpcText(path: String): String? =
        (values[path] as? GrpcValue.Text)?.value?.trim()?.takeIf { it.isNotEmpty() }
    fun linked(key: String): Boolean {
        val raw = grpcText(GrpcCatalog.connectionStatusPath(key)) ?: return false
        return raw == "connected" || raw == "protected"
    }
    fun statusLabel(key: String): String = when (grpcText(GrpcCatalog.connectionStatusPath(key))) {
        "connected" -> "Connected"
        "protected" -> "Connected"
        "disconnected" -> "Not connected"
        else -> "Unknown"
    }
    fun detailFor(vararg keys: String): String? {
        val models = keys.mapNotNull { grpcText(GrpcCatalog.speakerModelPath(it)) }.distinct()
        val versions = keys.mapNotNull { grpcText(GrpcCatalog.speakerVersionPath(it)) }.distinct()
        val parts = buildList {
            if (models.isNotEmpty()) add(models.joinToString(" + "))
            if (versions.isNotEmpty()) add("Firmware ${versions.joinToString(" / ")}")
        }
        return parts.joinToString(" · ").takeIf { it.isNotBlank() }
    }
    val linking = (values[GrpcCatalog.SPEAKER_LINK_STATE_PATH] as? GrpcValue.Bool)?.value == true
    val subKeys = listOf("sw", "sw2")
    val subLinked = subKeys.any(::linked)
    val subStatus = if (subLinked) {
        subKeys.filter(::linked).joinToString(" + ") { statusLabel(it) }
    } else {
        statusLabel("sw")
    }
    val rearLeftLinked = linked("rl")
    val rearRightLinked = linked("rr")

    SettingsGroup("Paired system") {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
            SpeakerStatusRow(
                label = "Soundbar",
                detail = deviceName,
                status = "Connected",
                connected = true,
                pal = pal,
            )
            SpeakerStatusRow(
                label = "Subwoofer",
                detail = detailFor("sw", "sw2"),
                status = subStatus,
                connected = subLinked,
                pal = pal,
            )
            SpeakerStatusRow(
                label = "Rear left",
                detail = detailFor("rl"),
                status = statusLabel("rl"),
                connected = rearLeftLinked,
                pal = pal,
            )
            SpeakerStatusRow(
                label = "Rear right",
                detail = detailFor("rr"),
                status = statusLabel("rr"),
                connected = rearRightLinked,
                pal = pal,
            )
        }
    }
    grpcState.error?.let { error ->
        SignalText(error, cs.error, 13.sp, FontWeight.Medium, maxLines = 3)
    }
    if (linking) {
        SettingsGroup("Linking in progress") {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SignalText(
                    "Put the new speaker(s) into pairing mode. Once they show Connected above, complete linking.",
                    pal.ink,
                    15.sp,
                    FontWeight.Normal,
                    maxLines = 4,
                )
                ConsoleActionKey(
                    label = "Complete linking",
                    enabled = true,
                    colors = pal,
                    modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
                    onClick = onCompleteSpeakerLink,
                )
                ConsoleActionKey(
                    label = "Cancel linking",
                    enabled = true,
                    colors = pal,
                    modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
                    onClick = onCancelSpeakerLink,
                )
            }
        }
    } else {
        SettingsGroup("Link speakers") {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SignalText(
                    "Start linking to add or replace a wireless subwoofer or rear speakers. Current speakers may disconnect until linking completes.",
                    pal.sub,
                    14.sp,
                    FontWeight.Normal,
                    maxLines = 4,
                )
                ConsoleActionKey(
                    label = "Add speakers",
                    enabled = true,
                    colors = pal,
                    modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
                    onClick = { confirmMode = "add_all" },
                )
                ConsoleActionKey(
                    label = "Replace subwoofer",
                    enabled = true,
                    colors = pal,
                    modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
                    onClick = { confirmMode = "replace_sw" },
                )
                ConsoleActionKey(
                    label = "Replace rear speakers",
                    enabled = true,
                    colors = pal,
                    modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
                    onClick = { confirmMode = "replace_rear" },
                )
            }
        }
        val band = GrpcCatalog.settings.firstOrNull { it.path == "speaker_connection_setting.wireless_frequency_band" }
        if (band != null && values.containsKey(band.path)) {
            SettingsGroup("Wireless connection") {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    val availability = (values[GrpcCatalog.availabilityPath(band.path)] as? GrpcValue.Bool)?.value
                    val reason = (values[GrpcCatalog.unavailableReasonPath(band.path)] as? GrpcValue.Text)?.value
                    GrpcSettingControl(
                        setting = band,
                        value = values[band.path],
                        availability = availability,
                        unavailableReason = reason,
                    ) { onSetGrpcValue(band.path, it) }
                }
            }
        }
    }
}

@Composable
private fun SpeakerStatusRow(
    label: String,
    detail: String?,
    status: String,
    connected: Boolean,
    pal: SignalColors,
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            SignalText(label, pal.ink, 16.sp, FontWeight.Medium, maxLines = 2)
            if (!detail.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                SignalText(detail, pal.sub, 13.sp, FontWeight.Normal, maxLines = 2)
            }
        }
        Spacer(Modifier.width(10.dp))
        SignalText(
            status,
            if (connected) pal.accentInk else pal.sub,
            13.sp,
            FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
private fun LicensesSettings() {
    val context = LocalContext.current
    val pal = signalColors(SoundbarState())
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    val apacheText = remember {
        runCatching { context.resources.openRawResource(R.raw.apache_license_2).bufferedReader().use { it.readText() } }
            .getOrDefault("Apache License 2.0")
    }
    val torphText = remember {
        runCatching { context.resources.openRawResource(R.raw.torph_compose_license).bufferedReader().use { it.readText() } }
            .getOrDefault("MIT License")
    }
    var apacheOpen by remember { mutableStateOf(false) }
    var torphOpen by remember { mutableStateOf(false) }

    @Composable
    fun LicenseRow(name: String, detail: String) {
        Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            SignalText(name, pal.ink, 16.sp, FontWeight.Medium, maxLines = 2)
            Spacer(Modifier.height(2.dp))
            SignalText(detail, pal.sub, 13.sp, FontWeight.Normal, maxLines = 3)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SettingsGroup("Bravissima") {
            Column(Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
                LicenseRow("Bravissima", "Apache License 2.0 · Copyright 2026 Sebastiano Poggi")
            }
        }
        SettingsGroup("Libraries & frameworks") {
            Column(Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
                LicenseRow("AndroidX / Jetpack Compose / Material 3 / Navigation 3 / Glance / WorkManager / DataStore / Lifecycle", "Apache License 2.0 · Copyright The Android Open Source Project")
                LicenseRow("Kotlin, kotlinx.coroutines, kotlinx.serialization", "Apache License 2.0 · Copyright JetBrains s.r.o.")
                LicenseRow("OkHttp", "Apache License 2.0 · Copyright Square, Inc.")
                LicenseRow("Torph for Jetpack Compose", "MIT License · Copyright (c) 2026 Chris Sinco")
            }
        }
        SettingsGroup("Fonts") {
            Column(Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
                LicenseRow("Schibsted Grotesk", "SIL Open Font License 1.1 · delivered by Google Fonts (not bundled in the APK)")
                Row(
                    modifier = Modifier.heightIn(min = 48.dp).clickable { uriHandler.openUri("https://scripts.sil.org/OFL") }.padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SignalText("Read the SIL Open Font License", pal.accent, 14.sp, FontWeight.Medium)
                }
            }
        }
        DisclosureCard(
            title = "Apache License 2.0",
            expanded = apacheOpen,
            onToggle = { apacheOpen = !apacheOpen },
        ) {
            Text(apacheText, style = MaterialTheme.typography.bodySmall, color = pal.ink)
        }
        DisclosureCard(
            title = "Torph MIT License",
            expanded = torphOpen,
            onToggle = { torphOpen = !torphOpen },
        ) {
            Text(torphText, style = MaterialTheme.typography.bodySmall, color = pal.ink)
        }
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
