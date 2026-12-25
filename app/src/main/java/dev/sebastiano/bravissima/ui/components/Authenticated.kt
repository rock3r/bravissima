package dev.sebastiano.bravissima.ui.components

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.sebastiano.bravissima.data.GrpcCatalog
import dev.sebastiano.bravissima.data.GrpcUiState
import dev.sebastiano.bravissima.data.SignInStage
import dev.sebastiano.bravissima.protocol.grpc.GrpcValue
import dev.sebastiano.bravissima.ui.components.dismissOnEscape
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/** User-facing state sentence for a Sony account row; no protocol or key jargon. */
fun sonyAccountSummary(state: GrpcUiState): String = when {
    state.signingIn -> "Signing in…"
    !state.configured -> "Not set up"
    state.reauthRequired -> "Sign in again"
    state.connecting -> "Connecting…"
    state.connected && state.accountBacked -> "Connected"
    state.connected -> "Imported keys"
    state.error != null -> "Connection issue"
    state.accountBacked -> "Not connected"
    else -> "Imported keys"
}

/** Expiry language that never promises automatic renewal for manually imported keys. */
fun expirySummary(state: GrpcUiState, nowMillis: Long = System.currentTimeMillis()): String? {
    val expires = state.expiresAtMillis ?: return null
    val remaining = expires - nowMillis
    return when {
        remaining <= 0 -> "Expired"
        remaining < 60_000 -> "Expires in under a minute"
        remaining < 3_600_000 -> "Expires in ${remaining / 60_000} min"
        remaining < 86_400_000 -> "Expires in ${remaining / 3_600_000} h"
        else -> "Expires in ${remaining / 86_400_000} days"
    }
}

fun formatRenewedAt(timestampMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
    val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestampMillis))
    val cal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
    val now = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val sameDay = cal.get(Calendar.YEAR) == now.get(Calendar.YEAR) &&
        cal.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR)
    return if (sameDay) {
        "Today, $time"
    } else {
        SimpleDateFormat("d MMM, HH:mm", Locale.getDefault()).format(Date(timestampMillis))
    }
}

@Composable
private fun AuthenticatedGroupCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val pal = signalColors(GrpcUiState().let { dev.sebastiano.bravissima.protocol.model.SoundbarState() })
    Box(
        modifier = modifier.fillMaxWidth()
            .clip(RoundedCornerShape(5.dp))
            .background(pal.panel)
            .border(1.dp, pal.line, RoundedCornerShape(5.dp)),
    ) {
        Column(Modifier.padding(14.dp)) {
            SignalText(title.uppercase(), pal.sub, 11.sp, FontWeight.Bold, mono = true, letterSpacing = 1.4.sp, modifier = Modifier.padding(bottom = 8.dp))
            content()
        }
    }
}

/** Signed-in media controls shown on Remote only when a controllable session exists. */
@Composable
fun GrpcNowPlayingCard(
    state: GrpcUiState,
    onSendTransport: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!state.connected) {
        LockedNowPlayingCard(modifier)
        return
    }
    val values = state.values
    fun text(path: String): String? = (values[path] as? GrpcValue.Text)?.value?.takeIf { it.isNotBlank() }
    val title = text("playback_control.title")
    val artist = text("playback_control.artist")
    val album = text("playback_control.album")
    val playbackState = text("playback_control.playback_state")
    val format = text("playback_control.audio_format")
    val service = text("playback_control.service_name")
    // A TV/Bluetooth input can report playback_state=play with no media metadata; only show
    // the card when there is an actual track to display and control.
    val playing = playbackState == "play" || playbackState == "pause"
    if (title == null && artist == null) return
    val cs = MaterialTheme.colorScheme
    val npp = signalColors(dev.sebastiano.bravissima.protocol.model.SoundbarState())
    Surface(
        shape = RoundedCornerShape(5.dp),
        color = npp.panel,
        border = BorderStroke(1.dp, npp.line),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Now playing", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
            if (title == null && artist == null) {
                Text("Nothing playing", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
            } else {
                title?.let { Text(it, style = MaterialTheme.typography.titleMedium, color = cs.onSurface, maxLines = 2) }
                val subtitle = listOfNotNull(artist, album).joinToString(" · ")
                if (subtitle.isNotBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 2)
                }
            }
            val meta = listOfNotNull(
                service,
                format?.takeIf { !it.equals("unknown", ignoreCase = true) }
                    ?.let { "Audio · ${it.replace('_', ' ').uppercase(Locale.getDefault())}" },
            ).joinToString(" · ")
            if (meta.isNotBlank()) Text(meta, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
            state.error?.let { error ->
                Text(error, style = MaterialTheme.typography.bodySmall, color = cs.error)
            }
            if (playing) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = { onSendTransport("prev") }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous track")
                    }
                    IconButton(
                        onClick = { onSendTransport(if (playbackState == "play") "pause" else "play") },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Icon(
                            if (playbackState == "play") Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playbackState == "play") "Pause" else "Play",
                        )
                    }
                    IconButton(onClick = { onSendTransport("next") }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next track")
                    }
                }
            }
        }
    }
}

