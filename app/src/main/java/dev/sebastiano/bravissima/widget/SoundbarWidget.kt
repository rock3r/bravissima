package dev.sebastiano.bravissima.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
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
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import dev.sebastiano.bravissima.BravissimaApplication
import dev.sebastiano.bravissima.MainActivity
import dev.sebastiano.bravissima.protocol.model.FeatureValue
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.protocol.model.levelOrNull
import dev.sebastiano.bravissima.protocol.model.toggleOnOrNull

class SoundbarWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SoundbarWidget()
}

/**
 * Compact and wide home-screen widget. State is read from the shared repository cache; every
 * interaction runs a bounded connect/action against the soundbar and asks Glance to refresh.
 */
class SoundbarWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(
            DpSize(110.dp, 110.dp),
            DpSize(250.dp, 56.dp),
        ),
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = (context.applicationContext as BravissimaApplication).container.repository
        val openAppIntent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        provideContent {
            val state = repository.state.value
            val size = LocalSize.current
            val wide = size.width >= 220.dp
            val connected = state.link == LinkPhase.CONNECTED
            val powerOn = state.powerOn
            val volume = state.level(SoundbarFeature.VOLUME)
            val muted = state.toggle(SoundbarFeature.MUTE)
            val name = state.text(SoundbarFeature.DEVICE_NAME)?.takeIf { it.isNotBlank() } ?: "Soundbar"

            GlanceTheme {
                Column(
                    modifier = GlanceModifier.fillMaxSize()
                        .background(GlanceTheme.colors.surface)
                        .clickable(actionStartActivity(openAppIntent))
                        .padding(10.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalAlignment = Alignment.Start,
                ) {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = name,
                            maxLines = 1,
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurface,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            modifier = GlanceModifier.defaultWeight(),
                        )
                        Text(
                            text = when {
                                !connected -> "Offline"
                                powerOn == true -> "On"
                                powerOn == false -> "Standby"
                                else -> "Connected"
                            },
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurfaceVariant,
                                fontSize = 11.sp,
                            ),
                        )
                    }
                    Spacer(GlanceModifier.height(4.dp))
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = when {
                                volume == null -> "—"
                                muted == true -> "Muted"
                                else -> "${volume}"
                            },
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurface,
                                fontSize = if (wide) 22.sp else 20.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            modifier = GlanceModifier.defaultWeight(),
                        )
                        WidgetActionChip(
                            label = if (powerOn == true) "Off" else "On",
                            enabled = connected && powerOn != null,
                            action = actionRunCallback<ToggleFeatureAction>(
                                actionParametersOf(FeatureKey to SoundbarFeature.POWER.wireKey),
                            ),
                        )
                        Spacer(GlanceModifier.width(4.dp))
                        WidgetActionChip(
                            label = "−",
                            enabled = connected && powerOn != false && volume != null && volume > 0,
                            action = actionRunCallback<AdjustVolumeAction>(
                                actionParametersOf(DeltaKey to -5),
                            ),
                        )
                        Spacer(GlanceModifier.width(4.dp))
                        WidgetActionChip(
                            label = "+",
                            enabled = connected && powerOn != false && volume != null && volume < 100,
                            action = actionRunCallback<AdjustVolumeAction>(
                                actionParametersOf(DeltaKey to 5),
                            ),
                        )
                    }
                    if (wide) {
                        Spacer(GlanceModifier.height(4.dp))
                        Row(
                            modifier = GlanceModifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            WidgetActionChip(
                                label = if (muted == true) "Unmute" else "Mute",
                                enabled = connected && powerOn != false && muted != null,
                                action = actionRunCallback<ToggleFeatureAction>(
                                    actionParametersOf(FeatureKey to SoundbarFeature.MUTE.wireKey),
                                ),
                            )
                            Spacer(GlanceModifier.width(4.dp))
                            WidgetActionChip(
                                label = "Night",
                                enabled = connected && powerOn != false && state.supports(SoundbarFeature.NIGHT_MODE),
                                action = actionRunCallback<ToggleFeatureAction>(
                                    actionParametersOf(FeatureKey to SoundbarFeature.NIGHT_MODE.wireKey),
                                ),
                            )
                            Spacer(GlanceModifier.width(4.dp))
                            WidgetActionChip(
                                label = "Sound field",
                                enabled = connected && powerOn != false && state.supports(SoundbarFeature.SOUND_FIELD),
                                action = actionRunCallback<ToggleFeatureAction>(
                                    actionParametersOf(FeatureKey to SoundbarFeature.SOUND_FIELD.wireKey),
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetActionChip(
    label: String,
    enabled: Boolean,
    action: androidx.glance.action.Action,
) {
    var modifier = GlanceModifier.background(GlanceTheme.colors.secondaryContainer)
    if (enabled) modifier = modifier.clickable(action)
    modifier = modifier.height(48.dp).padding(horizontal = 10.dp)
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            maxLines = 1,
            style = TextStyle(
                color = GlanceTheme.colors.onSecondaryContainer,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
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
        val repository = (context.applicationContext as BravissimaApplication).container.repository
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
        val repository = (context.applicationContext as BravissimaApplication).container.repository
        if (repository.state.value.link != LinkPhase.CONNECTED) {
            repository.connectStored()
        }
        val current = repository.state.value.level(SoundbarFeature.VOLUME) ?: return
        repository.set(
            SoundbarFeature.VOLUME,
            FeatureValue.Level((current + delta).coerceIn(0, 100)),
        )
        SoundbarWidget().updateAll(context)
    }
}
