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
import androidx.compose.ui.unit.dp
import dev.sebastiano.bravissima.data.GrpcCatalog
import dev.sebastiano.bravissima.data.GrpcUiState
import dev.sebastiano.bravissima.protocol.grpc.GrpcValue
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.protocol.model.SoundbarState
import dev.sebastiano.bravissima.ui.components.BravissimaSwitch
import dev.sebastiano.bravissima.ui.components.BravissimaTopBar
import dev.sebastiano.bravissima.ui.components.ConnectedChoiceGrid
import dev.sebastiano.bravissima.ui.components.ConnectingHeroCard
import dev.sebastiano.bravissima.ui.components.ConnectingProgressLine
import dev.sebastiano.bravissima.ui.components.ConnectingSkeletonCard
import dev.sebastiano.bravissima.ui.components.FeatureChoiceRow
import dev.sebastiano.bravissima.ui.components.FeatureSlider
import dev.sebastiano.bravissima.ui.components.FeatureToggleRow
import dev.sebastiano.bravissima.ui.components.GrpcSettingsGroupCard
import dev.sebastiano.bravissima.ui.components.PowerActionButton
import dev.sebastiano.bravissima.ui.components.headingSemantics
import dev.sebastiano.bravissima.ui.components.rememberBravissimaTopBarScrollBehavior

