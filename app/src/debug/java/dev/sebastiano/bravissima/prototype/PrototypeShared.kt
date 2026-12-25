package dev.sebastiano.bravissima.prototype

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.background
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.view.WindowCompat
import dev.sebastiano.bravissima.BravissimaApplication
import dev.sebastiano.bravissima.data.DeviceRepository
import dev.sebastiano.bravissima.protocol.model.FeatureValue
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.protocol.model.SoundbarState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

enum class ProtoDirection(val key: String, val title: String, val subtitle: String) {
    SIGNAL("signal", "A · SIGNAL", "Late-night broadcast console"),
    POSTER("poster", "B · LAST LIGHT", "Cinema poster / horizon"),
    ORBIT("orbit", "C · ORBIT", "Listening instrument / rotary dial");

    companion object {
        fun from(key: String?): ProtoDirection = entries.firstOrNull { it.key == key } ?: SIGNAL
    }
}

enum class ProtoScreen { REMOTE, SOUND }

class PrototypeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val direction = ProtoDirection.from(intent?.getStringExtra("direction"))
        val screen = if (intent?.getStringExtra("screen") == "sound") ProtoScreen.SOUND else ProtoScreen.REMOTE
        val showChrome = intent?.getBooleanExtra("chrome", false) == true
        setContent {
            PrototypeHost(direction, screen, showChrome)
        }
    }
}

