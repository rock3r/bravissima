package dev.sebastiano.bravissima.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.sebastiano.bravissima.data.GrpcUiState
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.protocol.model.SoundbarState
import dev.sebastiano.bravissima.ui.components.BravissimaTopBar
import dev.sebastiano.bravissima.ui.components.ConnectingHeroCard
import dev.sebastiano.bravissima.ui.components.ConnectingProgressLine
import dev.sebastiano.bravissima.ui.components.ConnectingSkeletonCard
import dev.sebastiano.bravissima.ui.components.FeatureChoiceRow
import dev.sebastiano.bravissima.ui.components.FeatureSlider
import dev.sebastiano.bravissima.ui.components.FeatureToggleRow
import dev.sebastiano.bravissima.ui.components.GrpcNowPlayingCard
import dev.sebastiano.bravissima.ui.components.LocalBottomContentInset
import dev.sebastiano.bravissima.ui.components.MuteToggle
import dev.sebastiano.bravissima.ui.components.PowerActionButton
import dev.sebastiano.bravissima.ui.components.SoundbarHero
import dev.sebastiano.bravissima.ui.components.headingSemantics
import dev.sebastiano.bravissima.ui.components.rememberBravissimaTopBarScrollBehavior

@Composable
fun RemoteScreen(
    state: SoundbarState,
    deviceName: String,
    grpcState: GrpcUiState,
    pendingInput: String?,
    onSendGrpcTransport: (String) -> Unit,
    onSetToggle: (SoundbarFeature, Boolean) -> Unit,
    onSetLevel: (SoundbarFeature, Int) -> Unit,
    onSetChoice: (SoundbarFeature, String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val connected = state.link == LinkPhase.CONNECTED
    val connecting = state.link == LinkPhase.CONNECTING
    val powerOn = state.powerOn
    val muted = state.toggle(SoundbarFeature.MUTE)
    val controlsEnabled = connected && powerOn != false
    val topBarScroll = rememberBravissimaTopBarScrollBehavior()
    val bottomInset = LocalBottomContentInset.current

    val headerStatus = when {
        state.link != LinkPhase.CONNECTED -> "Reconnecting…"
        powerOn == false -> "Standby"
        muted == true -> "Muted"
        state.lastError != null -> state.lastError
        else -> null
    }

    Scaffold(
        containerColor = cs.surface,
        topBar = {
            BravissimaTopBar(
                title = deviceName,
                subtitle = headerStatus,
                scrollBehavior = topBarScroll,
                actions = {
                    PowerActionButton(
                        powerOn = powerOn,
                        enabled = connected && powerOn != null,
                        onClick = { onSetToggle(SoundbarFeature.POWER, powerOn != true) },
                    )
                },
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(top = padding.calculateTopPadding()),
            contentAlignment = Alignment.TopCenter,
        ) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val wide = maxWidth >= 720.dp
                val shortWide = wide && maxHeight < 520.dp
                val connectingEmpty = !connected && state.features.isEmpty()
                val scrollModifier = Modifier.nestedScroll(topBarScroll.nestedScrollConnection)
                val contentBottom = bottomInset + padding.calculateBottomPadding() + 24.dp
                if (connectingEmpty) {
                    Column(
                        modifier = Modifier.fillMaxSize().then(scrollModifier)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 8.dp).padding(bottom = contentBottom),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ConnectingHeroCard(
                            title = "Reconnecting to $deviceName",
                            subtitle = if (connecting) "Setting up your local connection" else "Trying to reach your soundbar",
                        )
                        ConnectingSkeletonCard("Input", rows = 2)
                        ConnectingSkeletonCard("Sound shortcuts", rows = 2)
                    }
                } else if (shortWide) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(
                            Modifier.weight(1f).then(scrollModifier).verticalScroll(rememberScrollState()).padding(bottom = contentBottom),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            AcousticStageCard(
                                state = state,
                                powerOn = powerOn,
                                muted = muted,
                                controlsEnabled = controlsEnabled,
                                connected = connected,
                                showHero = false,
                                expanded = false,
                                onSetToggle = onSetToggle,
                                onSetLevel = onSetLevel,
                            )
                            GrpcNowPlayingCard(grpcState, onSendGrpcTransport)
                        }
                        Column(Modifier.weight(1f).then(scrollModifier).verticalScroll(rememberScrollState()).padding(bottom = contentBottom)) {
                            InputCard(state, connected, powerOn, pendingInput, onSetChoice)
                        }
                        Column(
                            Modifier.weight(1f).then(scrollModifier).verticalScroll(rememberScrollState()).padding(bottom = contentBottom),
                        ) {
                            QuickSettingsCard(state, controlsEnabled, compact = true, onSetToggle = onSetToggle)
                        }
                    }
                } else if (wide) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (!connected) ConnectingProgressLine()
                            AcousticStageCard(
                                state = state,
                                powerOn = powerOn,
                                muted = muted,
                                controlsEnabled = controlsEnabled,
                                connected = connected,
                                showHero = true,
                                expanded = true,
                                modifier = Modifier.weight(1f),
                                onSetToggle = onSetToggle,
                                onSetLevel = onSetLevel,
                            )
                            GrpcNowPlayingCard(grpcState, onSendGrpcTransport)
                            OfflineHint(connected)
                        }
                        Column(
                            modifier = Modifier.weight(1f).then(scrollModifier).verticalScroll(rememberScrollState())
                                .padding(bottom = contentBottom),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            InputCard(state, connected, powerOn, pendingInput, onSetChoice)
                            QuickSettingsCard(state, controlsEnabled, compact = false, onSetToggle = onSetToggle)
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize().then(scrollModifier).verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 8.dp).padding(bottom = contentBottom),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (!connected) ConnectingProgressLine()
                        AcousticStageCard(
                            state = state,
                            powerOn = powerOn,
                            muted = muted,
                            controlsEnabled = controlsEnabled,
                            connected = connected,
                            showHero = true,
                            expanded = false,
                            onSetToggle = onSetToggle,
                            onSetLevel = onSetLevel,
                        )
                        GrpcNowPlayingCard(grpcState, onSendGrpcTransport)
                        InputCard(state, connected, powerOn, pendingInput, onSetChoice)
                        QuickSettingsCard(state, controlsEnabled, compact = false, onSetToggle = onSetToggle)
                        OfflineHint(connected)
                    }
                }
            }
        }
    }
}

