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
import androidx.glance.background
import androidx.glance.currentState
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
import dev.sebastiano.bravissima.quick.QuickControlsActivity
import dev.sebastiano.bravissima.quick.QuickSurfaceProjector
import dev.sebastiano.bravissima.quick.SurfaceSnapshot

class SoundbarWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SoundbarWidget()
}

/**
 * Responsive home/lock-screen widget driven by the shared surface snapshot. Small sizes
 * show the number, −5, +5 and Mute (or Turn on in standby); Power appears only on the
 * tall layout. No "On" status: normal state shows the soundbar glyph or device name,
 * exceptions show Muted/Reconnecting…/Unreachable.
 */
class SoundbarWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            @Suppress("UNUSED_VARIABLE")
            val revision = currentState(WidgetUpdater.RevisionKey) ?: 0
            val localContext = LocalContext.current
            val app = localContext.applicationContext as BravissimaApplication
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
            val openAppIntent = Intent(localContext, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            val popupIntent = Intent(localContext, QuickControlsActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            val size = LocalSize.current
            val fontScale = localContext.resources.configuration.fontScale
            val largeText = fontScale >= 1.5f
            val tooSmall = size.width < 140.dp || size.height < 64.dp
            val variant = WidgetLayoutPolicy.choose(
                widthDp = size.width.value,
                heightDp = size.height.value,
                fontScale = fontScale,
                configured = configured,
                unreachable = snapshot.unreachable,
            )
            GlanceTheme {
                when {
                    !configured -> SetupWidget(openAppIntent, largeText)
                    snapshot.unreachable && tooSmall -> ForcedSmallWidget(snapshot, largeText, popupIntent, forceStatus = "Unreachable")
                    snapshot.unreachable -> UnreachableWidget(snapshot, size, largeText, popupIntent)
                    snapshot.reconnecting && tooSmall -> ForcedSmallWidget(snapshot, largeText, popupIntent, forceStatus = "Reconnecting…")
                    snapshot.reconnecting -> ReconnectingWidget(snapshot, size, largeText, popupIntent)
                    variant == WidgetVariant.TOO_SMALL -> ForcedSmallWidget(snapshot, largeText, popupIntent)
                    snapshot.powerOn == false && variant != WidgetVariant.TALL ->
                        SmallStandbyWidget(snapshot, variant, largeText, popupIntent)
                    variant == WidgetVariant.TALL -> TallWidget(snapshot, size, largeText, popupIntent)
                    variant == WidgetVariant.LAUNCHER_2X2 -> Launcher2x2Widget(snapshot, size, largeText, popupIntent)
                    variant == WidgetVariant.COMPACT_150 -> Compact150Widget(snapshot, largeText, popupIntent)
                    variant == WidgetVariant.STRIP -> StripWidget(snapshot, largeText, popupIntent)
                    else -> NarrowStripWidget(snapshot, largeText, popupIntent)
                }
            }
        }
    }
}

/** 200% text must never shrink the numeric readout; keep rendered size at least 110% of 100%. */
private fun numberFont(normal: Float, largeText: Boolean): Float =
    if (largeText) normal * 0.55f else normal

private fun smallStatusText(snapshot: SurfaceSnapshot): String? = when {
    snapshot.muted == true && snapshot.powerOn == true -> "Muted"
    snapshot.reconnecting -> "Reconnecting…"
    snapshot.powerOn == false -> "Standby"
    else -> null
}

private fun headerLabel(snapshot: SurfaceSnapshot): String = smallStatusText(snapshot) ?: snapshot.name

@Composable
private fun WidgetSurface(content: @Composable () -> Unit) {
    Box(
        modifier = GlanceModifier.fillMaxSize()
            .background(GlanceTheme.colors.surface)
            .cornerRadius(26.dp),
    ) { content() }
}

@Composable
private fun SoundbarGlyph(contentDescription: String, sizeDp: Dp = 16.dp) {
    Image(
        provider = ImageProvider(R.drawable.ic_settings_soundbar),
        contentDescription = contentDescription,
        colorFilter = ColorFilter.tint(GlanceTheme.colors.onSurfaceVariant),
        modifier = GlanceModifier.size(sizeDp),
    )
}

