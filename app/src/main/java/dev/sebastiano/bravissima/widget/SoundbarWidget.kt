package dev.sebastiano.bravissima.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.currentState
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import dev.sebastiano.bravissima.BravissimaApplication
import dev.sebastiano.bravissima.MainActivity
import dev.sebastiano.bravissima.R
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.quick.QuickSurfaceProjector
import dev.sebastiano.bravissima.quick.SurfaceSnapshot

class SoundbarWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SoundbarWidget()
}

/**
 * Responsive home/lockscreen widget driven by the shared surface snapshot:
 * no "Last seen", no device name on compact sizes, no meter artwork, and a setup-only state
 * before a soundbar exists. Every target is at least 48 dp; layouts adapt to actual size and
 * font scale.
 */
class SoundbarWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            // Observe a per-widget revision so cache changes recompose an open session.
            @Suppress("UNUSED_VARIABLE")
            val revision = currentState(WidgetUpdater.RevisionKey) ?: 0
            val app = LocalContext.current.applicationContext as BravissimaApplication
            val repository = app.container.repository
            val cache = app.container.surfaceCache
            val cached = cache.read()
            val configured = cached?.available == true || repository.stored.value != null
            val projected = QuickSurfaceProjector.display(repository.state.value, cached)
            val snapshot = if (configured && !projected.available) {
                projected.copy(available = true, reconnecting = true)
            } else {
                projected
            }
            val openAppIntent = Intent(LocalContext.current, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            val size = LocalSize.current
            val fontScale = LocalContext.current.resources.configuration.fontScale
            val largeText = fontScale >= 1.5f
            val variant = WidgetLayoutPolicy.choose(
                widthDp = size.width.value,
                heightDp = size.height.value,
                fontScale = fontScale,
                configured = configured,
                unreachable = snapshot.unreachable,
            )
            GlanceTheme {
                when (variant) {
                    WidgetVariant.SETUP -> SetupWidget(size, largeText, openAppIntent)
                    WidgetVariant.UNREACHABLE -> UnreachableWidget(size, largeText, openAppIntent)
                    WidgetVariant.TOO_SMALL -> TooSmallWidget(largeText)
                    WidgetVariant.TALL -> TallWidget(snapshot, size, largeText, openAppIntent)
                    WidgetVariant.LAUNCHER_2X2 -> Launcher2x2Widget(snapshot, largeText, openAppIntent)
                    WidgetVariant.COMPACT_150 -> Compact150Widget(snapshot, largeText, openAppIntent)
                    WidgetVariant.STRIP -> StripWidget(snapshot, size, largeText, openAppIntent)
                    WidgetVariant.NARROW_STRIP -> NarrowStripWidget(snapshot, largeText, openAppIntent)
                }
            }
        }
    }
}

@Composable
private fun WidgetSurface(
    content: @Composable () -> Unit,
) {
    Box(
        modifier = GlanceModifier.fillMaxSize()
            .background(GlanceTheme.colors.surface)
            .cornerRadius(26.dp),
    ) { content() }
}

