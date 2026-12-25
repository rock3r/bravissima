package dev.sebastiano.bravissima.quick

import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.sebastiano.bravissima.BravissimaApplication
import dev.sebastiano.bravissima.BravissimaViewModel
import dev.sebastiano.bravissima.MainActivity
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.ui.components.BravissimaTopBar
import dev.sebastiano.bravissima.ui.components.ConnectingProgressRule
import dev.sebastiano.bravissima.ui.components.SkeletonChoiceRow
import dev.sebastiano.bravissima.ui.components.SkeletonKey
import dev.sebastiano.bravissima.ui.components.SkeletonSliderRow
import dev.sebastiano.bravissima.ui.components.ConsoleArrow
import dev.sebastiano.bravissima.ui.components.ConsoleActionKey
import dev.sebastiano.bravissima.ui.components.ConsoleKey
import dev.sebastiano.bravissima.ui.components.ConsolePanel
import dev.sebastiano.bravissima.ui.components.SignalSectionLabel
import dev.sebastiano.bravissima.ui.components.SignalText
import dev.sebastiano.bravissima.ui.components.signalColors
import dev.sebastiano.bravissima.ui.FeatureLabels
import dev.sebastiano.bravissima.ui.components.FeatureChoiceRow
import dev.sebastiano.bravissima.ui.components.FeatureSlider
import dev.sebastiano.bravissima.ui.components.FeatureToggleRow
import dev.sebastiano.bravissima.ui.components.MuteToggle
import dev.sebastiano.bravissima.ui.components.PowerActionButton
import dev.sebastiano.bravissima.ui.components.StateChangeAnnouncer
import dev.sebastiano.bravissima.ui.components.bravissimaFocusRing
import dev.sebastiano.bravissima.ui.components.headingSemantics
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
        enableEdgeToEdge()
        val store = (application as BravissimaApplication).container.deviceStore
        setContent {
            val dynamicColor by store.dynamicColor.collectAsStateWithLifecycle(initialValue = false)
            BravissimaTheme(dynamicColor = dynamicColor) {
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
        shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
        containerColor = signalColors(vm.state.value).panel,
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
    val pendingInput by vm.pendingInput.collectAsStateWithLifecycle()
    val cs = MaterialTheme.colorScheme
    val pal = signalColors(state)
    val connected = state.link == LinkPhase.CONNECTED
    val powerOn = state.powerOn
    val muted = state.toggle(SoundbarFeature.MUTE)
    val unreachable = stored != null && state.link == LinkPhase.DISCONNECTED && state.lastError != null
    val reconnecting = state.link == LinkPhase.CONNECTING || (stored != null && state.link == LinkPhase.DISCONNECTED && state.lastError == null)
    val controlsEnabled = connected && powerOn != false && !unreachable && !reconnecting
    val title = state.text(SoundbarFeature.DEVICE_NAME)?.takeIf { it.isNotBlank() }
        ?: stored?.displayName ?: "Soundbar"
    val statusLine = when {
        unreachable -> "Unreachable"
        state.link != LinkPhase.CONNECTED -> "Reconnecting…"
        powerOn == false -> "Standby"
        muted == true -> "Muted"
        else -> ""
    }

    StateChangeAnnouncer(state)

    if (stored == null) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SignalText("BRAVISSIMA", pal.sub, 11.sp, FontWeight.Bold, mono = true, letterSpacing = 1.6.sp)
            SignalText("No soundbar set up yet.", pal.ink, 20.sp, FontWeight.Bold, maxLines = 2)
            ConsoleKey(
                label = "SET UP A SOUNDBAR",
                sublabel = "LOCAL NETWORK",
                active = true,
                enabled = true,
                colors = pal,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                semanticLabel = "Set up a soundbar",
                onClick = onOpenSetup,
            )
        }
        return
    }

    Column(
        modifier = Modifier.fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp)
            .semantics {
                customActions = listOf(
                    CustomAccessibilityAction("Dismiss quick controls") {
                        onDismiss()
                        true
                    },
                )
            },
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                SignalText(title, pal.ink, 21.sp, FontWeight.Bold, maxLines = 2)
                SignalText(
                    statusLine.ifEmpty { " " }.uppercase(),
                    if (pal.standby || statusLine == "Muted") pal.accent else pal.sub,
                    11.sp,
                    FontWeight.Bold,
                    mono = true,
                    letterSpacing = 1.1.sp,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.width(8.dp))
            if (unreachable) {
                RetrySlotButton(onClick = { vm.retry() })
            } else {
                PowerActionButton(
                    powerOn = powerOn,
                    enabled = connected && powerOn != null && !reconnecting,
                    colors = pal,
                    onClick = { vm.setToggle(SoundbarFeature.POWER, powerOn != true) },
                )
            }
        }
        if (unreachable) {
            // Only the device name, Unreachable and Retry remain while unreachable.
            return@Column
        }
        if (!connected && state.features.isEmpty()) {
            ConnectingProgressRule()
            SkeletonSliderRow("Volume", pal)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SignalSectionLabel("INPUT", pal)
                SkeletonChoiceRow("Input", pal)
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SignalSectionLabel("SOUND SHORTCUTS", pal)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("NIGHT", "SOUND FIELD", "VOICE").forEach { label ->
                        SkeletonKey(label, pal, Modifier.weight(1f), sublabel = "—")
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SignalText("More sound settings", pal.sub.copy(alpha = 0.6f), 15.sp, FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                ConsoleArrow(pal.sub.copy(alpha = 0.5f))
            }
            return@Column
        }
        if (state.supports(SoundbarFeature.VOLUME)) {
            FeatureSlider(
                feature = SoundbarFeature.VOLUME,
                state = state,
                enabled = controlsEnabled,
                prominent = true,
                muted = muted == true,
                headerAction = if (state.supports(SoundbarFeature.MUTE) && muted != null) {
                    {
                        MuteToggle(
                            muted = muted,
                            enabled = controlsEnabled,
                            onToggle = { vm.setToggle(SoundbarFeature.MUTE, it) },
                        )
                    }
                } else {
                    null
                },
                onSet = { vm.setLevel(SoundbarFeature.VOLUME, it) },
            )
        }
        if (state.supports(SoundbarFeature.INPUT)) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SignalSectionLabel("INPUT", pal)
                FeatureChoiceRow(
                    feature = SoundbarFeature.INPUT,
                    state = state,
                    enabled = connected && pendingInput == null,
                    showLabel = false,
                    pendingValue = pendingInput,
                    tonalSelection = powerOn == false,
                    onSelect = { vm.setChoice(SoundbarFeature.INPUT, it) },
                )
            }
        }
        val shortcuts = listOf(
            SoundbarFeature.NIGHT_MODE,
            SoundbarFeature.SOUND_FIELD,
            SoundbarFeature.VOICE_ENHANCER,
        ).filter { state.supports(it) }
        if (shortcuts.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SignalSectionLabel("SOUND SHORTCUTS", pal)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    shortcuts.forEach { feature ->
                        val on = state.toggle(feature) == true
                        ConsoleKey(
                            label = when (feature) {
                                SoundbarFeature.NIGHT_MODE -> "NIGHT"
                                SoundbarFeature.SOUND_FIELD -> "SOUND FIELD"
                                else -> "VOICE"
                            },
                            sublabel = if (on) "ON" else "OFF",
                            active = on,
                            enabled = controlsEnabled,
                            colors = pal,
                            modifier = Modifier.weight(1f),
                            semanticLabel = FeatureLabels.label(feature),
                        ) { vm.setToggle(feature, !on) }
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .clip(RoundedCornerShape(6.dp))
                .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onOpenSound)
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SignalText("More sound settings", pal.ink, 15.sp, FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            ConsoleArrow(pal.ink)
        }
    }
}

@Composable
private fun RetrySlotButton(onClick: () -> Unit) {
    val pal = signalColors(dev.sebastiano.bravissima.protocol.model.SoundbarState())
    ConsoleKey(
        label = "Retry",
        sublabel = "RECONNECT",
        active = true,
        enabled = true,
        colors = pal,
        modifier = Modifier.width(104.dp),
        semanticLabel = "Retry connection",
        onClick = onClick,
    )
}
