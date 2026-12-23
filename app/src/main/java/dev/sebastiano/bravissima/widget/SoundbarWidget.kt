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
import androidx.glance.appwidget.cornerRadius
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SoundbarWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SoundbarWidget()
}

/**
 * Compact 2×2 and wide 4×1 home-screen widget. Reads the shared warm cache first so a cold
 * process never flashes "Connecting…" over known state. Concentric rounded chips, app-like
 * type hierarchy, state sublabels and a single "Last seen · HH:mm" line.
 */
class SoundbarWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(
            DpSize(110.dp, 110.dp),
            DpSize(150.dp, 150.dp),
            DpSize(250.dp, 56.dp),
            DpSize(250.dp, 180.dp),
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
            val tall = size.width >= 200.dp && size.height >= 130.dp
            val wide = size.width >= 220.dp
            GlanceTheme {
                when {
                    tall -> TallWidget(snapshot, openAppIntent)
                    wide -> WideWidget(snapshot, openAppIntent)
                    else -> CompactWidget(snapshot, openAppIntent)
                }
            }
        }
    }
}

private fun statusText(snapshot: SurfaceSnapshot): String = when {
    !snapshot.available -> "Offline"
    !snapshot.live -> {
        val time = if (snapshot.updatedAtMillis > 0L) {
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(snapshot.updatedAtMillis))
        } else "—"
        "Last seen · $time"
    }
    snapshot.powerOn == true -> if (snapshot.muted == true) "On · Muted" else "On"
    snapshot.powerOn == false -> "Standby"
    else -> "Connected"
}

@Composable
private fun CompactWidget(snapshot: SurfaceSnapshot, openAppIntent: Intent) {
    val canControl = snapshot.available && snapshot.powerOn != false
    val size = LocalSize.current
    val showVolume = size.height >= 132.dp
    Column(
        modifier = GlanceModifier.fillMaxSize()
            .background(GlanceTheme.colors.surface)
            .cornerRadius(26.dp)
            .padding(4.dp),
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
                        maxLines = 2,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                    Text(
                        text = statusText(snapshot),
                        maxLines = 1,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurfaceVariant,
                            fontSize = 9.sp,
                        ),
                    )
                }
            }
            IconChip(
                iconRes = R.drawable.ic_tile_power,
                contentDescription = if (snapshot.powerOn == true) "Turn soundbar off" else "Turn soundbar on",
                enabled = snapshot.available && snapshot.powerOn != null,
                active = snapshot.powerOn == true,
                action = actionRunCallback<ToggleFeatureAction>(
                    actionParametersOf(FeatureKey to SoundbarFeature.POWER.wireKey),
                ),
            )
        }
        if (showVolume) {
            Row(
                modifier = GlanceModifier.fillMaxWidth().height(36.dp)
                    .clickable(actionStartActivity(openAppIntent))
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Volume",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 10.sp,
                    ),
                )
                Spacer(GlanceModifier.width(6.dp))
                Text(
                    text = snapshot.volume?.let { "${it}" } ?: "—",
                    maxLines = 1,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
        }
        Spacer(GlanceModifier.height(2.dp))
        Row(modifier = GlanceModifier.fillMaxWidth().height(48.dp)) {
            VolumeStepChip(
                modifier = GlanceModifier.defaultWeight(),
                enabled = canControl && snapshot.volume != null && snapshot.volume > 0,
                delta = -5,
            )
            Spacer(GlanceModifier.width(4.dp))
            VolumeStepChip(
                modifier = GlanceModifier.defaultWeight(),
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
            .cornerRadius(26.dp)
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
                    text = statusText(snapshot),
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
            active = snapshot.powerOn == true,
            action = actionRunCallback<ToggleFeatureAction>(
                actionParametersOf(FeatureKey to SoundbarFeature.POWER.wireKey),
            ),
        )
        Spacer(GlanceModifier.width(4.dp))
        VolumeStepChip(
            modifier = GlanceModifier.width(48.dp),
            enabled = canControl && snapshot.volume != null && snapshot.volume > 0,
            delta = -5,
        )
        Spacer(GlanceModifier.width(4.dp))
        VolumeStepChip(
            modifier = GlanceModifier.width(48.dp),
            enabled = canControl && snapshot.volume != null && snapshot.volume < 100,
            delta = 5,
        )
    }
}

/**
 * 4×3 / lockscreen-friendly layout: generous header, large volume readout and big tonal
 * power/mute/step controls. Fills the slot instead of leaving the wide strip half empty.
 */