@Composable
fun PrototypeHost(direction: ProtoDirection, initialScreen: ProtoScreen, initialChrome: Boolean) {
    val context = LocalContext.current
    val app = context.applicationContext as BravissimaApplication
    val repository = app.container.repository
    val state by repository.state.collectAsStateWithLifecycle()
    val stored by repository.stored.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val actions = remember(repository, scope) { ProtoActions(repository, scope) }
    var screen by rememberSaveable { mutableStateOf(initialScreen) }
    var chrome by rememberSaveable { mutableStateOf(initialChrome) }
    var currentDirection by rememberSaveable { mutableStateOf(direction) }
    val dark = isSystemInDarkTheme()

    LaunchedEffect(stored) {
        if (stored != null && repository.state.value.link == LinkPhase.DISCONNECTED) {
            repository.connectStored()
        }
    }

    Box(Modifier.fillMaxSize()) {
        when (currentDirection) {
            ProtoDirection.SIGNAL -> SignalDirection(state, dark, screen, actions) { screen = it }
            ProtoDirection.POSTER -> PosterDirection(state, dark, screen, actions) { screen = it }
            ProtoDirection.ORBIT -> OrbitDirection(state, dark, screen, actions) { screen = it }
        }
        if (chrome) {
            ProtoDebugChrome(
                direction = currentDirection,
                screen = screen,
                onDirection = { currentDirection = it },
                onScreen = { screen = it },
                onHide = { chrome = false },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Composable
private fun ProtoDebugChrome(
    direction: ProtoDirection,
    screen: ProtoScreen,
    onDirection: (ProtoDirection) -> Unit,
    onScreen: (ProtoScreen) -> Unit,
    onHide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .padding(8.dp)
            .background(Color(0xEE101010))
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProtoDirection.entries.forEach { d ->
            PText(
                text = d.key.uppercase(),
                color = if (d == direction) Color(0xFFFFB000) else Color(0xFFD0D0D0),
                size = 11.sp,
                weight = FontWeight.Bold,
                modifier = Modifier
                    .clickable { onDirection(d) }
                    .padding(horizontal = 8.dp, vertical = 8.dp),
            )
        }
        Spacer(Modifier.width(8.dp))
        ProtoScreen.entries.forEach { s ->
            PText(
                text = s.name,
                color = if (s == screen) Color(0xFFFFB000) else Color(0xFFD0D0D0),
                size = 11.sp,
                weight = FontWeight.Bold,
                modifier = Modifier
                    .clickable { onScreen(s) }
                    .padding(horizontal = 8.dp, vertical = 8.dp),
            )
        }
        Spacer(Modifier.width(8.dp))
        PText(
            text = "HIDE",
            color = Color(0xFF9A9A9A),
            size = 10.sp,
            weight = FontWeight.Bold,
            modifier = Modifier
                .clickable { onHide() }
                .padding(horizontal = 6.dp, vertical = 8.dp),
        )
    }
}

class ProtoActions(
    private val repository: DeviceRepository,
    private val scope: CoroutineScope,
) {
    fun toggle(feature: SoundbarFeature) = scope.launch { repository.toggle(feature) }
    fun set(feature: SoundbarFeature, value: FeatureValue) = scope.launch { repository.set(feature, value) }
    fun setVolume(value: Int) = set(SoundbarFeature.VOLUME, FeatureValue.Level(value.coerceIn(0, 100)))
    fun togglePower() {
        val on = repository.state.value.powerOn == true
        set(SoundbarFeature.POWER, FeatureValue.Toggle(!on))
    }
    fun setInput(value: String) = set(SoundbarFeature.INPUT, FeatureValue.Choice(value))
    fun setLevel(feature: SoundbarFeature, value: Int) = set(feature, FeatureValue.Level(value))
    fun retry() = scope.launch { repository.refreshAll() }
}

@Composable
fun PText(
    text: String,
    color: Color,
    size: TextUnit,
    weight: FontWeight = FontWeight.Normal,
    family: FontFamily = FontFamily.SansSerif,
    letterSpacing: TextUnit = 0.sp,
    fontStyle: FontStyle = FontStyle.Normal,
    lineHeight: TextUnit = TextUnit.Unspecified,
    textAlign: TextAlign = TextAlign.Start,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
    fontFeatureSettings: String? = null,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = TextStyle(
            color = color,
            fontSize = size,
            fontWeight = weight,
            fontFamily = family,
            letterSpacing = letterSpacing,
            fontStyle = fontStyle,
            lineHeight = lineHeight,
            textAlign = textAlign,
            fontFeatureSettings = fontFeatureSettings,
        ),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

/** Long-press (650 ms) activation for power, with a visible charge state and haptic finish. */
@Composable
fun HoldPower(
    description: String,
    enabled: Boolean,
    onTrigger: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (progress: Float) -> Unit,
) {
    var progress by remember { mutableFloatStateOf(0f) }
    val haptic = LocalHapticFeedback.current
    val latestTrigger by rememberUpdatedState(onTrigger)
    val latestDescription by rememberUpdatedState(description)
    Box(
        modifier = modifier
            .semantics {
                role = Role.Button
                contentDescription = latestDescription
                onClick(label = "Toggle power") {
                    if (enabled) latestTrigger()
                    true
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onPress = {
                        coroutineScope {
                            progress = 0f
                            val start = System.nanoTime()
                            val job = launch {
                                while (true) {
                                    val elapsed = (System.nanoTime() - start) / 1_000_000f
                                    val p = (elapsed / 650f).coerceIn(0f, 1f)
                                    progress = p
                                    if (p >= 1f) {
                                        latestTrigger()
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        break
                                    }
                                    withFrameNanos { }
                                }
                            }
                            tryAwaitRelease()
                            job.cancel()
                            progress = 0f
                        }
                    },
                )
            },
    ) {
        content(progress)
    }
}

@Composable
fun SystemBarsEffect(lightIconsBackground: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    val activity = view.context.findActivity() ?: return
    SideEffect {
        WindowCompat.getInsetsController(activity.window, view).apply {
            isAppearanceLightStatusBars = lightIconsBackground
            isAppearanceLightNavigationBars = lightIconsBackground
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

// ---- State helpers shared by the directions ------------------------------------------------

val ProtoInputOptions = listOf(
    "tv" to "TV",
    "hdmi1" to "HDMI",
    "spotify" to "Spotify",
    "bluetooth" to "Bluetooth",
)

fun inputLabel(value: String?): String = when (value) {
    "tv" -> "TV"
    "hdmi1" -> "HDMI"
    "spotify" -> "Spotify"
    "bluetooth" -> "Bluetooth"
    else -> "TV"
}

fun SoundbarState.deviceLabel(): String = text(SoundbarFeature.DEVICE_NAME)?.takeIf { it.isNotBlank() } ?: "Soundbar"
fun SoundbarState.isStandby(): Boolean = powerOn == false
fun SoundbarState.isMutedNow(): Boolean = toggle(SoundbarFeature.MUTE) == true && powerOn != false
fun SoundbarState.volumeNow(): Int = level(SoundbarFeature.VOLUME)?.coerceIn(0, 100) ?: 0
fun SoundbarState.inputNow(): String = choice(SoundbarFeature.INPUT) ?: "tv"
fun SoundbarState.nightNow(): Boolean = toggle(SoundbarFeature.NIGHT_MODE) == true
fun SoundbarState.soundFieldNow(): Boolean = toggle(SoundbarFeature.SOUND_FIELD) == true
fun SoundbarState.voiceEnhancerNow(): Boolean = toggle(SoundbarFeature.VOICE_ENHANCER) == true
fun SoundbarState.autoVolumeNow(): Boolean = toggle(SoundbarFeature.AUTO_VOLUME) == true
fun SoundbarState.bassNow(): Int = level(SoundbarFeature.BASS) ?: 0
fun SoundbarState.rearNow(): Int = level(SoundbarFeature.REAR_VOLUME) ?: 0
fun SoundbarState.avSyncNow(): Int = level(SoundbarFeature.AV_SYNC) ?: 0
fun SoundbarState.statusHeadline(): String = when {
    link == LinkPhase.CONNECTING -> "CONNECTING"
    link != LinkPhase.CONNECTED -> "OFFLINE"
    isStandby() -> "STANDBY"
    isMutedNow() -> "MUTED"
    else -> "ON · ${inputLabel(inputNow()).uppercase()}"
}