/** Grayed-out placeholder rows for signed-in-only settings; accent carries the requirement. */
@Composable
fun LockedGrpcRows(
    settings: List<GrpcCatalog.Setting>,
    modifier: Modifier = Modifier,
) {
    val pal = signalColors(dev.sebastiano.bravissima.protocol.model.SoundbarState())
    Column(modifier.fillMaxWidth()) {
        settings.forEachIndexed { index, setting ->
            if (index > 0) Spacer(Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .clearAndSetSemantics {
                        contentDescription = "${setting.label}, Requires login"
                        disabled()
                    }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SignalText(
                    setting.label,
                    pal.sub,
                    16.sp,
                    FontWeight.Medium,
                    maxLines = 2,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(10.dp))
                SignalText("Requires login", pal.accentInk, 12.sp, FontWeight.Bold, mono = false, maxLines = 1)
            }
        }
    }
}

/** Locked Now playing + transport placeholder shown on Remote while signed out. */
@Composable
fun LockedNowPlayingCard(modifier: Modifier = Modifier) {
    val pal = signalColors(dev.sebastiano.bravissima.protocol.model.SoundbarState())
    val shape = RoundedCornerShape(5.dp)
    Box(
        modifier = modifier.fillMaxWidth().clip(shape)
            .background(pal.panel).border(1.dp, pal.line, shape),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SignalText("Now playing", pal.sub, 15.sp, FontWeight.SemiBold, modifier = Modifier.weight(1f))
                SignalText("Requires login", pal.accentInk, 12.sp, FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    Icons.Rounded.SkipPrevious to "Previous track",
                    Icons.Rounded.PlayArrow to "Play",
                    Icons.Rounded.SkipNext to "Next track",
                ).forEach { (icon, description) ->
                    Box(
                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(5.dp))
                            .background(pal.panelHigh)
                            .border(1.dp, pal.line, RoundedCornerShape(5.dp))
                            .clearAndSetSemantics {
                                contentDescription = "$description, Requires login"
                                disabled()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(icon, contentDescription = null, tint = pal.sub.copy(alpha = 0.45f), modifier = Modifier.size(20.dp))
                    }
                }
                Spacer(Modifier.weight(1f))
                SignalText("Playback controls", pal.sub.copy(alpha = 0.7f), 12.sp, FontWeight.Normal, maxLines = 1)
            }
        }
    }
}

@Composable
fun GrpcSettingsGroupCard(
    title: String,
    settings: List<GrpcCatalog.Setting>,
    values: Map<String, GrpcValue>,
    onChange: (String, GrpcValue) -> Unit,
    modifier: Modifier = Modifier,
) {
    val visible = settings.filter { values.containsKey(it.path) }
    if (visible.isEmpty()) return
    AuthenticatedGroupCard(title) {
        visible.forEachIndexed { index, setting ->
            if (index > 0) Spacer(Modifier.height(6.dp))
            val availability = (values[GrpcCatalog.availabilityPath(setting.path)] as? GrpcValue.Bool)?.value
            val reason = (values[GrpcCatalog.unavailableReasonPath(setting.path)] as? GrpcValue.Text)?.value
            GrpcSettingControl(
                setting = setting,
                value = values[setting.path],
                availability = availability,
                unavailableReason = reason,
            ) { onChange(setting.path, it) }
        }
    }
}

