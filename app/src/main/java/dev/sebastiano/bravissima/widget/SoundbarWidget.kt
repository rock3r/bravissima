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
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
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
import dev.sebastiano.bravissima.protocol.model.FeatureValue
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.protocol.model.levelOrNull
import dev.sebastiano.bravissima.quick.QuickSurfaceProjector
import dev.sebastiano.bravissima.quick.SurfaceSnapshot

class SoundbarWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SoundbarWidget()
}

/**
 * Compact 2×2 and wide 4×1 home-screen widget. Reads the shared warm cache first so a cold
 * process never flashes "Connecting…" over known state; every action runs a bounded
 * connect/action against the soundbar and refreshes the widget.
 */
class SoundbarWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(
            DpSize(110.dp, 110.dp),
            DpSize(150.dp, 150.dp),
            DpSize(250.dp, 56.dp),
        ),
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as BravissimaApplication
        val repository = app.container.repository
        val cache = app.container.surfaceCache
        val snapshot = QuickSurfaceProjector.display(repository.state.value, cache.read())
        val openAppIntent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        provideContent {
            val size = LocalSize.current
            val wide = size.width >= 220.dp
            GlanceTheme {
                if (wide) {
                    WideWidget(snapshot, openAppIntent)
                } else {
                    CompactWidget(snapshot, openAppIntent)
                }
            }
        }
    }
}

@Composable
private fun CompactWidget(snapshot: SurfaceSnapshot, openAppIntent: Intent) {
    val canControl = snapshot.available && snapshot.powerOn != false
    val size = LocalSize.current
    val showBigVolume = size.height >= 132.dp
    Column(
        modifier = GlanceModifier.fillMaxSize()
            .background(GlanceTheme.colors.surface)
            .padding(6.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth().height(48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = GlanceModifier.defaultWeight().height(48.dp)
                    .clickable(actionStartActivity(openAppIntent))
                    .padding(start = 4.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Column {
                    Text(
                        text = snapshot.name,
                        maxLines = 1,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                    Text(
                        text = compactStatus(snapshot),
                        maxLines = 1,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurfaceVariant,
                            fontSize = 10.sp,
                        ),
                    )
                }
            }
            IconChip(
                iconRes = R.drawable.ic_tile_power,
                contentDescription = if (snapshot.powerOn == true) "Turn soundbar off" else "Turn soundbar on",
                enabled = snapshot.available && snapshot.powerOn != null,
                action = actionRunCallback<ToggleFeatureAction>(
                    actionParametersOf(FeatureKey to SoundbarFeature.POWER.wireKey),
                ),
            )
        }
        if (showBigVolume) {
            Row(
                modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = GlanceModifier.defaultWeight().height(48.dp)
                        .clickable(actionStartActivity(openAppIntent)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = snapshot.volume?.let { "${it}" } ?: "—",
                        maxLines = 1,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
            }
        } else {
            Spacer(GlanceModifier.height(2.dp))
        }
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            VolumeStepChip(
                modifier = GlanceModifier.defaultWeight(),
                iconRes = R.drawable.ic_widget_minus,
                label = "Decrease volume",
                enabled = canControl && snapshot.volume != null && snapshot.volume > 0,
                delta = -5,
            )
            Spacer(GlanceModifier.width(4.dp))
            VolumeStepChip(
                modifier = GlanceModifier.defaultWeight(),
                iconRes = R.drawable.ic_widget_plus,
                label = "Increase volume",
                enabled = canControl && snapshot.volume != null && snapshot.volume < 100,
                delta = 5,
            )
        }
    }
}

@Composable
private fun WideWidget(snapshot: SurfaceSnapshot, openAppIntent: Intent) {
    val canControl = snapshot.available && snapshot.powerOn != false
    Row(
        modifier = GlanceModifier.fillMaxSize()
            .background(GlanceTheme.colors.surface)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = GlanceModifier.defaultWeight().height(48.dp)
                .clickable(actionStartActivity(openAppIntent))
                .padding(start = 4.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Column {
                Text(
                    text = snapshot.volume?.let { "${it}" } ?: "—",
                    maxLines = 1,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                Text(
                    text = compactStatus(snapshot),
                    maxLines = 1,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 10.sp,
                    ),
                )
            }
        }
        IconChip(
            iconRes = R.drawable.ic_tile_power,
            contentDescription = if (snapshot.powerOn == true) "Turn soundbar off" else "Turn soundbar on",
            enabled = snapshot.available && snapshot.powerOn != null,
            action = actionRunCallback<ToggleFeatureAction>(
                actionParametersOf(FeatureKey to SoundbarFeature.POWER.wireKey),
            ),
        )
        Spacer(GlanceModifier.width(4.dp))
        IconChip(
            iconRes = R.drawable.ic_widget_mute,
            contentDescription = if (snapshot.muted == true) "Unmute soundbar" else "Mute soundbar",
            enabled = canControl && snapshot.muted != null,
            action = actionRunCallback<ToggleFeatureAction>(
                actionParametersOf(FeatureKey to SoundbarFeature.MUTE.wireKey),
            ),
        )
        if (snapshot.supportsNightMode) {
            Spacer(GlanceModifier.width(4.dp))
            IconChip(
                iconRes = R.drawable.ic_tile_night,
                contentDescription = if (snapshot.nightMode == true) "Turn Night mode off" else "Turn Night mode on",
                enabled = canControl,
                action = actionRunCallback<ToggleFeatureAction>(
                    actionParametersOf(FeatureKey to SoundbarFeature.NIGHT_MODE.wireKey),
                ),
            )
        }
    }
}

private fun compactStatus(snapshot: SurfaceSnapshot): String = when {
    !snapshot.available -> "Offline"
    !snapshot.live -> "Last seen" + (snapshot.volume?.let { " · $it" } ?: "")
    snapshot.powerOn == true -> buildString {
        append("On")
        snapshot.volume?.let { append(" · $it") }
        if (snapshot.muted == true) append(" · Muted")
    }
    snapshot.powerOn == false -> "Standby"
    else -> "Connected"
}

@Composable
private fun IconChip(
    iconRes: Int,
    contentDescription: String,
    enabled: Boolean,
    action: androidx.glance.action.Action,
) {
    var modifier = GlanceModifier.size(48.dp)
    modifier = if (enabled) {
        modifier.background(GlanceTheme.colors.secondaryContainer).clickable(action)
    } else {
        modifier.background(GlanceTheme.colors.surfaceVariant)
    }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Image(
            provider = ImageProvider(iconRes),
            contentDescription = contentDescription,
            colorFilter = ColorFilter.tint(
                if (enabled) GlanceTheme.colors.onSecondaryContainer else GlanceTheme.colors.onSurfaceVariant,
            ),
            modifier = GlanceModifier.size(22.dp),
        )
    }
}

