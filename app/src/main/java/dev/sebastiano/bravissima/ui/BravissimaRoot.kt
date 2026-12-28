package dev.sebastiano.bravissima.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.key
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import dev.sebastiano.bravissima.BravissimaViewModel
import dev.sebastiano.bravissima.data.GrpcCatalog
import dev.sebastiano.bravissima.protocol.grpc.GrpcValue
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.ui.components.ConsoleActionKey
import dev.sebastiano.bravissima.ui.components.ConsolePanel
import dev.sebastiano.bravissima.ui.components.LocalBottomContentInset
import dev.sebastiano.bravissima.ui.components.OnboardingStage
import dev.sebastiano.bravissima.ui.components.OnboardingTimeline
import dev.sebastiano.bravissima.ui.components.SearchMotif
import dev.sebastiano.bravissima.ui.components.SetupPanes
import dev.sebastiano.bravissima.ui.components.SignalColors
import dev.sebastiano.bravissima.ui.components.SignalFieldArt
import dev.sebastiano.bravissima.ui.components.SignalSectionLabel
import dev.sebastiano.bravissima.ui.components.SignalText
import dev.sebastiano.bravissima.ui.components.StateChangeAnnouncer
import dev.sebastiano.bravissima.ui.components.animatedSignalColors
import dev.sebastiano.bravissima.ui.components.consoleKeySurface
import dev.sebastiano.bravissima.ui.components.bravissimaFocusRing
import dev.sebastiano.bravissima.ui.components.onboardingLedPosition
import dev.sebastiano.bravissima.ui.components.rememberReducedMotion
import dev.sebastiano.bravissima.ui.components.signalColors
import dev.sebastiano.bravissima.ui.motion.AppMotion
import dev.sebastiano.bravissima.ui.screens.OnboardingScreen
import dev.sebastiano.bravissima.ui.screens.RemoteScreen
import dev.sebastiano.bravissima.ui.screens.SettingsScreen
import dev.sebastiano.bravissima.ui.screens.SoundScreen
import dev.sebastiano.bravissima.ui.screens.rememberSettingsState
import dev.sebastiano.bravissima.ui.theme.BravissimaSystemBarsEffect
import dev.sebastiano.bravissima.ui.theme.SoundbarLed
import dev.sebastiano.bravissima.ui.theme.SoundbarLedCore
import dev.sebastiano.bravissima.ui.theme.SoundbarPowerLed
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable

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
    val setup = !hasLocalNetwork || (loaded && stored == null)
    val reduced = rememberReducedMotion()
    var introPlayed by rememberSaveable { mutableStateOf(false) }
    val intro = remember {
        Animatable(if (introPlayed || hasLocalNetwork || permissionDenied || reduced) 1f else 0f)
    }
    var heroBottom by remember { mutableStateOf<Float?>(null) }
    var stageBounds by remember { mutableStateOf<Rect?>(null) }
    var remoteBounds by remember { mutableStateOf<Rect?>(null) }
    var pulseToken by remember { mutableIntStateOf(0) }
    var firstFrame by remember { mutableStateOf(false) }
    var searchMotif by remember { mutableStateOf(SearchMotif.NONE) }
    val stageReady = stageBounds != null && heroBottom != null
    LaunchedEffect(stageReady, hasLocalNetwork, permissionDenied, reduced) {
        if (hasLocalNetwork || permissionDenied || reduced) {
            introPlayed = true
            intro.snapTo(1f)
        } else if (stageReady && !introPlayed) {
            introPlayed = true
            // Don’t pan past the left end while the GPU is still loading the model.
            // A failed renderer must never trap the user on the intro.
            intro.animateTo(OnboardingTimeline.HERO, AppMotion.onboardingHero)
            val ready = withTimeoutOrNull(4_000) {
                snapshotFlow { firstFrame || intro.value == 1f }.first { it }
            }
            if (ready == true && intro.value < 1f) {
                intro.animateTo(1f, AppMotion.onboardingIntro)
            } else {
                intro.snapTo(1f)
            }
        }
    }

    // Compose sharedElement cannot cross a SurfaceView boundary. Move only a silhouette
    // over Remote, never a second opaque Filament viewport covering its controls.
    val handoff = !setup && loaded && stageBounds != null && !reduced
    val travel = remember { Animatable(0f).apply { updateBounds(0f, 1f) } }
    val reveal = remember { Animatable(0f).apply { updateBounds(0f, 1f) } }
    val travelSpec = AppMotion.defaultSpatial<Float>()
    val revealSpec = AppMotion.fastEffects<Float>()
    LaunchedEffect(setup, handoff) {
        if (setup) {
            remoteBounds = null
            travel.snapTo(0f)
            reveal.snapTo(0f)
        } else {
            // A reconnect skeleton or another destination may never lay out a scene.
            if (handoff) {
                val target = withTimeoutOrNull(1_100) { snapshotFlow { remoteBounds }.filterNotNull().first() }
                if (target != null) {
                    // Move the bar first on a clean console backdrop; only once it lands does
                    // the Remote end state fade in underneath it.
                    travel.animateTo(1f, travelSpec)
                    reveal.animateTo(1f, revealSpec)
                }
            }
            stageBounds = null
            remoteBounds = null
            pulseToken = 0
            searchMotif = SearchMotif.NONE
        }
    }

    val playing by remember { derivedStateOf { intro.value < 1f } }
    val skipScope = rememberCoroutineScope()

    Box(Modifier.fillMaxSize()) {
        val rest = stageBounds
        val target = remoteBounds
        val start = rest?.copy(top = minOf(heroBottom ?: rest.top, rest.top))
        if (setup && rest != null && start != null) {
            val viewport: () -> Rect = { lerp(start, rest, OnboardingTimeline.settle(intro.value)) }
            // One fixed full-screen surface sits behind the setup page. The Filament camera
            // projection (not the SurfaceView) animates, so no surface is reallocated per frame
            // and the clear colour continues to fill the whole screen without seams.
            OnboardingStage(
                progress = { intro.value },
                pulseToken = pulseToken,
                viewport = viewport,
                searchMotif = searchMotif,
                onReady = { firstFrame = true },
                modifier = Modifier.fillMaxSize(),
            )
        }
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = if (setup) Color.Transparent else MaterialTheme.colorScheme.surface,
        ) {
            when {
                setup -> BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
                    val height = minOf(136.dp, maxHeight * 0.22f)
                    Box(Modifier.fillMaxSize().padding(bottom = height)) {
                        if (!hasLocalNetwork) {
                            LocalNetworkPermissionScreen(
                                denied = permissionDenied,
                                progress = { intro.value },
                                onHeroBottom = { heroBottom = it },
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
                        } else {
                            OnboardingScreen(
                                vm = vm,
                                onStepComplete = { pulseToken++ },
                                onSearchMotifChange = { if (searchMotif != it) searchMotif = it },
                            )
                        }
                    }
                    Spacer(
                        Modifier.align(Alignment.BottomCenter).widthIn(max = 640.dp).fillMaxWidth()
                            .height(height).onGloballyPositioned { stageBounds = it.boundsInRoot() },
                    )
                }
                !loaded -> LoadingScreen()
                else -> MainShell(
                    vm = vm,
                    onRemoteSceneBounds = { if (handoff && !it.isEmpty) remoteBounds = it },
                )
            }
        }
        if (setup && rest != null) {
            Box(
                Modifier.layout { measurable, constraints ->
                    val width = rest.width.roundToInt().coerceAtLeast(1)
                    val height = rest.height.roundToInt().coerceAtLeast(1)
                    val node = measurable.measure(Constraints.fixed(width, height))
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        node.place(rest.left.roundToInt(), rest.top.roundToInt())
                    }
                }.clearAndSetSemantics {
                    role = Role.Image
                    contentDescription = "BRAVIA Theatre Bar 9 soundbar"
                },
            )
            if (playing) {
                val skipInteraction = remember { MutableInteractionSource() }
                Box(
                    Modifier.fillMaxSize().clickable(
                        interactionSource = skipInteraction,
                        indication = null,
                        onClickLabel = "Skip introduction",
                    ) { skipScope.launch { intro.snapTo(1f) } },
                )
            }
        }
        if (setup && rest != null && start != null) {
            if (playing) MagicBurstOverlay(progress = { intro.value }, stage = start)
        } else if (handoff && rest != null) {
            if (target != null) {
                SoundbarHandoff(rest, target, travel = { travel.value }, reveal = { reveal.value })
            } else {
                SoundbarHandoff(rest, rest, travel = { 0f }, reveal = { 0f })
            }
        }
    }
}

