package dev.sebastiano.bravissima.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteItem
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import dev.sebastiano.bravissima.BravissimaViewModel
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.ui.components.OrbStyle
import dev.sebastiano.bravissima.ui.components.SoundFieldOrb
import dev.sebastiano.bravissima.ui.components.SoundbarHero
import dev.sebastiano.bravissima.ui.components.StateChangeAnnouncer
import dev.sebastiano.bravissima.ui.motion.AppMotion
import dev.sebastiano.bravissima.ui.screens.OnboardingScreen
import dev.sebastiano.bravissima.ui.screens.RemoteScreen
import dev.sebastiano.bravissima.ui.screens.SoundScreen
import dev.sebastiano.bravissima.ui.screens.SettingsScreen
import kotlinx.serialization.Serializable

@Serializable
sealed interface AppRoute : NavKey

@Serializable
data object RemoteRoute : AppRoute

@Serializable
data object SoundRoute : AppRoute

@Serializable
data object SystemRoute : AppRoute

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

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
private fun MainShell(vm: BravissimaViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val stored by vm.storedDevice.collectAsStateWithLifecycle()
    val dynamicColor by vm.dynamicColor.collectAsStateWithLifecycle(initialValue = true)
    val autoDiscovery by vm.autoDiscovery.collectAsStateWithLifecycle(initialValue = true)
    val addressNotice by vm.addressNotice.collectAsStateWithLifecycle()
    val routeRequest by vm.routeRequest.collectAsStateWithLifecycle()
    val managementInfo by vm.managementInfo.collectAsStateWithLifecycle()
    val managementError by vm.managementError.collectAsStateWithLifecycle()
    val grpcState by vm.grpcState.collectAsStateWithLifecycle()
    val btPairingBusy by vm.btPairingBusy.collectAsStateWithLifecycle()
    val btPairingTcpActive by vm.btPairingTcpActive.collectAsStateWithLifecycle()
    val btPairingError by vm.btPairingError.collectAsStateWithLifecycle()
    var delayedOfflineError by remember { mutableStateOf<String?>(null) }
    var offlineSinceElapsed by remember { mutableStateOf<Long?>(null) }
    val backStack = rememberNavBackStack(RemoteRoute)
    val adaptiveInfo = currentWindowAdaptiveInfoV2()
    val suiteType = NavigationSuiteScaffoldDefaults.navigationSuiteType(adaptiveInfo)
    val bottomBarInset = if (suiteType == NavigationSuiteType.NavigationBar) 80.dp else 0.dp
    val deviceName = state.text(SoundbarFeature.DEVICE_NAME)?.takeIf { it.isNotBlank() }
        ?: stored?.displayName
        ?: "Soundbar"
    val navEnterSpec = AppMotion.defaultEffects<Float>()
    val navExitSpec = AppMotion.fastEffects<Float>()
    val navPopEnterSpec = AppMotion.fastEffects<Float>()
    val navPopExitSpec = AppMotion.defaultEffects<Float>()

    StateChangeAnnouncer(state)

    LaunchedEffect(routeRequest) {
        when (routeRequest) {
            "sound" -> {
                backStack.clear()
                backStack.add(SoundRoute)
                vm.consumeRoute()
            }
            "system" -> {
                backStack.clear()
                backStack.add(SystemRoute)
                vm.consumeRoute()
            }
            null -> Unit
            else -> vm.consumeRoute()
        }
    }

    NavigationSuiteScaffold(
        navigationSuiteType = suiteType,
        navigationItems = {
            TopLevelDestination.entries.forEach { destination ->
                val selected = backStack.lastOrNull() == destination.route
                NavigationSuiteItem(
                    selected = selected,
                    onClick = {
                        if (!selected) {
                            backStack.clear()
                            backStack.add(destination.route)
                        }
                    },
                    icon = { Icon(destination.icon, contentDescription = null) },
                    label = { Text(destination.label, maxLines = 1) },
                    navigationSuiteType = suiteType,
                )
            }
        },
    ) {
        Column(
            Modifier.fillMaxSize()
                .statusBarsPadding()
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown && event.key == Key.Escape && backStack.size > 1) {
                        backStack.removeAt(backStack.lastIndex)
                        true
                    } else {
                        false
                    }
                },
        ) {
            Box(Modifier.fillMaxSize().padding(bottom = bottomBarInset)) {
                NavDisplay(
                    backStack = backStack,
                    onBack = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) },
                    transitionSpec = {
                        fadeIn(animationSpec = navEnterSpec) togetherWith fadeOut(animationSpec = navExitSpec)
                    },
                    popTransitionSpec = {
                        fadeIn(animationSpec = navPopEnterSpec) togetherWith fadeOut(animationSpec = navPopExitSpec)
                    },
                    entryDecorators = listOf(
                        rememberSaveableStateHolderNavEntryDecorator<NavKey>(),
                        rememberViewModelStoreNavEntryDecorator<NavKey>(),
                    ),
                    entryProvider = entryProvider<NavKey> {
                        entry<RemoteRoute> {
                            RemoteScreen(
                                state = state,
                                deviceName = deviceName,
                                grpcState = grpcState,
                                onSendGrpcTransport = vm::sendGrpcTransport,
                                onRefresh = vm::retry,
                                onToggleFeature = vm::toggle,
                                onSetToggle = vm::setToggle,
                                onSetLevel = vm::setLevel,
                                onSetChoice = vm::setChoice,
                            )
                        }
                        entry<SoundRoute> {
                            SoundScreen(
                                state = state,
                                deviceName = deviceName,
                                grpcState = grpcState,
                                onSetGrpcValue = vm::setGrpcValue,
                                onRefresh = vm::retry,
                                onSetToggle = vm::setToggle,
                                onSetLevel = vm::setLevel,
                                onSetChoice = vm::setChoice,
                            )
                        }
                        entry<SystemRoute> {
                            SettingsScreen(
                                state = state,
                                deviceHost = stored?.host,
                                deviceName = deviceName,
                                dynamicColor = dynamicColor,
                                autoDiscovery = autoDiscovery,
                                onRefresh = vm::retry,
                                onSetDynamicColor = vm::setDynamicColor,
                                onSetAutoDiscovery = vm::setAutoDiscovery,
                                onSetToggle = vm::setToggle,
                                onSetLevel = vm::setLevel,
                                onSetChoice = vm::setChoice,
                                onRename = vm::renameDevice,
                                onForget = vm::forgetDevice,
                                managementInfo = managementInfo,
                                managementError = managementError,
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
                    },
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .padding(bottom = 72.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    addressNotice?.let { notice ->
                        FloatingNotice(
                            text = notice,
                            primaryLabel = "Dismiss",
                            onPrimary = vm::dismissAddressNotice,
                        )
                    }
                    val error = state.lastError
                    // Connection failures are retried automatically. Keep one persistent
                    // offline-since timestamp across DISCONNECTED/CONNECTING transitions so
                    // repeated reconnect attempts cannot indefinitely postpone the notice.
                    LaunchedEffect(error, state.link) {
                        when {
                            state.link == LinkPhase.CONNECTED -> {
                                offlineSinceElapsed = null
                                delayedOfflineError = if (error.isNullOrBlank()) null else error
                            }
                            state.link == LinkPhase.CONNECTING -> {
                                // Preserve offlineSinceElapsed; hide the notice while trying.
                                delayedOfflineError = null
                            }
                            !error.isNullOrBlank() -> {
                                if (offlineSinceElapsed == null) {
                                    offlineSinceElapsed = SystemClock.elapsedRealtime()
                                }
                                val remaining = 8_000L - (SystemClock.elapsedRealtime() - (offlineSinceElapsed ?: 0L))
                                if (remaining > 0) delay(remaining)
                                delayedOfflineError = error
                            }
                            else -> delayedOfflineError = null
                        }
                    }
                    val shownError = delayedOfflineError
                    if (!shownError.isNullOrBlank() && state.link != LinkPhase.CONNECTING) {
                        FloatingNotice(
                            text = shownError,
                            primaryLabel = if (state.link == LinkPhase.DISCONNECTED) "Retry" else "Refresh",
                            onPrimary = vm::retry,
                            secondaryLabel = "Dismiss",
                            onSecondary = {
                                vm.dismissError()
                                delayedOfflineError = null
                                offlineSinceElapsed = null
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingNotice(
    text: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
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
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
            )
            if (secondaryLabel != null && onSecondary != null) {
                TextButton(onClick = onSecondary) { Text(secondaryLabel) }
            }
            TextButton(onClick = onPrimary) { Text(primaryLabel) }
        }
    }
}