@Composable
internal fun GrpcSettingControl(
    setting: GrpcCatalog.Setting,
    value: GrpcValue?,
    availability: Boolean? = null,
    unavailableReason: String? = null,
    onChange: (GrpcValue) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    if (availability == false) {
        val pal = signalColors(dev.sebastiano.bravissima.protocol.model.SoundbarState())
        val reasonText = grpcUnavailableReasonLabel(setting.path, unavailableReason)
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                .clearAndSetSemantics {
                    contentDescription = "${setting.label}, $reasonText"
                    disabled()
                }
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SignalText(
                setting.label,
                pal.sub.copy(alpha = 0.7f),
                16.sp,
                FontWeight.Medium,
                maxLines = 2,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(10.dp))
            SignalText(
                reasonText,
                pal.accentInk,
                12.sp,
                FontWeight.Bold,
                maxLines = 2,
                textAlign = androidx.compose.ui.text.style.TextAlign.End,
            )
        }
        return
    }
    when (setting.kind) {
        GrpcCatalog.Kind.READONLY -> {
            InfoRow(setting.label, GrpcCatalog.displayValue(setting, value).replace('_', ' '))
        }
        GrpcCatalog.Kind.TOGGLE -> {
            val on = (value as? GrpcValue.Bool)?.value ?: false
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                    .toggleable(value = on, role = Role.Switch) { onChange(GrpcValue.Bool(it)) }
                    .semantics { stateDescription = if (on) "On" else "Off" },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(setting.label, style = MaterialTheme.typography.bodyLarge, color = cs.onSurface)
                    setting.hint?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant) }
                }
                Spacer(Modifier.width(12.dp))
                BravissimaSwitch(checked = on, enabled = true)
            }
        }
        GrpcCatalog.Kind.CHOICE -> {
            val current = (value as? GrpcValue.Text)?.value
            Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Text(setting.label, style = MaterialTheme.typography.bodyLarge, color = cs.onSurface)
                setting.hint?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant) }
                Spacer(Modifier.height(8.dp))
                val options = setting.options
                ConnectedChoiceGrid(
                    labels = options.map(setting::labelFor),
                    selectedIndex = options.indexOf(current),
                    enabled = true,
                    groupLabel = setting.label,
                    onSelectIndex = { index -> options.getOrNull(index)?.let { onChange(GrpcValue.Text(it)) } },
                )
            }
        }
        GrpcCatalog.Kind.LEVEL -> {
            var local by remember(setting.path, value) {
                mutableFloatStateOf(((value as? GrpcValue.Integer)?.value ?: setting.min).toFloat())
            }
            Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(setting.label, style = MaterialTheme.typography.bodyLarge, color = cs.onSurface, modifier = Modifier.weight(1f))
                    Text(local.roundToInt().toString(), style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                }
                setting.hint?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalButton(
                        onClick = {
                            val next = (local.roundToInt() - 1).coerceIn(setting.min, setting.max)
                            local = next.toFloat()
                            onChange(GrpcValue.Integer(next))
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text("−") }
                    Slider(
                        value = local,
                        onValueChange = { local = it },
                        onValueChangeFinished = {
                            val next = local.roundToInt().coerceIn(setting.min, setting.max)
                            local = next.toFloat()
                            onChange(GrpcValue.Integer(next))
                        },
                        valueRange = setting.min.toFloat()..setting.max.toFloat(),
                        modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
                    )
                    FilledTonalButton(
                        onClick = {
                            val next = (local.roundToInt() + 1).coerceIn(setting.min, setting.max)
                            local = next.toFloat()
                            onChange(GrpcValue.Integer(next))
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text("+") }
                }
            }
        }
    }
}