@Composable
private fun SoundbarHandoff(
    from: Rect,
    to: Rect,
    travel: () -> Float,
    reveal: () -> Float,
) {
    val pal = signalColors(dev.sebastiano.bravissima.protocol.model.SoundbarState())
    Canvas(Modifier.fillMaxSize()) {
        val t = travel()
        val r = reveal()
        // Opaque onboarding-coloured veil while the bar moves; after it lands, lift the veil
        // so the Remote end state appears beneath the bar rather than fading in mid-flight.
        drawRect(pal.bg, alpha = (1f - r).coerceIn(0f, 1f))
        val center = lerp(from, to, t).center
        val startWidth = minOf(from.width * 0.76f, from.height * 2.7f)
        val endWidth = minOf(to.width, to.height * 1.14f)
        val width = startWidth + (endWidth - startWidth) * t
        val height = width * 0.066f
        val opacity = (1f - r).coerceIn(0f, 1f)
        if (opacity <= 0f) return@Canvas
        rotate(-5f, center) {
            drawRoundRect(
                pal.sub, center - Offset(width, height) * 0.5f, Size(width, height),
                CornerRadius(height * 0.2f), alpha = opacity,
            )
            val dot = height * 0.13f
            drawCircle(SoundbarPowerLed, dot, center + Offset(width * 0.466f, 0f), alpha = opacity)
            drawCircle(SoundbarLed, dot, center + Offset(width * 0.450f, 0f), alpha = opacity)
        }
    }
}