@Composable
private fun SetupWidget(size: androidx.compose.ui.unit.DpSize, largeText: Boolean, openAppIntent: Intent) {
    WidgetSurface {
        Box(
            modifier = GlanceModifier.fillMaxSize()
                .clickable(actionStartActivity(openAppIntent))
                .padding(4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Set up a soundbar",
                maxLines = 2,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = if (size.height < 100.dp) 10.sp else if (largeText) 14.sp else 16.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
        }
    }
}

@Composable
private fun UnreachableWidget(size: androidx.compose.ui.unit.DpSize, largeText: Boolean, openAppIntent: Intent) {
    val strip = size.width >= 200.dp && size.height < 150.dp
    WidgetSurface {
        if (strip) {
            Row(
                modifier = GlanceModifier.fillMaxSize().padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Unreachable",
                    modifier = GlanceModifier.defaultWeight().clickable(actionStartActivity(openAppIntent)),
                    maxLines = 1,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = if (largeText) 11.sp else 13.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                RetryButton(modifier = GlanceModifier.width(96.dp).height(48.dp), largeText = largeText)
            }
        } else {
            Box(modifier = GlanceModifier.fillMaxSize().padding(4.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Unreachable",
                        modifier = GlanceModifier.clickable(actionStartActivity(openAppIntent)),
                        maxLines = 1,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = if (largeText) 12.sp else 15.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                    Spacer(GlanceModifier.height(8.dp))
                    RetryButton(
                        modifier = GlanceModifier.width(if (size.width < 140.dp) 96.dp else 128.dp).height(48.dp),
                        largeText = largeText,
                    )
                }
            }
        }
    }
}

@Composable
private fun RetryButton(modifier: GlanceModifier, largeText: Boolean) {
    val action = actionRunCallback<RetryWidgetAction>()
    Box(
        modifier = modifier
            .background(GlanceTheme.colors.primary)
            .cornerRadius(16.dp)
            .clickable(action),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "Retry",
            maxLines = 1,
            style = TextStyle(
                color = GlanceTheme.colors.onPrimary,
                fontSize = if (largeText) 12.sp else 14.sp,
                fontWeight = FontWeight.Bold,
            ),
        )
    }
}


@Composable
private fun TooSmallWidget(largeText: Boolean) {
    WidgetSurface {
        Box(
            modifier = GlanceModifier.fillMaxSize().padding(2.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Enlarge widget",
                maxLines = 2,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = if (largeText) 8.sp else 9.sp,
                    fontWeight = FontWeight.Medium,
                ),
            )
        }
    }
}

@Composable
private fun NarrowStripWidget(snapshot: SurfaceSnapshot, largeText: Boolean, openAppIntent: Intent) {
    val interactive = snapshot.available && !snapshot.unreachable && !snapshot.reconnecting
    val volume = snapshot.volume
    WidgetSurface {
        Row(
            modifier = GlanceModifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = GlanceModifier.defaultWeight()
                    .clickable(actionStartActivity(openAppIntent)),
            ) {
                VolumeNumber(
                    volume = volume,
                    largeText = largeText,
                    modifier = GlanceModifier,
                    fontSizeSp = if (largeText) 15f else 22f,
                )
                StatusHeader(
                    snapshot = snapshot,
                    largeText = largeText,
                    modifier = GlanceModifier,
                    statusSizeSp = if (largeText) 8f else 11f,
                )
            }
            Spacer(GlanceModifier.width(6.dp))
            PowerChip(snapshot, interactive && snapshot.powerOn != null)
        }
    }
}

@Composable
private fun StatusHeader(
    snapshot: SurfaceSnapshot,
    largeText: Boolean,
    modifier: GlanceModifier,
    statusSizeSp: Float,
) {
    Text(
        text = QuickSurfaceProjector.widgetStatus(snapshot),
        modifier = modifier,
        maxLines = 1,
        style = TextStyle(
            color = GlanceTheme.colors.onSurfaceVariant,
            fontSize = statusSizeSp.sp,
            fontWeight = FontWeight.Medium,
        ),
    )
}

@Composable
private fun PowerChip(snapshot: SurfaceSnapshot, enabled: Boolean) {
    val active = snapshot.powerOn == true
    val bg = when {
        !enabled -> GlanceTheme.colors.surfaceVariant
        active -> GlanceTheme.colors.secondaryContainer
        else -> GlanceTheme.colors.primary
    }
    val fg = when {
        !enabled -> GlanceTheme.colors.onSurfaceVariant
        active -> GlanceTheme.colors.onSecondaryContainer
        else -> GlanceTheme.colors.onPrimary
    }
    val action = actionRunCallback<ToggleFeatureAction>(
        actionParametersOf(FeatureKey to SoundbarFeature.POWER.wireKey),
    )
    var modifier = GlanceModifier.size(48.dp).background(bg).cornerRadius(16.dp)
    if (enabled) modifier = modifier.clickable(action)
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Image(
            provider = ImageProvider(R.drawable.ic_tile_power),
            contentDescription = if (active) "Turn soundbar off" else "Turn soundbar on",
            colorFilter = ColorFilter.tint(fg),
            modifier = GlanceModifier.size(22.dp),
        )
    }
}

