package dev.sebastiano.bravissima.quick

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.sebastiano.bravissima.BravissimaApplication
import dev.sebastiano.bravissima.BravissimaViewModel
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.ui.components.FeatureChoiceRow
import dev.sebastiano.bravissima.ui.components.FeatureSlider
import dev.sebastiano.bravissima.ui.components.FeatureToggleRow
import dev.sebastiano.bravissima.ui.components.StateChangeAnnouncer
import dev.sebastiano.bravissima.ui.theme.BravissimaTheme
import kotlinx.coroutines.launch

/** Quick Settings popup opened from the Soundbar tile; uses a swipeable M3 bottom sheet. */
class QuickControlsActivity : ComponentActivity() {
    private val vm: BravissimaViewModel by viewModels()
    private var onEscape: (() -> Unit)? = null

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val step = VolumeKeyStepper.stepForKeyEvent(event, vm.state.value)
        if (step != null) {
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                vm.setLevel(SoundbarFeature.VOLUME, step)
            }
            return true
        }
        if (event.keyCode == KeyEvent.KEYCODE_ESCAPE && event.action == KeyEvent.ACTION_DOWN) {
            onEscape?.invoke() ?: finish()
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val store = (application as BravissimaApplication).container.deviceStore
        setContent {
            val dynamicColor by store.dynamicColor.collectAsStateWithLifecycle(initialValue = true)
            BravissimaTheme(dynamicColor = dynamicColor) {
                QuickControlsSheet(
                    vm = vm,
                    onDismiss = ::finish,
                    registerEscape = { handler -> onEscape = handler },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickControlsSheet(
    vm: BravissimaViewModel,
    onDismiss: () -> Unit,
    registerEscape: ((() -> Unit)?) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    fun hideThenDismiss() {
        scope.launch {
            sheetState.hide()
            onDismiss()
        }
    }
    DisposableEffect(sheetState) {
        registerEscape { hideThenDismiss() }
        onDispose { registerEscape(null) }
    }
    LaunchedEffect(Unit) {
        // Wait for the Material sheet dialog window to take focus before requesting it.
        kotlinx.coroutines.delay(300)
        runCatching { focusRequester.requestFocus() }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Box(
            modifier = Modifier
                .focusRequester(focusRequester)
                .focusable()
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                        hideThenDismiss()
                        true
                    } else if (event.key == Key.VolumeUp || event.key == Key.VolumeDown) {
                        if (event.type == KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount == 0) {
                            VolumeKeyStepper.targetLevel(event.nativeKeyEvent.keyCode, vm.state.value)?.let { target ->
                                vm.setLevel(SoundbarFeature.VOLUME, target)
                            }
                        }
                        true
                    } else {
                        false
                    }
                },
        ) {
            QuickControlsContent(vm, onDismiss = { hideThenDismiss() })
        }
    }
}

@Composable
private fun QuickControlsContent(vm: BravissimaViewModel, onDismiss: () -> Unit) {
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

    StateChangeAnnouncer(state)

    Column(
        modifier = Modifier.fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 20.dp),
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
                maxPerRow = 2,
                onSelect = { vm.setChoice(SoundbarFeature.INPUT, it) },
            )
        }
        listOf(
            SoundbarFeature.NIGHT_MODE,
            SoundbarFeature.SOUND_FIELD,
            SoundbarFeature.SPATIAL_360,
            SoundbarFeature.VOICE_ENHANCER,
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
