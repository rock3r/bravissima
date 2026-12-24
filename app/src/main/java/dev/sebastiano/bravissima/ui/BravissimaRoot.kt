package dev.sebastiano.bravissima.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.foundation.LocalIndication
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import dev.sebastiano.bravissima.BravissimaViewModel
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.ui.components.OrbStyle
import dev.sebastiano.bravissima.ui.components.SoundFieldOrb
import dev.sebastiano.bravissima.ui.components.SoundbarHero
import dev.sebastiano.bravissima.ui.components.StateChangeAnnouncer
import dev.sebastiano.bravissima.ui.components.LocalBottomContentInset
import dev.sebastiano.bravissima.ui.components.bravissimaFocusRing
import dev.sebastiano.bravissima.ui.components.rememberReducedMotion
import dev.sebastiano.bravissima.ui.motion.AppMotion
import dev.sebastiano.bravissima.ui.screens.OnboardingScreen
import dev.sebastiano.bravissima.ui.screens.RemoteScreen
import dev.sebastiano.bravissima.ui.screens.SettingsScreen
import dev.sebastiano.bravissima.ui.screens.SettingsState
import dev.sebastiano.bravissima.ui.screens.SoundScreen
import dev.sebastiano.bravissima.ui.screens.rememberSettingsState
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable
import android.os.SystemClock
import kotlin.math.roundToInt

@Serializable
sealed interface AppRoute : NavKey

@Serializable
data object RemoteRoute : AppRoute

@Serializable
data object SoundRoute : AppRoute

@Serializable
data object SystemRoute : AppRoute

@Serializable
data class SettingsDetailRoute(val id: String) : AppRoute

private enum class TopLevelDestination(
    val label: String,
    val icon: ImageVector,
    val route: AppRoute,
) {
    Remote("Remote", Icons.Rounded.SettingsRemote, RemoteRoute),
    Sound("Sound", Icons.Rounded.GraphicEq, SoundRoute),
    Settings("Settings", Icons.Rounded.Settings, SystemRoute),
}

@Composable
fun BravissimaRoot(vm: BravissimaViewModel) {
    val context = LocalContext.current
    var hasLocalNetwork by remember { mutableStateOf(hasLocalNetworkPermission(context)) }
    var permissionDenied by rememberSaveable { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasLocalNetwork = granted
        permissionDenied = !granted
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasLocalNetwork = hasLocalNetworkPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val loaded by vm.loaded.collectAsStateWithLifecycle()
    val stored by vm.storedDevice.collectAsStateWithLifecycle()

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        when {
            !hasLocalNetwork -> LocalNetworkPermissionScreen(
                denied = permissionDenied,
                onRequest = { permissionLauncher.launch(Manifest.permission.ACCESS_LOCAL_NETWORK) },
                onOpenSettings = {
                    runCatching {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:${context.packageName}"),
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }
                },
            )
            !loaded -> LoadingScreen()
            stored == null -> OnboardingScreen(vm)
            else -> MainShell(vm)
        }
    }
}

private fun hasLocalNetworkPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_LOCAL_NETWORK) ==
        PackageManager.PERMISSION_GRANTED

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LoadingScreen() {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SoundbarHero(
            powerOn = true,
            volume = 0,
            muted = false,
            soundField = true,
            modifier = Modifier.fillMaxWidth(0.7f),
        )
        Spacer(Modifier.height(12.dp))
        LinearWavyProgressIndicator(modifier = Modifier.width(180.dp))
    }
}

@Composable
private fun LocalNetworkPermissionScreen(
    denied: Boolean,
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SoundFieldOrb(OrbStyle.CONNECTING, Modifier.height(120.dp).fillMaxWidth())
        Spacer(Modifier.height(20.dp))
        Text(
            "Connect to your soundbar",
            style = MaterialTheme.typography.headlineSmall,
            color = cs.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            if (denied) {
                "Bravissima needs nearby device access to find and control your soundbar on your home network. Allow it in app settings."
            } else {
                "Allow nearby device access so Bravissima can find and control your soundbar on your home network."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = if (denied) onOpenSettings else onRequest,
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            Text(if (denied) "Open app settings" else "Continue")
        }
        if (denied) {
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onRequest) { Text("Try again") }
        }
    }
}