@Composable
fun SonyAccountSection(
    grpcState: GrpcUiState,
    onStartGrpcSignIn: () -> String?,
    onCancelGrpcSignIn: (String?) -> Unit,
    onImportGrpcKeys: (String) -> String?,
    onRemoveGrpcKeys: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    fun launchSignIn() {
        val url = onStartGrpcSignIn() ?: return
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }.onFailure {
            onCancelGrpcSignIn("Couldn't open a browser for Sony sign-in.")
        }
    }
    var showImport by remember { mutableStateOf(false) }
    var showAdvancedImport by rememberSaveable { mutableStateOf(false) }
    var showAdvancedDetails by rememberSaveable { mutableStateOf(false) }
    var confirmRemove by remember { mutableStateOf(false) }
    if (showImport) {
        ImportGrpcKeysDialog(
            onDismiss = { showImport = false },
            onImport = { text ->
                val error = onImportGrpcKeys(text)
                if (error == null) {
                    showImport = false
                    null
                } else {
                    error
                }
            },
        )
    }
    if (confirmRemove) {
        val backed = grpcState.accountBacked
        AlertDialog(
            onDismissRequest = { confirmRemove = false },
            modifier = Modifier.dismissOnEscape { confirmRemove = false },
            icon = { Icon(Icons.Rounded.Info, contentDescription = null) },
            title = { Text(if (backed) "Sign out of Sony?" else "Remove session keys?") },
            text = {
                Text("Additional controls will become unavailable. You can still control your soundbar over your home network.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmRemove = false
                        onRemoveGrpcKeys()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = cs.error, contentColor = cs.onError),
                ) { Text(if (backed) "Sign out" else "Remove keys") }
            },
            dismissButton = { TextButton(onClick = { confirmRemove = false }) { Text("Cancel") } },
        )
    }

    AuthenticatedGroupCard("Sony account", Modifier.then(modifier)) {
        when {
            grpcState.signingIn -> {
                SignInWaitingState(
                    state = grpcState,
                    onOpenBrowser = { launchSignIn() },
                    onCancel = { onCancelGrpcSignIn(null) },
                )
            }
            !grpcState.configured -> {
                Text(
                    "Additional controls",
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "See what's playing and adjust more sound and speaker settings with your Sony account.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                ConsoleActionKey(
                    label = "Sign in with Sony",
                    enabled = true,
                    colors = signalColors(dev.sebastiano.bravissima.protocol.model.SoundbarState()),
                    modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
                    onClick = { launchSignIn() },
                )
                grpcState.error?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(it, style = MaterialTheme.typography.bodySmall, color = cs.error)
                }
                TextButton(
                    onClick = { showAdvancedImport = !showAdvancedImport },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(if (showAdvancedImport) "Advanced options ▴" else "Advanced options ▾") }
                if (showAdvancedImport) {
                    OutlinedButton(
                        onClick = { showImport = true },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text("Import session keys") }
                }
            }
            grpcState.reauthRequired -> {
                Text(
                    "Sign in again to restore additional controls",
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Your regular remote controls still work.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                )
                grpcState.error?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(it, style = MaterialTheme.typography.bodySmall, color = cs.error)
                }
                Spacer(Modifier.height(10.dp))
                ConsoleActionKey(
                    label = "Sign in with Sony",
                    enabled = true,
                    colors = signalColors(dev.sebastiano.bravissima.protocol.model.SoundbarState()),
                    modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
                    onClick = { launchSignIn() },
                )
                OutlinedButton(
                    onClick = { confirmRemove = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = cs.error),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(if (grpcState.accountBacked) "Sign out" else "Remove keys") }
            }
            grpcState.accountBacked -> {
                AccountBackedDetails(grpcState, launchSignIn = { launchSignIn() }, onSignOut = { confirmRemove = true })
                Spacer(Modifier.height(4.dp))
                TextButton(
                    onClick = { showAdvancedDetails = !showAdvancedDetails },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(if (showAdvancedDetails) "Advanced details ▴" else "Advanced details ▾") }
                if (showAdvancedDetails) {
                    AccountAdvancedDetails(grpcState)
                }
            }
            else -> {
                InfoRow(
                    "Connection",
                    when {
                        grpcState.connecting -> "Connecting…"
                        grpcState.error != null -> grpcState.error
                        grpcState.connected -> "Connected"
                        else -> "Not connected"
                    },
                )
                InfoRow("Sign-in", "Imported session keys")
                InfoRow("Automatic renewal", "Off")
                expirySummary(grpcState)?.let { InfoRow("Access", it) }
                grpcState.error?.let {
                    Spacer(Modifier.height(4.dp))
                    Text(it, style = MaterialTheme.typography.bodySmall, color = cs.error)
                }
                Spacer(Modifier.height(6.dp))
                AdaptiveActionRow {
                    OutlinedButton(onClick = { showImport = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Replace keys")
                    }
                    OutlinedButton(
                        onClick = { confirmRemove = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = cs.error),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text("Remove keys") }
                }
                TextButton(onClick = { launchSignIn() }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Sign in with Sony instead")
                }
                TextButton(
                    onClick = { showAdvancedDetails = !showAdvancedDetails },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(if (showAdvancedDetails) "Advanced details ▴" else "Advanced details ▾") }
                if (showAdvancedDetails) {
                    AccountAdvancedDetails(grpcState)
                }
            }
        }
    }
}

