package dev.sebastiano.bravissima.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.sebastiano.bravissima.data.GrpcCatalog
import dev.sebastiano.bravissima.data.GrpcUiState
import dev.sebastiano.bravissima.protocol.grpc.GrpcValue

private const val VOICE_ZOOM_MIN = -15
private const val VOICE_ZOOM_MAX = 15

/** Maps the device's unavailable_reason enum to plain language. */
fun voiceZoomUnavailableReasonLabel(reason: String?): String = when (reason) {
    "unsupported_tv" -> "Needs a compatible BRAVIA TV"
    "unsupported_input" -> "Not available for this input"
    "unsupported_audiomode" -> "Not available in this audio mode"
    "unsupported_viewmode" -> "Not available in this picture mode"
    else -> "Unavailable right now"
}

/** Plain-language explanation for a gRPC setting's unavailable_reason. */
fun grpcUnavailableReasonLabel(path: String, reason: String?): String = when {
    path == GrpcCatalog.AV_SYNC_HDMI_AUTO_PATH -> when (reason) {
        "not_detect_bar_hub_lipsync_tv" -> "TV doesn't support automatic lip-sync"
        else -> "Unavailable right now"
    }
    path in GrpcCatalog.VOICE_ZOOM_PATHS -> voiceZoomUnavailableReasonLabel(reason)
    else -> when (reason) {
        "unsupported_tv" -> "Needs a compatible BRAVIA TV"
        "unsupported_input" -> "Not available for this input"
        "unsupported_audiomode" -> "Not available in this audio mode"
        "unsupported_viewmode" -> "Not available in this picture mode"
        "no_speaker" -> "No speaker connected"
        "no_rear_speaker" -> "No rear speakers connected"
        "no_rear_sound" -> "Rear speaker sound is off"
        "other_function_is_used" -> "Another function is active"
        "unsupported_soundfield_setting" -> "Not available with this sound field"
        "unsupported_speaker" -> "Not supported by the connected speakers"
        else -> "Unavailable right now"
    }
}

/** Read-only status of the active virtualizer reported by the soundbar. */
fun virtualizerStatusLabel(raw: String?): String = when (raw) {
    null, "" -> "—"
    "none" -> "Off"
    "vertical_surround_engine" -> "Active"
    "360ssm" -> "Inactive · 360SSM active"
    "s-force_pro_front_surround" -> "Inactive · S-Force Pro active"
    else -> raw.replace('_', ' ')
}

private fun signedInForExtras(state: GrpcUiState): Boolean =
    state.connected || (state.configured && state.accountBacked && !state.reauthRequired)

/**
 * Voice Zoom lives in the signed-in gRPC plane. Visual states:
 * - signed out: grayed row with the accent "Requires login" requirement;
 * - signed in but unavailable: grayed row with the device's reason;
 * - available: console toggle plus -15…15 level stepper.
 */
@Composable
fun VoiceZoomControl(
    grpcState: GrpcUiState,
    pal: SignalColors,
    onSetGrpcValue: (String, GrpcValue) -> Unit,
) {
    if (!signedInForExtras(grpcState)) {
        LockedStatusRow("Voice zoom", "Requires login", pal, trailingSwitch = true)
        return
    }
    if (!grpcState.connected) {
        LockedStatusRow("Voice zoom", "Connecting…", pal, trailingSwitch = true, noteIsAccent = false)
        return
    }
    val values = grpcState.values
    val availability = (values[GrpcCatalog.VOICE_ZOOM_AVAILABILITY_PATH] as? GrpcValue.Bool)?.value
    val reason = (values[GrpcCatalog.VOICE_ZOOM_UNAVAILABLE_REASON_PATH] as? GrpcValue.Text)?.value
    if (availability != true) {
        val message = if (availability == null) "Checking availability…" else voiceZoomUnavailableReasonLabel(reason)
        LockedStatusRow(
            "Voice zoom",
            message,
            pal,
            trailingSwitch = true,
            noteIsAccent = availability != null,
        )
        return
    }
    val on = (values[GrpcCatalog.VOICE_ZOOM_ON_OFF_PATH] as? GrpcValue.Bool)?.value
    val level = (values[GrpcCatalog.VOICE_ZOOM_LEVEL_PATH] as? GrpcValue.Integer)?.value
        ?.coerceIn(VOICE_ZOOM_MIN, VOICE_ZOOM_MAX) ?: 0
    val source = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    Column(Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                .bravissimaFocusRing(source, 6.dp)
                .clip(RoundedCornerShape(6.dp))
                .toggleable(
                    value = on == true,
                    enabled = on != null,
                    role = Role.Switch,
                    interactionSource = source,
                    onValueChange = { next ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSetGrpcValue(GrpcCatalog.VOICE_ZOOM_ON_OFF_PATH, GrpcValue.Bool(next))
                    },
                )
                .semantics {
                    contentDescription = "Voice zoom"
                    stateDescription = when (on) {
                        true -> "On"
                        false -> "Off"
                        null -> "Unavailable"
                    }
                }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SignalText("Voice zoom", pal.ink, 16.sp, FontWeight.Medium, maxLines = 2, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(10.dp))
            BravissimaSwitch(checked = on == true, enabled = on != null)
        }
        if (on == true) {
            VoiceZoomLevelRow(level, pal) { next ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSetGrpcValue(GrpcCatalog.VOICE_ZOOM_LEVEL_PATH, GrpcValue.Integer(next))
            }
        }
    }
}