@Composable
private fun AcousticStageCard(
    state: SoundbarState,
    powerOn: Boolean?,
    muted: Boolean?,
    controlsEnabled: Boolean,
    connected: Boolean,
    showHero: Boolean,
    expanded: Boolean,
    modifier: Modifier = Modifier,
    onSetToggle: (SoundbarFeature, Boolean) -> Unit,
    onSetLevel: (SoundbarFeature, Int) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = cs.surfaceContainerLow,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
                .then(if (expanded) Modifier.fillMaxHeight() else Modifier)
                .padding(if (expanded) 24.dp else 16.dp),
            verticalArrangement = if (expanded) Arrangement.SpaceEvenly else Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (showHero) {
                SoundbarHero(
                    powerOn = powerOn,
                    volume = state.level(SoundbarFeature.VOLUME),
                    muted = muted,
                    soundField = state.toggle(SoundbarFeature.SOUND_FIELD),
                    connecting = state.link == LinkPhase.CONNECTING,
                    modifier = Modifier.widthIn(max = if (expanded) 220.dp else 140.dp).fillMaxWidth(),
                )
            }
            if (state.supports(SoundbarFeature.VOLUME)) {
                FeatureSlider(
                    feature = SoundbarFeature.VOLUME,
                    state = state,
                    enabled = controlsEnabled,
                    prominent = true,
                    expanded = expanded,
                    muted = muted == true,
                    headerAction = if (state.supports(SoundbarFeature.MUTE) && muted != null) {
                        {
                            MuteToggle(
                                muted = muted,
                                enabled = controlsEnabled,
                                onToggle = { onSetToggle(SoundbarFeature.MUTE, it) },
                            )
                        }
                    } else {
                        null
                    },
                    onSet = { onSetLevel(SoundbarFeature.VOLUME, it) },
                )
            } else {
                Text(
                    if (state.link != LinkPhase.CONNECTED) "Reconnecting to the soundbar…" else "Volume is not available while the soundbar is offline.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun InputCard(
    state: SoundbarState,
    connected: Boolean,
    powerOn: Boolean?,
    pendingInput: String?,
    onSetChoice: (SoundbarFeature, String) -> Unit,
) {
    if (!state.supports(SoundbarFeature.INPUT)) return
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                "Input",
                style = MaterialTheme.typography.titleMedium,
                color = cs.onSurface,
                modifier = Modifier.padding(bottom = 8.dp).headingSemantics(),
            )
            FeatureChoiceRow(
                feature = SoundbarFeature.INPUT,
                state = state,
                enabled = connected,
                showLabel = false,
                pendingValue = pendingInput,
                tonalSelection = powerOn == false,
                onSelect = { onSetChoice(SoundbarFeature.INPUT, it) },
            )
        }
    }
}

@Composable
private fun QuickSettingsCard(
    state: SoundbarState,
    controlsEnabled: Boolean,
    compact: Boolean,
    onSetToggle: (SoundbarFeature, Boolean) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val features = listOf(
        SoundbarFeature.NIGHT_MODE,
        SoundbarFeature.SOUND_FIELD,
        SoundbarFeature.VOICE_ENHANCER,
        SoundbarFeature.SOUND_FIELD,
    ).distinct().filter { state.supports(it) }.let { supported ->
        listOf(
            SoundbarFeature.NIGHT_MODE,
            SoundbarFeature.SOUND_FIELD,
            SoundbarFeature.VOICE_ENHANCER,
        ).filter { it in supported }
    }
    if (features.isEmpty()) return
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (!compact) {
                Text(
                    "Sound shortcuts",
                    style = MaterialTheme.typography.titleMedium,
                    color = cs.onSurface,
                    modifier = Modifier.padding(bottom = 6.dp).headingSemantics(),
                )
            }
            features.forEach { feature ->
                FeatureToggleRow(
                    feature = feature,
                    state = state,
                    enabled = controlsEnabled,
                    showHint = false,
                ) { on -> onSetToggle(feature, on) }
            }
        }
    }
}

@Composable
private fun OfflineHint(connected: Boolean) {
    if (connected) return
    Text(
        text = "Reconnecting…",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
    )
}
