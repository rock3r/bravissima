package dev.sebastiano.bravissima.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.unit.dp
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
    val connected = state.link == dev.sebastiano.bravissima.protocol.model.LinkPhase.CONNECTED
    val powerOn = state.powerOn
    val muted = state.toggle(SoundbarFeature.MUTE)
    val volume = state.level(SoundbarFeature.VOLUME)
    val controlsEnabled = connected && powerOn != false

    val statusLine = buildString {
        when {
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
    val subtitle = listOfNotNull(
        state.text(SoundbarFeature.MODEL),
        state.text(SoundbarFeature.FIRMWARE),
    ).joinToString(" · ")

    Scaffold(
        containerColor = cs.surface,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(deviceName, style = MaterialTheme.typography.titleLarge)
                        if (subtitle.isNotBlank() || statusLine.isNotBlank()) {
                            Text(
                                text = if (subtitle.isNotBlank()) "$subtitle · $statusLine" else statusLine,
                                style = MaterialTheme.typography.labelMedium,
                                color = cs.onSurfaceVariant,
                            )
                        }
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
        Column(
            modifier = Modifier.fillMaxSize().padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(32.dp),
                color = cs.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        SoundbarHero(
                            powerOn = powerOn,
                            volume = volume,
                            muted = muted,
                            soundField = state.toggle(SoundbarFeature.SOUND_FIELD),
                            modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
                        )
                    }
                    Spacer(Modifier.heightIn(min = 8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Button(
                            onClick = { onSetToggle(SoundbarFeature.POWER, powerOn != true) },
                            enabled = connected && powerOn != null,
                            modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                        ) {
                            Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (powerOn == true) "Turn off" else "Turn on")
                        }
                        FilledTonalButton(
                            onClick = { onToggleFeature(SoundbarFeature.MUTE) },
                            enabled = controlsEnabled && muted != null,
                            modifier = Modifier.weight(1f).heightIn(min = 56.dp),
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

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = cs.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                    if (state.supports(SoundbarFeature.VOLUME)) {
                        FeatureSlider(
                            feature = SoundbarFeature.VOLUME,
                            state = state,
                            enabled = controlsEnabled,
                            onSet = { onSetLevel(SoundbarFeature.VOLUME, it) },
                        )
                    } else {
                        Text(
                            "Volume is not available while the soundbar is offline.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
            }

            if (state.supports(SoundbarFeature.INPUT)) {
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
                            onSelect = { onSetChoice(SoundbarFeature.INPUT, it) },
                        )
                    }
                }
            }

            val quickFeatures = listOf(
                SoundbarFeature.NIGHT_MODE,
                SoundbarFeature.SOUND_FIELD,
                SoundbarFeature.SPATIAL_360,
                SoundbarFeature.VOICE_ENHANCER,
            ).filter { state.supports(it) }
            if (quickFeatures.isNotEmpty()) {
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

            if (!connected) {
                Text(
                    "Waiting for the soundbar to come back. Controls will unlock automatically when it reconnects.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                )
            }
        }
    }
}
