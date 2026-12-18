package dev.sebastiano.bravissima.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.WifiFind
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.sebastiano.bravissima.BravissimaViewModel
import dev.sebastiano.bravissima.protocol.discovery.DiscoveredSoundbar
import dev.sebastiano.bravissima.protocol.discovery.ScannedSoundbar
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.ui.components.SoundbarHero
import dev.sebastiano.bravissima.ui.components.dismissOnEscape

private data class PendingConnection(val host: String, val device: DiscoveredSoundbar?)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OnboardingScreen(vm: BravissimaViewModel) {
    val discovered by vm.discovered.collectAsStateWithLifecycle()
    val scanning by vm.discoveryActive.collectAsStateWithLifecycle()
    val noticeAccepted by vm.noticeAccepted.collectAsStateWithLifecycle()
    val state by vm.state.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val scanRunning by vm.scanRunning.collectAsStateWithLifecycle()
    val scanResults by vm.scanResults.collectAsStateWithLifecycle()
    val scanError by vm.scanError.collectAsStateWithLifecycle()

    var manualIp by rememberSaveable { mutableStateOf("") }
    var subnetPrefix by rememberSaveable { mutableStateOf("192.0.2") }
    var pending by remember { mutableStateOf<PendingConnection?>(null) }
    var searchTick by rememberSaveable { mutableStateOf(0) }

    // mDNS multicast does not cross VLANs: stop the multicast search after a short window
    // and let the user enter an IP or scan the other /24 subnet.
    LaunchedEffect(searchTick) {
        vm.startDiscovery()
        delay(8_000)
        vm.stopDiscovery()
    }
    DisposableEffect(Unit) {
        onDispose { vm.stopDiscovery() }
    }

    val connecting = busy || state.link == LinkPhase.CONNECTING
    val uniqueDiscovered = discovered.distinctBy { it.address ?: it.instanceName }
    val extraScanResults = scanResults.filter { found -> uniqueDiscovered.none { it.address == found.host } }

    LaunchedEffect(uniqueDiscovered.isNotEmpty()) {
        if (uniqueDiscovered.isNotEmpty()) vm.stopDiscovery()
    }

    fun startConnect(host: String, device: DiscoveredSoundbar?) {
        if (host.isBlank() || connecting) return
        if (noticeAccepted) {
            vm.connect(host, device)
        } else {
            pending = PendingConnection(host, device)
        }
    }

