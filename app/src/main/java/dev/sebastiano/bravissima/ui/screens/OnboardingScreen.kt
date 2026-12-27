package dev.sebastiano.bravissima.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.retain.retain
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.sebastiano.bravissima.BravissimaViewModel
import dev.sebastiano.bravissima.R
import dev.sebastiano.bravissima.protocol.discovery.DiscoveredSoundbar
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.ui.DiscoveryHit
import dev.sebastiano.bravissima.ui.DiscoveryMerger
import dev.sebastiano.bravissima.ui.components.ConsoleActionKey
import dev.sebastiano.bravissima.ui.components.ConsoleArrow
import dev.sebastiano.bravissima.ui.components.ConsolePanel
import dev.sebastiano.bravissima.ui.components.ConsoleScanRule
import dev.sebastiano.bravissima.ui.components.ConsoleTextField
import dev.sebastiano.bravissima.ui.components.SetupPanes
import dev.sebastiano.bravissima.ui.components.SignalColors
import dev.sebastiano.bravissima.ui.components.SignalSectionLabel
import dev.sebastiano.bravissima.ui.components.SignalText
import dev.sebastiano.bravissima.ui.components.bravissimaFocusRing
import dev.sebastiano.bravissima.ui.components.signalColors
import kotlinx.coroutines.delay

private data class PendingConnection(val host: String, val device: DiscoveredSoundbar?)

