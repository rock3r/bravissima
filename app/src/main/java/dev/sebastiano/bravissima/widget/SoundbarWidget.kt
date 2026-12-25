package dev.sebastiano.bravissima.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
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
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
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

private data class WidgetColors(
    val panel: ColorProvider,
    val panelHigh: ColorProvider,
    val ink: ColorProvider,
    val sub: ColorProvider,
    val line: ColorProvider,
    val accent: ColorProvider,
    val onAccent: ColorProvider,
    val hot: ColorProvider,
    val onHot: ColorProvider,
)

@Composable
private fun widgetColors(): WidgetColors {
    val c = LocalContext.current
    return WidgetColors(
        panel = ColorProvider(c.getColor(R.color.widget_panel)),
        panelHigh = ColorProvider(c.getColor(R.color.widget_panel_high)),
        ink = ColorProvider(c.getColor(R.color.widget_ink)),
        sub = ColorProvider(c.getColor(R.color.widget_sub)),
        line = ColorProvider(c.getColor(R.color.widget_line)),
        accent = ColorProvider(c.getColor(R.color.widget_accent)),
        onAccent = ColorProvider(c.getColor(R.color.widget_on_accent)),
        hot = ColorProvider(c.getColor(R.color.widget_hot)),
        onHot = ColorProvider(c.getColor(R.color.widget_on_hot)),
    )
}