    pending?.let { request ->
        val target = request.host.ifBlank { "your soundbar" }
        AlertDialog(
            onDismissRequest = { pending = null },
            modifier = Modifier.dismissOnEscape { pending = null },
            title = { Text("Turn on External Control?") },
            text = {
                Text(
                    "Bravissima will turn on External Control on $target now so it can send commands " +
                        "over your local network.\n\n" +
                        "External Control uses an unencrypted local connection (TCP port 33336). " +
                        "Any device that can reach $target on your Wi-Fi or VLANs can then control the " +
                        "soundbar without a password.\n\n" +
                        "No Sony account or cloud service is involved. You can turn External Control off " +
                        "again in the soundbar's settings, or when you forget the soundbar in Bravissima.",
                )
            },
            confirmButton = {
                Button(onClick = {
                    pending = null
                    vm.acceptNotice()
                    vm.connect(request.host, request.device)
                }) { Text("Turn on & connect") }
            },
            dismissButton = {
                TextButton(onClick = { pending = null }) { Text("Cancel") }
            },
        )
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface),
    ) {
        val wide = maxWidth >= 840.dp
        if (wide) {
            Row(
                modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(32.dp),
                horizontalArrangement = Arrangement.spacedBy(32.dp),
            ) {
                HeroPane(Modifier.weight(1f))
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                ) {
                    DiscoveryPane(
                        discovered = uniqueDiscovered,
                        scanning = scanning,
                        connecting = connecting,
                        error = state.lastError,
                        manualIp = manualIp,
                        onManualIpChange = { manualIp = it },
                        onPick = { device -> startConnect(device.address.orEmpty(), device) },
                        onManualConnect = { startConnect(manualIp.trim(), null) },
                        onRetrySearch = { searchTick += 1 },
                        onDismissError = vm::dismissError,
                        subnetPrefix = subnetPrefix,
                        onSubnetPrefixChange = { subnetPrefix = it },
                        scanRunning = scanRunning,
                        scanResults = extraScanResults,
                        scanError = scanError,
                        onScanSubnet = { vm.scanSubnet(subnetPrefix) },
                        onPickScanned = { host -> startConnect(host, null) },
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize().safeDrawingPadding()
                    .verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                HeroPane()
                DiscoveryPane(
                    discovered = uniqueDiscovered,
                    scanning = scanning,
                    connecting = connecting,
                    error = state.lastError,
                    manualIp = manualIp,
                    onManualIpChange = { manualIp = it },
                    onPick = { device -> startConnect(device.address.orEmpty(), device) },
                    onManualConnect = { startConnect(manualIp.trim(), null) },
                    onRetrySearch = { searchTick += 1 },
                    onDismissError = vm::dismissError,
                    subnetPrefix = subnetPrefix,
                    onSubnetPrefixChange = { subnetPrefix = it },
                    scanRunning = scanRunning,
                    scanResults = extraScanResults,
                    scanError = scanError,
                    onScanSubnet = { vm.scanSubnet(subnetPrefix) },
                    onPickScanned = { host -> startConnect(host, null) },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HeroPane(modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
        color = cs.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = MaterialShapes.Cookie12Sided.toShape(),
                    color = cs.tertiaryContainer,
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Speaker,
                            contentDescription = null,
                            tint = cs.onTertiaryContainer,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Local · No account",
                    style = MaterialTheme.typography.labelLarge,
                    color = cs.onTertiaryContainer,
                )
            }
            Spacer(Modifier.height(8.dp))
            SoundbarHero(
                powerOn = true,
                volume = 58,
                muted = false,
                soundField = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = "Bravissima",
                style = MaterialTheme.typography.displaySmall,
                color = cs.onSurface,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Your BRAVIA Theatre soundbar, controlled on your LAN — no Sony account, no cloud.",
                style = MaterialTheme.typography.bodyLarge,
                color = cs.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun DiscoveryPane(
    discovered: List<DiscoveredSoundbar>,
    scanning: Boolean,
    connecting: Boolean,
    error: String?,
    manualIp: String,
    onManualIpChange: (String) -> Unit,
    onPick: (DiscoveredSoundbar) -> Unit,
    onManualConnect: () -> Unit,
    onRetrySearch: () -> Unit,
    onDismissError: () -> Unit,
    subnetPrefix: String,
    onSubnetPrefixChange: (String) -> Unit,
    scanRunning: Boolean,
    scanResults: List<ScannedSoundbar>,
    scanError: String?,
    onScanSubnet: () -> Unit,
    onPickScanned: (String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Find your soundbar", style = MaterialTheme.typography.headlineSmall, color = cs.onSurface)
        Text(
            "Searching your Wi-Fi network for the soundbar. On another network or VLAN? Use the options below.",
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant,
        )
        if (scanning && discovered.isEmpty()) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Spacer(Modifier.height(4.dp))
            Text(
                "Looking for your soundbar…",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
            )
        }
        discovered.forEach { device ->
            val supported = device.isSupportedModel
            Surface(
                onClick = { if (supported) onPick(device) },
                enabled = supported,
                shape = RoundedCornerShape(22.dp),
                color = if (supported) cs.secondaryContainer else cs.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Speaker,
                        contentDescription = null,
                        tint = if (supported) cs.onSecondaryContainer else cs.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = device.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (supported) cs.onSecondaryContainer else cs.onSurfaceVariant,
                        )
                        val subtitle = buildList {
                            device.identifiedModelName?.let(::add)
                            device.firmware?.let { add("Firmware $it") }
                            device.address?.let { add(it) }
                        }.joinToString(" · ")
                        if (subtitle.isNotBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (supported) cs.onSecondaryContainer else cs.onSurfaceVariant,
                            )
                        }
                        if (!supported) {
                            Text(
                                text = "Not supported yet — only HT-A9000 / Theatre Bar 9 is enabled",
                                style = MaterialTheme.typography.labelMedium,
                                color = cs.onSurfaceVariant,
                            )
                        }
                    }
                    if (supported) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = cs.onSecondaryContainer)
                    }
                }
            }
        }
        if (discovered.isEmpty() && !scanning) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cs.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.WifiFind, contentDescription = null, tint = cs.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "No soundbar found on this network",
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "If the soundbar is on another network or VLAN, enter its IP address or scan that subnet below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    TextButton(onClick = onRetrySearch) { Text("Search again") }
                }
            }
        }
        if (connecting) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(12.dp))
                Text("Connecting…", style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
            }
        }
        if (!error.isNullOrBlank() && !connecting) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = cs.errorContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text("Couldn't connect", style = MaterialTheme.typography.titleSmall, color = cs.onErrorContainer)
                    Text(error, style = MaterialTheme.typography.bodySmall, color = cs.onErrorContainer)
                    TextButton(onClick = onDismissError) { Text("Dismiss") }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text("Soundbar on another network or VLAN?", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
        Text(
            "Enter the soundbar's IP address (recommended: give it a fixed address on your router).",
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant,
        )
        OutlinedTextField(
            value = manualIp,
            onValueChange = onManualIpChange,
            label = { Text("Soundbar IP address (e.g. 192.0.2.10)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = onManualConnect,
            enabled = manualIp.isNotBlank() && !connecting,
            colors = ButtonDefaults.buttonColors(
                disabledContainerColor = cs.surfaceContainerHighest,
                disabledContentColor = cs.onSurfaceVariant,
            ),
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        ) {
            Text("Connect")
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Don't know the IP? Scan that network's subnet",
            style = MaterialTheme.typography.titleMedium,
            color = cs.onSurface,
        )
        Text(
            "Wi-Fi search doesn't cross VLANs. Scanning a /24 subnet checks each address's local control port; it only runs when you tap Scan.",
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant,
        )
        OutlinedTextField(
            value = subnetPrefix,
            onValueChange = onSubnetPrefixChange,
            label = { Text("Subnet (e.g. 192.0.2)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            modifier = Modifier.fillMaxWidth(),
        )
        FilledTonalButton(
            onClick = onScanSubnet,
            enabled = subnetPrefix.isNotBlank() && !scanRunning && !connecting,
            colors = ButtonDefaults.filledTonalButtonColors(
                disabledContainerColor = cs.surfaceContainerHighest,
                disabledContentColor = cs.onSurfaceVariant,
            ),
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        ) {
            Text(if (scanRunning) "Scanning…" else "Scan subnet")
        }
        if (scanRunning) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }
        if (!scanError.isNullOrBlank()) {
            Text(scanError, style = MaterialTheme.typography.bodySmall, color = cs.error)
        }
        scanResults.forEach { found ->
            Surface(
                onClick = { if (found.supported) onPickScanned(found.host) },
                enabled = found.supported,
                shape = RoundedCornerShape(20.dp),
                color = if (found.supported) cs.secondaryContainer else cs.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Speaker, contentDescription = null)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (found.supported) "BRAVIA Theatre Bar 9" else found.modelName,
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurface,
                        )
                        Text(
                            text = if (found.supported) "${found.modelName} · ${found.host}" else "${found.modelName} · not supported yet",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                    if (found.supported) Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                }
            }
        }
    }
}
