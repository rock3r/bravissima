package dev.sebastiano.bravissima.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.sebastiano.bravissima.BuildConfig
import dev.sebastiano.bravissima.protocol.model.FeatureValue
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.protocol.model.SoundbarState
import dev.sebastiano.bravissima.protocol.model.textOrNull
import dev.sebastiano.bravissima.ui.FeatureLabels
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

    if (confirmForget) {
        AlertDialog(
            onDismissRequest = { confirmForget = false },
            modifier = Modifier.dismissOnEscape { confirmForget = false },
            title = { Text("Forget this soundbar?") },
            text = {
                Text(
                    "Bravissima will stop reconnecting and remove the saved address. " +
                        "The soundbar's own settings (including External Control) are not changed.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmForget = false
                    onForget()
                }) { Text("Forget") }
            },
            dismissButton = {
                TextButton(onClick = { confirmForget = false }) { Text("Cancel") }
            },
        )
    }

    fun stateText(feature: SoundbarFeature): String? =
        when (val value = state.snapshot(feature).value) {
            is FeatureValue.Text -> value.value
            is FeatureValue.Choice -> FeatureLabels.choice(feature, value.value)
            is FeatureValue.Toggle -> if (value.on) "On" else "Off"
            is FeatureValue.Level -> value.value.toString()
            null -> null
        }

    Scaffold(
        containerColor = cs.surface,
        topBar = { TopAppBar(title = { Text("Device") }) },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            GroupCard("Soundbar") {
                val rows = listOf(
                    "Connection" to when (state.link) {
                        LinkPhase.CONNECTED -> if (state.powerOn == false) "Connected · Standby" else "Connected"
                        LinkPhase.CONNECTING -> "Connecting…"
                        LinkPhase.DISCONNECTED -> "Offline"
                    },
                    "Address" to (deviceHost ?: "Unknown"),
                ) + listOf(
                    SoundbarFeature.MODEL,
                    SoundbarFeature.FIRMWARE,
                    SoundbarFeature.MANUFACTURER,
                    SoundbarFeature.DESTINATION,
                    SoundbarFeature.LANGUAGE,
                ).mapNotNull { feature -> stateText(feature)?.let { FeatureLabels.label(feature) to it } }

                rows.forEach { (label, value) -> InfoRow(label, value) }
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
                        "Bravissima talks to the soundbar directly on your LAN.",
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
                Text("Forget soundbar")
            }
        }
    }
}