private fun hasLocalNetworkPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_LOCAL_NETWORK) ==
        PackageManager.PERMISSION_GRANTED

@Composable
private fun LoadingScreen() {
    val pal = signalColors(dev.sebastiano.bravissima.protocol.model.SoundbarState())
    Column(
        modifier = Modifier.fillMaxSize().background(pal.bg).padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SignalFieldArt(volume = 24, colors = pal, modifier = Modifier.fillMaxWidth().height(190.dp))
        Spacer(Modifier.height(16.dp))
        SignalText("BRAVISSIMA", pal.ink, 14.sp, FontWeight.Black, mono = true, letterSpacing = 2.8.sp)
        Spacer(Modifier.height(8.dp))
        SignalText("TUNING IN…", pal.accent, 11.sp, FontWeight.Bold, mono = true, letterSpacing = 1.6.sp)
        Spacer(Modifier.height(18.dp))
        LinearProgressIndicator(modifier = Modifier.width(180.dp).height(3.dp), color = pal.accent, trackColor = pal.line)
    }
}

@Composable
private fun LocalNetworkPermissionScreen(
    denied: Boolean,
    progress: () -> Float,
    onHeroBottom: (Float) -> Unit,
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val pal = signalColors(dev.sebastiano.bravissima.protocol.model.SoundbarState())
    val revealed by remember(progress) { derivedStateOf { OnboardingTimeline.reveal(progress()) > 0f } }
    SetupPanes(
        overview = {
            Column(Modifier.fillMaxWidth().onGloballyPositioned { onHeroBottom(it.boundsInRoot().bottom) }) {
                Text(
                    "Bravissima",
                    color = pal.ink,
                    style = MaterialTheme.typography.displaySmall.copy(lineHeight = TextUnit.Unspecified),
                    autoSize = TextAutoSize.StepBased(minFontSize = 18.sp, maxFontSize = 42.sp),
                    maxLines = 1,
                    modifier = Modifier.graphicsLayer {
                        alpha = OnboardingTimeline.title(progress())
                        translationY = (1f - alpha) * 16.dp.toPx()
                    }.semantics { heading() },
                )
                SignalText(
                    "Free your soundbar", pal.sub, 17.sp, FontWeight.SemiBold,
                    maxLines = Int.MAX_VALUE,
                    modifier = Modifier.graphicsLayer {
                        alpha = OnboardingTimeline.tagline(progress())
                        translationY = (1f - alpha) * 10.dp.toPx()
                    },
                )
            }
        },
        controls = {
            if (revealed) {
                Column(
                    Modifier.fillMaxWidth().graphicsLayer { alpha = OnboardingTimeline.reveal(progress()) },
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    SignalText(
                        if (denied) "Local access is off" else "Find nearby devices",
                        pal.ink, 24.sp, FontWeight.Bold, maxLines = Int.MAX_VALUE,
                        modifier = Modifier.semantics { heading() },
                    )
                    SignalText(
                        if (denied) "In app settings, allow Nearby devices so Bravissima can find and control your soundbar."
                        else "Allow Nearby devices so Bravissima can find and control your soundbar on your home network.",
                        pal.sub, 16.sp, FontWeight.Normal, lineHeight = 22.sp, maxLines = Int.MAX_VALUE,
                    )
                    ConsolePanel(colors = pal) {
                        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SignalSectionLabel("Local control", pal)
                            SignalText(
                                "Commands stay on your network. You don’t need a Sony account or internet access.",
                                pal.ink, 15.sp, FontWeight.Normal, lineHeight = 21.sp, maxLines = Int.MAX_VALUE,
                            )
                        }
                    }
                    ConsoleActionKey(
                        label = if (denied) "Open app settings" else "Allow local access",
                        enabled = true,
                        primary = true,
                        colors = pal,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = if (denied) onOpenSettings else onRequest,
                    )
                    if (denied) {
                        ConsoleActionKey(
                            label = "Try again", enabled = true, colors = pal,
                            modifier = Modifier.fillMaxWidth(), onClick = onRequest,
                        )
                    }
                }
            }
        },
    )
}