@Composable
private fun VoiceZoomLevelRow(
    level: Int,
    pal: SignalColors,
    onChange: (Int) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            SignalText("LEVEL", pal.sub, 11.sp, FontWeight.Bold, mono = true, letterSpacing = 1.3.sp, modifier = Modifier.weight(1f))
            SignalText(level.toString(), pal.ink, 16.sp, FontWeight.Bold, mono = true)
        }
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ConsoleStepKey(
                label = "−",
                description = "Decrease voice zoom level",
                enabled = level > VOICE_ZOOM_MIN,
                colors = pal,
                holdRepeatIntervalMs = 180L,
                onClick = { onChange((level - 1).coerceIn(VOICE_ZOOM_MIN, VOICE_ZOOM_MAX)) },
                modifier = Modifier.size(52.dp),
            )
            Canvas(
                Modifier.weight(1f).height(32.dp).clearAndSetSemantics {
                    contentDescription = "Voice zoom level $level, from minus 15 to 15"
                },
            ) {
                val cy = size.height / 2f
                val stroke = 4.dp.toPx()
                val center = size.width / 2f
                val fraction = (level - VOICE_ZOOM_MIN).toFloat() / (VOICE_ZOOM_MAX - VOICE_ZOOM_MIN)
                val x = size.width * fraction
                drawLine(pal.line, Offset(0f, cy), Offset(size.width, cy), strokeWidth = stroke, cap = StrokeCap.Round)
                if (x != center) {
                    drawLine(pal.accent, Offset(minOf(center, x), cy), Offset(maxOf(center, x), cy), strokeWidth = stroke, cap = StrokeCap.Round)
                }
                drawLine(
                    pal.sub.copy(alpha = 0.6f),
                    Offset(center, cy - 5.dp.toPx()),
                    Offset(center, cy + 5.dp.toPx()),
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawCircle(pal.ink, radius = 7.dp.toPx(), center = Offset(x, cy))
                drawCircle(pal.panel, radius = 3.dp.toPx(), center = Offset(x, cy))
            }
            ConsoleStepKey(
                label = "+",
                description = "Increase voice zoom level",
                enabled = level < VOICE_ZOOM_MAX,
                colors = pal,
                holdRepeatIntervalMs = 180L,
                onClick = { onChange((level + 1).coerceIn(VOICE_ZOOM_MIN, VOICE_ZOOM_MAX)) },
                modifier = Modifier.size(52.dp),
            )
        }
    }
}

@Composable
fun VerticalSurroundStatusRow(
    grpcState: GrpcUiState,
    pal: SignalColors,
) {
    if (!signedInForExtras(grpcState)) {
        LockedStatusRow("Vertical surround engine", "Requires login", pal)
        return
    }
    val raw = (grpcState.values[GrpcCatalog.VIRTUALIZER_PATH] as? GrpcValue.Text)?.value
    val value = if (grpcState.connected) virtualizerStatusLabel(raw) else "—"
    val active = raw == "vertical_surround_engine"
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .clearAndSetSemantics {
                contentDescription = "Vertical surround engine, $value"
            }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SignalText(
            "Vertical surround engine",
            pal.ink,
            16.sp,
            FontWeight.Medium,
            maxLines = 2,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(10.dp))
        SignalText(
            value,
            if (active) pal.ink else pal.sub,
            14.sp,
            if (active) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 2,
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun LockedStatusRow(
    label: String,
    note: String,
    pal: SignalColors,
    trailingSwitch: Boolean = false,
    noteIsAccent: Boolean = true,
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
            .clearAndSetSemantics {
                contentDescription = "$label, $note"
                disabled()
            }
            .padding(vertical = 4.dp),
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
        Spacer(Modifier.width(10.dp))
        SignalText(
            note,
            if (noteIsAccent) pal.accentInk else pal.sub,
            12.sp,
            FontWeight.Bold,
            maxLines = 2,
            textAlign = TextAlign.End,
        )
        if (trailingSwitch) {
            Spacer(Modifier.width(6.dp))
            BravissimaSwitch(checked = false, enabled = false)
        }
    }
}
