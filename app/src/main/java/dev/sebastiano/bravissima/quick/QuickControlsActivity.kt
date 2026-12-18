package dev.sebastiano.bravissima.quick

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.sebastiano.bravissima.BravissimaViewModel
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.ui.components.FeatureChoiceRow
import dev.sebastiano.bravissima.ui.components.FeatureSlider
import dev.sebastiano.bravissima.ui.components.FeatureToggleRow
import dev.sebastiano.bravissima.ui.theme.BravissimaTheme

/** Compact dialog-style popup opened from the Soundbar Quick Settings tile. */
class QuickControlsActivity : ComponentActivity() {
    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
        if (event.keyCode == android.view.KeyEvent.KEYCODE_ESCAPE && event.action == android.view.KeyEvent.ACTION_UP) {
            finish()
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BravissimaTheme {
                val vm: BravissimaViewModel = viewModel()
                QuickControlsPopup(vm, onDismiss = ::finish)
            }
        }
    }
}

@Composable
private fun QuickControlsPopup(vm: BravissimaViewModel, onDismiss: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val stored by vm.storedDevice.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val cs = MaterialTheme.colorScheme
    val connected = state.link == LinkPhase.CONNECTED
    val controlsEnabled = connected && state.powerOn != false
    val powerOn = state.powerOn
    val muted = state.toggle(SoundbarFeature.MUTE)
    val title = state.text(SoundbarFeature.DEVICE_NAME)?.takeIf { it.isNotBlank() }
        ?: stored?.displayName ?: "Soundbar"
    val statusLine = when {
        busy || state.link == LinkPhase.CONNECTING -> "Connecting…"
        !connected -> state.lastError ?: "Offline"
        powerOn == true -> {
            val volume = state.level(SoundbarFeature.VOLUME)
            buildString {
                append("On")
                volume?.let { append(" · Volume $it") }
                if (muted == true) append(" · Muted")
            }
        }
        powerOn == false -> "Standby"
        else -> "Connected"
    }

    Box(
        modifier = Modifier.fillMaxSize()
            .background(cs.scrim.copy(alpha = 0.35f))
            .safeDrawingPadding()
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Separate scrim layer behind the card: keeps tap-to-dismiss focusable with ripple/focus
        // feedback while taps on the card never reach it.
        Box(
            modifier = Modifier.fillMaxSize().clickable(onClick = onDismiss),
        )
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = cs.surfaceContainerHigh,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleLarge, color = cs.onSurface)
                        Text(statusLine, style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close quick controls")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = { vm.setToggle(SoundbarFeature.POWER, powerOn != true) },
                        enabled = connected && powerOn != null,
                        modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                    ) {
                        Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (powerOn == true) "Turn off" else "Turn on")
                    }
                    FilledTonalButton(
                        onClick = { vm.toggle(SoundbarFeature.MUTE) },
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
                if (state.supports(SoundbarFeature.VOLUME)) {
                    FeatureSlider(
                        feature = SoundbarFeature.VOLUME,
                        state = state,
                        enabled = controlsEnabled,
                        onSet = { vm.setLevel(SoundbarFeature.VOLUME, it) },
                    )
                }
                if (state.supports(SoundbarFeature.INPUT)) {
                    FeatureChoiceRow(
                        feature = SoundbarFeature.INPUT,
                        state = state,
                        enabled = controlsEnabled,
                        onSelect = { vm.setChoice(SoundbarFeature.INPUT, it) },
                    )
                }
                listOf(
                    SoundbarFeature.NIGHT_MODE,
                    SoundbarFeature.SOUND_FIELD,
                    SoundbarFeature.SPATIAL_360,
                ).filter { state.supports(it) }.forEach { feature ->
                    FeatureToggleRow(
                        feature = feature,
                        state = state,
                        enabled = controlsEnabled,
                        onToggle = { on -> vm.setToggle(feature, on) },
                    )
                }
            }
        }
    }
}