@Composable
fun OnboardingScreen(
    vm: BravissimaViewModel,
    onStepComplete: () -> Unit,
) {
    val discovered by vm.discovered.collectAsStateWithLifecycle()
    val scanning by vm.discoveryActive.collectAsStateWithLifecycle()
    val noticeAccepted by vm.noticeAccepted.collectAsStateWithLifecycle()
    val state by vm.state.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val scanRunning by vm.scanRunning.collectAsStateWithLifecycle()
    val scanResults by vm.scanResults.collectAsStateWithLifecycle()
    val scanError by vm.scanError.collectAsStateWithLifecycle()
    val forgetNotice by vm.forgetNotice.collectAsStateWithLifecycle()
    val addressNotice by vm.addressNotice.collectAsStateWithLifecycle()
    val pal = signalColors(state)

    var manualIp by rememberSaveable { mutableStateOf("") }
    var showNetworkTools by rememberSaveable { mutableStateOf(false) }
    var subnetPrefix by rememberSaveable { mutableStateOf("") }
    var pending by retain { mutableStateOf<PendingConnection?>(null) }
    var searchTick by rememberSaveable { mutableStateOf(0) }

    // DiscoveryManager reports active only once Android acknowledges the request.
    var searchPending by remember(searchTick) { mutableStateOf(true) }
    LaunchedEffect(scanning) {
        if (scanning) searchPending = false
    }
    LaunchedEffect(searchTick) {
        vm.startDiscovery()
        delay(8_000)
        searchPending = false
        vm.stopDiscovery()
    }
    DisposableEffect(Unit) {
        onDispose { vm.stopDiscovery() }
    }

    val connecting = busy || state.link == LinkPhase.CONNECTING
    val hits = DiscoveryMerger.merge(discovered, scanResults)
    val hasSupportedHit = hits.any { it.supported }
    LaunchedEffect(Unit) { onStepComplete() }
    LaunchedEffect(hasSupportedHit) {
        if (hasSupportedHit) {
            searchPending = false
            vm.stopDiscovery()
            onStepComplete()
        }
    }
    LaunchedEffect(connecting) {
        if (connecting) onStepComplete()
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
        ConsentDialog(
            target = request.host.ifBlank { "your soundbar" },
            pal = pal,
            onDismiss = { pending = null },
            onConfirm = {
                pending = null
                // Persist consent only after a successful connection, so a failed probe can
                // never bypass the disclosure on the next device.
                vm.connect(request.host, request.device, acceptNoticeOnSuccess = true)
            },
        )
    }

    val linkState = localLinkState(
        connecting = connecting,
        searching = searchPending || scanning || scanRunning,
        hitCount = hits.size,
    )
    SetupPanes(
        overview = {
            SignalText(
                "Find your soundbar", pal.ink, 32.sp, FontWeight.Bold,
                lineHeight = 36.sp, maxLines = Int.MAX_VALUE,
                modifier = Modifier.semantics { heading() },
            )
            SignalText(
                "Bravissima connects directly to your BRAVIA Theatre Bar 9 over your home network.",
                pal.sub, 16.sp, FontWeight.Normal, lineHeight = 22.sp, maxLines = Int.MAX_VALUE,
            )
            LocalLinkPanel(
                state = linkState,
                hitCount = hits.size,
                pal = pal,
                onRetrySearch = { searchTick += 1 },
            )
        },
        controls = {
            forgetNotice?.let { notice ->
                ConsoleNoticePanel(
                    title = "External Control may still be on",
                    body = notice,
                    pal = pal,
                    onAction = vm::dismissForgetNotice,
                )
            }
            addressNotice?.let { notice ->
                ConsoleNoticePanel(
                    title = "Connection notice",
                    body = notice,
                    pal = pal,
                    onAction = vm::dismissAddressNotice,
                )
            }
            if (!state.lastError.isNullOrBlank() && !connecting) {
                ConsoleNoticePanel(
                    title = "Connection failed",
                    body = state.lastError.orEmpty(),
                    pal = pal,
                    onAction = vm::dismissError,
                )
            }
            if (hits.isNotEmpty()) {
                SignalSectionLabel("Soundbars", pal)
                hits.forEach { hit ->
                    key(hit.address) {
                        DiscoveryHitCard(hit = hit, pal = pal, enabled = !connecting) {
                            if (hit.supported) startConnect(hit.address, hit.mdnsDevice)
                        }
                    }
                }
                if (linkState == LinkState.FOUND) {
                    ConsoleActionKey(
                        label = "Search again", enabled = true, colors = pal,
                        modifier = Modifier.fillMaxWidth(), onClick = { searchTick += 1 },
                    )
                }
            }
            ConsoleActionKey(
                label = if (showNetworkTools) "Hide network tools" else "Connect by IP or subnet",
                enabled = !connecting,
                colors = pal,
                modifier = Modifier.fillMaxWidth(),
                onClick = { showNetworkTools = !showNetworkTools },
            )
            if (showNetworkTools) {
                NetworkToolsPanel(
                    pal = pal,
                    manualIp = manualIp,
                    onManualIpChange = { manualIp = it },
                    onManualConnect = { startConnect(manualIp.trim(), null) },
                    subnetPrefix = subnetPrefix,
                    onSubnetPrefixChange = { subnetPrefix = it },
                    scanRunning = scanRunning,
                    scanError = scanError,
                    connecting = connecting,
                    onScanSubnet = { vm.scanSubnet(subnetPrefix) },
                )
            }
        },
    )
}

internal enum class LinkState { SEARCHING, NOT_FOUND, FOUND, CONNECTING }

internal fun localLinkState(connecting: Boolean, searching: Boolean, hitCount: Int): LinkState = when {
    connecting -> LinkState.CONNECTING
    searching -> LinkState.SEARCHING
    hitCount > 0 -> LinkState.FOUND
    else -> LinkState.NOT_FOUND
}