@Composable
private fun MuteChip(snapshot: SurfaceSnapshot, enabled: Boolean) {
    val muted = snapshot.muted == true
    val bg = when {
        !enabled -> GlanceTheme.colors.surfaceVariant
        muted -> GlanceTheme.colors.primary
        else -> GlanceTheme.colors.secondaryContainer
    }
    val fg = when {
        !enabled -> GlanceTheme.colors.onSurfaceVariant
        muted -> GlanceTheme.colors.onPrimary
        else -> GlanceTheme.colors.onSecondaryContainer
    }
    val action = actionRunCallback<ToggleFeatureAction>(
        actionParametersOf(FeatureKey to SoundbarFeature.MUTE.wireKey),
    )
    var modifier = GlanceModifier.size(48.dp).background(bg).cornerRadius(16.dp)
    if (enabled) modifier = modifier.clickable(action)
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Image(
            provider = ImageProvider(R.drawable.ic_widget_mute),
            contentDescription = "Mute soundbar",
            colorFilter = ColorFilter.tint(fg),
            modifier = GlanceModifier.size(22.dp),
        )
    }
}

@Composable
private fun StepButton(
    modifier: GlanceModifier,
    label: String,
    enabled: Boolean,
    delta: Int,
    largeText: Boolean,
) {
    val action = actionRunCallback<AdjustVolumeAction>(actionParametersOf(DeltaKey to delta))
    val bg = if (enabled) GlanceTheme.colors.primaryContainer else GlanceTheme.colors.surfaceVariant
    val fg = if (enabled) GlanceTheme.colors.onPrimaryContainer else GlanceTheme.colors.onSurfaceVariant
    var chipModifier = modifier.background(bg).cornerRadius(18.dp)
    if (enabled) chipModifier = chipModifier.clickable(action)
    Box(modifier = chipModifier, contentAlignment = Alignment.Center) {
        Text(
            text = label,
            maxLines = 1,
            style = TextStyle(
                color = fg,
                fontSize = if (largeText) 13.sp else 16.sp,
                fontWeight = FontWeight.Bold,
            ),
        )
    }
}

@Composable
private fun VolumeNumber(
    volume: Int?,
    largeText: Boolean,
    modifier: GlanceModifier,
    fontSizeSp: Float,
) {
    Text(
        text = volume?.let { "$it" } ?: "—",
        modifier = modifier,
        maxLines = 1,
        style = TextStyle(
            color = GlanceTheme.colors.onSurface,
            fontSize = fontSizeSp.sp,
            fontWeight = FontWeight.Bold,
        ),
    )
}