@Composable
private fun TallWidget(snapshot: SurfaceSnapshot, openAppIntent: Intent) {
    val canControl = snapshot.available && snapshot.powerOn != false
    val quickToggles = buildList {
        if (snapshot.supportsSoundField) {
            add(Triple(SoundbarFeature.SOUND_FIELD, "Sound field", R.drawable.ic_tile_soundfield))
        }
        if (snapshot.supportsNightMode) {
            add(Triple(SoundbarFeature.NIGHT_MODE, "Night mode", R.drawable.ic_tile_night))
        }
        if (snapshot.supportsVoiceEnhancer && size < 2) {
            add(Triple(SoundbarFeature.VOICE_ENHANCER, "Voice", R.drawable.ic_tile_voice))
        }
    }.take(2)
    Column(
        modifier = GlanceModifier.fillMaxSize()
            .background(GlanceTheme.colors.surface)
            .cornerRadius(28.dp)
            .padding(12.dp),
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth().height(48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = GlanceModifier.defaultWeight().height(48.dp)
                    .clickable(actionStartActivity(openAppIntent))
                    .padding(start = 2.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Column {
                    Text(
                        text = snapshot.name,
                        maxLines = 2,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                    Text(
                        text = statusText(snapshot),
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
                active = snapshot.powerOn == true,
                action = actionRunCallback<ToggleFeatureAction>(
                    actionParametersOf(FeatureKey to SoundbarFeature.POWER.wireKey),
                ),
            )
            Spacer(GlanceModifier.width(4.dp))
            IconChip(
                iconRes = R.drawable.ic_widget_mute,
                contentDescription = if (snapshot.muted == true) "Unmute soundbar" else "Mute soundbar",
                enabled = canControl && snapshot.muted != null,
                active = snapshot.muted == true,
                action = actionRunCallback<ToggleFeatureAction>(
                    actionParametersOf(FeatureKey to SoundbarFeature.MUTE.wireKey),
                ),
            )
        }
        Spacer(GlanceModifier.defaultWeight())
        Row(
            modifier = GlanceModifier.fillMaxWidth().height(64.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = GlanceModifier.defaultWeight().height(56.dp)
                    .clickable(actionStartActivity(openAppIntent))
                    .padding(start = 2.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Column {
                    Text(
                        text = "Volume",
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurfaceVariant,
                            fontSize = 11.sp,
                        ),
                    )
                    Text(
                        text = snapshot.volume?.let { "$it" } ?: "—",
                        maxLines = 1,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = 44.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
            }
            VolumeStepChip(
                modifier = GlanceModifier.width(64.dp),
                enabled = canControl && snapshot.volume != null && snapshot.volume > 0,
                delta = -5,
            )
            Spacer(GlanceModifier.width(6.dp))
            VolumeStepChip(
                modifier = GlanceModifier.width(64.dp),
                enabled = canControl && snapshot.volume != null && snapshot.volume < 100,
                delta = 5,
            )
        }
        if (quickToggles.isNotEmpty()) {
            Spacer(GlanceModifier.defaultWeight())
            Row(modifier = GlanceModifier.fillMaxWidth().height(56.dp)) {
                quickToggles.forEachIndexed { index, (feature, label, iconRes) ->
                    if (index > 0) Spacer(GlanceModifier.width(6.dp))
                    val value = snapshot.toggleOf(feature)
                    LabelledToggleChip(
                        modifier = GlanceModifier.defaultWeight(),
                        label = label,
                        iconRes = iconRes,
                        active = value == true,
                        enabled = canControl && value != null,
                        action = actionRunCallback<ToggleFeatureAction>(
                            actionParametersOf(FeatureKey to feature.wireKey),
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun LabelledToggleChip(
    modifier: GlanceModifier,
    label: String,
    iconRes: Int,
    active: Boolean,
    enabled: Boolean,
    action: androidx.glance.action.Action,
) {
    val bg = when {
        !enabled -> GlanceTheme.colors.surfaceVariant
        active -> GlanceTheme.colors.primaryContainer
        else -> GlanceTheme.colors.secondaryContainer
    }
    val fg = when {
        !enabled -> GlanceTheme.colors.onSurfaceVariant
        active -> GlanceTheme.colors.onPrimaryContainer
        else -> GlanceTheme.colors.onSecondaryContainer
    }
    var chipModifier = modifier.height(56.dp).background(bg).cornerRadius(18.dp)
    if (enabled) chipModifier = chipModifier.clickable(action)
    Box(modifier = chipModifier, contentAlignment = Alignment.Center) {
        Row(
            modifier = GlanceModifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                provider = ImageProvider(iconRes),
                contentDescription = null,
                colorFilter = ColorFilter.tint(fg),
                modifier = GlanceModifier.size(20.dp),
            )
            Spacer(GlanceModifier.width(6.dp))
            Text(
                text = label,
                maxLines = 1,
                style = TextStyle(
                    color = fg,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
        }
    }
}

@Composable
private fun IconChip(
    iconRes: Int,
    contentDescription: String,
    enabled: Boolean,
    active: Boolean,
    action: androidx.glance.action.Action,
) {
    val bg = when {
        !enabled -> GlanceTheme.colors.surfaceVariant
        active -> GlanceTheme.colors.primaryContainer
        else -> GlanceTheme.colors.secondaryContainer
    }
    val fg = when {
        !enabled -> GlanceTheme.colors.onSurfaceVariant
        active -> GlanceTheme.colors.onPrimaryContainer
        else -> GlanceTheme.colors.onSecondaryContainer
    }
    var modifier = GlanceModifier.size(48.dp).background(bg).cornerRadius(16.dp)
    if (enabled) modifier = modifier.clickable(action)
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Image(
            provider = ImageProvider(iconRes),
            contentDescription = contentDescription,
            colorFilter = ColorFilter.tint(fg),
            modifier = GlanceModifier.size(22.dp),
        )
    }
}

@Composable
private fun VolumeStepChip(
    modifier: GlanceModifier,
    enabled: Boolean,
    delta: Int,
) {
    val action = actionRunCallback<AdjustVolumeAction>(actionParametersOf(DeltaKey to delta))
    val bg = if (enabled) GlanceTheme.colors.secondaryContainer else GlanceTheme.colors.surfaceVariant
    val fg = if (enabled) GlanceTheme.colors.onSecondaryContainer else GlanceTheme.colors.onSurfaceVariant
    val label = if (delta > 0) "+$delta" else "−${-delta}"
    var chipModifier = modifier.height(48.dp).background(bg).cornerRadius(16.dp)
    if (enabled) chipModifier = chipModifier.clickable(action)
    Box(modifier = chipModifier, contentAlignment = Alignment.Center) {
        Text(
            text = label,
            style = TextStyle(
                color = fg,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
            ),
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