@Composable
private fun LocalLinkPanel(
    state: LinkState,
    hitCount: Int,
    pal: SignalColors,
    onRetrySearch: () -> Unit,
) {
    val linked = state == LinkState.FOUND || state == LinkState.CONNECTING
    val status = when (state) {
        LinkState.SEARCHING -> "SEARCHING"
        LinkState.NOT_FOUND -> "NOT FOUND"
        LinkState.FOUND -> "$hitCount FOUND"
        LinkState.CONNECTING -> "CONNECTING"
    }
    ConsolePanel(colors = pal) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FlowRow(
                modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {
                    liveRegion = LiveRegionMode.Polite
                },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SignalText(
                    "LOCAL LINK", pal.sub, 11.sp, FontWeight.Bold, mono = true,
                    maxLines = Int.MAX_VALUE, modifier = Modifier.padding(end = 12.dp),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).background(if (state == LinkState.NOT_FOUND) pal.sub else pal.accent))
                    Spacer(Modifier.width(8.dp))
                    SignalText(status, pal.ink, 11.sp, FontWeight.Bold, mono = true, maxLines = Int.MAX_VALUE)
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(pal.line))
            Image(
                painter = painterResource(
                    if (linked) R.drawable.onboarding_illustration_connected
                    else R.drawable.onboarding_illustration_search,
                ),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxWidth().height(116.dp),
            )
            when (state) {
                LinkState.SEARCHING, LinkState.CONNECTING -> key(state) { ConsoleScanRule(pal) }
                LinkState.NOT_FOUND -> {
                    SignalText(
                        "Check that your soundbar is on the same network. On another VLAN, connect by IP or scan its subnet below.",
                        pal.sub, 15.sp, FontWeight.Normal, lineHeight = 21.sp, maxLines = Int.MAX_VALUE,
                    )
                    ConsoleActionKey(
                        label = "Search again", enabled = true, colors = pal,
                        modifier = Modifier.fillMaxWidth(), onClick = onRetrySearch,
                    )
                }
                LinkState.FOUND -> Unit
            }
        }
    }
}

@Composable
private fun DiscoveryHitCard(
    hit: DiscoveryHit,
    pal: SignalColors,
    enabled: Boolean,
    onPick: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val shape = RoundedCornerShape(if (pressed) 18.dp else 6.dp)
    val name = if (hit.supported) {
        hit.mdnsDevice?.friendlyName ?: "BRAVIA Theatre Bar 9"
    } else {
        hit.displayName.ifBlank { "Soundbar" }
    }
    val details = buildList {
        (hit.identifiedModel ?: hit.modelName).takeIf { it.isNotBlank() && it != name }?.let(::add)
        hit.firmware?.let { add("Firmware $it") }
        add(hit.address)
    }.joinToString(" · ")
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)
            .bravissimaFocusRing(source, 6.dp)
            .clip(shape)
            .background(if (pressed) pal.panelHigh else pal.panel)
            .border(1.dp, pal.line, shape)
            .clickable(
                enabled = enabled && hit.supported,
                role = Role.Button,
                interactionSource = source,
                onClickLabel = "Connect to $name",
                onClick = onPick,
            ).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SignalText(name, pal.ink, 16.sp, FontWeight.SemiBold, maxLines = Int.MAX_VALUE)
            SignalText(details, pal.sub, 14.sp, FontWeight.Normal, maxLines = Int.MAX_VALUE)
            if (!hit.supported) {
                SignalText("Not supported. Only HT-A9000 can connect.", pal.sub, 14.sp, FontWeight.Medium, maxLines = Int.MAX_VALUE)
            }
        }
        if (hit.supported) {
            Spacer(Modifier.width(10.dp))
            ConsoleArrow(pal.ink)
        }
    }
}

