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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import dev.sebastiano.bravissima.ui.FeatureLabels
import dev.sebastiano.bravissima.ui.components.BravissimaTopBar
import dev.sebastiano.bravissima.ui.components.ConnectedChoiceGrid
import dev.sebastiano.bravissima.ui.components.ConnectingHeroCard
import dev.sebastiano.bravissima.ui.components.ConnectingProgressLine
import dev.sebastiano.bravissima.ui.components.ConnectingSkeletonCard
import dev.sebastiano.bravissima.ui.components.DisclosureCard
import dev.sebastiano.bravissima.ui.components.FeatureChoiceRow
import dev.sebastiano.bravissima.ui.components.FeatureSlider
import dev.sebastiano.bravissima.ui.components.FeatureToggleRow
import dev.sebastiano.bravissima.ui.components.GrpcSettingsGroupCard
import dev.sebastiano.bravissima.ui.components.LocalBottomContentInset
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
    onSetVoiceZoom: (Int?) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val connected = state.link == LinkPhase.CONNECTED
    val powerOn = state.powerOn
    val muted = state.toggle(SoundbarFeature.MUTE)
    val enabled = connected && powerOn != false
    val topBarScroll = rememberBravissimaTopBarScrollBehavior()
    val bottomInset = LocalBottomContentInset.current
    var advancedOpen by rememberSaveable { mutableStateOf(false) }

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
    val voiceZoomVisible = state.supports(SoundbarFeature.VOICE_ZOOM) &&
        state.supports(SoundbarFeature.VOICE_ZOOM_LEVEL) &&
        SoundbarFeature.VOICE_ZOOM_LEVEL !in overriddenTcp &&
        SoundbarFeature.VOICE_ZOOM !in overriddenTcp
    val processingToggles = buildList {
        add(SoundbarFeature.SOUND_FIELD)
        add(SoundbarFeature.VIRTUALIZER)
        add(SoundbarFeature.VOICE_ENHANCER)
        if (!voiceZoomVisible) add(SoundbarFeature.VOICE_ZOOM)
        add(SoundbarFeature.NIGHT_MODE)
        add(SoundbarFeature.AUTO_VOLUME)
    }.filter { state.supports(it) && it !in overriddenTcp && it.writable }
    val processingVisible = processingToggles.isNotEmpty() || voiceZoomVisible

    val summary = buildList {
        state.choice(SoundbarFeature.IMAX_ENHANCED)
            ?.takeIf { it != "auto" }
            ?.let { add("${FeatureLabels.label(SoundbarFeature.IMAX_ENHANCED)}: ${FeatureLabels.choice(SoundbarFeature.IMAX_ENHANCED, it)}") }
        state.choice(SoundbarFeature.DRC)
            ?.takeIf { it != "auto" }
            ?.let { add("${FeatureLabels.label(SoundbarFeature.DRC)}: ${FeatureLabels.choice(SoundbarFeature.DRC, it)}") }
        state.choice(SoundbarFeature.DUAL_MONO)
            ?.takeIf { it != "main" }
            ?.let { add("${FeatureLabels.label(SoundbarFeature.DUAL_MONO)}: ${FeatureLabels.choice(SoundbarFeature.DUAL_MONO, it)}") }
    }.joinToString(" · ")

    val subtitle = when {
        state.link != LinkPhase.CONNECTED -> "$deviceName · Reconnecting…"
        powerOn == false -> "$deviceName · Standby"
        muted == true -> "$deviceName · Muted"
        else -> deviceName
    }

    @Composable
    fun ProcessingContent() {
        var voiceZoomDone = false
        processingToggles.forEach { feature ->
            FeatureToggleRow(feature, state, enabled) { on -> onSetToggle(feature, on) }
            if (feature == SoundbarFeature.VOICE_ENHANCER && voiceZoomVisible) {
                voiceZoomDone = true
                VoiceZoomControl(state, enabled, onSetVoiceZoom)
            }
        }
        if (voiceZoomVisible && !voiceZoomDone) {
            VoiceZoomControl(state, enabled, onSetVoiceZoom)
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
    fun AdvancedContent() {
        Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
            choices.forEach { feature ->
                FeatureChoiceRow(feature, state, enabled) { onSetChoice(feature, it) }
            }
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
        Box(
            modifier = Modifier.fillMaxSize().padding(top = padding.calculateTopPadding()),
            contentAlignment = Alignment.TopCenter,
        ) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val connectingEmpty = state.link != LinkPhase.CONNECTED && state.features.isEmpty()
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
                            subtitle = "Loading sound controls",
                        )
                        ConnectingSkeletonCard("Levels", rows = 2)
                        ConnectingSkeletonCard("Sound processing", rows = 3)
                    }
                } else if (maxWidth >= 720.dp) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).then(scrollModifier)
                                .verticalScroll(rememberScrollState()).padding(bottom = contentBottom),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            if (state.link != LinkPhase.CONNECTED) ConnectingProgressLine()
                            if (sliders.isNotEmpty()) {
                                GroupCard("Levels") { LevelsContent() }
                            }
                            if (choices.isNotEmpty()) {
                                DisclosureCard(
                                    title = "Advanced",
                                    expanded = advancedOpen,
                                    summary = summary.takeIf { it.isNotBlank() },
                                    onToggle = { advancedOpen = !advancedOpen },
                                ) { AdvancedContent() }
                            }
                            AuthenticatedContent()
                        }
                        Column(
                            modifier = Modifier.weight(1f).then(scrollModifier)
                                .verticalScroll(rememberScrollState()).padding(bottom = contentBottom),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            if (processingVisible) {
                                GroupCard("Sound processing") { ProcessingContent() }
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize().then(scrollModifier)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 8.dp).padding(bottom = contentBottom),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        if (state.link != LinkPhase.CONNECTED) ConnectingProgressLine()
                        if (sliders.isNotEmpty()) {
                            GroupCard("Levels") { LevelsContent() }
                        }
                        if (processingVisible) {
                            GroupCard("Sound processing") { ProcessingContent() }
                        }
                        if (choices.isNotEmpty()) {
                            DisclosureCard(
                                title = "Advanced",
                                expanded = advancedOpen,
                                summary = summary.takeIf { it.isNotBlank() },
                                onToggle = { advancedOpen = !advancedOpen },
                            ) { AdvancedContent() }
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

@Composable
private fun VoiceZoomControl(
    state: SoundbarState,
    enabled: Boolean,
    onSet: (Int?) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val on = state.toggle(SoundbarFeature.VOICE_ZOOM) == true
    val level = (state.level(SoundbarFeature.VOICE_ZOOM_LEVEL) ?: 0).coerceIn(0, 2)
    val selectedIndex = if (on) 1 + level else 0
    val options = listOf<Int?>(null, 0, 1, 2)
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(
            "Voice zoom",
            style = MaterialTheme.typography.bodyLarge,
            color = cs.onSurface.copy(alpha = if (enabled) 1f else 0.55f),
        )
        Spacer(Modifier.height(8.dp))
        ConnectedChoiceGrid(
            labels = listOf("Off", "Low", "Medium", "High"),
            selectedIndex = selectedIndex,
            enabled = enabled,
            groupLabel = "Voice zoom",
            onSelectIndex = { index -> onSet(options.getOrNull(index)) },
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
                    modifier = Modifier.padding(bottom = 8.dp).headingSemantics(),
                )
            }
            content()
        }
    }
}
