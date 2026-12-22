package dev.sebastiano.bravissima.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.sebastiano.bravissima.data.GrpcCatalog
import dev.sebastiano.bravissima.data.GrpcUiState
import dev.sebastiano.bravissima.protocol.grpc.GrpcValue
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.protocol.model.SoundbarState
import dev.sebastiano.bravissima.ui.components.FeatureChoiceRow
import dev.sebastiano.bravissima.ui.components.BravissimaTopBar
import dev.sebastiano.bravissima.ui.components.ConnectingHeroCard
import dev.sebastiano.bravissima.ui.components.ConnectingProgressLine
import dev.sebastiano.bravissima.ui.components.ConnectingSkeletonCard
import dev.sebastiano.bravissima.ui.components.ConnectedChoiceGrid
import dev.sebastiano.bravissima.ui.components.ContextStrip
import dev.sebastiano.bravissima.ui.components.FeatureSlider
import dev.sebastiano.bravissima.ui.components.FeatureToggleRow
import dev.sebastiano.bravissima.ui.components.GrpcSettingsGroupCard
import androidx.compose.foundation.BorderStroke
import dev.sebastiano.bravissima.ui.soundbarStatusLine
import dev.sebastiano.bravissima.ui.components.OrbStyle
import dev.sebastiano.bravissima.ui.components.SoundFieldOrb

