package dev.sebastiano.bravissima.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.sebastiano.bravissima.data.GrpcUiState
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.protocol.model.SoundbarState
import dev.sebastiano.bravissima.ui.FeatureLabels
import dev.sebastiano.bravissima.ui.components.BravissimaTopBar
import dev.sebastiano.bravissima.ui.components.ConnectingHeroCard
import dev.sebastiano.bravissima.ui.components.ConnectingProgressLine
import dev.sebastiano.bravissima.ui.components.ConnectingSkeletonCard
import dev.sebastiano.bravissima.ui.components.FeatureChoiceRow
import dev.sebastiano.bravissima.ui.components.FeatureSlider
import dev.sebastiano.bravissima.ui.components.GrpcNowPlayingCard
import dev.sebastiano.bravissima.ui.components.QuickToggleGrid
import dev.sebastiano.bravissima.ui.components.SoundbarHero

@Composable
fun RemoteScreen(
    state: SoundbarState,
    deviceName: String,
    grpcState: GrpcUiState,
    onSendGrpcTransport: (String) -> Unit,
    onRefresh: () -> Unit,
    onToggleFeature: (SoundbarFeature) -> Unit,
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

    val headerStatus = when {
        connecting -> "Connecting…"
        !connected -> "Reconnecting…"
        powerOn == false -> "Standby"
        state.lastError != null -> state.lastError
        else -> null
    }

    Scaffold(
        containerColor = cs.surface,
        topBar = {
            BravissimaTopBar(
                title = deviceName,
                subtitle = headerStatus,
                onRefresh = onRefresh,
                actions = {
                    if (powerOn == true) {
                        FilledTonalButton(
                            onClick = { onSetToggle(SoundbarFeature.POWER, false) },
                            enabled = connected,
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Turn off")
                        }
                    }
                },
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            BoxWithConstraints(Modifier.widthIn(max = 1120.dp).fillMaxWidth()) {
                val wide = maxWidth >= 720.dp
                val shortWide = wide && maxHeight < 520.dp
                val connectingEmpty = !connected && state.features.isEmpty()
                if (connectingEmpty) {
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 8.dp).padding(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ConnectingHeroCard(
                            title = if (connecting) "Connecting to $deviceName" else "Reconnecting to $deviceName",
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
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            AcousticStageCard(
                                state = state,
                                powerOn = powerOn,
                                muted = muted,
                                controlsEnabled = controlsEnabled,
                                connected = connected,
                                showHero = false,
                                onSetToggle = onSetToggle,
                                onToggleFeature = onToggleFeature,
                                onSetLevel = onSetLevel,
                            )
                            GrpcNowPlayingCard(grpcState, onSendGrpcTransport)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            InputCard(state, controlsEnabled, onSetChoice)
                            OfflineHint(connected, connecting)
                        }
                        Column(Modifier.weight(1f)) {
                            QuickSettingsCard(state, controlsEnabled, compact = true, onSetToggle = onSetToggle)
                        }
                    }
                } else if (wide) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())
                                .padding(bottom = 24.dp),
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
                                onSetToggle = onSetToggle,
                                onToggleFeature = onToggleFeature,
                                onSetLevel = onSetLevel,
                            )
                            GrpcNowPlayingCard(grpcState, onSendGrpcTransport)
                            OfflineHint(connected, connecting)
                        }
                        Column(
                            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())
                                .padding(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            InputCard(state, controlsEnabled, onSetChoice)
                            QuickSettingsCard(state, controlsEnabled, compact = false, onSetToggle = onSetToggle)
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 8.dp).padding(bottom = 24.dp),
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
                            onSetToggle = onSetToggle,
                            onToggleFeature = onToggleFeature,
                            onSetLevel = onSetLevel,
                        )
                        GrpcNowPlayingCard(grpcState, onSendGrpcTransport)
                        InputCard(state, controlsEnabled, onSetChoice)
                        QuickSettingsCard(state, controlsEnabled, compact = false, onSetToggle = onSetToggle)
                        OfflineHint(connected, connecting)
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
    onSetToggle: (SoundbarFeature, Boolean) -> Unit,
    onToggleFeature: (SoundbarFeature) -> Unit,
    onSetLevel: (SoundbarFeature, Int) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = cs.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (showHero) {
                SoundbarHero(
                    powerOn = powerOn,
                    volume = state.level(SoundbarFeature.VOLUME),
                    muted = muted,
                    soundField = state.toggle(SoundbarFeature.SOUND_FIELD),
                    connecting = state.link == LinkPhase.CONNECTING,
                    modifier = Modifier.widthIn(max = 140.dp).fillMaxWidth(),
                )
            }
            if (powerOn == false) {
                Button(
                    onClick = { onSetToggle(SoundbarFeature.POWER, true) },
                    enabled = connected,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) {
                    Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Turn on")
                }
            }
            if (state.supports(SoundbarFeature.VOLUME)) {
                FeatureSlider(
                    feature = SoundbarFeature.VOLUME,
                    state = state,
                    enabled = controlsEnabled,
                    prominent = true,
                    headerAction = if (state.supports(SoundbarFeature.MUTE) && muted != null) {
                        {
                            FilledTonalButton(
                                onClick = { onToggleFeature(SoundbarFeature.MUTE) },
                                enabled = controlsEnabled && muted != null,
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Icon(
                                    imageVector = if (muted == true) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (muted == true) "Unmute" else "Mute")
                            }
                        }
                    } else {
                        null
                    },
                    onSet = { onSetLevel(SoundbarFeature.VOLUME, it) },
                )
            } else {
                Text(
                    if (state.link == LinkPhase.CONNECTING) "Connecting to the soundbar…" else "Volume is not available while the soundbar is offline.",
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
    controlsEnabled: Boolean,
    onSetChoice: (SoundbarFeature, String) -> Unit,
    maxPerRow: Int? = null,
) {
    if (!state.supports(SoundbarFeature.INPUT)) return
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            FeatureChoiceRow(
                feature = SoundbarFeature.INPUT,
                state = state,
                enabled = controlsEnabled,
                maxPerRow = maxPerRow,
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
    )
    if (features.none { state.supports(it) }) return
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!compact) {
                Text(
                    "Sound shortcuts",
                    style = MaterialTheme.typography.titleMedium,
                    color = cs.onSurface,
                )
            }
            QuickToggleGrid(
                features = features,
                state = state,
                enabled = controlsEnabled,
                compact = compact,
                onSetToggle = onSetToggle,
            )
        }
    }
}

@Composable
private fun OfflineHint(connected: Boolean, connecting: Boolean) {
    if (connected) return
    Text(
        text = if (connecting) "Connecting…" else "Reconnecting…",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
    )
}