/** 4×3 / launcher-resized tall: status + power/mute, large number, −5/+5. No meter or artwork. */
@Composable
private fun TallWidget(
    snapshot: SurfaceSnapshot,
    size: androidx.compose.ui.unit.DpSize,
    largeText: Boolean,
    openAppIntent: Intent,
) {
    val interactive = snapshot.available && !snapshot.unreachable && !snapshot.reconnecting
    val canControl = interactive && snapshot.powerOn != false
    val volume = snapshot.volume
    val padding = 4.dp
    val stepHeight = 48.dp
    WidgetSurface {
        Column(modifier = GlanceModifier.fillMaxSize().padding(horizontal = 10.dp, vertical = padding)) {
            Row(
                modifier = GlanceModifier.fillMaxWidth().height(48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatusHeader(
                    snapshot = snapshot,
                    largeText = largeText,
                    modifier = GlanceModifier.defaultWeight()
                        .clickable(actionStartActivity(openAppIntent)),
                    statusSizeSp = if (largeText) 10f else 11f,
                )
                PowerChip(snapshot, interactive && snapshot.powerOn != null)
                Spacer(GlanceModifier.width(6.dp))
                MuteChip(snapshot, canControl && snapshot.muted != null)
            }
            Box(
                modifier = GlanceModifier.fillMaxWidth().defaultWeight()
                    .clickable(actionStartActivity(openAppIntent)),
                contentAlignment = Alignment.CenterStart,
            ) {
                VolumeNumber(
                    volume = volume,
                    largeText = largeText,
                    modifier = GlanceModifier,
                    fontSizeSp = if (largeText) 18f else 36f,
                )
            }
            Row(
                modifier = GlanceModifier.fillMaxWidth().height(stepHeight),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StepButton(
                    modifier = GlanceModifier.defaultWeight().height(stepHeight),
                    label = "−5",
                    enabled = canControl && volume != null && volume > 0,
                    delta = -5,
                    largeText = largeText,
                )
                Spacer(GlanceModifier.width(8.dp))
                StepButton(
                    modifier = GlanceModifier.defaultWeight().height(stepHeight),
                    label = "+5",
                    enabled = canControl && volume != null && volume < 100,
                    delta = 5,
                    largeText = largeText,
                )
            }
        }
    }
}

/** Launcher 2×2 (~150×180): status + power, volume + mute, then −5/+5 filling the rest. */
@Composable
private fun Launcher2x2Widget(
    snapshot: SurfaceSnapshot,
    largeText: Boolean,
    openAppIntent: Intent,
) {
    val interactive = snapshot.available && !snapshot.unreachable && !snapshot.reconnecting
    val canControl = interactive && snapshot.powerOn != false
    val volume = snapshot.volume
    WidgetSurface {
        Column(modifier = GlanceModifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 2.dp)) {
            Row(
                modifier = GlanceModifier.fillMaxWidth().height(48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatusHeader(
                    snapshot = snapshot,
                    largeText = largeText,
                    modifier = GlanceModifier.defaultWeight()
                        .clickable(actionStartActivity(openAppIntent)),
                    statusSizeSp = if (largeText) 10f else 13f,
                )
                PowerChip(snapshot, interactive && snapshot.powerOn != null)
            }
            Row(
                modifier = GlanceModifier.fillMaxWidth().height(48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                VolumeNumber(
                    volume = volume,
                    largeText = largeText,
                    modifier = GlanceModifier.defaultWeight()
                        .clickable(actionStartActivity(openAppIntent)),
                    fontSizeSp = if (largeText) 18f else 32f,
                )
                MuteChip(snapshot, canControl && snapshot.muted != null)
            }
            Row(
                modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StepButton(
                    modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
                    label = "−5",
                    enabled = canControl && volume != null && volume > 0,
                    delta = -5,
                    largeText = largeText,
                )
                Spacer(GlanceModifier.width(6.dp))
                StepButton(
                    modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
                    label = "+5",
                    enabled = canControl && volume != null && volume < 100,
                    delta = 5,
                    largeText = largeText,
                )
            }
        }
    }
}

/** About 150×150: volume with status beneath, plus power, then −5 and +5. */
@Composable
private fun Compact150Widget(
    snapshot: SurfaceSnapshot,
    largeText: Boolean,
    openAppIntent: Intent,
) {
    val interactive = snapshot.available && !snapshot.unreachable && !snapshot.reconnecting
    val canControl = interactive && snapshot.powerOn != false
    val volume = snapshot.volume
    WidgetSurface {
        Column(modifier = GlanceModifier.fillMaxSize().padding(4.dp)) {
            Row(
                modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = GlanceModifier.defaultWeight()
                        .clickable(actionStartActivity(openAppIntent)),
                ) {
                    VolumeNumber(
                        volume = volume,
                        largeText = largeText,
                        modifier = GlanceModifier,
                        fontSizeSp = if (largeText) 17f else 30f,
                    )
                    StatusHeader(
                        snapshot = snapshot,
                        largeText = largeText,
                        modifier = GlanceModifier,
                        statusSizeSp = if (largeText) 8f else 11f,
                    )
                }
                PowerChip(snapshot, interactive && snapshot.powerOn != null)
            }
            Row(
                modifier = GlanceModifier.fillMaxWidth().height(48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StepButton(
                    modifier = GlanceModifier.defaultWeight().height(48.dp),
                    label = "−5",
                    enabled = canControl && volume != null && volume > 0,
                    delta = -5,
                    largeText = largeText,
                )
                Spacer(GlanceModifier.width(6.dp))
                StepButton(
                    modifier = GlanceModifier.defaultWeight().height(48.dp),
                    label = "+5",
                    enabled = canControl && volume != null && volume < 100,
                    delta = 5,
                    largeText = largeText,
                )
            }
        }
    }
}

/** 4×1 strip: volume/status then −5, +5, mute (when wide enough) and power in one 48 dp row. */
@Composable
private fun StripWidget(
    snapshot: SurfaceSnapshot,
    size: androidx.compose.ui.unit.DpSize,
    largeText: Boolean,
    openAppIntent: Intent,
) {
    val interactive = snapshot.available && !snapshot.unreachable && !snapshot.reconnecting
    val canControl = interactive && snapshot.powerOn != false
    val volume = snapshot.volume
    val showMute = WidgetLayoutPolicy.stripShowsMute(size.width.value, if (largeText) 2f else 1f)
    WidgetSurface {
        Row(
            modifier = GlanceModifier.fillMaxSize().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = GlanceModifier.defaultWeight()
                    .clickable(actionStartActivity(openAppIntent)),
            ) {
                VolumeNumber(
                    volume = volume,
                    largeText = largeText,
                    modifier = GlanceModifier,
                    fontSizeSp = if (largeText) 10f else 14f,
                )
                StatusHeader(
                    snapshot = snapshot,
                    largeText = largeText,
                    modifier = GlanceModifier,
                    statusSizeSp = if (largeText) 7f else 10f,
                )
            }
            Spacer(GlanceModifier.width(6.dp))
            StepButton(
                modifier = GlanceModifier.width(48.dp).height(48.dp),
                label = "−5",
                enabled = canControl && volume != null && volume > 0,
                delta = -5,
                largeText = largeText,
            )
            Spacer(GlanceModifier.width(4.dp))
            StepButton(
                modifier = GlanceModifier.width(48.dp).height(48.dp),
                label = "+5",
                enabled = canControl && volume != null && volume < 100,
                delta = 5,
                largeText = largeText,
            )
            if (showMute) {
                Spacer(GlanceModifier.width(4.dp))
                MuteChip(snapshot, canControl && snapshot.muted != null)
            }
            Spacer(GlanceModifier.width(4.dp))
            PowerChip(snapshot, interactive && snapshot.powerOn != null)
        }
    }
}

val FeatureKey = ActionParameters.Key<String>("feature")
val DeltaKey = ActionParameters.Key<Int>("delta")

class ToggleFeatureAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val key = parameters[FeatureKey] ?: return
        val feature = SoundbarFeature.byWireKey[key] ?: return
        val container = (context.applicationContext as BravissimaApplication).container
        container.surfaceActions.toggleFeature(feature, glanceId)
    }
}

class AdjustVolumeAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val delta = parameters[DeltaKey] ?: return
        val container = (context.applicationContext as BravissimaApplication).container
        container.surfaceActions.adjustVolume(delta, glanceId)
    }
}

class RetryWidgetAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val container = (context.applicationContext as BravissimaApplication).container
        container.surfaceActions.retry(glanceId)
    }
}
