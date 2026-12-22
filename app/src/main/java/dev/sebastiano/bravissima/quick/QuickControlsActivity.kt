package dev.sebastiano.bravissima.quick

import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import dev.sebastiano.bravissima.MainActivity
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.ui.components.ConnectingHeroCard
import dev.sebastiano.bravissima.ui.components.FeatureChoiceRow
import dev.sebastiano.bravissima.ui.components.FeatureSlider
import dev.sebastiano.bravissima.ui.components.QuickToggleGrid
import dev.sebastiano.bravissima.ui.components.StateChangeAnnouncer
import dev.sebastiano.bravissima.ui.soundbarStatusLine
import dev.sebastiano.bravissima.ui.theme.BravissimaTheme
import kotlinx.coroutines.launch

/** Quick Settings popup opened from the Soundbar tile; a compact swipeable M3 bottom sheet. */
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
        // The sheet always sits over a dark scrim, so status/navigation icons must be light.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        val store = (application as BravissimaApplication).container.deviceStore
        setContent {
            val dynamicColor by store.dynamicColor.collectAsStateWithLifecycle(initialValue = true)
            BravissimaTheme(dynamicColor = dynamicColor, lightStatusBarIconsOverride = false) {
                QuickControlsSheet(
                    vm = vm,
                    onDismiss = ::finish,
                    onOpenSound = {
                        startActivity(
                            Intent(this, MainActivity::class.java).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                putExtra(MainActivity.EXTRA_ROUTE, "sound")
                            },
                        )
                        finish()
                    },
                    onOpenSetup = {
                        startActivity(
                            Intent(this, MainActivity::class.java).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                            },
                        )
                        finish()
                    },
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
    onOpenSound: () -> Unit,
    onOpenSetup: () -> Unit,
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
        kotlinx.coroutines.delay(300)
        runCatching { focusRequester.requestFocus() }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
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
            QuickControlsContent(
                vm,
                onDismiss = { hideThenDismiss() },
                onOpenSound = onOpenSound,
                onOpenSetup = onOpenSetup,
            )
        }
    }
}

@Composable
private fun QuickControlsContent(
    vm: BravissimaViewModel,
    onDismiss: () -> Unit,
    onOpenSound: () -> Unit,
    onOpenSetup: () -> Unit,
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val stored by vm.storedDevice.collectAsStateWithLifecycle()
    val cs = MaterialTheme.colorScheme
    val connected = state.link == LinkPhase.CONNECTED
    val controlsEnabled = connected && state.powerOn != false
    val powerOn = state.powerOn
    val muted = state.toggle(SoundbarFeature.MUTE)
    val title = state.text(SoundbarFeature.DEVICE_NAME)?.takeIf { it.isNotBlank() }
        ?: stored?.displayName ?: "Soundbar"
    val statusLine = when {
        state.link == LinkPhase.CONNECTING -> "Connecting…"
        state.link != LinkPhase.CONNECTED -> "Reconnecting…"
        state.powerOn == false -> "Standby"
        else -> "Connected"
    }

    StateChangeAnnouncer(state)

    if (stored == null) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Bravissima", style = MaterialTheme.typography.titleLarge, color = cs.onSurface)
            Text("No soundbar set up yet.", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
            Button(onClick = onOpenSetup, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Text("Set up a soundbar")
            }
        }
        return
    }

    Column(
        modifier = Modifier.fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (state.link != LinkPhase.CONNECTED && state.features.isEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleLarge, color = cs.onSurface, maxLines = 2)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close quick controls")
                }
            }
            ConnectingHeroCard(
                title = if (state.link == LinkPhase.CONNECTING) "Connecting to $title" else "Reconnecting to $title",
                subtitle = if (state.link == LinkPhase.CONNECTING) "Setting up your local connection" else "Trying to reach your soundbar",
            )
            return@Column
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = cs.onSurface, maxLines = 2)
                Text(statusLine, style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
            }
            if (powerOn != null && state.supports(SoundbarFeature.POWER)) {
                FilledTonalButton(
                    onClick = { vm.setToggle(SoundbarFeature.POWER, powerOn != true) },
                    enabled = connected,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (powerOn == true) "Turn off" else "Turn on")
                }
                Spacer(Modifier.width(4.dp))
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, contentDescription = "Close quick controls")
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
                            onClick = { vm.toggle(SoundbarFeature.MUTE) },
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
                onSet = { vm.setLevel(SoundbarFeature.VOLUME, it) },
            )
        }
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = cs.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                if (state.supports(SoundbarFeature.INPUT)) {
                    FeatureChoiceRow(
                        feature = SoundbarFeature.INPUT,
                        state = state,
                        enabled = controlsEnabled,
                        onSelect = { vm.setChoice(SoundbarFeature.INPUT, it) },
                    )
                }
            }
        }
        QuickToggleGrid(
            features = listOf(
                SoundbarFeature.NIGHT_MODE,
                SoundbarFeature.SOUND_FIELD,
                SoundbarFeature.VOICE_ENHANCER,
            ),
            state = state,
            enabled = controlsEnabled,
            onSetToggle = { feature, on -> vm.setToggle(feature, on) },
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onOpenSound, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("More sound settings")
                Spacer(Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }
}