@Composable
private fun SetupWidget(openAppIntent: Intent, largeText: Boolean) {
    WidgetSurface {
        Box(
            modifier = GlanceModifier.fillMaxSize().padding(8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = GlanceModifier
                    .background(GlanceTheme.colors.primary)
                    .cornerRadius(16.dp)
                    .clickable(actionStartActivity(openAppIntent))
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Set up soundbar",
                    maxLines = 2,
                    style = TextStyle(
                        color = GlanceTheme.colors.onPrimary,
                        fontSize = if (largeText) 12.sp else 14.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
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
                fontSize = if (largeText) 11.sp else 14.sp,
                fontWeight = FontWeight.Bold,
            ),
        )
    }
}

@Composable
private fun TurnOnButton(modifier: GlanceModifier, largeText: Boolean) {
    val action = actionRunCallback<ToggleFeatureAction>(
        actionParametersOf(FeatureKey to SoundbarFeature.POWER.wireKey),
    )
    Box(
        modifier = modifier
            .height(48.dp)
            .background(GlanceTheme.colors.primary)
            .cornerRadius(16.dp)
            .clickable(action),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "Turn on",
            maxLines = 1,
            style = TextStyle(
                color = GlanceTheme.colors.onPrimary,
                fontSize = if (largeText) 11.sp else 14.sp,
                fontWeight = FontWeight.Bold,
            ),
        )
    }
}

@Composable
private fun UnreachableWidget(
    snapshot: SurfaceSnapshot,
    size: DpSize,
    largeText: Boolean,
    popupIntent: Intent,
) {
    val strip = size.width >= 200.dp && size.height < 150.dp
    WidgetSurface {
        if (strip) {
            Row(
                modifier = GlanceModifier.fillMaxSize().padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = GlanceModifier.defaultWeight().clickable(actionStartActivity(popupIntent)),
                ) {
                    Text(
                        text = snapshot.name,
                        maxLines = 1,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurfaceVariant,
                            fontSize = if (largeText) 7.sp else 10.sp,
                        ),
                    )
                    Text(
                        text = "Unreachable",
                        maxLines = 1,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = if (largeText) 8.sp else 13.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
                Spacer(GlanceModifier.width(8.dp))
                RetryButton(modifier = GlanceModifier.width(96.dp).height(48.dp), largeText = largeText)
            }
        } else {
            Box(
                modifier = GlanceModifier.fillMaxSize().padding(8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = snapshot.name,
                        modifier = GlanceModifier.clickable(actionStartActivity(popupIntent)),
                        maxLines = 1,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurfaceVariant,
                            fontSize = if (largeText) 8.sp else 12.sp,
                        ),
                    )
                    Text(
                        text = "Unreachable",
                        modifier = GlanceModifier.clickable(actionStartActivity(popupIntent)),
                        maxLines = 1,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = if (largeText) 10.sp else 16.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                    Spacer(GlanceModifier.height(8.dp))
                    RetryButton(
                        modifier = GlanceModifier.width(120.dp).height(48.dp),
                        largeText = largeText,
                    )
                }
            }
        }
    }
}

