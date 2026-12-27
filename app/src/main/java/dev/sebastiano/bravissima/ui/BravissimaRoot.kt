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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.zIndex
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import dev.sebastiano.bravissima.ui.components.OnboardingStage
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import dev.sebastiano.bravissima.ui.components.ConsolePanel
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.heading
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
import dev.sebastiano.bravissima.ui.components.ConsoleActionKey
import dev.sebastiano.bravissima.ui.components.ConsoleKey
import dev.sebastiano.bravissima.ui.components.HoldPowerKey
import dev.sebastiano.bravissima.ui.components.LocalBottomContentInset
import dev.sebastiano.bravissima.ui.components.SignalColors
import dev.sebastiano.bravissima.ui.components.SignalFieldArt
import dev.sebastiano.bravissima.ui.components.SignalSectionLabel
import dev.sebastiano.bravissima.ui.components.SignalText
import dev.sebastiano.bravissima.ui.components.signalColors
import dev.sebastiano.bravissima.ui.components.animatedSignalColors
import dev.sebastiano.bravissima.ui.theme.BravissimaSystemBarsEffect
import dev.sebastiano.bravissima.ui.components.bravissimaFocusRing
import dev.sebastiano.bravissima.ui.components.rememberReducedMotion
import dev.sebastiano.bravissima.ui.motion.AppMotion
import dev.sebastiano.bravissima.ui.screens.OnboardingScreen
import dev.sebastiano.bravissima.ui.screens.RemoteScreen
import dev.sebastiano.bravissima.ui.screens.SettingsScreen
import dev.sebastiano.bravissima.ui.screens.SettingsState
import dev.sebastiano.bravissima.ui.screens.SoundScreen
import dev.sebastiano.bravissima.ui.screens.rememberSettingsState
import kotlin.math.sin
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
    var onboardingStageBounds by remember { mutableStateOf<Rect?>(null) }
    var remoteSceneBounds by remember { mutableStateOf<Rect?>(null) }
    var sharedFrom by remember { mutableStateOf<Rect?>(null) }
    var sharedTo by remember { mutableStateOf<Rect?>(null) }
    var wasOnboarding by remember { mutableStateOf<Boolean?>(null) }
    val sharedProgress = remember { Animatable(1f) }
    val density = androidx.compose.ui.platform.LocalDensity.current

    LaunchedEffect(stored) {
        val wasNull = wasOnboarding
        if (wasNull == true && stored != null) {
            val start = onboardingStageBounds
            if (start != null && !sharedProgress.isRunning) {
                sharedFrom = start
                sharedTo = null
                remoteSceneBounds = null
                sharedProgress.snapTo(0f)
            }
        }
        wasOnboarding = stored == null
        if (stored == null) remoteSceneBounds = null
    }
    LaunchedEffect(remoteSceneBounds, sharedFrom) {
        val from = sharedFrom ?: return@LaunchedEffect
        val to = remoteSceneBounds ?: return@LaunchedEffect
        if (sharedProgress.value >= 1f) return@LaunchedEffect
        sharedTo = to
        sharedProgress.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        sharedFrom = null
        sharedTo = null
    }
    LaunchedEffect(sharedFrom) {
        if (sharedFrom != null) {
            delay(1100)
            if (sharedFrom != null && sharedProgress.value < 1f) {
                sharedFrom = null
                sharedTo = null
                sharedProgress.snapTo(1f)
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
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
                stored == null -> OnboardingScreen(
                    vm = vm,
                    onStageBounds = { onboardingStageBounds = it },
                )
                else -> MainShell(
                    vm = vm,
                    onRemoteSceneBounds = { remoteSceneBounds = it },
                )
            }
        }
        val from = sharedFrom
        val to = sharedTo
        if (from != null && to != null && sharedProgress.value < 1f) {
            val t = sharedProgress.value
            val left = from.left + (to.left - from.left) * t
            val top = from.top + (to.top - from.top) * t
            val width = from.width + (to.width - from.width) * t
            val height = from.height + (to.height - from.height) * t
            Box(
                modifier = Modifier
                    .offset { IntOffset(left.roundToInt(), top.roundToInt()) }
                    .size(with(density) { width.toDp() }, with(density) { height.toDp() })
                    .zIndex(20f),
            ) {
                OnboardingStage(
                    progress = 1f,
                    pulseToken = 0,
                    modifier = Modifier.fillMaxSize(),
                    height = null,
                )
            }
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
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val pal = signalColors(dev.sebastiano.bravissima.protocol.model.SoundbarState())
    val reducedMotion = rememberReducedMotion()
    val intro = remember { Animatable(if (denied || reducedMotion) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!denied && !reducedMotion) {
            intro.animateTo(1f, tween(3200, easing = LinearEasing))
        }
    }
    val p = intro.value
    val titleAlpha = onboardingSmooth(0.03f, 0.20f, p)
    val taglineAlpha = onboardingSmooth(0.14f, 0.32f, p)
    val settle = onboardingSmooth(0.69f, 1f, p)
    val contentAlpha = onboardingSmooth(0.80f, 0.99f, p)
    val burst = if (p < 0.50f || p > 0.74f) 0f else (p - 0.50f) / 0.24f
    val density = androidx.compose.ui.platform.LocalDensity.current
    var rootOrigin by remember { mutableStateOf(Offset.Zero) }
    var stageOrigin by remember { mutableStateOf(Offset.Zero) }
    var stageSize by remember { mutableStateOf(IntSize.Zero) }
    var ledAnchor by remember { mutableStateOf(Offset(0.62f, 0.65f)) }

    Box(
        modifier = Modifier.fillMaxSize().background(pal.bg)
            .onGloballyPositioned { rootOrigin = it.boundsInRoot().topLeft },
    ) {
        Column(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 20.dp),
        ) {
            Spacer(Modifier.height(18.dp))
            SignalText(
                "Bravissima",
                pal.ink,
                42.sp,
                FontWeight.Bold,
                lineHeight = 44.sp,
                maxLines = 1,
                modifier = Modifier.graphicsLayer {
                    alpha = titleAlpha
                    translationY = (1f - titleAlpha) * with(density) { 16.dp.toPx() }
                }.semantics { heading() },
            )
            Spacer(Modifier.height(2.dp))
            SignalText(
                "Free your soundbar",
                pal.accentInk,
                17.sp,
                FontWeight.SemiBold,
                maxLines = 1,
                modifier = Modifier.graphicsLayer {
                    alpha = taglineAlpha
                    translationY = (1f - taglineAlpha) * with(density) { 10.dp.toPx() }
                },
            )
            Spacer(Modifier.height(12.dp))
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val stageHeight = maxHeight * (1f - settle) + 136.dp * settle
                Column(
                    modifier = Modifier.fillMaxSize().padding(bottom = 142.dp)
                        .graphicsLayer { alpha = contentAlpha },
                ) {
                    Column(
                        modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                    ) {
                        SignalSectionLabel("Local access", pal)
                        Spacer(Modifier.height(8.dp))
                        SignalText(
                            if (denied) "Local access is off" else "Allow local network",
                            pal.ink,
                            24.sp,
                            FontWeight.SemiBold,
                            lineHeight = 28.sp,
                            maxLines = 2,
                        )
                        Spacer(Modifier.height(8.dp))
                        SignalText(
                            if (denied) {
                                "Bravissima needs nearby device access to find and control your soundbar on your home network. Allow it in app settings."
                            } else {
                                "Allow nearby device access so Bravissima can find and control your soundbar on your home network."
                            },
                            pal.sub,
                            15.sp,
                            FontWeight.Normal,
                            maxLines = 5,
                            lineHeight = 21.sp,
                        )
                        Spacer(Modifier.height(14.dp))
                        ConsolePanel(colors = pal, padding = 0.dp) {
                            Column(Modifier.fillMaxWidth()) {
                                PermissionScopeRow(
                                    title = "LOCAL NETWORK",
                                    detail = "Find and control the soundbar on this network.",
                                    needed = true,
                                    pal = pal,
                                )
                                Box(Modifier.fillMaxWidth().height(1.dp).background(pal.line))
                                PermissionScopeRow(
                                    title = "SONY ACCOUNT",
                                    detail = "Not required to control the soundbar.",
                                    needed = false,
                                    pal = pal,
                                )
                                Box(Modifier.fillMaxWidth().height(1.dp).background(pal.line))
                                PermissionScopeRow(
                                    title = "INTERNET",
                                    detail = "Commands stay on your home network.",
                                    needed = false,
                                    pal = pal,
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        SignalText(
                            if (denied) {
                                "Open the system settings page for Bravissima and allow Nearby devices, then return here."
                            } else {
                                "Android will show its standard nearby-device prompt next. Choose Allow to continue."
                            },
                            pal.sub,
                            13.sp,
                            FontWeight.Normal,
                            maxLines = 3,
                            lineHeight = 18.sp,
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    Spacer(Modifier.height(6.dp))
                    ConsoleKey(
                        label = if (denied) "OPEN APP SETTINGS" else "ALLOW LOCAL ACCESS",
                        sublabel = if (denied) null else "NEARBY DEVICES",
                        active = true,
                        enabled = contentAlpha > 0.75f,
                        colors = pal,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                        semanticLabel = if (denied) "Open app settings" else "Allow local network access",
                        onClick = if (denied) onOpenSettings else onRequest,
                    )
                    if (denied) {
                        Spacer(Modifier.height(8.dp))
                        ConsoleActionKey(
                            label = "Try again",
                            enabled = true,
                            colors = pal,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = onRequest,
                        )
                    }
                }
                Box(
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(stageHeight)
                        .onGloballyPositioned {
                            stageOrigin = it.boundsInRoot().topLeft
                            stageSize = it.size
                        },
                ) {
                    OnboardingStage(
                        progress = p,
                        pulseToken = 0,
                        modifier = Modifier.fillMaxSize(),
                        height = null,
                        onLedAnchor = { x, y -> ledAnchor = Offset(x, y) },
                    )
                }
            }
        }
        if (burst > 0f) {
            val center = if (stageSize != IntSize.Zero) {
                Offset(
                    stageOrigin.x - rootOrigin.x + ledAnchor.x * stageSize.width,
                    stageOrigin.y - rootOrigin.y + ledAnchor.y * stageSize.height,
                )
            } else {
                Offset(stageOrigin.x - rootOrigin.x + 220.dp.value, stageOrigin.y - rootOrigin.y + 260.dp.value)
            }
            MagicBurstOverlay(progress = burst, center = center, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun MagicBurstOverlay(
    progress: Float,
    center: Offset,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier) {
        val b = progress.coerceIn(0f, 1f)
        val env = sin(Math.PI * b).toFloat().coerceIn(0f, 1f)
        if (env <= 0.01f) return@Canvas
        val c = center
        val maxR = kotlin.math.hypot(size.width.toDouble(), size.height.toDouble()).toFloat()
        val grow = 0.18f + 0.82f * b
        drawRect(Color(0xFFFFF3DD).copy(alpha = 0.15f * env))
        val rays = 18
        val colors = listOf(Color(0xFFE35514), Color(0xFFF2A64B), Color(0xFF6BFF8D), Color(0xFFFFF7EE))
        for (i in 0 until rays) {
            val angle = (i.toFloat() / rays) * 2 * Math.PI + b * 0.5
            val len = maxR * grow * (0.62f + 0.38f * ((i * 37) % 10) / 10f)
            val stroke = (if (i % 3 == 0) 5.dp else 3.dp).toPx() * (1.1f - 0.4f * b)
            drawLine(
                colors[i % colors.size].copy(alpha = 0.42f * env),
                c,
                Offset(c.x + kotlin.math.cos(angle).toFloat() * len, c.y + kotlin.math.sin(angle).toFloat() * len),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }
        for (j in 0..2) {
            val rr = maxR * grow * (0.14f + j * 0.16f)
            drawCircle(
                Color(0xFFFFD79C).copy(alpha = 0.34f * env / (j + 1)),
                radius = rr,
                center = c,
                style = Stroke(width = 2.5.dp.toPx() * (1f - j * 0.15f)),
            )
        }
        val sparks = 28
        for (i in 0 until sparks) {
            val ang = i * 2.39996f + b * 1.2f
            val rad = maxR * grow * (0.25f + 0.75f * ((i * 0.618f) % 1f))
            val pt = Offset(c.x + kotlin.math.cos(ang.toDouble()).toFloat() * rad, c.y + kotlin.math.sin(ang.toDouble()).toFloat() * rad)
            val col = if (i % 4 == 0) Color(0xFF6BFF8D) else Color(0xFFFFC785)
            drawCircle(col.copy(alpha = 0.7f * env), radius = 2.2.dp.toPx() * (1.2f - 0.5f * b), center = pt)
        }
        drawCircle(Color(0xFFFFF4DC).copy(alpha = 0.4f * env), radius = 40.dp.toPx() * (0.8f + 0.6f * b), center = c)
    }
}

private fun onboardingSmooth(edge0: Float, edge1: Float, x: Float): Float {
    if (edge1 <= edge0) return if (x >= edge1) 1f else 0f
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}



@Composable
private fun PermissionScopeRow(
    title: String,
    detail: String,
    needed: Boolean,
    pal: dev.sebastiano.bravissima.ui.components.SignalColors,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(8.dp).background(if (needed) pal.accent else pal.line))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            SignalText(title, if (needed) pal.ink else pal.sub, 12.sp, FontWeight.Bold, mono = true, letterSpacing = 1.3.sp, maxLines = 1)
            Spacer(Modifier.height(3.dp))
            SignalText(detail, pal.sub, 13.sp, FontWeight.Normal, maxLines = 2, lineHeight = 18.sp)
        }
        if (needed) {
            Spacer(Modifier.width(8.dp))
            SignalText("NEEDED", pal.accentInk, 10.sp, FontWeight.Bold, mono = true, letterSpacing = 1.sp, maxLines = 1)
        }
    }
}

@Composable
private fun MainShell(
    vm: BravissimaViewModel,
    onRemoteSceneBounds: (Rect) -> Unit = {},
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
                            RemoteScreen(
                                state = state,
                                deviceName = deviceName,
                                grpcState = grpcState,
                                pendingInput = pendingInput,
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
    val bg = if (selected) colors.ink else if (pressed) colors.panelHigh else Color.Transparent
    val fg = if (selected) colors.bg else colors.ink
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .bravissimaFocusRing(source, corner)
            .graphicsLayer { this.shape = shape; clip = true }
            .background(bg)
            .border(1.dp, if (selected) Color.Transparent else colors.line, shape)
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