@Composable
fun SoundScreen(
    state: SoundbarState,
    deviceName: String,
    grpcState: GrpcUiState,
    onSetGrpcValue: (String, GrpcValue) -> Unit,
    onRefresh: () -> Unit,
    onSetToggle: (SoundbarFeature, Boolean) -> Unit,
    onSetLevel: (SoundbarFeature, Int) -> Unit,
    onSetChoice: (SoundbarFeature, String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val connected = state.link == LinkPhase.CONNECTED
    val enabled = connected && state.powerOn != false
    // Child control gating: Voice Zoom level only applies while Voice Zoom is on.
    val sliderEnabled: (SoundbarFeature) -> Boolean = { feature ->
        if (feature == SoundbarFeature.VOICE_ZOOM_LEVEL) {
            enabled && state.toggle(SoundbarFeature.VOICE_ZOOM) != false
        } else {
            enabled
        }
    }

    // When Sony-account controls are connected, prefer their richer equivalents and hide the
    // overlapping accountless split (sound field/360/virtualizer, Voice Zoom, A/V sync) so the
    // same feature is never presented as two competing controls.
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
        SoundbarFeature.VOICE_ZOOM,
        SoundbarFeature.AUTO_VOLUME,
    ).filter { state.supports(it) && it !in overriddenTcp && it.writable }

    Scaffold(
        containerColor = cs.surface,
        topBar = {
            BravissimaTopBar(
                title = "Sound",
                subtitle = if (connected && state.powerOn != false) {
                    deviceName
                } else {
                    "$deviceName · ${soundbarStatusLine(state)}"
                },
                onRefresh = onRefresh,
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
                if (connectingEmpty) {
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 8.dp).padding(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ConnectingHeroCard(
                            title = if (state.link == LinkPhase.CONNECTING) "Connecting to $deviceName" else "Reconnecting to $deviceName",
                            subtitle = if (state.link == LinkPhase.CONNECTING) "Loading sound controls" else "Trying to reach your soundbar",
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
                            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())
                                .padding(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            if (state.link != LinkPhase.CONNECTED) ConnectingProgressLine()
                            if (toggles.isNotEmpty()) {
                                GroupCard("Sound processing") {
                                    toggles.forEach { feature ->
                                        FeatureToggleRow(feature, state, enabled) { on -> onSetToggle(feature, on) }
                                    }
                                }
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())
                                .padding(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            if (sliders.isNotEmpty() || (state.supports(SoundbarFeature.VOICE_ZOOM_LEVEL) && SoundbarFeature.VOICE_ZOOM_LEVEL !in overriddenTcp)) {
                                GroupCard("Levels") {
                                    sliders.forEach { feature ->
                                        FeatureSlider(
                                            feature = feature,
                                            state = state,
                                            enabled = sliderEnabled(feature),
                                            unit = dev.sebastiano.bravissima.ui.SoundbarPresentationFormatter.unitFor(feature),
                                            onSet = { onSetLevel(feature, it) },
                                        )
                                    }
                                    if (state.supports(SoundbarFeature.VOICE_ZOOM_LEVEL) && SoundbarFeature.VOICE_ZOOM_LEVEL !in overriddenTcp) {
                                        VoiceZoomLevelRow(state, sliderEnabled(SoundbarFeature.VOICE_ZOOM_LEVEL)) {
                                            onSetLevel(SoundbarFeature.VOICE_ZOOM_LEVEL, it)
                                        }
                                    }
                                }
                            }
                            if (choices.isNotEmpty()) {
                                GroupCard("Modes") {
                                    choices.forEach { feature ->
                                        FeatureChoiceRow(feature, state, enabled) { onSetChoice(feature, it) }
                                    }
                                }
                            }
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
                                    Text(error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 8.dp).padding(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        if (state.link != LinkPhase.CONNECTED) ConnectingProgressLine()
                        if (toggles.isNotEmpty()) {
                            GroupCard("Sound processing") {
                                toggles.forEach { feature ->
                                    FeatureToggleRow(feature, state, enabled) { on -> onSetToggle(feature, on) }
                                }
                            }
                        }
                        if (sliders.isNotEmpty() || (state.supports(SoundbarFeature.VOICE_ZOOM_LEVEL) && SoundbarFeature.VOICE_ZOOM_LEVEL !in overriddenTcp)) {
                            GroupCard("Levels") {
                                sliders.forEach { feature ->
                                    FeatureSlider(
                                        feature = feature,
                                        state = state,
                                        enabled = sliderEnabled(feature),
                                        unit = dev.sebastiano.bravissima.ui.SoundbarPresentationFormatter.unitFor(feature),
                                        onSet = { onSetLevel(feature, it) },
                                    )
                                }
                                if (state.supports(SoundbarFeature.VOICE_ZOOM_LEVEL) && SoundbarFeature.VOICE_ZOOM_LEVEL !in overriddenTcp) {
                                    VoiceZoomLevelRow(state, sliderEnabled(SoundbarFeature.VOICE_ZOOM_LEVEL)) {
                                        onSetLevel(SoundbarFeature.VOICE_ZOOM_LEVEL, it)
                                    }
                                }
                            }
                        }
                        if (choices.isNotEmpty()) {
                            GroupCard("Modes") {
                                choices.forEach { feature ->
                                    FeatureChoiceRow(feature, state, enabled) { onSetChoice(feature, it) }
                                }
                            }
                        }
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
                                Text(error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                        }
                        if (toggles.isEmpty() && sliders.isEmpty() && choices.isEmpty() && !(state.supports(SoundbarFeature.VOICE_ZOOM_LEVEL) && SoundbarFeature.VOICE_ZOOM_LEVEL !in overriddenTcp) && !grpcState.connected) {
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
private fun VoiceZoomLevelRow(
    state: SoundbarState,
    enabled: Boolean,
    onSet: (Int) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val current = state.level(SoundbarFeature.VOICE_ZOOM_LEVEL) ?: 0
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(
            "Voice Zoom level",
            style = MaterialTheme.typography.bodyLarge,
            color = cs.onSurface.copy(alpha = if (enabled) 1f else 0.55f),
        )
        Spacer(Modifier.height(8.dp))
        ConnectedChoiceGrid(
            labels = listOf("0", "1", "2"),
            selectedIndex = current.coerceIn(0, 2),
            enabled = enabled,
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
        Column(Modifier.padding(16.dp)) {
            if (title.isNotBlank()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
                )
            }
            content()
        }
    }
}