@Composable
fun SoundScreen(
    state: SoundbarState,
    deviceName: String,
    grpcState: GrpcUiState,
    onSetGrpcValue: (String, GrpcValue) -> Unit,
    onSetToggle: (SoundbarFeature, Boolean) -> Unit,
    onSetLevel: (SoundbarFeature, Int) -> Unit,
    onSetChoice: (SoundbarFeature, String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val connected = state.link == LinkPhase.CONNECTED
    val powerOn = state.powerOn
    val muted = state.toggle(SoundbarFeature.MUTE)
    val enabled = connected && powerOn != false
    val topBarScroll = rememberBravissimaTopBarScrollBehavior()

    val overriddenTcp: Set<SoundbarFeature> = if (grpcState.connected) buildSet {
        if (grpcState.values.containsKey("sound_setting.sound_effect")) {
            add(SoundbarFeature.SOUND_FIELD)
            add(SoundbarFeature.SPATIAL_360)
            add(SoundbarFeature.VIRTUALIZER)
        }
        if (grpcState.values.containsKey("sound_setting.voice_zoom")) {
            add(SoundbarFeature.VOICE_ZOOM)
            add(SoundbarFeature.VOICE_ZOOM_LEVEL)
        }
        if (grpcState.values.keys.any { it.startsWith("sound_setting.av_sync.") }) {
            add(SoundbarFeature.AV_SYNC)
        }
    } else {
        emptySet()
    }
    val sliders = listOf(
        SoundbarFeature.BASS,
        SoundbarFeature.REAR_VOLUME,
        SoundbarFeature.AV_SYNC,
    ).filter { state.supports(it) && it !in overriddenTcp && it.writable }
    val choices = listOf(
        SoundbarFeature.IMAX_ENHANCED,
        SoundbarFeature.DRC,
        SoundbarFeature.DUAL_MONO,
    ).filter { state.supports(it) && it !in overriddenTcp && it.writable }
    val toggles = listOf(
        SoundbarFeature.SOUND_FIELD,
        SoundbarFeature.VIRTUALIZER,
        SoundbarFeature.NIGHT_MODE,
        SoundbarFeature.VOICE_ENHANCER,
        SoundbarFeature.AUTO_VOLUME,
    ).filter { state.supports(it) && it !in overriddenTcp && it.writable }
    val voiceZoomVisible = state.supports(SoundbarFeature.VOICE_ZOOM_LEVEL) &&
        SoundbarFeature.VOICE_ZOOM_LEVEL !in overriddenTcp
    val voiceZoomToggleVisible = state.supports(SoundbarFeature.VOICE_ZOOM) &&
        SoundbarFeature.VOICE_ZOOM !in overriddenTcp && SoundbarFeature.VOICE_ZOOM.writable
    val processingVisible = toggles.isNotEmpty() || voiceZoomVisible

    val subtitle = when {
        state.link != LinkPhase.CONNECTED -> "$deviceName · Reconnecting…"
        powerOn == false -> "$deviceName · Standby"
        muted == true -> "$deviceName · Muted"
        else -> deviceName
    }

    @Composable
    fun ProcessingContent() {
        toggles.forEach { feature ->
            FeatureToggleRow(feature, state, enabled) { on -> onSetToggle(feature, on) }
            if (feature == SoundbarFeature.VOICE_ENHANCER && voiceZoomVisible) {
                VoiceZoomControl(
                    state = state,
                    enabled = enabled,
                    toggleVisible = voiceZoomToggleVisible,
                    onToggle = { on -> onSetToggle(SoundbarFeature.VOICE_ZOOM, on) },
                    onSet = { onSetLevel(SoundbarFeature.VOICE_ZOOM_LEVEL, it) },
                )
            }
        }
        if (voiceZoomVisible && SoundbarFeature.VOICE_ENHANCER !in toggles) {
            VoiceZoomControl(
                state = state,
                enabled = enabled,
                toggleVisible = voiceZoomToggleVisible,
                onToggle = { on -> onSetToggle(SoundbarFeature.VOICE_ZOOM, on) },
                onSet = { onSetLevel(SoundbarFeature.VOICE_ZOOM_LEVEL, it) },
            )
        }
    }

    @Composable
    fun LevelsContent() {
        sliders.forEach { feature ->
            FeatureSlider(
                feature = feature,
                state = state,
                enabled = enabled,
                unit = dev.sebastiano.bravissima.ui.SoundbarPresentationFormatter.unitFor(feature),
                onSet = { onSetLevel(feature, it) },
            )
        }
    }

    @Composable
    fun ModesContent() {
        choices.forEach { feature ->
            FeatureChoiceRow(feature, state, enabled) { onSetChoice(feature, it) }
        }
    }

    @Composable
    fun AuthenticatedContent() {
        if (grpcState.connected) {
            GrpcSettingsGroupCard(
                "Additional sound",
                GrpcCatalog.settings.filter { it.group == GrpcCatalog.Group.SOUND },
                grpcState.values,
                onSetGrpcValue,
            )
            GrpcSettingsGroupCard(
                "Speakers",
                GrpcCatalog.settings.filter { it.group == GrpcCatalog.Group.SPEAKERS },
                grpcState.values,
                onSetGrpcValue,
            )
            grpcState.error?.let { error ->
                Text(error, style = MaterialTheme.typography.bodySmall, color = cs.error)
            }
        }
    }

    Scaffold(
        containerColor = cs.surface,
        topBar = {
            BravissimaTopBar(
                title = "Sound",
                subtitle = subtitle,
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
        Column(Modifier.fillMaxSize().padding(padding)) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
                BoxWithConstraints(Modifier.widthIn(max = 1120.dp).fillMaxWidth()) {
                    val connectingEmpty = state.link != LinkPhase.CONNECTED && state.features.isEmpty()
                    val scrollModifier = Modifier.nestedScroll(topBarScroll.nestedScrollConnection)
                    if (connectingEmpty) {
                        Column(
                            modifier = Modifier.fillMaxSize().then(scrollModifier)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 8.dp).padding(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            ConnectingHeroCard(
                                title = "Reconnecting to $deviceName",
                                subtitle = "Loading sound controls",
                            )
                            ConnectingSkeletonCard("Sound processing", rows = 3)
                            ConnectingSkeletonCard("Levels", rows = 2)
                        }
                    } else if (maxWidth >= 720.dp) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Column(
                                modifier = Modifier.weight(1f).then(scrollModifier)
                                    .verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                if (state.link != LinkPhase.CONNECTED) ConnectingProgressLine()
                                if (processingVisible) {
                                    GroupCard("Sound processing") { ProcessingContent() }
                                }
                                if (choices.isNotEmpty()) {
                                    GroupCard("Modes") { ModesContent() }
                                }
                                AuthenticatedContent()
                            }
                            Column(
                                modifier = Modifier.weight(1f).then(scrollModifier)
                                    .verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                if (sliders.isNotEmpty()) {
                                    GroupCard("Levels") { LevelsContent() }
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxSize().then(scrollModifier)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 8.dp).padding(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            if (state.link != LinkPhase.CONNECTED) ConnectingProgressLine()
                            if (processingVisible) {
                                GroupCard("Sound processing") { ProcessingContent() }
                            }
                            if (sliders.isNotEmpty()) {
                                GroupCard("Levels") { LevelsContent() }
                            }
                            if (choices.isNotEmpty()) {
                                GroupCard("Modes") { ModesContent() }
                            }
                            AuthenticatedContent()
                            if (!processingVisible && sliders.isEmpty() && choices.isEmpty() && !grpcState.connected) {
                                Text(
                                    "Sound settings are not available right now. Check the connection to the soundbar.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = cs.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceZoomControl(
    state: SoundbarState,
    enabled: Boolean,
    toggleVisible: Boolean,
    onToggle: (Boolean) -> Unit,
    onSet: (Int) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val current = state.level(SoundbarFeature.VOICE_ZOOM_LEVEL) ?: 0
    val toggleOn = state.toggle(SoundbarFeature.VOICE_ZOOM) ?: false
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Voice zoom",
                style = MaterialTheme.typography.bodyLarge,
                color = cs.onSurface.copy(alpha = if (enabled) 1f else 0.55f),
                modifier = Modifier.weight(1f),
            )
            if (toggleVisible) {
                BravissimaSwitch(
                    checked = toggleOn,
                    enabled = enabled,
                    onCheckedChange = onToggle,
                    modifier = Modifier.padding(end = 4.dp),
                )
            }
        }
        ConnectedChoiceGrid(
            labels = listOf("0", "1", "2"),
            selectedIndex = current.coerceIn(0, 2),
            enabled = enabled,
            groupLabel = "Voice zoom",
            onSelectIndex = onSet,
        )
    }
}

@Composable
internal fun GroupCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (title.isNotBlank()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 6.dp).headingSemantics(),
                )
            }
            content()
        }
    }
}