@Composable
private fun MagicBurstOverlay(progress: () -> Float, stage: Rect) {
    val pal = signalColors(dev.sebastiano.bravissima.protocol.model.SoundbarState())
    Canvas(Modifier.fillMaxSize()) {
        val t = progress()
        val burst = OnboardingTimeline.burst(t)
        if (burst <= 0f || burst >= 1f) return@Canvas
        val center = stage.topLeft + (onboardingLedPosition(t, stage.size) ?: return@Canvas)
        val strength = sin(Math.PI * burst).toFloat()
        val radius = kotlin.math.hypot(size.width, size.height) * burst
        drawCircle(SoundbarLedCore, 32.dp.toPx() * strength, center, alpha = 0.48f * strength)
        repeat(3) { ring ->
            drawCircle(
                pal.accent, radius * (1f - ring * 0.18f), center,
                alpha = strength * 0.34f / (ring + 1), style = Stroke(1.5.dp.toPx()),
            )
        }
        repeat(24) { index ->
            val angle = index * Math.PI / 12
            val direction = Offset(kotlin.math.cos(angle).toFloat(), sin(angle).toFloat())
            val distance = radius * (0.55f + (index * 7 % 10) * 0.05f)
            drawLine(
                if (index % 3 == 0) SoundbarLedCore else pal.accent,
                center + direction * (distance * 0.78f), center + direction * distance,
                strokeWidth = 2.dp.toPx(), alpha = 0.72f * strength,
            )
        }
    }
}

