package dev.sebastiano.bravissima.ui.screens

import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.sebastiano.bravissima.data.GrpcUiState
import dev.sebastiano.bravissima.protocol.discovery.SoundbarModels
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.protocol.model.SoundbarState
import dev.sebastiano.bravissima.ui.FeatureLabels
import dev.sebastiano.bravissima.ui.components.SceneLedState
import dev.sebastiano.bravissima.ui.components.SceneRigs
import dev.sebastiano.bravissima.ui.components.GenericSoundbarScene
import dev.sebastiano.bravissima.ui.components.ConsoleKey
import dev.sebastiano.bravissima.ui.components.SkeletonBlock
import dev.sebastiano.bravissima.ui.components.SkeletonKey
import dev.sebastiano.bravissima.ui.components.SkeletonNowPlayingCard
import dev.sebastiano.bravissima.ui.components.ConnectedSpeakerSystem
import dev.sebastiano.bravissima.ui.components.SoundSystemScene
import dev.sebastiano.bravissima.ui.components.ConsoleStepKey
import dev.sebastiano.bravissima.ui.components.GrpcNowPlayingCard
import dev.sebastiano.bravissima.ui.components.HoldPowerKey
import dev.sebastiano.bravissima.ui.components.LocalBottomContentInset
import dev.sebastiano.bravissima.ui.components.SignalColors
import dev.sebastiano.bravissima.ui.components.SignalFieldArt
import dev.sebastiano.bravissima.ui.components.SignalSectionLabel
import dev.sebastiano.bravissima.ui.components.SignalText
import dev.sebastiano.bravissima.ui.components.SignalVolumeFader
import dev.sebastiano.bravissima.ui.components.animatedSignalColors

private val InputOptions = listOf(
    "tv" to "TV",
    "hdmi1" to "HDMI",
    "spotify" to "Spotify",
    "bluetooth" to "Bluetooth",
)

