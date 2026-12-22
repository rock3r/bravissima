package dev.sebastiano.bravissima.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * Calm, branded connecting surface: hero illustration, clear status and a wavy Material 3
 * progress indicator. Static artwork; the system indicator owns motion and reduced-motion.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ConnectingHeroCard(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = cs.surfaceContainerLow,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SoundbarHero(
                powerOn = null,
                volume = null,
                muted = null,
                soundField = null,
                connecting = true,
                modifier = Modifier.widthIn(max = 150.dp).fillMaxWidth(),
            )
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = cs.onSurface,
                textAlign = TextAlign.Center,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            LinearWavyProgressIndicator(
                modifier = Modifier.widthIn(max = 220.dp).fillMaxWidth().padding(top = 2.dp),
            )
        }
    }
}

/** Tonal placeholder rows so the layout keeps its shape while the first probe completes. */
@Composable
fun ConnectingSkeletonCard(
    title: String,
    rows: Int = 2,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainerLow,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
            repeat(rows) {
                Box(
                    Modifier.fillMaxWidth().height(44.dp)
                        .background(cs.surfaceContainerHighest, RoundedCornerShape(16.dp)),
                )
            }
            Spacer(Modifier.height(0.dp))
        }
    }
}

/** Compact inline progress line for warm reconnects where cached controls stay visible. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ConnectingProgressLine(modifier: Modifier = Modifier) {
    LinearWavyProgressIndicator(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
    )
}