@Composable
private fun SignInWaitingState(
    state: GrpcUiState,
    onOpenBrowser: () -> Unit,
    onCancel: () -> Unit,
) {
    val pal = signalColors(dev.sebastiano.bravissima.protocol.model.SoundbarState())
    val stage = when (state.signInStage) {
        SignInStage.IDLE, SignInStage.WAITING_FOR_BROWSER -> SignInStage.WAITING_FOR_BROWSER
        SignInStage.VERIFYING -> SignInStage.VERIFYING
        SignInStage.LINKING -> SignInStage.LINKING
    }
    val title = when (stage) {
        SignInStage.WAITING_FOR_BROWSER -> "Waiting for Sony sign-in"
        SignInStage.VERIFYING -> "Verifying with Sony"
        SignInStage.LINKING -> "Linking your soundbar"
        else -> "Signing in"
    }
    val body = when (stage) {
        SignInStage.WAITING_FOR_BROWSER -> "Finish signing in in your browser, then return here after approving."
        SignInStage.VERIFYING -> "Sony approved the request. Checking the account and device…"
        SignInStage.LINKING -> "Fetching session keys and connecting the additional controls…"
        else -> "Signing in…"
    }
    val currentStep = when (stage) {
        SignInStage.WAITING_FOR_BROWSER -> 0
        SignInStage.VERIFYING -> 1
        SignInStage.LINKING -> 2
        else -> 0
    }
    val steps = listOf(
        "Sony sign-in in browser",
        "Verify approval",
        "Link the soundbar",
    )
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).clip(RoundedCornerShape(1.dp)).background(pal.accent))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                SignalText(
                    title,
                    pal.ink,
                    17.sp,
                    FontWeight.Bold,
                    maxLines = 2,
                    modifier = Modifier.headingSemantics(),
                )
                Spacer(Modifier.height(3.dp))
                SignalText(body, pal.sub, 13.sp, FontWeight.Normal, maxLines = 3)
            }
        }
        Spacer(Modifier.height(12.dp))
        LinearProgressIndicator(
            modifier = Modifier.fillMaxWidth().height(3.dp),
            color = pal.accent,
            trackColor = pal.line,
        )
        Spacer(Modifier.height(10.dp))
        steps.forEachIndexed { index, label ->
            val status = when {
                index < currentStep -> "Done"
                index == currentStep -> "In progress"
                else -> "Waiting"
            }
            val active = index == currentStep
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 36.dp).padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SignalText(
                    (index + 1).toString().padStart(2, '0'),
                    if (active) pal.ink else pal.sub,
                    11.sp,
                    FontWeight.Bold,
                    mono = true,
                    letterSpacing = 1.2.sp,
                    modifier = Modifier.width(26.dp),
                )
                SignalText(
                    label,
                    if (active) pal.ink else pal.sub,
                    14.sp,
                    if (active) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 2,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                SignalText(
                    status.uppercase(),
                    if (active) pal.accentInk else pal.sub,
                    11.sp,
                    FontWeight.Bold,
                    mono = true,
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        SignalText(
            "Bravissima never sees your Sony password. You can switch back to the browser while this waits.",
            pal.sub,
            12.sp,
            FontWeight.Normal,
            maxLines = 3,
        )
        state.error?.let { error ->
            Spacer(Modifier.height(8.dp))
            SignalText(error, MaterialTheme.colorScheme.error, 13.sp, FontWeight.Medium, maxLines = 3)
        }
        Spacer(Modifier.height(12.dp))
        if (stage == SignInStage.WAITING_FOR_BROWSER) {
            ConsoleActionKey(
                label = "Open browser again",
                enabled = true,
                colors = pal,
                modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
                onClick = onOpenBrowser,
            )
            Spacer(Modifier.height(8.dp))
        }
        ConsoleActionKey(
            label = "Cancel sign-in",
            enabled = true,
            colors = pal,
            modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
            onClick = onCancel,
        )
    }
}