@Composable
private fun VolumeStepChip(
    modifier: GlanceModifier,
    iconRes: Int,
    label: String,
    enabled: Boolean,
    delta: Int,
) {
    val action = actionRunCallback<AdjustVolumeAction>(actionParametersOf(DeltaKey to delta))
    var chipModifier = modifier.height(48.dp)
    chipModifier = if (enabled) {
        chipModifier.background(GlanceTheme.colors.secondaryContainer).clickable(action)
    } else {
        chipModifier.background(GlanceTheme.colors.surfaceVariant)
    }
    Box(modifier = chipModifier, contentAlignment = Alignment.Center) {
        Image(
            provider = ImageProvider(iconRes),
            contentDescription = label,
            colorFilter = ColorFilter.tint(
                if (enabled) GlanceTheme.colors.onSecondaryContainer else GlanceTheme.colors.onSurfaceVariant,
            ),
            modifier = GlanceModifier.size(22.dp),
        )
    }
}

val FeatureKey = ActionParameters.Key<String>("feature")
val DeltaKey = ActionParameters.Key<Int>("delta")

class ToggleFeatureAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val key = parameters[FeatureKey] ?: return
        val feature = SoundbarFeature.byWireKey[key] ?: return
        val container = (context.applicationContext as BravissimaApplication).container
        val repository = container.repository
        if (repository.state.value.link != LinkPhase.CONNECTED) {
            repository.connectStored()
        }
        if (repository.state.value.link == LinkPhase.CONNECTED) {
            repository.toggle(feature)
        }
        SoundbarWidget().updateAll(context)
    }
}

class AdjustVolumeAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val delta = parameters[DeltaKey] ?: return
        val container = (context.applicationContext as BravissimaApplication).container
        val repository = container.repository
        if (repository.state.value.link != LinkPhase.CONNECTED) {
            repository.connectStored()
        }
        val state = repository.state.value
        val current = state.level(SoundbarFeature.VOLUME) ?: container.surfaceCache.read()?.volume ?: return
        if (state.powerOn == false) return
        val target = QuickSurfaceProjector.adjustVolume(current, delta, state.powerOn ?: true) ?: return
        repository.set(SoundbarFeature.VOLUME, FeatureValue.Level(target))
        SoundbarWidget().updateAll(context)
    }
}
