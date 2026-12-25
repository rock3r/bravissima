package dev.sebastiano.bravissima.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.sebastiano.bravissima.data.GrpcCatalog
import dev.sebastiano.bravissima.data.GrpcUiState
import dev.sebastiano.bravissima.protocol.grpc.GrpcValue
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.protocol.model.SoundbarState
import dev.sebastiano.bravissima.protocol.model.choiceOrNull
import dev.sebastiano.bravissima.ui.FeatureLabels
import dev.sebastiano.bravissima.ui.components.BravissimaTopBar
import dev.sebastiano.bravissima.ui.components.ConnectedChoiceGrid
import dev.sebastiano.bravissima.ui.components.ConnectingProgressLine
import dev.sebastiano.bravissima.ui.components.ConnectingProgressRule
import dev.sebastiano.bravissima.ui.components.SkeletonChoiceRow
import dev.sebastiano.bravissima.ui.components.SkeletonGrpcRows
import dev.sebastiano.bravissima.ui.components.SkeletonPanel
import dev.sebastiano.bravissima.ui.components.SkeletonSliderRow
import dev.sebastiano.bravissima.ui.components.SkeletonToggleRow
import dev.sebastiano.bravissima.ui.components.VerticalSurroundStatusRow
import dev.sebastiano.bravissima.ui.components.VoiceZoomControl
import dev.sebastiano.bravissima.ui.components.FeatureSlider
import dev.sebastiano.bravissima.ui.components.FeatureToggleRow
import dev.sebastiano.bravissima.ui.components.GrpcSettingsGroupCard
import dev.sebastiano.bravissima.ui.components.LockedGrpcRows
import dev.sebastiano.bravissima.ui.components.LocalBottomContentInset
import dev.sebastiano.bravissima.ui.components.PowerActionButton
import dev.sebastiano.bravissima.ui.components.SignalColors
import dev.sebastiano.bravissima.ui.components.SignalText
import dev.sebastiano.bravissima.ui.components.bravissimaFocusRing
import dev.sebastiano.bravissima.ui.components.headingSemantics
import dev.sebastiano.bravissima.ui.components.rememberBravissimaTopBarScrollBehavior
import dev.sebastiano.bravissima.ui.components.animatedSignalColors
import dev.sebastiano.bravissima.ui.components.signalColors
import kotlinx.coroutines.delay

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
    val pal = animatedSignalColors(state)
    val connected = state.link == LinkPhase.CONNECTED
    val powerOn = state.powerOn
    val enabled = connected && powerOn != false
    val topBarScroll = rememberBravissimaTopBarScrollBehavior()
    val bottomInset = LocalBottomContentInset.current

    val overriddenTcp: Set<SoundbarFeature> = if (grpcState.connected) buildSet {
        if (grpcState.values.containsKey("sound_setting.sound_effect")) {
            add(SoundbarFeature.SOUND_FIELD)
            add(SoundbarFeature.SPATIAL_360)
        }
        if (grpcState.values.keys.any { it.startsWith("sound_setting.av_sync.") }) {
            add(SoundbarFeature.AV_SYNC)
        }
    } else {
        emptySet()
    }
    fun available(feature: SoundbarFeature) = state.supports(feature) && feature !in overriddenTcp && feature.writable
    val sliders = listOf(SoundbarFeature.BASS, SoundbarFeature.REAR_VOLUME, SoundbarFeature.AV_SYNC)
        .filter { available(it) }
    val dialogueToggles = buildList {
        if (available(SoundbarFeature.VOICE_ENHANCER)) add(SoundbarFeature.VOICE_ENHANCER)
    }
    val lateToggles = listOf(SoundbarFeature.NIGHT_MODE, SoundbarFeature.AUTO_VOLUME).filter { available(it) }
    val surroundToggles = listOf(SoundbarFeature.SOUND_FIELD).filter { available(it) }
    val drcVisible = available(SoundbarFeature.DRC)
    val imaxVisible = available(SoundbarFeature.IMAX_ENHANCED)
    val dualMonoVisible = available(SoundbarFeature.DUAL_MONO)
    val dialogueVisible = true
    val lateVisible = lateToggles.isNotEmpty() || drcVisible
    val surroundVisible = true

    @Composable
    fun DialogueContent() {
        dialogueToggles.forEach { feature ->
            FeatureToggleRow(feature, state, enabled) { on -> onSetToggle(feature, on) }
        }
        VoiceZoomControl(grpcState, pal, onSetGrpcValue)
    }

    @Composable
    fun LateContent() {
        lateToggles.forEach { feature ->
            FeatureToggleRow(feature, state, enabled) { on -> onSetToggle(feature, on) }
        }
        if (drcVisible) {
            SoundChoiceRow(SoundbarFeature.DRC, state, enabled) { onSetChoice(SoundbarFeature.DRC, it) }
        }
    }

    @Composable
    fun SurroundContent() {
        surroundToggles.forEach { feature ->
            FeatureToggleRow(feature, state, enabled) { on -> onSetToggle(feature, on) }
        }
        if (imaxVisible) {
            SoundChoiceRow(SoundbarFeature.IMAX_ENHANCED, state, enabled) { onSetChoice(SoundbarFeature.IMAX_ENHANCED, it) }
        }
        if (dualMonoVisible) {
            SoundChoiceRow(SoundbarFeature.DUAL_MONO, state, enabled) { onSetChoice(SoundbarFeature.DUAL_MONO, it) }
        }
        VerticalSurroundStatusRow(grpcState, pal)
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
    fun AuthenticatedContent() {
        val soundSettings = GrpcCatalog.groupSettings(GrpcCatalog.Group.SOUND)
        val speakerSettings = GrpcCatalog.groupSettings(GrpcCatalog.Group.SPEAKERS)
        val signedIn = grpcState.connected ||
            (grpcState.configured && grpcState.accountBacked && !grpcState.reauthRequired)
        if (grpcState.connected) {
            if (soundSettings.isNotEmpty()) {
                GrpcSettingsGroupCard("Additional sound", soundSettings, grpcState.values, onSetGrpcValue)
            }
            if (speakerSettings.isNotEmpty()) {
                GrpcSettingsGroupCard("Speakers", speakerSettings, grpcState.values, onSetGrpcValue)
            }
            grpcState.error?.let { error ->
                Text(error, style = MaterialTheme.typography.bodySmall, color = cs.error)
            }
        } else if (!signedIn) {
            if (soundSettings.isNotEmpty()) GroupCard("Additional sound") { LockedGrpcRows(soundSettings) }
            if (speakerSettings.isNotEmpty()) GroupCard("Speakers") { LockedGrpcRows(speakerSettings) }
        }
    }

    Scaffold(
        containerColor = pal.bg,
        topBar = {
            BravissimaTopBar(
                title = "Sound",
                subtitle = null,
                scrollBehavior = topBarScroll,
                palette = pal,
                actions = {
                    PowerActionButton(
                        powerOn = powerOn,
                        enabled = connected && powerOn != null,
                        colors = pal,
                        modifier = Modifier.width(112.dp),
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
                val twoPane = maxWidth >= 720.dp
                val connectingEmpty = state.link != LinkPhase.CONNECTED && state.features.isEmpty()
                val scrollModifier = Modifier.nestedScroll(topBarScroll.nestedScrollConnection)
                val contentBottom = bottomInset + padding.calculateBottomPadding() + 24.dp
                if (connectingEmpty) {
                    SoundConnectingSkeleton(
                        twoPane = twoPane,
                        pal = pal,
                        grpcState = grpcState,
                        onSetGrpcValue = onSetGrpcValue,
                        scrollModifier = scrollModifier,
                        contentBottom = contentBottom,
                    )
                } else if (twoPane) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).then(scrollModifier)
                                .verticalScroll(rememberScrollState()).padding(bottom = contentBottom),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            if (state.link != LinkPhase.CONNECTED) ConnectingProgressLine()
                            if (dialogueVisible) GroupCard("Dialogue") { DialogueContent() }
                            if (lateVisible) GroupCard("Late listening") { LateContent() }
                            AuthenticatedContent()
                        }
                        Column(
                            modifier = Modifier.weight(1f).then(scrollModifier)
                                .verticalScroll(rememberScrollState()).padding(bottom = contentBottom),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            if (surroundVisible) GroupCard("Surround") { SurroundContent() }
                            if (sliders.isNotEmpty()) GroupCard("Levels") { LevelsContent() }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize().then(scrollModifier)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 8.dp).padding(bottom = contentBottom),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        if (state.link != LinkPhase.CONNECTED) ConnectingProgressLine()
                        if (dialogueVisible) GroupCard("Dialogue") { DialogueContent() }
                        if (lateVisible) GroupCard("Late listening") { LateContent() }
                        if (surroundVisible) GroupCard("Surround") { SurroundContent() }
                        if (sliders.isNotEmpty()) GroupCard("Levels") { LevelsContent() }
                        AuthenticatedContent()
                        if (!dialogueVisible && !lateVisible && !surroundVisible && sliders.isEmpty() && grpcState.connected) {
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

/** One-line current-value setting that expands its options in place. */
@Composable
private fun SoundChoiceRow(
    feature: SoundbarFeature,
    state: SoundbarState,
    enabled: Boolean,
    onSelect: (String) -> Unit,
) {
    val snapshot = state.snapshot(feature)
    if (!snapshot.isAvailable) return
    val spec = feature.spec as? dev.sebastiano.bravissima.protocol.model.ValueSpec.Choice ?: return
    val current = snapshot.value?.choiceOrNull
    val options = spec.selectable.sortedBy { if (it.equals("off", ignoreCase = true)) 0 else 1 }
    val label = FeatureLabels.label(feature)
    val currentLabel = current?.let { FeatureLabels.choice(feature, it) } ?: "—"
    val pal = signalColors(state)
    val source = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    var expanded by rememberSaveable(feature) { androidx.compose.runtime.mutableStateOf(false) }
    val bring = remember { BringIntoViewRequester() }
    LaunchedEffect(expanded) {
        if (expanded) {
            delay(90)
            runCatching { bring.bringIntoView() }
        }
    }
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                .bravissimaFocusRing(source, 5.dp)
                .clip(RoundedCornerShape(5.dp))
                .clickable(
                    enabled = enabled,
                    role = Role.Button,
                    interactionSource = source,
                    onClick = {
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                        expanded = !expanded
                    },
                )
                .clearAndSetSemantics {
                    role = Role.Button
                    contentDescription = "$label, $currentLabel"
                    stateDescription = if (expanded) "Expanded" else "Collapsed"
                    if (!enabled) disabled()
                    onClick(label = label) { if (enabled) expanded = !expanded; enabled }
                }
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SignalText(
                label,
                if (enabled) pal.ink else pal.sub.copy(alpha = 0.5f),
                16.sp,
                FontWeight.Medium,
                maxLines = 2,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(10.dp))
            SignalText(currentLabel, pal.sub, 14.sp, FontWeight.Normal, maxLines = 1)
            Spacer(Modifier.width(8.dp))
            ChevronGlyph(expanded, pal.ink.copy(alpha = if (enabled) 1f else 0.4f))
        }
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 8.dp).bringIntoViewRequester(bring),
            ) {
                ConnectedChoiceGrid(
                    labels = options.map { FeatureLabels.choice(feature, it) },
                    selectedIndex = options.indexOf(current),
                    enabled = enabled,
                    groupLabel = label,
                    onSelectIndex = { index ->
                        options.getOrNull(index)?.let {
                            onSelect(it)
                            expanded = false
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun ChevronGlyph(expanded: Boolean, color: Color) {
    Canvas(Modifier.width(16.dp).height(16.dp)) {
        val path = Path().apply {
            val w = size.width
            val h = size.height
            if (expanded) {
                moveTo(w * .18f, h * .62f)
                lineTo(w * .5f, h * .32f)
                lineTo(w * .82f, h * .62f)
            } else {
                moveTo(w * .18f, h * .38f)
                lineTo(w * .5f, h * .68f)
                lineTo(w * .82f, h * .38f)
            }
        }
        drawPath(path, color, style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Square))
    }
}


@Composable
private fun SoundConnectingSkeleton(
    twoPane: Boolean,
    pal: SignalColors,
    grpcState: GrpcUiState,
    onSetGrpcValue: (String, GrpcValue) -> Unit,
    scrollModifier: Modifier,
    contentBottom: androidx.compose.ui.unit.Dp,
) {
    val soundSettings = GrpcCatalog.groupSettings(GrpcCatalog.Group.SOUND)
    val speakerSettings = GrpcCatalog.groupSettings(GrpcCatalog.Group.SPEAKERS)
    val signedIn = grpcState.connected ||
        (grpcState.configured && grpcState.accountBacked && !grpcState.reauthRequired)

    @Composable
    fun DialoguePanel() {
        SkeletonPanel("Dialogue") {
            SkeletonToggleRow("Voice enhancer", pal, showHint = true)
            VoiceZoomControl(grpcState, pal, onSetGrpcValue)
        }
    }

    @Composable
    fun LatePanel() {
        SkeletonPanel("Late listening") {
            SkeletonToggleRow("Night mode", pal, showHint = true)
            SkeletonToggleRow("Auto volume", pal, showHint = true)
            SkeletonChoiceRow("Dynamic range", pal)
        }
    }

    @Composable
    fun SurroundPanel() {
        SkeletonPanel("Surround") {
            SkeletonToggleRow("Sound field", pal, showHint = true)
            SkeletonChoiceRow("IMAX Enhanced", pal)
            SkeletonChoiceRow("Dual mono", pal)
            VerticalSurroundStatusRow(grpcState, pal)
        }
    }

    @Composable
    fun LevelsPanel() {
        SkeletonPanel("Levels") {
            SkeletonSliderRow("Bass level", pal)
            SkeletonSliderRow("Rear speaker level", pal)
            SkeletonSliderRow("A/V sync", pal)
        }
    }

    @Composable
    fun AdditionalPanels() {
        if (soundSettings.isNotEmpty()) {
            SkeletonPanel("Additional sound") {
                if (signedIn) SkeletonGrpcRows(soundSettings, pal) else LockedGrpcRows(soundSettings)
            }
        }
        if (speakerSettings.isNotEmpty()) {
            SkeletonPanel("Speakers") {
                if (signedIn) SkeletonGrpcRows(speakerSettings, pal) else LockedGrpcRows(speakerSettings)
            }
        }
    }

    if (twoPane) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f).then(scrollModifier)
                    .verticalScroll(rememberScrollState()).padding(bottom = contentBottom),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ConnectingProgressRule()
                DialoguePanel()
                LatePanel()
                AdditionalPanels()
            }
            Column(
                modifier = Modifier.weight(1f).then(scrollModifier)
                    .verticalScroll(rememberScrollState()).padding(bottom = contentBottom),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                SurroundPanel()
                LevelsPanel()
            }
        }
    } else {
        Column(
            modifier = Modifier.fillMaxSize().then(scrollModifier)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp).padding(bottom = contentBottom),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            ConnectingProgressRule()
            DialoguePanel()
            LatePanel()
            SurroundPanel()
            LevelsPanel()
            AdditionalPanels()
        }
    }
}

@Composable
internal fun GroupCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val pal = signalColors(SoundbarState())
    Box(
        modifier = modifier.fillMaxWidth()
            .clip(RoundedCornerShape(5.dp))
            .background(pal.panel)
            .border(1.dp, pal.line, RoundedCornerShape(5.dp)),
    ) {
        Column(Modifier.padding(14.dp)) {
            if (title.isNotBlank()) {
                SignalText(
                    title.uppercase(),
                    pal.sub,
                    11.sp,
                    FontWeight.Bold,
                    mono = true,
                    letterSpacing = 1.5.sp,
                    modifier = Modifier.padding(bottom = 10.dp).headingSemantics(),
                )
            }
            content()
        }
    }
}