@Composable
private fun MainShell(
    vm: BravissimaViewModel,
    onRemoteSceneBounds: (Rect) -> Unit,
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val stored by vm.storedDevice.collectAsStateWithLifecycle()
    val dynamicColor by vm.dynamicColor.collectAsStateWithLifecycle(initialValue = false)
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
    val commandPulse by vm.commandPulse.collectAsStateWithLifecycle()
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
    val targetPalette = signalColors(state)
    val shellPalette = animatedSignalColors(state)
    val barsLightTarget = targetPalette.bg.luminance() > 0.45f
    var barsLight by remember { mutableStateOf(barsLightTarget) }
    LaunchedEffect(barsLightTarget) {
        if (barsLight != barsLightTarget) {
            if (!reducedMotion) delay(140)
            barsLight = barsLightTarget
        }
    }
    BravissimaSystemBarsEffect(barsLight)
    var measuredNavHeightPx by remember { mutableIntStateOf(0) }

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
                            val pairingActive = btPairingBusy || btPairingTcpActive ||
                                (grpcState.values[GrpcCatalog.BLUETOOTH_PAIRING_MODE_PATH] as? GrpcValue.Text)?.value == "pairing"
                            RemoteScreen(
                                state = state,
                                deviceName = deviceName,
                                grpcState = grpcState,
                                pendingInput = pendingInput,
                                commandPulse = commandPulse,
                                btPairingActive = pairingActive,
                                onSendGrpcTransport = vm::sendGrpcTransport,
                                onSetToggle = vm::setToggle,
                                onSetLevel = vm::setLevel,
                                onSetChoice = vm::setChoice,
                                onSceneBounds = onRemoteSceneBounds,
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
                                wideLayout = wide,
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
                                onStartSpeakerLink = vm::startSpeakerLink,
                                onCompleteSpeakerLink = vm::completeSpeakerLink,
                                onCancelSpeakerLink = vm::cancelSpeakerLink,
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
                                wideLayout = wide,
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
                                onStartSpeakerLink = vm::startSpeakerLink,
                                onCompleteSpeakerLink = vm::completeSpeakerLink,
                                onCancelSpeakerLink = vm::cancelSpeakerLink,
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

            val windowWidthDp = LocalConfiguration.current.screenWidthDp
            val railWidth = when {
                LocalDensity.current.fontScale >= 1.5f -> 188.dp
                windowWidthDp < 840 -> 108.dp
                else -> 132.dp
            }
            Row(Modifier.fillMaxSize()) {
                if (wide) {
                    Column(
                        Modifier.width(railWidth).fillMaxHeight()
                            .background(shellPalette.panel)
                            .statusBarsPadding().navigationBarsPadding()
                            .padding(horizontal = 8.dp, vertical = 12.dp),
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
                                colors = shellPalette,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { navigateTo(destination) },
                            )
                        }
                    }
                }
                Box(Modifier.weight(1f).fillMaxSize()) {
                    val density = LocalDensity.current
                    val navInset = if (wide) 0.dp else with(density) {
                        if (measuredNavHeightPx > 0) measuredNavHeightPx.toDp() else 68.dp
                    }
                    CompositionLocalProvider(LocalBottomContentInset provides navInset) {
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
                                    else Modifier.padding(bottom = navInset).navigationBarsPadding(),
                                ),
                        )
                        if (!wide) {
                            Column(
                                Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                                    .onSizeChanged { measuredNavHeightPx = it.height }
                                    .background(shellPalette.panel)
                                    .navigationBarsPadding(),
                            ) {
                                Box(Modifier.fillMaxWidth().height(1.dp).background(shellPalette.line))
                                Row(
                                    Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                                        colors = shellPalette,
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
        var lastAddress by remember { mutableStateOf<String?>(null) }
        LaunchedEffect(addressNotice) { if (addressNotice != null) lastAddress = addressNotice }
        AnimatedVisibility(
            visible = addressNotice != null,
            enter = fadeIn(animationSpec = AppMotion.defaultEffects()) +
                slideInVertically(animationSpec = AppMotion.defaultSpatial()) { it / 3 },
            exit = fadeOut(animationSpec = AppMotion.fastEffects()) +
                slideOutVertically(animationSpec = AppMotion.fastSpatial()) { it / 3 },
        ) {
            (addressNotice ?: lastAddress)?.let { notice -> FloatingNotice(text = notice) }
        }
        val shownError = delayedOfflineError
        var lastErrorNotice by remember { mutableStateOf<String?>(null) }
        LaunchedEffect(shownError) {
            if (!shownError.isNullOrBlank()) lastErrorNotice = shownError
            if (!shownError.isNullOrBlank() && state.link != LinkPhase.CONNECTING) {
                delay(5_000)
                vm.dismissError()
                onDelayedOfflineError(null)
                onOfflineSinceElapsed(null)
            }
        }
        val errorVisible = !shownError.isNullOrBlank() && state.link != LinkPhase.CONNECTING
        AnimatedVisibility(
            visible = errorVisible,
            enter = fadeIn(animationSpec = AppMotion.defaultEffects()) +
                slideInVertically(animationSpec = AppMotion.defaultSpatial()) { it / 3 },
            exit = fadeOut(animationSpec = AppMotion.fastEffects()) +
                slideOutVertically(animationSpec = AppMotion.fastSpatial()) { it / 3 },
        ) {
            (shownError ?: lastErrorNotice)?.let { errorText ->
                FloatingNotice(
                    text = errorText,
                    actionLabel = "Retry",
                    onAction = vm::retry,
                )
            }
        }
    }
}

@Composable
private fun BravissimaNavItem(
    destination: TopLevelDestination,
    selected: Boolean,
    expanded: Boolean,
    colors: SignalColors,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val corner by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (selected || pressed) 18.dp else 6.dp,
        animationSpec = AppMotion.fastSpatial(),
        label = "nav-key-corner",
    )
    val shape = RoundedCornerShape(corner)
    val bg = if (selected) colors.ink else if (pressed) colors.panelHigh else colors.panel
    val fg = if (selected) colors.bg else colors.ink
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .bravissimaFocusRing(source, corner)
            .consoleKeySurface(
                fill = bg,
                colors = colors,
                corner = corner,
                pressed = pressed,
                enabled = true,
                borderColor = if (selected) null else colors.line,
                borderWidth = 1.dp,
            )
            .clip(shape)
            .selectable(
                selected = selected,
                role = Role.Tab,
                interactionSource = source,
                indication = LocalIndication.current,
                onClick = onClick,
            )
            .clearAndSetSemantics {
                role = Role.Tab
                contentDescription = destination.label
                stateDescription = if (selected) "Selected" else "Not selected"
                onClick(label = destination.label) { onClick(); true }
            }
            .padding(horizontal = if (expanded) 12.dp else 8.dp, vertical = 10.dp),
        contentAlignment = if (expanded) Alignment.CenterStart else Alignment.Center,
    ) {
        SignalText(
            destination.label,
            fg,
            if (expanded) 14.sp else 14.sp,
            FontWeight.SemiBold,
            mono = false,
            letterSpacing = 0.sp,
            maxLines = 2,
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
    val pal = signalColors(dev.sebastiano.bravissima.protocol.model.SoundbarState())
    val shape = RoundedCornerShape(8.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 440.dp)
            .shadow(8.dp, shape)
            .clip(shape)
            .background(pal.ink)
            .padding(start = 14.dp, end = if (actionLabel != null) 6.dp else 14.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.size(9.dp).background(pal.accent))
        SignalText(text, pal.bg, 14.sp, FontWeight.Medium, maxLines = 3, lineHeight = 18.sp, modifier = Modifier.weight(1f))
        if (actionLabel != null && onAction != null) {
            Box(
                modifier = Modifier.heightIn(min = 48.dp).widthIn(min = 72.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(pal.accent)
                    .clickable(onClick = onAction)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                SignalText(actionLabel, pal.onAccent, 14.sp, FontWeight.SemiBold, maxLines = 1)
            }
        }
    }
}
