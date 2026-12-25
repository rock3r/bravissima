package dev.sebastiano.bravissima.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.sebastiano.bravissima.data.GrpcCatalog
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.protocol.model.SoundbarState
import dev.sebastiano.bravissima.protocol.model.ValueSpec
import dev.sebastiano.bravissima.ui.FeatureLabels

/** Quiet placeholder block used by console-shaped loading skeletons. */
@Composable
fun SkeletonBlock(
    modifier: Modifier = Modifier,
    color: androidx.compose.ui.graphics.Color? = null,
    shape: RoundedCornerShape = RoundedCornerShape(4.dp),
) {
    val pal = signalColors(SoundbarState())
    Box(modifier.clip(shape).background(color ?: pal.line.copy(alpha = 0.42f)))
}

/** Panel with the same geometry and typography as the connected console groups. */
@Composable
fun SkeletonPanel(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val pal = signalColors(SoundbarState())
    Box(
        modifier = modifier.fillMaxWidth()
            .clip(RoundedCornerShape(5.dp))
            .background(pal.panel)
            .border(1.dp, pal.line, RoundedCornerShape(5.dp)),
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            if (title.isNotBlank()) {
                SignalText(
                    title.uppercase(),
                    pal.sub,
                    11.sp,
                    FontWeight.Bold,
                    mono = true,
                    letterSpacing = 1.5.sp,
                    modifier = Modifier.padding(bottom = 10.dp),
                )
            }
            content()
        }
    }
}

/** Shape of a console key with its label ghosted, matching ConsoleKey/ConsoleStepKey. */
@Composable
fun SkeletonKey(
    label: String,
    pal: SignalColors,
    modifier: Modifier = Modifier,
    sublabel: String? = null,
) {
    Box(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clearAndSetSemantics {
                contentDescription = "$label, loading"
                disabled()
            }
            .clip(RoundedCornerShape(6.dp))
            .background(pal.panel)
            .border(1.dp, pal.line, RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SignalText(
                label.uppercase(),
                pal.sub.copy(alpha = 0.62f),
                12.sp,
                FontWeight.Bold,
                mono = true,
                letterSpacing = if (label.length > 8) 0.6.sp else 1.1.sp,
                maxLines = 2,
                textAlign = TextAlign.Center,
            )
            if (sublabel != null) {
                SignalText(
                    sublabel.uppercase(),
                    pal.sub.copy(alpha = 0.38f),
                    11.sp,
                    FontWeight.Medium,
                    mono = true,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Matches FeatureToggleRow: label left, BravissimaSwitch right at full 64×48 dp target. */
@Composable
fun SkeletonToggleRow(
    label: String,
    pal: SignalColors = signalColors(SoundbarState()),
    showHint: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 4.dp), verticalArrangement = Arrangement.Center) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            SignalText(
                label,
                pal.sub.copy(alpha = 0.7f),
                16.sp,
                FontWeight.Medium,
                maxLines = 2,
                modifier = Modifier.weight(1f),
            )
            BravissimaSwitch(checked = false, enabled = false)
        }
        if (showHint) {
            SkeletonBlock(Modifier.padding(top = 2.dp).fillMaxWidth(0.72f).height(10.dp))
        }
    }
}

/** Matches SoundChoiceRow / FeatureChoiceRow one-line setting with value and chevron. */
@Composable
fun SkeletonChoiceRow(
    label: String,
    pal: SignalColors = signalColors(SoundbarState()),
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SignalText(
            label,
            pal.sub.copy(alpha = 0.7f),
            16.sp,
            FontWeight.Medium,
            maxLines = 2,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(12.dp))
        SkeletonBlock(Modifier.width(58.dp).height(11.dp))
        Spacer(Modifier.width(10.dp))
        ConsoleArrow(pal.sub.copy(alpha = 0.38f))
    }
}

/** Matches FeatureSlider: label/value row then − [rail] + control row. */
@Composable
fun SkeletonSliderRow(
    label: String,
    pal: SignalColors = signalColors(SoundbarState()),
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            SignalText(
                label,
                pal.sub.copy(alpha = 0.7f),
                16.sp,
                FontWeight.Medium,
                maxLines = 2,
                modifier = Modifier.weight(1f),
            )
            SkeletonBlock(Modifier.width(48.dp).height(13.dp))
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SkeletonKey("−", pal, Modifier.size(48.dp))
            Box(Modifier.weight(1f).height(48.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.fillMaxWidth().height(4.dp).background(pal.line.copy(alpha = 0.55f), RoundedCornerShape(2.dp)))
                Box(
                    Modifier.align(Alignment.CenterStart).padding(start = 4.dp)
                        .size(width = 8.dp, height = 26.dp)
                        .background(pal.sub.copy(alpha = 0.55f), RoundedCornerShape(3.dp)),
                )
            }
            SkeletonKey("+", pal, Modifier.size(48.dp))
        }
    }
}