/**
 * Responsive home/lock-screen widget using the same Signal Console language as the app:
 * theme-aware warm aluminium/graphite panel with hairline border, sans name, mono numbers,
 * console keys and stateful standby/mute/connecting states.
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
                    snapshot.unreachable -> StatusWidget(snapshot, size, largeText, popupIntent, "Unreachable", retry = true)
                    snapshot.reconnecting && tooSmall -> ForcedSmallWidget(snapshot, largeText, popupIntent, forceStatus = "Reconnecting…")
                    snapshot.reconnecting -> StatusWidget(snapshot, size, largeText, popupIntent, "Reconnecting…", retry = false)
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

private fun numberFont(normal: Float, largeText: Boolean): Float =
    if (largeText) normal * 0.62f else normal

private fun statusLabel(snapshot: SurfaceSnapshot, forceStatus: String? = null): String {
    if (forceStatus != null) return forceStatus
    return when {
        snapshot.reconnecting -> "Reconnecting…"
        snapshot.unreachable -> "Unreachable"
        snapshot.powerOn == false -> "Standby"
        snapshot.muted == true && snapshot.powerOn == true -> "Muted"
        snapshot.powerOn == true -> buildString {
            append("On")
            snapshot.input?.let { input ->
                val label = when (input) {
                    "tv" -> "TV"
                    "hdmi1" -> "HDMI"
                    "spotify" -> "Spotify"
                    "bluetooth" -> "Bluetooth"
                    else -> input.replaceFirstChar { it.uppercase() }
                }
                append(" · ").append(label)
            }
        }
        else -> "On"
    }
}

@Composable
private fun WidgetSurface(content: @Composable () -> Unit) {
    Box(
        modifier = GlanceModifier.fillMaxSize()
            .background(ImageProvider(R.drawable.widget_console_panel)),
    ) { content() }
}

@Composable
private fun WText(
    text: String,
    color: ColorProvider,
    size: Float,
    weight: FontWeight = FontWeight.Normal,
    mono: Boolean = false,
    maxLines: Int = 1,
    align: TextAlign = TextAlign.Start,
    modifier: GlanceModifier = GlanceModifier,
) {
    Text(
        text = text,
        modifier = modifier,
        maxLines = maxLines,
        style = TextStyle(
            color = color,
            fontSize = size.sp,
            fontWeight = weight,
            fontFamily = if (mono) FontFamily.Monospace else FontFamily.SansSerif,
            textAlign = align,
        ),
    )
}

@Composable
private fun WIcon(
    drawable: Int,
    tint: ColorProvider,
    description: String,
    modifier: GlanceModifier = GlanceModifier,
) {
    Image(
        provider = ImageProvider(drawable),
        contentDescription = description,
        colorFilter = ColorFilter.tint(tint),
        modifier = modifier,
    )
}

@Composable
private fun SetupWidget(openAppIntent: Intent, largeText: Boolean) {
    val c = widgetColors()
    WidgetSurface {
        Box(GlanceModifier.fillMaxSize().padding(8.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                WText("Bravissima", c.ink, if (largeText) 11f else 13f, FontWeight.Bold, maxLines = 2, align = TextAlign.Center)
                Spacer(GlanceModifier.height(8.dp))
                Box(
                    modifier = GlanceModifier
                        .background(ImageProvider(R.drawable.widget_console_key_hot))
                        .clickable(actionStartActivity(openAppIntent))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    WText("Set up soundbar", c.onHot, if (largeText) 9f else 13f, FontWeight.Bold, maxLines = 2, align = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun StatusWidget(
    snapshot: SurfaceSnapshot,
    size: DpSize,
    largeText: Boolean,
    popupIntent: Intent,
    status: String,
    retry: Boolean,
) {
    val c = widgetColors()
    val strip = size.width >= 200.dp && size.height < 150.dp
    WidgetSurface {
        if (strip) {
            Row(
                modifier = GlanceModifier.fillMaxSize().padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(GlanceModifier.defaultWeight().clickable(actionStartActivity(popupIntent))) {
                    WText(snapshot.name, c.ink, if (largeText) 8f else 12f, FontWeight.Bold)
                    WText(status, c.sub, if (largeText) 7f else 10f, mono = true)
                }
                if (retry) RetryKey(largeText)
            }
        } else {
            Box(GlanceModifier.fillMaxSize().padding(10.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    WText(snapshot.name, c.ink, if (largeText) 8f else 13f, FontWeight.Bold, maxLines = 2, align = TextAlign.Center, modifier = GlanceModifier.clickable(actionStartActivity(popupIntent)))
                    Spacer(GlanceModifier.height(2.dp))
                    WText(status, if (retry) c.hot else c.sub, if (largeText) 7f else 11f, FontWeight.Bold, mono = true)
                    if (retry) {
                        Spacer(GlanceModifier.height(8.dp))
                        RetryKey(largeText)
                    }
                }
            }
        }
    }
}

@Composable
private fun RetryKey(largeText: Boolean) {
    val c = widgetColors()
    val action = actionRunCallback<RetryWidgetAction>()
    Box(
        modifier = GlanceModifier
            .background(ImageProvider(R.drawable.widget_console_key_hot))
            .clickable(action)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        WText("Retry", c.onHot, if (largeText) 9f else 13f, FontWeight.Bold)
    }
}

@Composable
private fun ForcedSmallWidget(
    snapshot: SurfaceSnapshot,
    largeText: Boolean,
    popupIntent: Intent,
    forceStatus: String? = null,
) {
    val c = widgetColors()
    val label = forceStatus ?: if (snapshot.powerOn == false) "Standby" else if (snapshot.muted == true) "Muted" else snapshot.volume?.toString() ?: "—"
    WidgetSurface {
        Box(
            modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity(popupIntent)).padding(2.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WIcon(R.drawable.ic_settings_soundbar, c.sub, snapshot.name, GlanceModifier.size(14.dp))
                Spacer(GlanceModifier.width(4.dp))
                WText(label, c.ink, if (largeText) 7f else 11f, FontWeight.Bold, mono = true)
            }
        }
    }
}

@Composable
private fun PowerChip(snapshot: SurfaceSnapshot, enabled: Boolean, sizeDp: Int = 48) {
    val c = widgetColors()
    val standby = snapshot.powerOn == false
    val bg = if (standby) R.drawable.widget_console_key_hot else R.drawable.widget_console_key
    val fg = if (standby) c.onHot else c.ink
    val action = actionRunCallback<ToggleFeatureAction>(actionParametersOf(FeatureKey to SoundbarFeature.POWER.wireKey))
    var m = GlanceModifier.size(sizeDp.dp).background(ImageProvider(bg))
    if (enabled) m = m.clickable(action)
    m = m.padding(10.dp)
    Box(modifier = m, contentAlignment = Alignment.Center) {
        WIcon(R.drawable.ic_widget_power, if (enabled) fg else c.sub, if (standby) "Turn soundbar on" else "Turn soundbar off", GlanceModifier.size(20.dp))
    }
}

@Composable
private fun MuteChip(snapshot: SurfaceSnapshot, enabled: Boolean, sizeDp: Int = 48) {
    val c = widgetColors()
    val muted = snapshot.muted == true
    val bg = if (muted) R.drawable.widget_console_key_active else R.drawable.widget_console_key
    val fg = if (muted) c.onAccent else c.ink
    val action = actionRunCallback<ToggleFeatureAction>(actionParametersOf(FeatureKey to SoundbarFeature.MUTE.wireKey))
    var m = GlanceModifier.size(sizeDp.dp).background(ImageProvider(bg))
    if (enabled) m = m.clickable(action)
    m = m.padding(10.dp)
    Box(
        modifier = m,
        contentAlignment = Alignment.Center,
    ) {
        WIcon(
            if (muted) R.drawable.ic_widget_mute else R.drawable.ic_widget_volume_up,
            if (enabled) fg else c.sub,
            if (muted) "Unmute soundbar" else "Mute soundbar",
            GlanceModifier.size(20.dp),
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
    fontSizeNormal: Float = 15f,
) {
    val c = widgetColors()
    val action = actionRunCallback<AdjustVolumeAction>(actionParametersOf(DeltaKey to delta))
    var m = modifier.background(ImageProvider(R.drawable.widget_console_key))
    if (enabled) m = m.clickable(action)
    Box(
        modifier = m.padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        WText(label, if (enabled) c.ink else c.sub, numberFont(fontSizeNormal, largeText), FontWeight.Bold, mono = true)
    }
}

@Composable
private fun TurnOnWideKey(enabled: Boolean, heightDp: Int = 54) {
    val c = widgetColors()
    val action = actionRunCallback<ToggleFeatureAction>(actionParametersOf(FeatureKey to SoundbarFeature.POWER.wireKey))
    var m = GlanceModifier.fillMaxWidth().height(heightDp.dp).background(ImageProvider(R.drawable.widget_console_key_hot))
    if (enabled) m = m.clickable(action)
    Box(modifier = m, contentAlignment = Alignment.Center) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            WIcon(R.drawable.ic_widget_power, if (enabled) c.onHot else c.sub, "Turn soundbar on", GlanceModifier.size(18.dp))
            Spacer(GlanceModifier.width(8.dp))
            WText("Turn on", if (enabled) c.onHot else c.sub, 15f, FontWeight.Bold)
        }
    }
}

@Composable
private fun VolumeNumber(
    volume: Int?,
    largeText: Boolean,
    normalFont: Float,
    color: ColorProvider,
    modifier: GlanceModifier = GlanceModifier,
) {
    WText(
        text = volume?.toString() ?: "—",
        color = color,
        size = numberFont(normalFont, largeText),
        weight = FontWeight.Bold,
        mono = true,
        maxLines = 1,
        align = TextAlign.Center,
        modifier = modifier,
    )
}

@Composable
private fun VolumeMeter(volume: Int?, active: Boolean, widthDp: Int) {
    val c = widgetColors()
    val lit = ((volume ?: 0).coerceIn(0, 100) + 19) / 20
    Row(
        modifier = GlanceModifier.width(widthDp.dp).height(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(5) { i ->
            if (i > 0) Spacer(GlanceModifier.width(3.dp))
            Box(
                modifier = GlanceModifier.defaultWeight().fillMaxHeight()
                    .background(if (active && i < lit) c.accent else c.line)
                    .cornerRadius(1.dp),
            ) {}
        }
    }
}

@Composable
private fun StatusRow(snapshot: SurfaceSnapshot, largeText: Boolean, forceStatus: String? = null) {
    val c = widgetColors()
    val active = snapshot.powerOn != false && snapshot.unreachable.not() && snapshot.reconnecting.not() && snapshot.muted != true
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            GlanceModifier.size(6.dp)
                .background(if (active) c.accent else c.sub)
                .cornerRadius(1.dp),
        ) {}
        Spacer(GlanceModifier.width(5.dp))
        WText(
            statusLabel(snapshot, forceStatus),
            if (forceStatus == "Unreachable") c.sub else c.sub,
            if (largeText) 7f else 9f,
            FontWeight.Bold,
            mono = true,
        )
    }
}

@Composable
private fun TallWidget(
    snapshot: SurfaceSnapshot,
    size: DpSize,
    largeText: Boolean,
    popupIntent: Intent,
) {
    val c = widgetColors()
    val interactive = snapshot.available && !snapshot.unreachable && !snapshot.reconnecting
    val standby = snapshot.powerOn == false
    val canControl = interactive && !standby
    val volume = snapshot.volume
    val muted = snapshot.muted == true && !standby
    val tall = size.height >= 190.dp
    val stepHeight = if (tall) 60 else 48
    Column(
        modifier = GlanceModifier.fillMaxSize()
            .background(ImageProvider(R.drawable.widget_console_panel))
            .padding(10.dp),
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth().height(48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = GlanceModifier.defaultWeight().clickable(actionStartActivity(popupIntent)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WText(snapshot.name, c.ink, if (largeText) 9f else 13f, FontWeight.Bold, maxLines = 1)
                Spacer(GlanceModifier.height(2.dp))
                StatusRow(snapshot, largeText)
            }
            if (!standby) {
                MuteChip(snapshot, canControl && snapshot.muted != null)
                Spacer(GlanceModifier.width(6.dp))
                PowerChip(snapshot, interactive && snapshot.powerOn != null)
            }
        }
        Box(
            modifier = GlanceModifier.fillMaxWidth().defaultWeight().clickable(actionStartActivity(popupIntent)),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                VolumeNumber(
                    volume = volume,
                    largeText = largeText,
                    normalFont = if (standby || muted) 38f else 46f,
                    color = if (standby || muted) c.sub else c.ink,
                )
                Spacer(GlanceModifier.height(6.dp))
                VolumeMeter(volume, active = !standby && !muted, widthDp = if (size.width >= 260.dp) 150 else 116)
            }
        }
        Spacer(GlanceModifier.height(8.dp))
        if (standby) {
            TurnOnWideKey(enabled = interactive && snapshot.powerOn != null, heightDp = stepHeight)
        } else {
            Row(
                modifier = GlanceModifier.fillMaxWidth().height(stepHeight.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StepButton(
                    modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
                    label = "−5",
                    enabled = canControl && volume != null && volume > 0,
                    delta = -5,
                    largeText = largeText,
                    fontSizeNormal = 15f,
                )
                Spacer(GlanceModifier.width(8.dp))
                StepButton(
                    modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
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

@Composable
private fun Launcher2x2Widget(
    snapshot: SurfaceSnapshot,
    size: DpSize,
    largeText: Boolean,
    popupIntent: Intent,
) {
    val c = widgetColors()
    val interactive = snapshot.available && !snapshot.reconnecting && !snapshot.unreachable
    val canControl = interactive && snapshot.powerOn != false
    val volume = snapshot.volume
    val muted = snapshot.muted == true
    val tallLauncher = size.width >= 165.dp && size.height >= 190.dp
    Column(
        modifier = GlanceModifier.fillMaxSize()
            .background(ImageProvider(R.drawable.widget_console_panel))
            .padding(10.dp),
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth().height(48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = GlanceModifier.defaultWeight().clickable(actionStartActivity(popupIntent)),
            ) {
                WText(snapshot.name, c.ink, if (largeText) 8f else 12f, FontWeight.Bold, maxLines = 1)
                Spacer(GlanceModifier.height(2.dp))
                StatusRow(snapshot, largeText)
            }
            MuteChip(snapshot, canControl && snapshot.muted != null)
        }
        Box(
            modifier = GlanceModifier.fillMaxWidth().defaultWeight().clickable(actionStartActivity(popupIntent)),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                VolumeNumber(
                    volume = volume,
                    largeText = largeText,
                    normalFont = if (tallLauncher) 38f else 30f,
                    color = if (muted) c.sub else c.ink,
                )
                Spacer(GlanceModifier.height(4.dp))
                VolumeMeter(volume, active = !muted, widthDp = if (tallLauncher) 110 else 88)
            }
        }
        Spacer(GlanceModifier.height(8.dp))
        Row(
            modifier = GlanceModifier.fillMaxWidth().height(if (tallLauncher) 52.dp else 46.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StepButton(
                modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
                label = "−5",
                enabled = canControl && volume != null && volume > 0,
                delta = -5,
                largeText = largeText,
                fontSizeNormal = if (tallLauncher) 14f else 12f,
            )
            Spacer(GlanceModifier.width(6.dp))
            StepButton(
                modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
                label = "+5",
                enabled = canControl && volume != null && volume < 100,
                delta = 5,
                largeText = largeText,
                fontSizeNormal = if (tallLauncher) 14f else 12f,
            )
        }
    }
}

@Composable
private fun Compact150Widget(
    snapshot: SurfaceSnapshot,
    largeText: Boolean,
    popupIntent: Intent,
) {
    val c = widgetColors()
    val interactive = snapshot.available && !snapshot.reconnecting && !snapshot.unreachable
    val canControl = interactive && snapshot.powerOn != false
    val volume = snapshot.volume
    val muted = snapshot.muted == true
    Column(
        modifier = GlanceModifier.fillMaxSize()
            .background(ImageProvider(R.drawable.widget_console_panel))
            .padding(8.dp),
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth().height(40.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WText(snapshot.name, c.ink, if (largeText) 7f else 10f, FontWeight.Bold, modifier = GlanceModifier.defaultWeight().clickable(actionStartActivity(popupIntent)))
            MuteChip(snapshot, canControl && snapshot.muted != null, sizeDp = 40)
        }
        Box(
            modifier = GlanceModifier.fillMaxWidth().defaultWeight().clickable(actionStartActivity(popupIntent)),
            contentAlignment = Alignment.Center,
        ) {
            VolumeNumber(volume, largeText, 26f, if (muted) c.sub else c.ink)
        }
        Row(
            modifier = GlanceModifier.fillMaxWidth().height(42.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StepButton(
                modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
                label = "−5",
                enabled = canControl && volume != null && volume > 0,
                delta = -5,
                largeText = largeText,
                fontSizeNormal = 11f,
            )
            Spacer(GlanceModifier.width(5.dp))
            StepButton(
                modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
                label = "+5",
                enabled = canControl && volume != null && volume < 100,
                delta = 5,
                largeText = largeText,
                fontSizeNormal = 11f,
            )
        }
    }
}

@Composable
private fun StripWidget(snapshot: SurfaceSnapshot, largeText: Boolean, popupIntent: Intent) {
    val c = widgetColors()
    val interactive = snapshot.available && !snapshot.reconnecting && !snapshot.unreachable
    val canControl = interactive && snapshot.powerOn != false
    val volume = snapshot.volume
    val muted = snapshot.muted == true
    Row(
        modifier = GlanceModifier.fillMaxSize()
            .background(ImageProvider(R.drawable.widget_console_panel))
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = GlanceModifier.defaultWeight().fillMaxHeight().clickable(actionStartActivity(popupIntent)).padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WText(snapshot.name, c.ink, if (largeText) 8f else 11f, FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                VolumeNumber(volume, largeText, 15f, if (muted) c.sub else c.ink)
                Spacer(GlanceModifier.width(6.dp))
                WText(statusLabel(snapshot), c.sub, if (largeText) 6f else 8f, FontWeight.Bold, mono = true)
            }
        }
        MuteChip(snapshot, canControl && snapshot.muted != null, sizeDp = 44)
        Spacer(GlanceModifier.width(5.dp))
        StepButton(
            modifier = GlanceModifier.size(44.dp),
            label = "−5",
            enabled = canControl && volume != null && volume > 0,
            delta = -5,
            largeText = largeText,
            fontSizeNormal = 11f,
        )
        Spacer(GlanceModifier.width(5.dp))
        StepButton(
            modifier = GlanceModifier.size(44.dp),
            label = "+5",
            enabled = canControl && volume != null && volume < 100,
            delta = 5,
            largeText = largeText,
            fontSizeNormal = 11f,
        )
    }
}

@Composable
private fun NarrowStripWidget(snapshot: SurfaceSnapshot, largeText: Boolean, popupIntent: Intent) {
    val c = widgetColors()
    val interactive = snapshot.available && !snapshot.reconnecting && !snapshot.unreachable
    val canControl = interactive && snapshot.powerOn != false
    val volume = snapshot.volume
    val muted = snapshot.muted == true
    Row(
        modifier = GlanceModifier.fillMaxSize()
            .background(ImageProvider(R.drawable.widget_console_panel))
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = GlanceModifier.defaultWeight().fillMaxHeight().clickable(actionStartActivity(popupIntent)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WIcon(R.drawable.ic_settings_soundbar, c.sub, snapshot.name, GlanceModifier.size(14.dp))
            Spacer(GlanceModifier.width(4.dp))
            VolumeNumber(volume, largeText, 18f, if (muted) c.sub else c.ink)
        }
        MuteChip(snapshot, canControl && snapshot.muted != null, sizeDp = 44)
    }
}

@Composable
private fun SmallStandbyWidget(
    snapshot: SurfaceSnapshot,
    variant: WidgetVariant,
    largeText: Boolean,
    popupIntent: Intent,
) {
    val c = widgetColors()
    val strip = variant == WidgetVariant.STRIP || variant == WidgetVariant.NARROW_STRIP
    val action = actionRunCallback<ToggleFeatureAction>(actionParametersOf(FeatureKey to SoundbarFeature.POWER.wireKey))
    WidgetSurface {
        if (strip) {
            Row(
                modifier = GlanceModifier.fillMaxSize().padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = GlanceModifier.defaultWeight().clickable(actionStartActivity(popupIntent)),
                ) {
                    WText(snapshot.name, c.ink, if (largeText) 8f else 11f, FontWeight.Bold, maxLines = 1)
                    StatusRow(snapshot, largeText)
                }
                Spacer(GlanceModifier.width(8.dp))
                Box(
                    modifier = GlanceModifier.height(44.dp)
                        .background(ImageProvider(R.drawable.widget_console_key_hot))
                        .clickable(action)
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    WText("Turn on", c.onHot, if (largeText) 8f else 12f, FontWeight.Bold)
                }
            }
        } else {
            Box(GlanceModifier.fillMaxSize().padding(8.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    WText(snapshot.name, c.ink, if (largeText) 8f else 12f, FontWeight.Bold, maxLines = 1, modifier = GlanceModifier.clickable(actionStartActivity(popupIntent)))
                    Spacer(GlanceModifier.height(2.dp))
                    StatusRow(snapshot, largeText)
                    Spacer(GlanceModifier.height(8.dp))
                    Box(
                        modifier = GlanceModifier
                            .background(ImageProvider(R.drawable.widget_console_key_hot))
                            .clickable(action)
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                    ) {
                        WText("Turn on", c.onHot, if (largeText) 9f else 13f, FontWeight.Bold)
                    }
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