@Composable
fun RemoteScreen(
    state: SoundbarState,
    deviceName: String,
    grpcState: GrpcUiState,
    pendingInput: String?,
    commandPulse: Int = 0,
    btPairingActive: Boolean = false,
    onSendGrpcTransport: (String) -> Unit,
    onSetToggle: (SoundbarFeature, Boolean) -> Unit,
    onSetLevel: (SoundbarFeature, Int) -> Unit,
    onSetChoice: (SoundbarFeature, String) -> Unit,
    onSceneBounds: (Rect) -> Unit = {},
) {
    val pal = animatedSignalColors(state)
    val fontScale = LocalDensity.current.fontScale
    val volumeFont = if (fontScale >= 1.5f) 56f else 96f
    val connected = state.link == LinkPhase.CONNECTED
    val connecting = state.link == LinkPhase.CONNECTING
    val powerOn = state.powerOn
    val muted = state.toggle(SoundbarFeature.MUTE)
    val controlsEnabled = connected && powerOn != false
    val volume = state.level(SoundbarFeature.VOLUME)
    val shownInput = pendingInput ?: state.choice(SoundbarFeature.INPUT) ?: "tv"
    val inputLabel = InputOptions.firstOrNull { it.first == shownInput }?.second ?: shownInput.uppercase()
    val status = when {
        state.link != LinkPhase.CONNECTED -> if (connecting) "TUNING IN…" else "RECONNECTING…"
        powerOn == false -> "STANDBY / SAVED LEVEL"
        muted == true -> "MUTED · ${inputLabel.uppercase()}"
        else -> "ON · ${inputLabel.uppercase()}"
    }
    fun applyVolume(next: Int) {
        val target = next.coerceIn(0, 100)
        if (muted == true && target > (volume ?: 0)) {
            onSetToggle(SoundbarFeature.MUTE, false)
        }
        onSetLevel(SoundbarFeature.VOLUME, target)
    }
    val headerStatus = when {
        state.link != LinkPhase.CONNECTED -> if (connecting) "TUNING IN…" else "RECONNECTING…"
        powerOn == false -> "STANDBY"
        muted == true -> "MUTED"
        else -> "ON · ${inputLabel.uppercase()}"
    }
    val bottomInset = LocalBottomContentInset.current
    val soundbarModel = state.text(SoundbarFeature.MODEL)
    val connectedSystem = remember(grpcState.values, soundbarModel) {
        ConnectedSpeakerSystem.fromGrpc(grpcState.values, soundbarModel)
    }
    val ledState = remember(state, grpcState.values, shownInput, btPairingActive, commandPulse, connectedSystem) {
        SceneLedState.from(state, connectedSystem, grpcState.values, shownInput, btPairingActive, commandPulse)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(pal.bg)
            .statusBarsPadding(),
    ) {
        val wide = maxWidth >= 720.dp
        val shortWide = wide && maxHeight < 620.dp
        val compact = maxHeight < 640.dp && !wide
        val stageHeight = if (compact) 286.dp else if (maxHeight >= 760.dp) 388.dp else 332.dp
        val wideFaderHeight = (maxHeight * 0.72f).coerceIn(360.dp, 760.dp)
        val widePaneMax = (maxWidth * 0.52f).coerceIn(340.dp, 470.dp)
        val wideVolumeFont = if (fontScale >= 1.5f) 64f else if (maxHeight >= 1000.dp) 196f else 132f
        if (wide) {
            Column(
                modifier = Modifier.fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
            ) {
                RemoteHeader(
                    deviceName = deviceName,
                    status = headerStatus,
                    state = state,
                    pal = pal,
                    onTriggerPower = { onSetToggle(SoundbarFeature.POWER, powerOn != true) },
                )
                Spacer(Modifier.height(12.dp))
                if (!connected) {
                    RemoteWideConnecting(
                        connecting = connecting,
                        pal = pal,
                        faderHeight = wideFaderHeight,
                        paneWidth = widePaneMax,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(28.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        VolumeStage(
                            state = state,
                            system = connectedSystem,
                            leds = ledState,
                            volume = volume,
                            status = status,
                            muted = muted == true,
                            enabled = controlsEnabled,
                            pal = pal,
                            horizontal = true,
                            height = wideFaderHeight,
                            onSetLevel = onSetLevel,
                            onMute = { onSetToggle(SoundbarFeature.MUTE, !(muted ?: false)) },
                            onCommitVolume = ::applyVolume,
                            volumeFont = wideVolumeFont,
                            onSceneBounds = onSceneBounds,
                            modifier = Modifier.width(widePaneMax),
                        )
                        Column(
                            modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            InputBlock(state, connected, shownInput, pal, onSetChoice = onSetChoice)
                            Spacer(Modifier.height(14.dp))
                            ShortcutsBlock(state, controlsEnabled, pal, onSetToggle = onSetToggle)
                            if (!connected) {
                                Spacer(Modifier.height(12.dp))
                                OfflineHint(pal)
                            }
                            GrpcNowPlayingCard(grpcState, onSendGrpcTransport)
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            ) {
                Column(Modifier.background(pal.bg)) {
                    Spacer(Modifier.height(8.dp))
                    RemoteHeader(
                        deviceName = deviceName,
                        status = headerStatus,
                        state = state,
                        pal = pal,
                        onTriggerPower = { onSetToggle(SoundbarFeature.POWER, powerOn != true) },
                    )
                    Spacer(Modifier.height(if (compact) 8.dp else 12.dp))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(pal.line))
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(top = 12.dp, bottom = bottomInset + 18.dp),
                ) {
                    if (!connected) {
                        Column(verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp)) {
                            RemoteVolumeSkeleton(
                                pal = pal,
                                connecting = connecting,
                                height = stageHeight,
                            )
                            RemoteInputSkeleton(pal)
                            RemoteShortcutsSkeleton(pal)
                            SkeletonNowPlayingCard(pal)
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp)) {
                            VolumeStage(
                                state = state,
                                system = connectedSystem,
                                leds = ledState,
                                volume = volume,
                                status = status,
                                muted = muted == true,
                                enabled = controlsEnabled,
                                pal = pal,
                                horizontal = false,
                                height = stageHeight,
                                onSetLevel = onSetLevel,
                                onMute = { onSetToggle(SoundbarFeature.MUTE, !(muted ?: false)) },
                                onCommitVolume = ::applyVolume,
                                volumeFont = volumeFont,
                                onSceneBounds = onSceneBounds,
                            )
                            InputBlock(state, connected, shownInput, pal, onSetChoice = onSetChoice)
                            ShortcutsBlock(state, controlsEnabled, pal, onSetToggle = onSetToggle)
                            if (!connected) OfflineHint(pal)
                            GrpcNowPlayingCard(grpcState, onSendGrpcTransport)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RemoteHeader(
    deviceName: String,
    status: String,
    state: SoundbarState,
    pal: SignalColors,
    onTriggerPower: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            SignalText(
                deviceName,
                pal.ink,
                21.sp,
                FontWeight.Bold,
                maxLines = 2,
                modifier = Modifier.semantics { heading() },
            )
        }
        HoldPowerKey(
            description = if (pal.standby) "Turn soundbar on" else "Hold to turn soundbar off",
            enabled = state.link == LinkPhase.CONNECTED,
            standby = pal.standby,
            colors = pal,
            onTrigger = onTriggerPower,
            modifier = Modifier.width(112.dp),
        )
    }
}

@Composable
private fun VolumeStage(
    state: SoundbarState,
    system: ConnectedSpeakerSystem,
    leds: SceneLedState,
    volume: Int?,
    status: String,
    muted: Boolean,
    enabled: Boolean,
    pal: SignalColors,
    horizontal: Boolean,
    height: androidx.compose.ui.unit.Dp? = null,
    volumeFont: Float = 96f,
    modifier: Modifier = Modifier,
    onSetLevel: (SoundbarFeature, Int) -> Unit,
    onMute: () -> Unit,
    onCommitVolume: (Int) -> Unit = { onSetLevel(SoundbarFeature.VOLUME, it) },
    onSceneBounds: (Rect) -> Unit = {},
) {
    var dragPreview by remember { mutableStateOf<Int?>(null) }
    val shownVolume = dragPreview ?: volume
    val dim = pal.standby || muted
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (height != null) Modifier.height(height) else Modifier.fillMaxHeight()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
                val modelCode = state.text(SoundbarFeature.MODEL)
                val sceneModifier = Modifier.fillMaxWidth().weight(1f).padding(bottom = 4.dp)
                    .onGloballyPositioned { onSceneBounds(it.boundsInRoot()) }
                if (SceneRigs.supports(modelCode)) {
                    SoundSystemScene(
                        system = system,
                        background = pal.bg,
                        modifier = sceneModifier,
                        leds = leds,
                    )
                } else {
                    val modelLabel = SoundbarModels.identify(modelCode)?.marketingName ?: modelCode ?: "this model"
                    GenericSoundbarScene(
                        foreground = pal.ink,
                        accent = pal.accent,
                        description = "Hardware preview for $modelLabel. No 3D model is available for this model yet.",
                        modifier = sceneModifier,
                    )
                }
                SignalText(
                    text = shownVolume?.toString() ?: "—",
                    color = if (dim) pal.sub else pal.ink,
                    size = volumeFont.sp,
                    weight = FontWeight.Bold,
                    mono = true,
                    letterSpacing = if (volumeFont >= 80f) (-2).sp else 0.sp,
                    lineHeight = (volumeFont * 1.02f).sp,
                    modifier = Modifier.semantics { contentDescription = "Volume ${shownVolume ?: 0} of 100" },
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).background(if (dim) pal.sub else pal.hot))
                    Spacer(Modifier.width(8.dp))
                    SignalText(status, if (dim) pal.sub else pal.ink, 12.sp, FontWeight.Bold, mono = true, letterSpacing = 1.2.sp, maxLines = 2, lineHeight = 14.sp)
                }
            }
            Column(
                modifier = Modifier.width(118.dp).fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                SignalVolumeFader(
                    value = volume ?: 0,
                    enabled = enabled && volume != null,
                    colors = pal,
                    onCommit = { next ->
                        dragPreview = null
                        onCommitVolume(next)
                    },
                    onPreviewChange = { dragPreview = it },
                    modifier = Modifier.fillMaxWidth().weight(1f),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (state.supports(SoundbarFeature.MUTE)) {
                ConsoleKey(
                    label = "MUTE",
                    sublabel = if (muted) "ON" else "OFF",
                    active = muted,
                    enabled = enabled,
                    colors = pal,
                    modifier = Modifier.weight(1f),
                    semanticLabel = "Mute soundbar",
                    onClick = onMute,
                )
            } else {
                Spacer(Modifier.weight(1f))
            }
            ConsoleStepKey(
                label = "−",
                description = "Decrease volume by 1",
                enabled = enabled && (shownVolume ?: 0) > 0,
                colors = pal,
                holdRepeatIntervalMs = 125L,
                onClick = { onCommitVolume(((shownVolume ?: 0) - 1).coerceIn(0, 100)) },
            )
            ConsoleStepKey(
                label = "+",
                description = "Increase volume by 1",
                enabled = enabled && (shownVolume ?: 0) < 100,
                colors = pal,
                holdRepeatIntervalMs = 200L,
                onClick = { onCommitVolume(((shownVolume ?: 0) + 1).coerceIn(0, 100)) },
            )
        }
    }
}

@Composable
private fun InputBlock(
    state: SoundbarState,
    connected: Boolean,
    selected: String,
    pal: SignalColors,
    compact: Boolean = false,
    onSetChoice: (SoundbarFeature, String) -> Unit,
) {
    if (!state.supports(SoundbarFeature.INPUT)) return
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SignalSectionLabel("INPUT", pal)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            InputOptions.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { (key, label) ->
                        ConsoleKey(
                            label = label,
                            active = selected == key,
                            enabled = connected,
                            colors = pal,
                            role = Role.RadioButton,
                            modifier = Modifier.weight(1f),
                            semanticLabel = label,
                        ) { onSetChoice(SoundbarFeature.INPUT, key) }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ShortcutsBlock(
    state: SoundbarState,
    enabled: Boolean,
    pal: SignalColors,
    compact: Boolean = false,
    onSetToggle: (SoundbarFeature, Boolean) -> Unit,
) {
    val shortcuts = listOf(
        Triple(SoundbarFeature.NIGHT_MODE, "NIGHT", "Night mode"),
        Triple(SoundbarFeature.SOUND_FIELD, "SOUND FIELD", "Sound field"),
        Triple(SoundbarFeature.VOICE_ENHANCER, "VOICE", "Voice enhancer"),
    ).filter { state.supports(it.first) }
    if (shortcuts.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SignalSectionLabel("SOUND SHORTCUTS", pal)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            shortcuts.forEach { (feature, short, semantic) ->
                val on = state.toggle(feature) == true
                ConsoleKey(
                    label = short,
                    sublabel = if (on) "ON" else "OFF",
                    active = on,
                    enabled = enabled,
                    colors = pal,
                    modifier = Modifier.weight(1f),
                    semanticLabel = semantic,
                ) { onSetToggle(feature, !on) }
            }
        }
    }
}

/** Wide (tablet/foldable) loading layout mirrors the connected volume pane + controls pane. */
@Composable
private fun RemoteWideConnecting(
    connecting: Boolean,
    pal: SignalColors,
    faderHeight: androidx.compose.ui.unit.Dp,
    paneWidth: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(28.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.width(paneWidth), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            RemoteVolumeSkeleton(pal, connecting, height = faderHeight)
        }
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
        ) {
            RemoteInputSkeleton(pal)
            Spacer(Modifier.height(14.dp))
            RemoteShortcutsSkeleton(pal)
            Spacer(Modifier.height(14.dp))
            SkeletonNowPlayingCard(pal)
        }
    }
}

/** Mirrors VolumeStage: number/status left, vertical fader right, Mute/−/+ row below. */
@Composable
private fun RemoteVolumeSkeleton(
    pal: SignalColors,
    connecting: Boolean,
    height: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().height(height),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth().weight(1f).padding(bottom = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    SkeletonBlock(
                        Modifier.fillMaxWidth(0.78f).height(58.dp),
                        pal.line.copy(alpha = 0.22f),
                        RoundedCornerShape(6.dp),
                    )
                }
                SkeletonBlock(Modifier.width(164.dp).height(86.dp), pal.line.copy(alpha = 0.34f), RoundedCornerShape(6.dp))
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).background(pal.line.copy(alpha = 0.6f)))
                    Spacer(Modifier.width(8.dp))
                    SignalText(
                        if (connecting) "TUNING IN…" else "RECONNECTING…",
                        pal.sub,
                        12.sp,
                        FontWeight.Bold,
                        mono = true,
                        letterSpacing = 1.2.sp,
                        maxLines = 1,
                    )
                }
            }
            Box(
                modifier = Modifier.width(118.dp).fillMaxHeight()
                    .clearAndSetSemantics {
                        contentDescription = "Volume, loading"
                        disabled()
                    },
            ) {
                SignalVolumeFader(
                    value = 50,
                    enabled = false,
                    colors = pal,
                    onCommit = {},
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SkeletonKey("MUTE", pal, Modifier.weight(1f), sublabel = "—")
            SkeletonKey("−", pal, Modifier.size(52.dp))
            SkeletonKey("+", pal, Modifier.size(52.dp))
        }
    }
}

/** Mirrors the 2×2 input key grid. */
@Composable
private fun RemoteInputSkeleton(pal: SignalColors) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SignalSectionLabel("INPUT", pal)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            InputOptions.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { (_, label) ->
                        SkeletonKey(label.uppercase(), pal, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/** Mirrors the three sound shortcut keys. */
@Composable
private fun RemoteShortcutsSkeleton(pal: SignalColors) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SignalSectionLabel("SOUND SHORTCUTS", pal)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("NIGHT", "SOUND FIELD", "VOICE").forEach { label ->
                SkeletonKey(label, pal, Modifier.weight(1f), sublabel = "—")
            }
        }
    }
}

@Composable
private fun OfflineHint(pal: SignalColors) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Box(Modifier.size(7.dp).background(pal.accent))
        Spacer(Modifier.width(8.dp))
        SignalText("Reconnecting… controls unlock when the soundbar answers.", pal.sub, 13.sp, FontWeight.Medium, maxLines = 2)
    }
}