@Composable
private fun NetworkToolsPanel(
    pal: SignalColors,
    manualIp: String,
    onManualIpChange: (String) -> Unit,
    onManualConnect: () -> Unit,
    subnetPrefix: String,
    onSubnetPrefixChange: (String) -> Unit,
    scanRunning: Boolean,
    scanError: String?,
    connecting: Boolean,
    onScanSubnet: () -> Unit,
) {
    ConsolePanel(colors = pal, padding = 0.dp) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SignalSectionLabel("Direct link", pal)
            ConsoleTextField(
                value = manualIp,
                onValueChange = onManualIpChange,
                label = "IP address",
                placeholder = "192.0.2.25",
                pal = pal,
                enabled = !connecting,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            )
            ConsoleActionKey(
                label = "Connect by address",
                enabled = manualIp.isNotBlank() && !connecting,
                colors = pal,
                modifier = Modifier.fillMaxWidth(),
                onClick = onManualConnect,
            )
            Box(Modifier.fillMaxWidth().height(1.dp).background(pal.line))
            SignalSectionLabel("Network scan", pal)
            SignalText(
                "Search an address range for compatible soundbars. Only scan networks you manage.",
                pal.sub,
                15.sp,
                FontWeight.Normal,
                maxLines = Int.MAX_VALUE,
                lineHeight = 21.sp,
            )
            ConsoleTextField(
                value = subnetPrefix,
                onValueChange = onSubnetPrefixChange,
                label = "Subnet",
                placeholder = "192.0.2",
                pal = pal,
                enabled = !scanRunning && !connecting,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            )
            ConsoleActionKey(
                label = if (scanRunning) "Scanning…" else "Scan network",
                enabled = subnetPrefix.isNotBlank() && !scanRunning && !connecting,
                colors = pal,
                modifier = Modifier.fillMaxWidth(),
                onClick = onScanSubnet,
            )
            if (!scanError.isNullOrBlank()) {
                SignalText(
                    scanError, pal.ink, 15.sp, FontWeight.Medium, maxLines = Int.MAX_VALUE,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
    }
}

@Composable
private fun ConsoleNoticePanel(
    title: String,
    body: String,
    pal: SignalColors,
    onAction: () -> Unit,
) {
    ConsolePanel(colors = pal) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
                SignalText(title, pal.ink, 16.sp, FontWeight.Bold, maxLines = Int.MAX_VALUE)
                SignalText(body, pal.sub, 15.sp, FontWeight.Normal, maxLines = Int.MAX_VALUE, lineHeight = 21.sp)
            }
            ConsoleActionKey(
                label = "Dismiss", enabled = true, colors = pal,
                modifier = Modifier.widthIn(max = 220.dp).fillMaxWidth(), onClick = onAction,
            )
        }
    }
}

@Composable
private fun ConsentDialog(
    target: String,
    pal: SignalColors,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        ConsolePanel(
            colors = pal,
            padding = 0.dp,
            modifier = Modifier.safeDrawingPadding().padding(16.dp).widthIn(max = 480.dp),
        ) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SignalText(
                    "Allow local remote control?", pal.ink, 24.sp, FontWeight.Bold,
                    lineHeight = 29.sp, maxLines = Int.MAX_VALUE, modifier = Modifier.semantics { heading() },
                )
                SignalText(
                    "Bravissima needs to enable External Control on $target.",
                    pal.ink, 16.sp, FontWeight.Normal, maxLines = Int.MAX_VALUE, lineHeight = 22.sp,
                )
                SignalText(
                    "Commands aren’t encrypted. Other devices that can reach the soundbar may also control it without a password. Only enable this on a trusted network.",
                    pal.ink, 15.sp, FontWeight.Medium, maxLines = Int.MAX_VALUE, lineHeight = 21.sp,
                )
                SignalText(
                    "You can turn External Control off in the soundbar’s settings or when you forget the soundbar here.",
                    pal.sub, 15.sp, FontWeight.Normal, maxLines = Int.MAX_VALUE, lineHeight = 21.sp,
                )
                ConsoleActionKey(
                    label = "Enable and connect", primary = true, enabled = true, colors = pal,
                    modifier = Modifier.fillMaxWidth(), onClick = onConfirm,
                )
                ConsoleActionKey(
                    label = "Cancel", enabled = true, colors = pal,
                    modifier = Modifier.fillMaxWidth(), onClick = onDismiss,
                )
            }
        }
    }
}