@Composable
private fun AdaptiveActionRow(content: @Composable () -> Unit) {
    val fontScale = LocalDensity.current.fontScale
    if (fontScale >= 1.5f) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { content() }
    }
}

@Composable
private fun AccountBackedDetails(
    grpcState: GrpcUiState,
    launchSignIn: () -> Unit,
    onSignOut: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val status = when {
        grpcState.connecting -> "Connecting…"
        grpcState.error != null -> grpcState.error
        grpcState.connected -> "Connected"
        else -> "Not connected"
    }
    InfoRow("Connection", status)
    InfoRow("Sign-in", "Sony account")
    InfoRow("Automatic renewal", "On")
    grpcState.lastRefreshedAtMillis?.let { InfoRow("Last renewed", formatRenewedAt(it)) }
    BatteryOptimizationStatus(lastRefreshFailed = grpcState.lastRefreshFailed)
    grpcState.error?.let {
        Spacer(Modifier.height(4.dp))
        Text(it, style = MaterialTheme.typography.bodySmall, color = cs.error)
    }
    Spacer(Modifier.height(6.dp))
    AdaptiveActionRow {
        OutlinedButton(onClick = launchSignIn, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("Sign in again")
        }
        OutlinedButton(
            onClick = onSignOut,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = cs.error),
            modifier = Modifier.heightIn(min = 48.dp),
        ) { Text("Sign out") }
    }
}

@Composable
private fun AccountAdvancedDetails(grpcState: GrpcUiState) {
    grpcState.deviceId?.let { InfoRow("Device ID", it) }
    expirySummary(grpcState)?.let { InfoRow("Session expiry", it) }
    if (!grpcState.accountBacked) InfoRow("Renewal", "Not available for imported keys")
}

@Composable
private fun BatteryOptimizationStatus(lastRefreshFailed: Boolean) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    fun ignoring(): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }
    fun restricted(): Boolean {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return false
        return am.isBackgroundRestricted
    }
    var ignoringOptimization by remember { mutableStateOf(ignoring()) }
    var backgroundRestricted by remember { mutableStateOf(restricted()) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                ignoringOptimization = ignoring()
                backgroundRestricted = restricted()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val status = when {
        backgroundRestricted -> "Restricted"
        ignoringOptimization -> "Unrestricted"
        else -> "Optimized"
    }
    InfoRow("Background activity", status)
    if (backgroundRestricted || lastRefreshFailed) {
        Text(
            if (backgroundRestricted) {
                "Background renewal may be delayed. Allow background activity to keep additional controls available."
            } else {
                "Access couldn't renew in the background. Check network or battery settings, or open Bravissima periodically."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(
            onClick = {
                runCatching {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:${context.packageName}"),
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
            },
            modifier = Modifier.heightIn(min = 48.dp),
        ) { Text("Open app settings") }
    }
}

@Composable
private fun ImportGrpcKeysDialog(
    onDismiss: () -> Unit,
    onImport: (String) -> String?,
) {
    var text by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.dismissOnEscape(onDismiss),
        icon = { Icon(Icons.Rounded.Info, contentDescription = null) },
        title = { Text("Import session keys") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "Paste a session-keys JSON object obtained through your own account or tooling. " +
                        "Fields: device_id, key_id, hmac_key; optional: session_key, expires_at, " +
                        "access_token, refresh_token. If it includes a refresh_token, Bravissima will " +
                        "renew these keys with Sony in the background. Credentials stay encrypted on this device.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it; error = null },
                    label = { Text("Session keys JSON") },
                    placeholder = { Text("{\"device_id\":\"…\",\"key_id\":\"…\",\"hmac_key\":\"…\"}") },
                    minLines = 5,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth(),
                )
                error?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { error = onImport(text) },
                enabled = text.isNotBlank(),
            ) { Text("Import") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
