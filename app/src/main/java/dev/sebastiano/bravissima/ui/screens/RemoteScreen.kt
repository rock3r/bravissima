package dev.sebastiano.bravissima.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.protocol.model.SoundbarState
import dev.sebastiano.bravissima.ui.components.FeatureChoiceRow
import dev.sebastiano.bravissima.ui.components.FeatureSlider
import dev.sebastiano.bravissima.ui.components.FeatureToggleRow
import dev.sebastiano.bravissima.ui.components.SoundbarHero

@Composable
fun RemoteScreen(
    state: SoundbarState,
    deviceName: String,
    onRefresh: () -> Unit,
    onToggleFeature: (SoundbarFeature) -> Unit,
    onSetToggle: (SoundbarFeature, Boolean) -> Unit,
    onSetLevel: (SoundbarFeature, Int) -> Unit,
    onSetChoice: (SoundbarFeature, String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val connected = state.link == LinkPhase.CONNECTED
    val powerOn = state.powerOn
    val muted = state.toggle(SoundbarFeature.MUTE)
    val volume = state.level(SoundbarFeature.VOLUME)
    val controlsEnabled = connected && powerOn != false

    val statusLine = buildString {
        when {
            state.link == LinkPhase.CONNECTING -> append("Connecting…")
            !connected -> append("Offline")
            powerOn == true -> {
                append("On")
                volume?.let { append(" · Volume $it") }
                if (muted == true) append(" · Muted")
            }
            powerOn == false -> append("Standby")
            else -> append("Connected")
        }
    }

    Scaffold(
        containerColor = cs.surface,
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = {
                    Column {
                        Text(deviceName, style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = statusLine,
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh soundbar state")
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
                val heroWidth = if (wide) 250.dp else 230.dp
                if (shortWide) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            HeroButtonsCard(
                                state = state,
                                powerOn = powerOn,
                                muted = muted,
                                onSetToggle = onSetToggle,
                                onToggleFeature = onToggleFeature,
                            )
                            VolumeCard(state, controlsEnabled, onSetLevel)
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            InputCard(state, controlsEnabled, onSetChoice, maxPerRow = 2)
                            OfflineHint(connected)
                        }
                        Column(Modifier.weight(1f)) {
                            CompactQuickTogglesCard(state, controlsEnabled, onSetToggle)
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
                            HeroCard(
                                state = state,
                                powerOn = powerOn,
                                muted = muted,
                                volume = volume,
                                controlsEnabled = controlsEnabled,
                                onSetToggle = onSetToggle,
                                onToggleFeature = onToggleFeature,
                                heroWidth = heroWidth,
                            )
                            VolumeCard(state, controlsEnabled, onSetLevel)
                            InputCard(state, controlsEnabled, onSetChoice)
                        }
                        Column(
                            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())
                                .padding(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            QuickTogglesCard(state, controlsEnabled, onSetToggle)
                            OfflineHint(connected)
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 8.dp).padding(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        HeroCard(
                            state = state,
                            powerOn = powerOn,
                            muted = muted,
                            volume = volume,
                            controlsEnabled = controlsEnabled,
                            onSetToggle = onSetToggle,
                            onToggleFeature = onToggleFeature,
                            heroWidth = heroWidth,
                        )
                        VolumeCard(state, controlsEnabled, onSetLevel)
                        InputCard(state, controlsEnabled, onSetChoice)
                        QuickTogglesCard(state, controlsEnabled, onSetToggle)
                        OfflineHint(connected)
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroButtonsCard(
    state: SoundbarState,
    powerOn: Boolean?,
    muted: Boolean?,
    onSetToggle: (SoundbarFeature, Boolean) -> Unit,
    onToggleFeature: (SoundbarFeature) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val connected = state.link == LinkPhase.CONNECTED
    val controlsEnabled = connected && powerOn != false
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = { onSetToggle(SoundbarFeature.POWER, powerOn != true) },
                enabled = connected && powerOn != null,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
                Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(if (powerOn == true) "Turn off" else "Turn on")
            }
            FilledTonalButton(
                onClick = { onToggleFeature(SoundbarFeature.MUTE) },
                enabled = controlsEnabled && muted != null,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
                Icon(
                    imageVector = if (muted == true) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                    contentDescription = null,
                )
                Spacer(Modifier.width(6.dp))
                Text(if (muted == true) "Unmute" else "Mute")
            }
        }
    }
}

@Composable
private fun CompactQuickTogglesCard(
    state: SoundbarState,
    controlsEnabled: Boolean,
    onSetToggle: (SoundbarFeature, Boolean) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val quickFeatures = listOf(
        SoundbarFeature.NIGHT_MODE,
        SoundbarFeature.SOUND_FIELD,
        SoundbarFeature.SPATIAL_360,
        SoundbarFeature.VOICE_ENHANCER,
    ).filter { state.supports(it) }
    if (quickFeatures.isEmpty()) return
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Quick settings",
                style = MaterialTheme.typography.titleSmall,
                color = cs.onSurface,
            )
            quickFeatures.chunked(2).forEach { rowFeatures ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowFeatures.forEach { feature ->
                        val on = state.toggle(feature) ?: false
                        val shortLabel = when (feature) {
                            SoundbarFeature.NIGHT_MODE -> "Night mode"
                            SoundbarFeature.SOUND_FIELD -> "Sound field"
                            SoundbarFeature.SPATIAL_360 -> "360 SSM"
                            SoundbarFeature.VOICE_ENHANCER -> "Voice enhancer"
                            else -> dev.sebastiano.bravissima.ui.FeatureLabels.label(feature)
                        }
                        Surface(
                            onClick = { onSetToggle(feature, !on) },
                            enabled = controlsEnabled,
                            shape = RoundedCornerShape(16.dp),
                            color = if (on) cs.secondaryContainer else cs.surfaceContainerHigh,
                            contentColor = if (on) cs.onSecondaryContainer else cs.onSurface,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (on) cs.secondary else cs.outlineVariant,
                            ),
                            modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    shortLabel,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 2,
                                )
                                androidx.compose.material3.Switch(
                                    checked = on,
                                    onCheckedChange = null,
                                    enabled = controlsEnabled,
                                )
                            }
                        }
                    }
                    if (rowFeatures.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun HeroCard(
    state: SoundbarState,
    powerOn: Boolean?,
    muted: Boolean?,
    volume: Int?,
    controlsEnabled: Boolean,
    heroWidth: Dp,
    onSetToggle: (SoundbarFeature, Boolean) -> Unit,
    onToggleFeature: (SoundbarFeature) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val connected = state.link == LinkPhase.CONNECTED
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = cs.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SoundbarHero(
                powerOn = powerOn,
                volume = volume,
                muted = muted,
                soundField = state.toggle(SoundbarFeature.SOUND_FIELD),
                modifier = Modifier.widthIn(max = heroWidth).fillMaxWidth(),
            )
            Spacer(Modifier.heightIn(min = 8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = { onSetToggle(SoundbarFeature.POWER, powerOn != true) },
                    enabled = connected && powerOn != null,
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                ) {
                    Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (powerOn == true) "Turn off" else "Turn on")
                }
                FilledTonalButton(
                    onClick = { onToggleFeature(SoundbarFeature.MUTE) },
                    enabled = controlsEnabled && muted != null,
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                ) {
                    Icon(
                        imageVector = if (muted == true) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                        contentDescription = null,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(if (muted == true) "Unmute" else "Mute")
                }
            }
        }
    }
}