@Composable
private fun MainShell(vm: BravissimaViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val stored by vm.storedDevice.collectAsStateWithLifecycle()
    val dynamicColor by vm.dynamicColor.collectAsStateWithLifecycle(initialValue = true)
    val addressNotice by vm.addressNotice.collectAsStateWithLifecycle()
    val routeRequest by vm.routeRequest.collectAsStateWithLifecycle()
    val managementInfo by vm.managementInfo.collectAsStateWithLifecycle()
    val managementError by vm.managementError.collectAsStateWithLifecycle()
    val managementLoading by vm.managementLoading.collectAsStateWithLifecycle()
    val pendingInput by vm.pendingInput.collectAsStateWithLifecycle()
    val grpcState by vm.grpcState.collectAsStateWithLifecycle()
    val btPairingBusy by vm.btPairingBusy.collectAsStateWithLifecycle()
    val btPairingTcpActive by vm.btPairingTcpActive.collectAsStateWithLifecycle()
    val btPairingError by vm.btPairingError.collectAsStateWithLifecycle()
    var delayedOfflineError by remember { mutableStateOf<String?>(null) }
    var offlineSinceElapsed by remember { mutableStateOf<Long?>(null) }
    val backStack = rememberNavBackStack(RemoteRoute)
    val tabSaveableState = rememberSaveableStateHolder()
    val settingsState = rememberSettingsState()
    val inputMode = LocalInputModeManager.current
    val reducedMotion = rememberReducedMotion()
    val navFastFloat = AppMotion.fastEffects<Float>()
    val navDefaultFloat = AppMotion.defaultEffects<Float>()
    val navDefaultOffset = AppMotion.defaultSpatial<IntOffset>()
    val detailOffsetPx = with(LocalDensity.current) { 32.dp.roundToPx() }
    var wasWide by rememberSaveable { mutableStateOf(false) }
    val deviceName = state.text(SoundbarFeature.DEVICE_NAME)?.takeIf { it.isNotBlank() }
        ?: stored?.displayName
        ?: "Soundbar"

    StateChangeAnnouncer(state)

    LaunchedEffect(routeRequest) {
        when (routeRequest) {
            "sound" -> {
                backStack.clear()
                backStack.add(RemoteRoute)
                backStack.add(SoundRoute)
                vm.consumeRoute()
            }
            "system" -> {
                backStack.clear()
                backStack.add(RemoteRoute)
                backStack.add(SystemRoute)
                vm.consumeRoute()
            }
            null -> Unit
            else -> vm.consumeRoute()
        }
    }

    val currentRoute = backStack.lastOrNull()
    // Opening a device-reading page reloads state; failed reads surface the shared Retry notice.
    LaunchedEffect(currentRoute) {
        vm.refreshSilently()
    }

    fun navigateTo(destination: TopLevelDestination) {
        val last = backStack.lastOrNull()
        if (destination.route == RemoteRoute) {
            backStack.clear()
            backStack.add(RemoteRoute)
            return
        }
        if (last == destination.route) return
        if (destination.route == SystemRoute && last is SettingsDetailRoute) {
            backStack.removeAt(backStack.lastIndex)
            return
        }
        backStack.clear()
        backStack.add(RemoteRoute)
        backStack.add(destination.route)
    }

    BoxWithConstraints(
        Modifier.fillMaxSize()
            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)),
    ) {
        val wide = maxWidth >= 600.dp
        BoxWithConstraints(Modifier.fillMaxSize()) {
            LaunchedEffect(wide) {
                if (wide && backStack.lastOrNull() is SettingsDetailRoute) {
                    val id = (backStack.last() as SettingsDetailRoute).id
                    settingsState.selectedId = id
                    backStack.removeAt(backStack.lastIndex)
                    if (backStack.lastOrNull() != SystemRoute) {
                        if (backStack.isEmpty()) backStack.add(RemoteRoute)
                        backStack.add(SystemRoute)
                    }
                } else if (!wide && wasWide && backStack.lastOrNull() == SystemRoute && settingsState.selectedId != null) {
                    // Preserve the open Settings category when shrinking from a two-pane window.
                    backStack.add(SettingsDetailRoute(settingsState.selectedId ?: "soundbar"))
                }
                wasWide = wide
            }

            val navDisplay: @Composable () -> Unit = {
                NavDisplay(
                    backStack = backStack,
                    onBack = {
                        if (backStack.size > 1) {
                            backStack.removeAt(backStack.lastIndex)
                        }
                    },
                    transitionSpec = {
                        val instant = inputMode.inputMode == InputMode.Keyboard
                        val enteringDetail = targetState.key is SettingsDetailRoute
                        when {
                            instant -> EnterTransition.None togetherWith ExitTransition.None
                            reducedMotion -> fadeIn(animationSpec = navFastFloat) togetherWith
                                fadeOut(animationSpec = navFastFloat)
                            enteringDetail -> (
                                slideInHorizontally(animationSpec = navDefaultOffset) { detailOffsetPx } +
                                    fadeIn(animationSpec = navFastFloat)
                                ) togetherWith fadeOut(animationSpec = navFastFloat)
                            else -> fadeIn(animationSpec = navFastFloat) togetherWith
                                fadeOut(animationSpec = navFastFloat)
                        }
                    },
                    popTransitionSpec = {
                        val instant = inputMode.inputMode == InputMode.Keyboard
                        when {
                            instant -> EnterTransition.None togetherWith ExitTransition.None
                            reducedMotion -> fadeIn(animationSpec = navFastFloat) togetherWith
                                fadeOut(animationSpec = navFastFloat)
                            initialState.key is SettingsDetailRoute -> fadeIn(animationSpec = navFastFloat) togetherWith (
                                slideOutHorizontally(animationSpec = navDefaultOffset) { detailOffsetPx } +
                                    fadeOut(animationSpec = navFastFloat)
                                )
                            else -> fadeIn(animationSpec = navFastFloat) togetherWith
                                fadeOut(animationSpec = navFastFloat)
                        }
                    },
                    predictivePopTransitionSpec = { _ ->
                        val instant = inputMode.inputMode == InputMode.Keyboard
                        when {
                            instant -> EnterTransition.None togetherWith ExitTransition.None
                            reducedMotion -> fadeIn(animationSpec = navFastFloat) togetherWith
                                fadeOut(animationSpec = navFastFloat)
                            initialState.key is SettingsDetailRoute -> fadeIn(animationSpec = navFastFloat) togetherWith (
                                slideOutHorizontally(animationSpec = navDefaultOffset) { detailOffsetPx } +
                                    fadeOut(animationSpec = navFastFloat)
                                )
                            else -> fadeIn(animationSpec = navFastFloat) togetherWith
                                fadeOut(animationSpec = navFastFloat)
                        }
                    },
                    entryDecorators = listOf(
                        rememberSaveableStateHolderNavEntryDecorator<NavKey>(),
                        rememberViewModelStoreNavEntryDecorator<NavKey>(),
                    ),
                    entryProvider = entryProvider<NavKey> {
                        entry<RemoteRoute> {
                            tabSaveableState.SaveableStateProvider("tab:remote") {
                            RemoteScreen(
                                state = state,
                                deviceName = deviceName,
                                grpcState = grpcState,
                                pendingInput = pendingInput,
                                onSendGrpcTransport = vm::sendGrpcTransport,
                                onSetToggle = vm::setToggle,
                                onSetLevel = vm::setLevel,
                                onSetChoice = vm::setChoice,
                            )
                            }
                        }
                        entry<SoundRoute> {
                            tabSaveableState.SaveableStateProvider("tab:sound") {
                            SoundScreen(
                                state = state,
                                deviceName = deviceName,
                                grpcState = grpcState,
                                onSetGrpcValue = vm::setGrpcValue,
                                onSetToggle = vm::setToggle,
                                onSetLevel = vm::setLevel,
                                onSetChoice = vm::setChoice,
                                onSetVoiceZoom = vm::setVoiceZoom,
                            )
                            }
                        }
                        entry<SystemRoute> {
                            tabSaveableState.SaveableStateProvider("tab:settings") {
                            SettingsScreen(
                                state = state,
                                deviceName = deviceName,
                                dynamicColor = dynamicColor,
                                settingsState = settingsState,
                                detailId = null,
                                onOpenDetail = { id ->
                                    settingsState.selectedId = id
                                    if (backStack.lastOrNull() != SettingsDetailRoute(id)) {
                                        if (backStack.isEmpty()) backStack.add(RemoteRoute)
                                        if (backStack.lastOrNull() != SystemRoute) {
                                            backStack.clear()
                                            backStack.add(RemoteRoute)
                                            backStack.add(SystemRoute)
                                        }
                                        backStack.add(SettingsDetailRoute(id))
                                    }
                                },
                                onBackDetail = {},
                                onSetDynamicColor = vm::setDynamicColor,
                                onSetToggle = vm::setToggle,
                                onSetLevel = vm::setLevel,
                                onSetChoice = vm::setChoice,
                                onRename = vm::renameDevice,
                                onForget = vm::forgetDevice,
                                managementInfo = managementInfo,
                                managementError = managementError,
                                managementLoading = managementLoading,
                                onRefreshManagement = vm::refreshManagement,
                                grpcState = grpcState,
                                onStartGrpcSignIn = vm::startGrpcSignIn,
                                onCancelGrpcSignIn = vm::cancelGrpcSignIn,
                                onImportGrpcKeys = vm::importGrpcKeys,
                                onRemoveGrpcKeys = vm::removeGrpcKeys,
                                onSetGrpcValue = vm::setGrpcValue,
                                btPairingBusy = btPairingBusy,
                                btPairingTcpActive = btPairingTcpActive,
                                btPairingError = btPairingError,
                                onStartBluetoothPairing = { onReady -> vm.startBluetoothPairing(onReady) },
                                onStopBluetoothPairing = vm::stopBluetoothPairing,
                                onDismissBluetoothPairingError = vm::dismissBluetoothPairingError,
                                onDismissBluetoothPairingTcpActive = vm::dismissBluetoothPairingTcpActive,
                            )
                            }
                        }
                        entry<SettingsDetailRoute> { route ->
                            tabSaveableState.SaveableStateProvider("tab:settings:detail:${route.id}") {
                            SettingsScreen(
                                state = state,
                                deviceName = deviceName,
                                dynamicColor = dynamicColor,
                                settingsState = settingsState,
                                detailId = route.id,
                                onOpenDetail = {},
                                onBackDetail = {
                                    if (backStack.size > 1 && backStack.lastOrNull() is SettingsDetailRoute) {
                                        backStack.removeAt(backStack.lastIndex)
                                    }
                                },
                                onSetDynamicColor = vm::setDynamicColor,
                                onSetToggle = vm::setToggle,
                                onSetLevel = vm::setLevel,
                                onSetChoice = vm::setChoice,
                                onRename = vm::renameDevice,
                                onForget = vm::forgetDevice,
                                managementInfo = managementInfo,
                                managementError = managementError,
                                managementLoading = managementLoading,
                                onRefreshManagement = vm::refreshManagement,
                                grpcState = grpcState,
                                onStartGrpcSignIn = vm::startGrpcSignIn,
                                onCancelGrpcSignIn = vm::cancelGrpcSignIn,
                                onImportGrpcKeys = vm::importGrpcKeys,
                                onRemoveGrpcKeys = vm::removeGrpcKeys,
                                onSetGrpcValue = vm::setGrpcValue,
                                btPairingBusy = btPairingBusy,
                                btPairingTcpActive = btPairingTcpActive,
                                btPairingError = btPairingError,
                                onStartBluetoothPairing = { onReady -> vm.startBluetoothPairing(onReady) },
                                onStopBluetoothPairing = vm::stopBluetoothPairing,
                                onDismissBluetoothPairingError = vm::dismissBluetoothPairingError,
                                onDismissBluetoothPairingTcpActive = vm::dismissBluetoothPairingTcpActive,
                            )
                            }
                        }
                    },
                )
            }

            Row(Modifier.fillMaxSize()) {
                if (wide) {
                    Column(
                        Modifier.width(IntrinsicSize.Max).widthIn(min = 96.dp).fillMaxHeight()
                            .statusBarsPadding().navigationBarsPadding()
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        TopLevelDestination.entries.forEach { destination ->
                            val selected = when (destination) {
                                TopLevelDestination.Remote -> currentRoute == RemoteRoute
                                TopLevelDestination.Sound -> currentRoute == SoundRoute
                                TopLevelDestination.Settings -> currentRoute == SystemRoute || currentRoute is SettingsDetailRoute
                            }
                            BravissimaNavItem(
                                destination = destination,
                                selected = selected,
                                expanded = true,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { navigateTo(destination) },
                            )
                        }
                    }
                }
                Box(Modifier.weight(1f).fillMaxSize()) {
                    CompositionLocalProvider(LocalBottomContentInset provides if (wide) 0.dp else 68.dp) {
                        navDisplay()
                        NoticeOverlay(
                            vm = vm,
                            state = state,
                            addressNotice = addressNotice,
                            delayedOfflineError = delayedOfflineError,
                            offlineSinceElapsed = offlineSinceElapsed,
                            onDelayedOfflineError = { delayedOfflineError = it },
                            onOfflineSinceElapsed = { offlineSinceElapsed = it },
                            modifier = Modifier.align(Alignment.BottomCenter)
                                .then(
                                    if (wide) Modifier.navigationBarsPadding()
                                    else Modifier.padding(bottom = 68.dp).navigationBarsPadding(),
                                ),
                        )
                        if (!wide) {
                            Row(
                                Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceContainer)
                                    .navigationBarsPadding()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TopLevelDestination.entries.forEach { destination ->
                                    val selected = when (destination) {
                                        TopLevelDestination.Remote -> currentRoute == RemoteRoute
                                        TopLevelDestination.Sound -> currentRoute == SoundRoute
                                        TopLevelDestination.Settings -> currentRoute == SystemRoute || currentRoute is SettingsDetailRoute
                                    }
                                    BravissimaNavItem(
                                        destination = destination,
                                        selected = selected,
                                        expanded = false,
                                        modifier = Modifier.weight(1f),
                                        onClick = { navigateTo(destination) },
                                    )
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
private fun NoticeOverlay(
    vm: BravissimaViewModel,
    state: dev.sebastiano.bravissima.protocol.model.SoundbarState,
    addressNotice: String?,
    delayedOfflineError: String?,
    offlineSinceElapsed: Long?,
    onDelayedOfflineError: (String?) -> Unit,
    onOfflineSinceElapsed: (Long?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val error = state.lastError
    LaunchedEffect(error, state.link) {
        when {
            state.link == LinkPhase.CONNECTED -> {
                onOfflineSinceElapsed(null)
                onDelayedOfflineError(if (error.isNullOrBlank()) null else error)
            }
            state.link == LinkPhase.CONNECTING -> onDelayedOfflineError(null)
            !error.isNullOrBlank() -> {
                val since = offlineSinceElapsed ?: SystemClock.elapsedRealtime().also(onOfflineSinceElapsed)
                val remaining = 8_000L - (SystemClock.elapsedRealtime() - since)
                if (remaining > 0) delay(remaining)
                onDelayedOfflineError(error)
            }
            else -> onDelayedOfflineError(null)
        }
    }
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LaunchedEffect(addressNotice) {
            if (addressNotice != null) {
                delay(5_000)
                vm.dismissAddressNotice()
            }
        }
        addressNotice?.let { notice ->
            FloatingNotice(text = notice)
        }
        val shownError = delayedOfflineError
        LaunchedEffect(shownError) {
            if (!shownError.isNullOrBlank() && state.link != LinkPhase.CONNECTING) {
                delay(5_000)
                vm.dismissError()
                onDelayedOfflineError(null)
                onOfflineSinceElapsed(null)
            }
        }
        if (!shownError.isNullOrBlank() && state.link != LinkPhase.CONNECTING) {
            FloatingNotice(
                text = shownError,
                actionLabel = "Retry",
                onAction = vm::retry,
            )
        }
    }
}

@Composable
private fun BravissimaNavItem(
    destination: TopLevelDestination,
    selected: Boolean,
    expanded: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val iconTint = if (selected) cs.onSecondaryContainer else cs.onSurfaceVariant
    val labelColor = if (selected) cs.onSurface else cs.onSurfaceVariant
    Column(
        modifier = modifier
            .heightIn(min = if (expanded) 64.dp else 56.dp)
            .bravissimaFocusRing(source, 18.dp)
            .clip(RoundedCornerShape(18.dp))
            .selectable(
                selected = selected,
                role = Role.Tab,
                interactionSource = source,
                indication = LocalIndication.current,
                onClick = onClick,
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .height(32.dp)
                .width(64.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (selected) cs.secondaryContainer else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            Icon(destination.icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.height(if (expanded) 4.dp else 2.dp))
        Text(
            destination.label,
            style = MaterialTheme.typography.labelMedium,
            color = labelColor,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun FloatingNotice(
    text: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainerHighest,
        contentColor = cs.onSurface,
        tonalElevation = 3.dp,
        shadowElevation = 4.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, cs.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth()
                .padding(start = 14.dp, end = if (actionLabel != null) 6.dp else 14.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
            )
            if (actionLabel != null && onAction != null) {
                TextButton(onClick = onAction, modifier = Modifier.heightIn(min = 48.dp)) { Text(actionLabel) }
            }
        }
    }
}