/** Matches Settings InfoRow read-only pairs. */
@Composable
fun SkeletonInfoRow(
    label: String,
    pal: SignalColors = signalColors(SoundbarState()),
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 40.dp).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SignalText(
            label,
            pal.sub.copy(alpha = 0.7f),
            15.sp,
            FontWeight.Normal,
            maxLines = 2,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(10.dp))
        SkeletonBlock(Modifier.width(72.dp).height(11.dp))
    }
}

/** Matches GrpcSettingsGroupCard rows before values arrive. */
@Composable
fun SkeletonGrpcRows(
    settings: List<GrpcCatalog.Setting>,
    pal: SignalColors = signalColors(SoundbarState()),
) {
    Column {
        settings.forEach { setting ->
            when (setting.kind) {
                GrpcCatalog.Kind.TOGGLE -> SkeletonToggleRow(setting.label, pal)
                GrpcCatalog.Kind.CHOICE -> SkeletonChoiceRow(setting.label, pal)
                GrpcCatalog.Kind.LEVEL -> SkeletonSliderRow(setting.label, pal)
                GrpcCatalog.Kind.READONLY -> SkeletonInfoRow(setting.label, pal)
            }
        }
    }
}

/** Mirrors the row shape of a FeatureToggleRow / FeatureSlider / FeatureChoiceRow / InfoRow. */
@Composable
fun SkeletonFeatureRow(
    feature: SoundbarFeature,
    pal: SignalColors = signalColors(SoundbarState()),
) {
    val label = FeatureLabels.label(feature)
    when (feature.spec) {
        is ValueSpec.Toggle -> if (feature.writable) SkeletonToggleRow(label, pal, showHint = true) else SkeletonInfoRow(label, pal)
        is ValueSpec.Level -> if (feature.writable) SkeletonSliderRow(label, pal) else SkeletonInfoRow(label, pal)
        is ValueSpec.Choice -> if (feature.writable) SkeletonChoiceRow(label, pal) else SkeletonInfoRow(label, pal)
        else -> SkeletonInfoRow(label, pal)
    }
}

/** Matches the Now playing card geometry while metadata is loading. */
@Composable
fun SkeletonNowPlayingCard(
    pal: SignalColors = signalColors(SoundbarState()),
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(5.dp)
    Column(
        modifier = modifier.fillMaxWidth().clip(shape)
            .background(pal.panel).border(1.dp, pal.line, shape)
            .clearAndSetSemantics {
                contentDescription = "Now playing, loading"
                disabled()
            }
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SignalText("Now playing", pal.sub.copy(alpha = 0.7f), 15.sp, FontWeight.SemiBold, modifier = Modifier.weight(1f))
            SkeletonBlock(Modifier.width(64.dp).height(10.dp))
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(3) {
                Box(
                    Modifier.size(44.dp).clip(RoundedCornerShape(5.dp))
                        .background(pal.panelHigh).border(1.dp, pal.line, RoundedCornerShape(5.dp)),
                    contentAlignment = Alignment.Center,
                ) { SkeletonBlock(Modifier.size(width = 16.dp, height = 16.dp)) }
            }
            Spacer(Modifier.weight(1f))
            SkeletonBlock(Modifier.width(72.dp).height(10.dp))
        }
    }
}

/** Compact inline progress rule for skeletons inside already inset content. */
@Composable
fun ConnectingProgressRule(modifier: Modifier = Modifier) {
    val pal = signalColors(SoundbarState())
    LinearProgressIndicator(
        modifier = modifier.fillMaxWidth().height(3.dp),
        color = pal.accent,
        trackColor = pal.line,
    )
}

/** Compact inline progress rule for warm reconnects where cached controls stay visible. */
@Composable
fun ConnectingProgressLine(modifier: Modifier = Modifier) {
    val pal = signalColors(SoundbarState())
    LinearProgressIndicator(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).height(3.dp),
        color = pal.accent,
        trackColor = pal.line,
    )
}
