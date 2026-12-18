package dev.sebastiano.bravissima.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.WifiFind
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteItem
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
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
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import dev.sebastiano.bravissima.BravissimaViewModel
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.protocol.model.SoundbarState
import dev.sebastiano.bravissima.ui.components.OrbStyle
import dev.sebastiano.bravissima.ui.components.SoundFieldOrb
import dev.sebastiano.bravissima.ui.components.SoundbarHero
import dev.sebastiano.bravissima.ui.components.StateChangeAnnouncer
import dev.sebastiano.bravissima.ui.motion.AppMotion
import dev.sebastiano.bravissima.ui.screens.DeviceScreen
import dev.sebastiano.bravissima.ui.screens.OnboardingScreen
import dev.sebastiano.bravissima.ui.screens.RemoteScreen
import dev.sebastiano.bravissima.ui.screens.SettingsScreen
import dev.sebastiano.bravissima.ui.screens.SoundScreen
import kotlinx.serialization.Serializable

@Serializable
sealed interface AppRoute : NavKey

@Serializable
data object RemoteRoute : AppRoute

@Serializable
data object SoundRoute : AppRoute

@Serializable
data object SettingsRoute : AppRoute

@Serializable
data object DeviceRoute : AppRoute

private enum class TopLevelDestination(
    val label: String,
    val icon: ImageVector,
    val route: AppRoute,
) {
    Remote("Remote", Icons.Rounded.SettingsRemote, RemoteRoute),
    Sound("Sound", Icons.Rounded.GraphicEq, SoundRoute),
    Settings("Settings", Icons.Rounded.Settings, SettingsRoute),
    Device("Device", Icons.Rounded.Speaker, DeviceRoute),
}

@Composable
fun BravissimaRoot(vm: BravissimaViewModel) {
    val context = LocalContext.current
    var hasLocalNetwork by remember { mutableStateOf(hasLocalNetworkPermission(context)) }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted -> hasLocalNetwork = granted }

    LaunchedEffect(Unit) {
        if (!hasLocalNetwork) {
            permissionLauncher.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
        }
    }

    val loaded by vm.loaded.collectAsStateWithLifecycle()
    val stored by vm.storedDevice.collectAsStateWithLifecycle()

    MaterialTheme.colorScheme.let {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            when {
                !hasLocalNetwork -> LocalNetworkPermissionScreen(
                    onRequest = { permissionLauncher.launch(Manifest.permission.ACCESS_LOCAL_NETWORK) },
                )
                !loaded -> LoadingScreen()
                stored == null -> OnboardingScreen(vm)
                else -> MainShell(vm)
            }
        }
    }
}

private fun hasLocalNetworkPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_LOCAL_NETWORK) ==
        PackageManager.PERMISSION_GRANTED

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
        CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
    }
}

@Composable
private fun LocalNetworkPermissionScreen(onRequest: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SoundFieldOrb(OrbStyle.CONNECTING, Modifier.height(120.dp).fillMaxWidth())
        Spacer(Modifier.height(20.dp))
        Text(
            "Allow local network access",
            style = MaterialTheme.typography.headlineSmall,
            color = cs.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Bravissima talks to your soundbar directly on your own Wi-Fi or Ethernet network. " +
                "Android needs permission to reach devices on the local network. Nothing is sent to the internet.",
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))
        Button(onClick = onRequest, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text("Allow local network access")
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
    val backStack = rememberNavBackStack(RemoteRoute)
    val navEnterSpec = AppMotion.defaultEffects<Float>()
    val navExitSpec = AppMotion.fastEffects<Float>()
    val navPopEnterSpec = AppMotion.fastEffects<Float>()
    val navPopExitSpec = AppMotion.defaultEffects<Float>()
    val adaptiveInfo = currentWindowAdaptiveInfoV2()
    val suiteType = NavigationSuiteScaffoldDefaults.navigationSuiteType(adaptiveInfo)
    val deviceName = state.text(SoundbarFeature.DEVICE_NAME)?.takeIf { it.isNotBlank() }
        ?: stored?.displayName
        ?: "Soundbar"

    StateChangeAnnouncer(state)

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
                    label = { Text(destination.label) },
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
            LinkStatusBanner(
                state = state,
                onRetry = vm::retry,
                onDismiss = vm::dismissError,
            )
            addressNotice?.let { notice ->
                NoticeBanner(text = notice, onDismiss = vm::dismissAddressNotice)
            }
            NavDisplay(
                backStack = backStack,
                onBack = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) },
                transitionSpec = {
                    fadeIn(animationSpec = navEnterSpec) togetherWith
                        fadeOut(animationSpec = navExitSpec)
                },
                popTransitionSpec = {
                    fadeIn(animationSpec = navPopEnterSpec) togetherWith
                        fadeOut(animationSpec = navPopExitSpec)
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
                            onSetToggle = vm::setToggle,
                            onSetLevel = vm::setLevel,
                            onSetChoice = vm::setChoice,
                        )
                    }
                    entry<SettingsRoute> {
                        SettingsScreen(
                            state = state,
                            dynamicColor = dynamicColor,
                            autoDiscovery = autoDiscovery,
                            onSetDynamicColor = vm::setDynamicColor,
                            onSetAutoDiscovery = vm::setAutoDiscovery,
                            onSetToggle = vm::setToggle,
                            onSetLevel = vm::setLevel,
                            onSetChoice = vm::setChoice,
                            onRename = vm::renameDevice,
                        )
                    }
                    entry<DeviceRoute> {
                        DeviceScreen(
                            state = state,
                            deviceHost = stored?.host,
                            onForget = vm::forgetDevice,
                        )
                    }
                },
            )
        }
    }
}

@Composable
private fun LinkStatusBanner(
    state: SoundbarState,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val hasError = !state.lastError.isNullOrBlank()
    val connecting = state.link == LinkPhase.CONNECTING
    val offline = state.link == LinkPhase.DISCONNECTED
    val visible = hasError || connecting || offline
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = AppMotion.fastEffects()),
        exit = fadeOut(animationSpec = AppMotion.fastEffects()),
    ) {
        val container = if (hasError) cs.errorContainer else cs.secondaryContainer
        val content = if (hasError) cs.onErrorContainer else cs.onSecondaryContainer
        Surface(color = container, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (connecting) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = content)
                } else {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = content)
                }
                Text(
                    text = when {
                        hasError -> state.lastError.orEmpty()
                        connecting -> "Connecting to the soundbar…"
                        else -> "Reconnecting to the soundbar…"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = content,
                    modifier = Modifier.weight(1f),
                )
                if (!connecting) {
                    TextButton(onClick = onRetry) { Text("Retry", color = content) }
                }
                if (hasError && !offline) {
                    TextButton(onClick = onDismiss) { Text("Dismiss", color = content) }
                }
            }
        }
    }
}

@Composable
private fun NoticeBanner(text: String, onDismiss: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(color = cs.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSecondaryContainer,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onDismiss) {
                Text("Dismiss", color = cs.onSecondaryContainer)
            }
        }
    }
}
