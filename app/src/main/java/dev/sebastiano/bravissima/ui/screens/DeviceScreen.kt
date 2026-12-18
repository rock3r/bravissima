package dev.sebastiano.bravissima.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.sebastiano.bravissima.BuildConfig
import dev.sebastiano.bravissima.protocol.model.FeatureValue
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.protocol.model.SoundbarState
import dev.sebastiano.bravissima.ui.FeatureLabels
import dev.sebastiano.bravissima.ui.SoundbarPresentationFormatter
import dev.sebastiano.bravissima.ui.components.InfoRow
import dev.sebastiano.bravissima.ui.components.dismissOnEscape

@Composable
fun DeviceScreen(
    state: SoundbarState,
    deviceHost: String?,
    onForget: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    var confirmForget by remember { mutableStateOf(false) }
    val externalOn = state.externalControlOn == true
    val target = deviceHost ?: "your soundbar"

    if (confirmForget) {
        AlertDialog(
            onDismissRequest = { confirmForget = false },
            modifier = Modifier.dismissOnEscape { confirmForget = false },
            title = { Text(if (externalOn) "Turn off External Control & forget?" else "Forget this soundbar?") },
            text = {
                Text(
                    if (externalOn) {
                        "Bravissima will try to turn off External Control on the soundbar, disconnect, " +
                            "and remove the saved address. Until External Control is off, any device that can " +
                            "reach $target on your Wi-Fi or VLANs can control it without a password over " +
                            "unencrypted TCP port 33336. The soundbar's other settings are not changed — you " +
                            "can also turn External Control off in the soundbar's own settings."
                    } else {
                        "Bravissima will disconnect and remove the saved address ($target). " +
                            "The soundbar's own settings are not changed."
                    },
                )
            },
            confirmButton = {
                Button(onClick = {
                    confirmForget = false
                    onForget()
                }) { Text(if (externalOn) "Turn off & forget" else "Forget") }
            },
            dismissButton = {
                TextButton(onClick = { confirmForget = false }) { Text("Cancel") }
            },
        )
    }

    fun stateText(feature: SoundbarFeature): String? =
        when (val value = state.snapshot(feature).value) {
            is FeatureValue.Text -> SoundbarPresentationFormatter.readOnlyValue(feature, value.value)
            is FeatureValue.Choice -> SoundbarPresentationFormatter.formattedValue(feature, value)
            is FeatureValue.Toggle -> SoundbarPresentationFormatter.formattedValue(feature, value)
            is FeatureValue.Level -> SoundbarPresentationFormatter.formattedValue(feature, value)
            null -> null
        }

    Scaffold(
        containerColor = cs.surface,
        topBar = { TopAppBar(title = { Text("Device") }, windowInsets = WindowInsets(0, 0, 0, 0)) },
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp).padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                GroupCard("Soundbar") {
                    InfoRow(
                        "Connection",
                        when (state.link) {
                            LinkPhase.CONNECTED -> if (state.powerOn == false) "Connected · Standby" else "Connected"
                            LinkPhase.CONNECTING -> "Connecting…"
                            LinkPhase.DISCONNECTED -> "Offline"
                        },
                    )
                    listOf(
                        SoundbarFeature.MODEL,
                        SoundbarFeature.FIRMWARE,
                        SoundbarFeature.MANUFACTURER,
                        SoundbarFeature.DESTINATION,
                        SoundbarFeature.LANGUAGE,
                        SoundbarFeature.BT_MODE,
                    ).forEach { feature ->
                        stateText(feature)?.let { InfoRow(FeatureLabels.label(feature), it) }
                    }
                }

                GroupCard("Network") {
                    val features = listOf(
                        SoundbarFeature.NETWORK_MODE,
                        SoundbarFeature.NETWORK_DHCP,
                        SoundbarFeature.IP_ADDRESS,
                        SoundbarFeature.MAC_ADDRESS,
                    )
                    val any = features.any { state.supports(it) }
                    if (any) {
                        features.forEach { feature ->
                            stateText(feature)?.let { InfoRow(FeatureLabels.label(feature), it) }
                        }
                    } else {
                        Text(
                            "Network details are not available right now.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                        )
                    }
                    if (stateText(SoundbarFeature.NETWORK_DHCP) == "On") {
                        Text(
                            "Tip: add a DHCP reservation for this soundbar in your router so its IP does not change and Bravissima keeps reconnecting directly.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                    }
                    InfoRow("Control port", "TCP 33336 · LAN, unencrypted")
                    InfoRow(
                        "External Control",
                        when (state.externalControlOn) {
                            true -> "On · unauthenticated LAN control"
                            false -> "Off"
                            null -> "Unknown"
                        },
                    )
                }

                val diagnostics = listOf(
                    SoundbarFeature.TIMEZONE,
                    SoundbarFeature.TEMPERATURE,
                ).mapNotNull { feature -> stateText(feature)?.let { FeatureLabels.label(feature) to it } }
                if (diagnostics.isNotEmpty()) {
                    GroupCard("Diagnostics") {
                        diagnostics.forEach { (label, value) -> InfoRow(label, value) }
                    }
                }

                GroupCard("About Bravissima") {
                    InfoRow("App version", BuildConfig.VERSION_NAME)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Local control only. No Sony account, no cloud service, no telemetry. " +
                            "Bravissima talks to the soundbar directly on your LAN over an unencrypted local connection.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                    )
                }

                OutlinedButton(
                    onClick = { confirmForget = true },
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = cs.error),
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    Text(if (externalOn) "Turn off External Control & forget" else "Forget soundbar")
                }
            }
        }
    }
}