@Composable
private fun VolumeCard(
    state: SoundbarState,
    controlsEnabled: Boolean,
    onSetLevel: (SoundbarFeature, Int) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            if (state.supports(SoundbarFeature.VOLUME)) {
                FeatureSlider(
                    feature = SoundbarFeature.VOLUME,
                    state = state,
                    enabled = controlsEnabled,
                    onSet = { onSetLevel(SoundbarFeature.VOLUME, it) },
                )
            } else {
                Text(
                    if (state.link == LinkPhase.CONNECTING) {
                        "Connecting to the soundbar…"
                    } else {
                        "Volume is not available while the soundbar is offline."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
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
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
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
private fun QuickTogglesCard(
    state: SoundbarState,
    controlsEnabled: Boolean,
    onSetToggle: (SoundbarFeature, Boolean) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val quickFeatures = listOf(
        SoundbarFeature.NIGHT_MODE,
        SoundbarFeature.SOUND_FIELD,
        SoundbarFeature.SPATIAL_360,
        SoundbarFeature.VOICE_ENHANCER,
    ).filter { state.supports(it) }
    if (quickFeatures.isEmpty()) return
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                "Quick settings",
                style = MaterialTheme.typography.titleMedium,
                color = cs.onSurface,
                modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 4.dp),
            )
            quickFeatures.forEach { feature ->
                FeatureToggleRow(
                    feature = feature,
                    state = state,
                    enabled = controlsEnabled,
                    onToggle = { on -> onSetToggle(feature, on) },
                )
            }
        }
    }
}

@Composable
private fun OfflineHint(connected: Boolean) {
    if (connected) return
    Text(
        "Waiting for the soundbar to come back. Controls will unlock automatically when it reconnects.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
    )
}
