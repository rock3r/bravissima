package dev.sebastiano.bravissima.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.sebastiano.bravissima.protocol.model.SoundbarState

/** Calm console connecting plate: original field linework, status and one thin progress rule. */
@Composable
fun ConnectingHeroCard(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    val pal = signalColors(SoundbarState())
    Column(
        modifier = modifier.fillMaxWidth()
            .clip(RoundedCornerShape(5.dp))
            .background(pal.panel)
            .border(1.dp, pal.line, RoundedCornerShape(5.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        SignalFieldArt(volume = 24, colors = pal, modifier = Modifier.fillMaxWidth().height(120.dp))
        SignalText(title, pal.ink, 17.sp, FontWeight.Bold, maxLines = 2, textAlign = TextAlign.Center, modifier = Modifier)
        if (!subtitle.isNullOrBlank()) {
            SignalText(subtitle, pal.sub, 13.sp, FontWeight.Normal, maxLines = 2, textAlign = TextAlign.Center)
        }
        LinearProgressIndicator(
            modifier = Modifier.widthIn(max = 220.dp).fillMaxWidth().padding(top = 4.dp).height(3.dp),
            color = pal.accent,
            trackColor = pal.line,
        )
    }
}

/** Flat placeholder rows so the layout keeps its shape while the first probe completes. */
@Composable
fun ConnectingSkeletonCard(
    title: String,
    rows: Int = 2,
    modifier: Modifier = Modifier,
) {
    val pal = signalColors(SoundbarState())
    Column(
        modifier = modifier.fillMaxWidth()
            .clip(RoundedCornerShape(5.dp))
            .background(pal.panel)
            .border(1.dp, pal.line, RoundedCornerShape(5.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SignalText(title.uppercase(), pal.sub, 11.sp, FontWeight.Bold, mono = true, letterSpacing = 1.4.sp)
        repeat(rows) {
            Box(
                Modifier.fillMaxWidth().height(40.dp)
                    .background(pal.panelHigh, RoundedCornerShape(4.dp)),
            )
        }
    }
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
