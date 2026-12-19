package dev.sebastiano.bravissima.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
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
import androidx.compose.material.icons.rounded.Info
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
import dev.sebastiano.bravissima.ui.DiscoveryHit
import dev.sebastiano.bravissima.ui.DiscoveryMerger
import dev.sebastiano.bravissima.ui.components.OrbStyle
import dev.sebastiano.bravissima.ui.components.SoundFieldOrb
import dev.sebastiano.bravissima.ui.components.SoundbarHero
import dev.sebastiano.bravissima.ui.components.dismissOnEscape
import dev.sebastiano.bravissima.ui.motion.AppMotion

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
    val autoDiscovery by vm.autoDiscovery.collectAsStateWithLifecycle(initialValue = false)
    val forgetNotice by vm.forgetNotice.collectAsStateWithLifecycle()
    val addressNotice by vm.addressNotice.collectAsStateWithLifecycle()

    var manualIp by rememberSaveable { mutableStateOf("") }
    var userRequestedSearch by rememberSaveable { mutableStateOf(false) }
    var discoveryStarted by rememberSaveable { mutableStateOf(false) }
    var showNetworkTools by rememberSaveable { mutableStateOf(false) }
    var subnetPrefix by rememberSaveable { mutableStateOf("192.168.0") }
    var pending by remember { mutableStateOf<PendingConnection?>(null) }
    var searchTick by rememberSaveable { mutableStateOf(0) }

    // mDNS multicast does not cross VLANs: stop the multicast search after a short window
    // and let the user enter an IP or scan the other /24 subnet. Users who prefer no
    // automatic multicast probe can leave discovery off until they tap Search.
    val searchAllowed = autoDiscovery || userRequestedSearch
    LaunchedEffect(searchTick, searchAllowed) {
        if (!searchAllowed) return@LaunchedEffect
        discoveryStarted = true
        vm.startDiscovery()
        delay(8_000)
        vm.stopDiscovery()
    }
    DisposableEffect(Unit) {
        onDispose { vm.stopDiscovery() }
    }

    val connecting = busy || state.link == LinkPhase.CONNECTING
    val hits = DiscoveryMerger.merge(discovered, scanResults)
    // Keep failure recovery user-driven: do not auto-expand both manual tools; the
    // "Connect by IP" affordance is always available below.
    val revealNetworkTools = showNetworkTools
    val hasSupportedHit = hits.any { it.supported }

    LaunchedEffect(hasSupportedHit) {
        if (hasSupportedHit) vm.stopDiscovery()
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
            icon = { Icon(Icons.Rounded.Info, contentDescription = null) },
            title = { Text("Turn on External Control?") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        "Bravissima needs External Control on $target to send commands locally.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(10.dp))
                    listOf(
                        "Uses unencrypted TCP port 33336 on your local network.",
                        "Any device that can reach $target on your Wi-Fi or VLANs can control it without a password.",
                        "No Sony account or cloud. Turn it off in the soundbar's settings or when you forget the soundbar here.",
                    ).forEach { bullet ->
                        Row(Modifier.padding(vertical = 3.dp)) {
                            Text("•  ", style = MaterialTheme.typography.bodyMedium)
                            Text(bullet, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    pending = null
                    // Persist the consent only after the connection actually succeeds, so a
                    // failed probe can never bypass the disclosure on the next device.
                    vm.connect(request.host, request.device, acceptNoticeOnSuccess = true)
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
                        hits = hits,
                        searchEnabled = searchAllowed,
                        scanning = scanning,
                        connecting = connecting,
                        error = state.lastError,
                        forgetNotice = forgetNotice,
                        addressNotice = addressNotice,
                        onDismissNotice = vm::dismissForgetNotice,
                        onDismissAddressNotice = vm::dismissAddressNotice,
                        manualIp = manualIp,
                        onManualIpChange = { manualIp = it },
                        onPick = { hit -> startConnect(hit.address, hit.mdnsDevice) },
                        onManualConnect = { startConnect(manualIp.trim(), null) },
                        onRetrySearch = { userRequestedSearch = true; searchTick += 1 },
                        onDismissError = vm::dismissError,
                        subnetPrefix = subnetPrefix,
                        onSubnetPrefixChange = { subnetPrefix = it },
                        scanRunning = scanRunning,
                        scanError = scanError,
                        onScanSubnet = { vm.scanSubnet(subnetPrefix) },
                        showNetworkTools = revealNetworkTools,
                        onShowNetworkTools = { showNetworkTools = true },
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
                    hits = hits,
                    searchEnabled = searchAllowed,
                    scanning = scanning,
                    connecting = connecting,
                    error = state.lastError,
                    forgetNotice = forgetNotice,
                    addressNotice = addressNotice,
                    onDismissNotice = vm::dismissForgetNotice,
                    onDismissAddressNotice = vm::dismissAddressNotice,
                    manualIp = manualIp,
                    onManualIpChange = { manualIp = it },
                    onPick = { hit -> startConnect(hit.address, hit.mdnsDevice) },
                    onManualConnect = { startConnect(manualIp.trim(), null) },
                    onRetrySearch = { userRequestedSearch = true; searchTick += 1 },
                    onDismissError = vm::dismissError,
                    subnetPrefix = subnetPrefix,
                    onSubnetPrefixChange = { subnetPrefix = it },
                    scanRunning = scanRunning,
                    scanError = scanError,
                    onScanSubnet = { vm.scanSubnet(subnetPrefix) },
                    showNetworkTools = revealNetworkTools,
                    onShowNetworkTools = { showNetworkTools = true },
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
            var entered by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) { entered = true }
            AnimatedVisibility(
                visible = entered,
                enter = fadeIn(animationSpec = AppMotion.defaultEffects()) +
                    scaleIn(initialScale = 0.96f, animationSpec = AppMotion.defaultSpatial()),
            ) {
                SoundbarHero(
                    powerOn = true,
                    volume = 58,
                    muted = false,
                    soundField = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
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
    hits: List<DiscoveryHit>,
    searchEnabled: Boolean,
    scanning: Boolean,
    connecting: Boolean,
    error: String?,
    forgetNotice: String?,
    addressNotice: String?,
    onDismissNotice: () -> Unit,
    onDismissAddressNotice: () -> Unit,
    manualIp: String,
    onManualIpChange: (String) -> Unit,
    onPick: (DiscoveryHit) -> Unit,
    onManualConnect: () -> Unit,
    onRetrySearch: () -> Unit,
    onDismissError: () -> Unit,
    subnetPrefix: String,
    onSubnetPrefixChange: (String) -> Unit,
    scanRunning: Boolean,
    scanError: String?,
    onScanSubnet: () -> Unit,
    showNetworkTools: Boolean,
    onShowNetworkTools: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (forgetNotice != null) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cs.errorContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text("External Control may still be on", style = MaterialTheme.typography.titleSmall, color = cs.onErrorContainer)
                    Spacer(Modifier.height(4.dp))
                    Text(forgetNotice, style = MaterialTheme.typography.bodySmall, color = cs.onErrorContainer)
                    TextButton(onClick = onDismissNotice) { Text("Dismiss", color = cs.onErrorContainer) }
                }
            }
        }
        if (addressNotice != null) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cs.secondaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text(addressNotice, style = MaterialTheme.typography.bodySmall, color = cs.onSecondaryContainer)
                    TextButton(onClick = onDismissAddressNotice) { Text("Dismiss", color = cs.onSecondaryContainer) }
                }
            }
        }
        Text("Find your soundbar", style = MaterialTheme.typography.headlineSmall, color = cs.onSurface)
        Text(
            when {
                scanning -> "Searching your Wi-Fi network for the soundbar…"
                searchEnabled && hits.isNotEmpty() -> "Soundbar found. Pick it below, or connect another address."
                searchEnabled -> "Nothing found nearby. Connect by IP or scan the subnet below."
                else -> "Automatic nearby search is off. Enter the soundbar's IP address, scan its network, or search nearby."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant,
        )
        if (!searchEnabled && hits.isEmpty() && !scanning) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cs.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    SoundFieldOrb(OrbStyle.SEARCHING, Modifier.height(84.dp).fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Nearby search is off",
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "No local multicast is sent unless you ask. You can still connect with an IP address or scan below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    TextButton(onClick = onRetrySearch) { Text("Search nearby soundbars") }
                }
            }
        }
        if (searchEnabled && scanning && hits.isEmpty()) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Spacer(Modifier.height(4.dp))
            Text(
                "Looking for your soundbar…",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
            )
        }
        hits.forEach { hit ->
            val supported = hit.supported
            Surface(
                onClick = { if (supported) onPick(hit) },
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
                            text = if (supported) "BRAVIA Theatre Bar 9" else hit.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (supported) cs.onSecondaryContainer else cs.onSurfaceVariant,
                        )
                        val subtitle = buildList {
                            (hit.identifiedModel ?: hit.modelName).takeIf { it.isNotBlank() }?.let(::add)
                            hit.firmware?.let { add("Firmware $it") }
                            hit.address.takeIf { it.isNotBlank() }?.let(::add)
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
        if (searchEnabled && hits.isEmpty() && !scanning) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cs.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    SoundFieldOrb(OrbStyle.EMPTY, Modifier.height(88.dp).fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "No soundbar found on this network",
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "If the soundbar is on another network or VLAN, enter its IP address or scan that network below.",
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
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    SoundFieldOrb(OrbStyle.ERROR, Modifier.size(52.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Couldn't connect", style = MaterialTheme.typography.titleSmall, color = cs.onErrorContainer)
                        Text(error, style = MaterialTheme.typography.bodySmall, color = cs.onErrorContainer)
                        TextButton(onClick = onDismissError) { Text("Dismiss", color = cs.onErrorContainer) }
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        if (!showNetworkTools) {
            TextButton(onClick = onShowNetworkTools) {
                Text("Another network or VLAN? Enter IP or scan subnet")
            }
        } else {
            Text("Soundbar on another network or VLAN?", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
            Text(
                "Enter the soundbar's IP address (recommended: give it a fixed address on your router).",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
            )
            OutlinedTextField(
                value = manualIp,
                onValueChange = onManualIpChange,
                label = { Text("Soundbar IP address (e.g. 192.168.0.10)") },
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
                label = { Text("Subnet (e.g. 192.168.0)") },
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
        }
    }
}