@Composable
private fun ReconnectingWidget(
    snapshot: SurfaceSnapshot,
    size: DpSize,
    largeText: Boolean,
    popupIntent: Intent,
) {
    val strip = size.width >= 200.dp && size.height < 150.dp
    WidgetSurface {
        if (strip) {
            Row(
                modifier = GlanceModifier.fillMaxSize().padding(horizontal = 8.dp)
                    .clickable(actionStartActivity(popupIntent)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = snapshot.name,
                        maxLines = 1,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurfaceVariant,
                            fontSize = if (largeText) 7.sp else 10.sp,
                        ),
                    )
                    Text(
                        text = "Reconnecting…",
                        maxLines = 1,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = if (largeText) 8.sp else 13.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
            }
        } else {
            Box(
                modifier = GlanceModifier.fillMaxSize().padding(8.dp)
                    .clickable(actionStartActivity(popupIntent)),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = snapshot.name,
                        maxLines = 1,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurfaceVariant,
                            fontSize = if (largeText) 8.sp else 12.sp,
                        ),
                    )
                    Text(
                        text = "Reconnecting…",
                        maxLines = 1,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = if (largeText) 10.sp else 16.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun ForcedSmallWidget(
    snapshot: SurfaceSnapshot,
    largeText: Boolean,
    popupIntent: Intent,
    forceStatus: String? = null,
) {
    val label = forceStatus ?: smallStatusText(snapshot)
    val volume = snapshot.volume
    WidgetSurface {
        Box(
            modifier = GlanceModifier.fillMaxSize()
                .clickable(actionStartActivity(popupIntent))
                .padding(2.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SoundbarGlyph(snapshot.name, sizeDp = 14.dp)
                Spacer(GlanceModifier.width(4.dp))
                if (label != null) {
                    Text(
                        text = label,
                        maxLines = 1,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = if (largeText) 7.sp else 11.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                } else {
                    Text(
                        text = volume?.let { "$it" } ?: "—",
                        maxLines = 1,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = numberFont(18f, largeText).sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun PowerChip(snapshot: SurfaceSnapshot, enabled: Boolean) {
    val standby = snapshot.powerOn == false
    val bg = when {
        !enabled -> GlanceTheme.colors.surfaceVariant
        standby -> GlanceTheme.colors.primary
        else -> GlanceTheme.colors.secondaryContainer
    }
    val fg = when {
        !enabled -> GlanceTheme.colors.onSurfaceVariant
        standby -> GlanceTheme.colors.onPrimary
        else -> GlanceTheme.colors.onSecondaryContainer
    }
    val action = actionRunCallback<ToggleFeatureAction>(
        actionParametersOf(FeatureKey to SoundbarFeature.POWER.wireKey),
    )
    var modifier = GlanceModifier.size(48.dp).background(bg).cornerRadius(16.dp)
    if (enabled) modifier = modifier.clickable(action)
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Image(
            provider = ImageProvider(R.drawable.ic_widget_power),
            contentDescription = if (standby) "Turn soundbar on" else "Turn soundbar off",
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
            provider = ImageProvider(
                if (muted) R.drawable.ic_widget_mute else R.drawable.ic_widget_volume_up,
            ),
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
    fontSizeNormal: Float = 16f,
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
                fontSize = numberFont(fontSizeNormal, largeText).sp,
                fontWeight = FontWeight.Bold,
            ),
        )
    }
}

@Composable
private fun VolumeNumber(
    volume: Int?,
    largeText: Boolean,
    normalFont: Float,
    color: androidx.glance.unit.ColorProvider = GlanceTheme.colors.onSurface,
    modifier: GlanceModifier,
) {
    Text(
        text = volume?.let { "$it" } ?: "—",
        modifier = modifier,
        maxLines = 1,
        style = TextStyle(
            color = color,
            fontSize = numberFont(normalFont, largeText).sp,
            fontWeight = FontWeight.Bold,
        ),
    )
}

/** Tall: name/status, Mute, Power on top; then −5, number, +5 filling the remaining height. */
@Composable
private fun TallWidget(
    snapshot: SurfaceSnapshot,
    size: DpSize,
    largeText: Boolean,
    popupIntent: Intent,
) {
    val interactive = snapshot.available && !snapshot.unreachable && !snapshot.reconnecting
    val powerOn = snapshot.powerOn
    val canControl = interactive && powerOn != false
    val volume = snapshot.volume
    val stepHeight = 48.dp
    WidgetSurface {
        Column(modifier = GlanceModifier.fillMaxSize().padding(8.dp)) {
            Row(
                modifier = GlanceModifier.fillMaxWidth().height(48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (largeText) {
                    Spacer(GlanceModifier.defaultWeight())
                } else {
                    Text(
                        text = headerLabel(snapshot),
                        modifier = GlanceModifier.defaultWeight()
                            .clickable(actionStartActivity(popupIntent)),
                        maxLines = 2,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
                MuteChip(snapshot, canControl && snapshot.muted != null)
                Spacer(GlanceModifier.width(8.dp))
                PowerChip(snapshot, interactive && powerOn != null)
            }
            Spacer(GlanceModifier.height(8.dp))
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
                    fontSizeNormal = 18f,
                )
                Spacer(GlanceModifier.width(8.dp))
                Box(
                    modifier = GlanceModifier.defaultWeight().fillMaxHeight()
                        .clickable(actionStartActivity(popupIntent)),
                    contentAlignment = Alignment.Center,
                ) {
                    VolumeNumber(
                        volume = volume,
                        largeText = largeText,
                        normalFont = 40f,
                        color = if (powerOn == false) GlanceTheme.colors.onSurfaceVariant else GlanceTheme.colors.onSurface,
                        modifier = GlanceModifier,
                    )
                }
                Spacer(GlanceModifier.width(8.dp))
                StepButton(
                    modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
                    label = "+5",
                    enabled = canControl && volume != null && volume < 100,
                    delta = 5,
                    largeText = largeText,
                    fontSizeNormal = 18f,
                )
            }
        }
    }
}

/** Launcher 2×2: name/glyph and number with Mute, then −5/+5; no Power. */
@Composable
private fun Launcher2x2Widget(
    snapshot: SurfaceSnapshot,
    size: DpSize,
    largeText: Boolean,
    popupIntent: Intent,
) {
    val interactive = snapshot.available && !snapshot.reconnecting && !snapshot.unreachable
    val canControl = interactive && snapshot.powerOn != false
    val volume = snapshot.volume
    val tallLauncher = size.width >= 165.dp && size.height >= 190.dp
    WidgetSurface {
        Column(modifier = GlanceModifier.fillMaxSize().padding(8.dp)) {
            if (tallLauncher) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth().height(48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = headerLabel(snapshot),
                        modifier = GlanceModifier.defaultWeight()
                            .clickable(actionStartActivity(popupIntent)),
                        maxLines = 2,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = if (largeText) 7.sp else 13.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                    MuteChip(snapshot, canControl && snapshot.muted != null)
                }
                Box(
                    modifier = GlanceModifier.fillMaxWidth().defaultWeight()
                        .clickable(actionStartActivity(popupIntent)),
                    contentAlignment = Alignment.Center,
                ) {
                    VolumeNumber(
                        volume = volume,
                        largeText = largeText,
                        normalFont = 42f,
                        modifier = GlanceModifier,
                    )
                }
            } else {
                Row(
                    modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = GlanceModifier.defaultWeight()
                            .clickable(actionStartActivity(popupIntent)),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        val status = smallStatusText(snapshot)
                        if (status == "Muted") {
                            Text(
                                text = "Muted",
                                maxLines = 1,
                                style = TextStyle(
                                    color = GlanceTheme.colors.onSurfaceVariant,
                                    fontSize = if (largeText) 7.sp else 11.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                            )
                        } else {
                            SoundbarGlyph(snapshot.name, sizeDp = 24.dp)
                        }
                        Spacer(GlanceModifier.height(6.dp))
                        VolumeNumber(
                            volume = volume,
                            largeText = largeText,
                            normalFont = 30f,
                            modifier = GlanceModifier,
                        )
                    }
                    Spacer(GlanceModifier.width(8.dp))
                    MuteChip(snapshot, canControl && snapshot.muted != null)
                }
            }
            Spacer(GlanceModifier.height(8.dp))
            Row(
                modifier = GlanceModifier.fillMaxWidth().height(if (tallLauncher) 56.dp else 48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StepButton(
                    modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
                    label = "−5",
                    enabled = canControl && volume != null && volume > 0,
                    delta = -5,
                    largeText = largeText,
                    fontSizeNormal = if (tallLauncher) 18f else 16f,
                )
                Spacer(GlanceModifier.width(8.dp))
                StepButton(
                    modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
                    label = "+5",
                    enabled = canControl && volume != null && volume < 100,
                    delta = 5,
                    largeText = largeText,
                    fontSizeNormal = if (tallLauncher) 18f else 16f,
                )
            }
        }
    }
}

/** About 150×150: glyph/Muted and number with Mute, then −5/+5; no Power. */
@Composable
private fun Compact150Widget(
    snapshot: SurfaceSnapshot,
    largeText: Boolean,
    popupIntent: Intent,
) {
    val interactive = snapshot.available && !snapshot.reconnecting && !snapshot.unreachable
    val canControl = interactive && snapshot.powerOn != false
    val volume = snapshot.volume
    WidgetSurface {
        Column(modifier = GlanceModifier.fillMaxSize().padding(8.dp)) {
            Row(
                modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = GlanceModifier.defaultWeight()
                        .clickable(actionStartActivity(popupIntent)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (snapshot.muted == true) {
                        Text(
                            text = "Muted",
                            maxLines = 1,
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurfaceVariant,
                                fontSize = if (largeText) 6.sp else 10.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                        )
                    } else {
                        SoundbarGlyph(snapshot.name, sizeDp = 14.dp)
                    }
                    Spacer(GlanceModifier.height(2.dp))
                    VolumeNumber(
                        volume = volume,
                        largeText = largeText,
                        normalFont = 22f,
                        modifier = GlanceModifier,
                    )
                }
                Spacer(GlanceModifier.width(8.dp))
                MuteChip(snapshot, canControl && snapshot.muted != null)
            }
            Spacer(GlanceModifier.height(8.dp))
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
                    fontSizeNormal = 15f,
                )
                Spacer(GlanceModifier.width(8.dp))
                StepButton(
                    modifier = GlanceModifier.defaultWeight().height(48.dp),
                    label = "+5",
                    enabled = canControl && volume != null && volume < 100,
                    delta = 5,
                    largeText = largeText,
                    fontSizeNormal = 15f,
                )
            }
        }
    }
}

/** 4×1 strip: glyph/number or Muted, −5, +5 and Mute in one 48 dp row; no Power. */
@Composable
private fun StripWidget(
    snapshot: SurfaceSnapshot,
    largeText: Boolean,
    popupIntent: Intent,
) {
    val interactive = snapshot.available && !snapshot.reconnecting && !snapshot.unreachable
    val canControl = interactive && snapshot.powerOn != false
    val volume = snapshot.volume
    WidgetSurface {
        Row(
            modifier = GlanceModifier.fillMaxSize().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = GlanceModifier.defaultWeight().fillMaxHeight()
                    .clickable(actionStartActivity(popupIntent)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (snapshot.muted == true) {
                    Text(
                        text = "Muted",
                        maxLines = 1,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurfaceVariant,
                            fontSize = if (largeText) 5.sp else 9.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                    Spacer(GlanceModifier.width(2.dp))
                } else {
                    SoundbarGlyph(snapshot.name, sizeDp = 14.dp)
                    Spacer(GlanceModifier.width(2.dp))
                }
                VolumeNumber(
                    volume = volume,
                    largeText = largeText,
                    normalFont = 14f,
                    modifier = GlanceModifier,
                )
            }
            Spacer(GlanceModifier.width(8.dp))
            StepButton(
                modifier = GlanceModifier.width(48.dp).height(48.dp),
                label = "−5",
                enabled = canControl && volume != null && volume > 0,
                delta = -5,
                largeText = largeText,
                fontSizeNormal = 14f,
            )
            Spacer(GlanceModifier.width(8.dp))
            StepButton(
                modifier = GlanceModifier.width(48.dp).height(48.dp),
                label = "+5",
                enabled = canControl && volume != null && volume < 100,
                delta = 5,
                largeText = largeText,
                fontSizeNormal = 14f,
            )
            Spacer(GlanceModifier.width(8.dp))
            MuteChip(snapshot, canControl && snapshot.muted != null)
        }
    }
}

@Composable
private fun NarrowStripWidget(
    snapshot: SurfaceSnapshot,
    largeText: Boolean,
    popupIntent: Intent,
) {
    val interactive = snapshot.available && !snapshot.reconnecting && !snapshot.unreachable
    val canControl = interactive && snapshot.powerOn != false
    val volume = snapshot.volume
    WidgetSurface {
        Row(
            modifier = GlanceModifier.fillMaxSize().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = GlanceModifier.defaultWeight().fillMaxHeight()
                    .clickable(actionStartActivity(popupIntent)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SoundbarGlyph(snapshot.name, sizeDp = 14.dp)
                Spacer(GlanceModifier.width(4.dp))
                VolumeNumber(
                    volume = volume,
                    largeText = largeText,
                    normalFont = 20f,
                    modifier = GlanceModifier,
                )
            }
            Spacer(GlanceModifier.width(8.dp))
            MuteChip(snapshot, canControl && snapshot.muted != null)
        }
    }
}

/** Small sizes in standby replace the controls with one prominent Turn on action. */
@Composable
private fun SmallStandbyWidget(
    snapshot: SurfaceSnapshot,
    variant: WidgetVariant,
    largeText: Boolean,
    popupIntent: Intent,
) {
    val strip = variant == WidgetVariant.STRIP || variant == WidgetVariant.NARROW_STRIP
    WidgetSurface {
        if (strip) {
            Row(
                modifier = GlanceModifier.fillMaxSize().padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = GlanceModifier.defaultWeight().clickable(actionStartActivity(popupIntent)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SoundbarGlyph(snapshot.name, sizeDp = 14.dp)
                    if (!largeText) {
                        Spacer(GlanceModifier.width(6.dp))
                        Text(
                            text = snapshot.name,
                            maxLines = 1,
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurface,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                        )
                    }
                }
                Spacer(GlanceModifier.width(8.dp))
                TurnOnButton(modifier = GlanceModifier.width(96.dp), largeText = largeText)
            }
        } else {
            Box(
                modifier = GlanceModifier.fillMaxSize().padding(8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (!largeText) {
                        Text(
                            text = snapshot.name,
                            maxLines = 1,
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurfaceVariant,
                                fontSize = 12.sp,
                            ),
                        )
                        Spacer(GlanceModifier.height(4.dp))
                    } else {
                        SoundbarGlyph(snapshot.name, sizeDp = 18.dp)
                        Spacer(GlanceModifier.height(6.dp))
                    }
                    TurnOnButton(modifier = GlanceModifier.width(112.dp), largeText = largeText)
                }
            }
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
