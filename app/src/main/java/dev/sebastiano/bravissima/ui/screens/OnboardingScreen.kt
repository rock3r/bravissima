package dev.sebastiano.bravissima.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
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
import dev.sebastiano.bravissima.protocol.model.SoundbarState
import dev.sebastiano.bravissima.ui.DiscoveryHit
import dev.sebastiano.bravissima.ui.DiscoveryMerger
import dev.sebastiano.bravissima.ui.components.ConsoleActionKey
import dev.sebastiano.bravissima.ui.components.ConsoleArrow
import dev.sebastiano.bravissima.ui.components.ConsoleKey
import dev.sebastiano.bravissima.ui.components.ConsolePanel
import dev.sebastiano.bravissima.ui.components.ConsoleScanRule
import dev.sebastiano.bravissima.ui.components.ConsoleTextField
import dev.sebastiano.bravissima.ui.components.OnboardingStage
import dev.sebastiano.bravissima.ui.components.SignalSectionLabel
import dev.sebastiano.bravissima.ui.components.SignalText
import dev.sebastiano.bravissima.ui.components.bravissimaFocusRing
import dev.sebastiano.bravissima.ui.components.signalColors
import kotlinx.coroutines.delay

private data class PendingConnection(val host: String, val device: DiscoveredSoundbar?)

@Composable
fun OnboardingScreen(
    vm: BravissimaViewModel,
    onStageBounds: (Rect) -> Unit = {},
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
    var pending by remember { mutableStateOf<PendingConnection?>(null) }
    var searchTick by rememberSaveable { mutableStateOf(0) }

    LaunchedEffect(searchTick) {
        vm.startDiscovery()
        delay(8_000)
        vm.stopDiscovery()
    }
    DisposableEffect(Unit) {
        onDispose { vm.stopDiscovery() }
    }

    val connecting = busy || state.link == LinkPhase.CONNECTING
    val hits = DiscoveryMerger.merge(discovered, scanResults)
    val hasSupportedHit = hits.any { it.supported }
    var ledPulse by remember { mutableIntStateOf(1) }
    var previousSupported by remember { mutableStateOf(false) }

    LaunchedEffect(hasSupportedHit) {
        if (hasSupportedHit) vm.stopDiscovery()
        if (hasSupportedHit && !previousSupported) ledPulse += 1
        previousSupported = hasSupportedHit
    }
    LaunchedEffect(connecting) {
        if (connecting) ledPulse += 1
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

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().background(pal.bg),
    ) {
        val contentMax = 640.dp
        Column(
            modifier = Modifier.fillMaxSize().safeDrawingPadding(),
        ) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.TopCenter,
            ) {
            Column(
                modifier = Modifier.widthIn(max = contentMax).fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SignalSectionLabel("SETUP / 01", pal)
                    SignalText(
                        "Find your soundbar",
                        pal.ink,
                        32.sp,
                        FontWeight.Bold,
                        lineHeight = 34.sp,
                        maxLines = 2,
                        modifier = Modifier.semantics { heading() },
                    )
                    SignalText(
                        "Bravissima talks to your BRAVIA Theatre soundbar directly on your home network.",
                        pal.sub,
                        15.sp,
                        FontWeight.Normal,
                        maxLines = 3,
                        lineHeight = 20.sp,
                    )
                }
                val linkState = when {
                    connecting -> LinkState.CONNECTING
                    scanning -> LinkState.SEARCHING
                    hits.isNotEmpty() -> LinkState.FOUND
                    else -> LinkState.NOT_FOUND
                }
                LocalLinkPanel(
                    state = linkState,
                    hitCount = hits.size,
                    pal = pal,
                    onRetrySearch = { searchTick += 1 },
                )
                forgetNotice?.let { notice ->
                    ConsoleNoticePanel(
                        title = "External Control may still be on",
                        body = notice,
                        pal = pal,
                        accent = pal.accent,
                        actionLabel = "Dismiss",
                        onAction = { vm.dismissForgetNotice() },
                    )
                }
                addressNotice?.let { notice ->
                    ConsoleNoticePanel(
                        title = "Connection notice",
                        body = notice,
                        pal = pal,
                        accent = pal.hot,
                        actionLabel = "Dismiss",
                        onAction = { vm.dismissAddressNotice() },
                    )
                }
                if (!state.lastError.isNullOrBlank() && !connecting) {
                    ConsoleNoticePanel(
                        title = "Connection failed",
                        body = state.lastError.orEmpty(),
                        pal = pal,
                        accent = pal.hot,
                        actionLabel = "Dismiss",
                        onAction = vm::dismissError,
                    )
                }
                if (hits.isNotEmpty()) {
                    SignalSectionLabel("Soundbars on this network", pal)
                    hits.forEach { hit ->
                        DiscoveryHitCard(hit = hit, pal = pal, enabled = !connecting) {
                            if (hit.supported) startConnect(hit.address, hit.mdnsDevice)
                        }
                    }
                }
                if (hits.isNotEmpty() && !scanning) {
                    ConsoleActionKey(
                        label = "Search again",
                        enabled = !connecting,
                        colors = pal,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { searchTick += 1 },
                    )
                }
                if (!showNetworkTools) {
                    ConsoleActionKey(
                        label = "Connect by IP address",
                        enabled = !connecting,
                        colors = pal,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { showNetworkTools = true },
                    )
                } else {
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
            }
            }
            Box(
                modifier = Modifier.fillMaxWidth().onGloballyPositioned { onStageBounds(it.boundsInRoot()) },
                contentAlignment = Alignment.Center,
            ) {
                OnboardingStage(
                    progress = 1f,
                    pulseToken = ledPulse,
                    modifier = Modifier.widthIn(max = contentMax).fillMaxWidth(),
                    height = 136.dp,
                )
            }
        }
    }
}

private enum class LinkState { SEARCHING, NOT_FOUND, FOUND, CONNECTING }

@Composable
private fun LocalLinkPanel(
    state: LinkState,
    hitCount: Int,
    pal: dev.sebastiano.bravissima.ui.components.SignalColors,
    onRetrySearch: () -> Unit,
) {
    val active = state == LinkState.SEARCHING || state == LinkState.CONNECTING
    val linked = state == LinkState.FOUND || state == LinkState.CONNECTING
    val status = when (state) {
        LinkState.SEARCHING -> "SEARCHING"
        LinkState.NOT_FOUND -> "NOT FOUND"
        LinkState.FOUND -> "$hitCount FOUND"
        LinkState.CONNECTING -> "CONNECTING"
    }
    ConsolePanel(colors = pal, padding = 0.dp) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SignalText("LOCAL LINK", pal.sub, 11.sp, FontWeight.Bold, mono = true, letterSpacing = 1.5.sp)
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier.size(8.dp).background(
                        when (state) {
                            LinkState.SEARCHING, LinkState.CONNECTING -> pal.accent
                            LinkState.FOUND -> pal.accent
                            LinkState.NOT_FOUND -> pal.line
                        },
                    ),
                )
                Spacer(Modifier.width(8.dp))
                SignalText(
                    status,
                    if (active || state == LinkState.FOUND) pal.accentInk else pal.sub,
                    11.sp,
                    FontWeight.Bold,
                    mono = true,
                    letterSpacing = 1.1.sp,
                )
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(pal.line))
            Image(
                painter = painterResource(
                    if (linked) R.drawable.onboarding_illustration_connected
                    else R.drawable.onboarding_illustration_search,
                ),
                contentDescription = when (state) {
                    LinkState.CONNECTING -> "Connecting the remote to the soundbar"
                    LinkState.FOUND -> "Remote linked to the soundbar on your local network"
                    LinkState.SEARCHING -> "Searching for the soundbar on your local network"
                    LinkState.NOT_FOUND -> "No soundbar found while searching your local network"
                },
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp).height(118.dp),
            )
            when (state) {
                LinkState.SEARCHING -> {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 14.dp).padding(bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SignalText("Searching this network for compatible soundbars…", pal.sub, 13.sp, FontWeight.Normal, maxLines = 2)
                        ConsoleScanRule(active = true, pal = pal)
                    }
                }
                LinkState.CONNECTING -> {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 14.dp).padding(bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SignalText("Tuning in to the soundbar on your local network…", pal.ink, 14.sp, FontWeight.Medium, maxLines = 2)
                        ConsoleScanRule(active = true, pal = pal)
                    }
                }
                LinkState.NOT_FOUND -> {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 14.dp).padding(bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SignalText("NO SOUNDBAR FOUND", pal.ink, 14.sp, FontWeight.SemiBold, maxLines = 1)
                        SignalText(
                            "Make sure it is on and on the same network, or connect by IP address below.",
                            pal.sub,
                            13.sp,
                            FontWeight.Normal,
                            maxLines = 3,
                            lineHeight = 18.sp,
                        )
                        ConsoleActionKey(
                            label = "Search again",
                            enabled = true,
                            colors = pal,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = onRetrySearch,
                        )
                    }
                }
                LinkState.FOUND -> {
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun DiscoveryHitCard(
    hit: DiscoveryHit,
    pal: dev.sebastiano.bravissima.ui.components.SignalColors,
    enabled: Boolean,
    onPick: () -> Unit,
) {
    val supported = hit.supported
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val shape = RoundedCornerShape(if (pressed && supported) 14.dp else 5.dp)
    val details = buildList {
        (hit.identifiedModel ?: hit.modelName).takeIf { it.isNotBlank() }?.let(::add)
        hit.firmware?.let { add("Firmware $it") }
        hit.address.takeIf { it.isNotBlank() }?.let(::add)
    }.distinct().joinToString(" · ")
    Box(
        modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)
            .bravissimaFocusRing(source, 5.dp)
            .clip(shape)
            .background(if (pressed && supported) pal.panelHigh else pal.panel)
            .border(1.dp, if (supported) pal.line else pal.line.copy(alpha = 0.5f), shape)
            .clickable(
                enabled = enabled && supported,
                role = Role.Button,
                interactionSource = source,
                onClick = onPick,
            ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(4.dp))
                    .background(pal.bg)
                    .border(1.dp, if (supported) pal.line else pal.line.copy(alpha = 0.5f), RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center,
            ) {
                SignalText("SB", if (supported) pal.accent else pal.sub, 11.sp, FontWeight.Bold, mono = true, letterSpacing = 1.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                SignalText(
                    if (supported) "BRAVIA Theatre Bar 9" else hit.displayName,
                    if (supported) pal.ink else pal.sub,
                    16.sp,
                    FontWeight.SemiBold,
                    maxLines = 2,
                )
                if (details.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    SignalText(details, if (supported) pal.sub else pal.sub.copy(alpha = 0.7f), 12.sp, FontWeight.Normal, maxLines = 2)
                }
                if (!supported) {
                    Spacer(Modifier.height(2.dp))
                    SignalText("Not supported yet — HT-A9000 only", pal.sub.copy(alpha = 0.7f), 12.sp, FontWeight.Normal, maxLines = 2)
                }
            }
            Spacer(Modifier.width(10.dp))
            if (supported) {
                ConsoleArrow(pal.ink)
            } else {
                SignalText("LOCKED", pal.sub, 10.sp, FontWeight.Bold, mono = true, letterSpacing = 1.sp)
            }
        }
    }
}

@Composable
private fun NetworkToolsPanel(
    pal: dev.sebastiano.bravissima.ui.components.SignalColors,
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
            SignalSectionLabel("Direct connection", pal)
            ConsoleTextField(
                value = manualIp,
                onValueChange = onManualIpChange,
                label = "IP address",
                placeholder = "192.168.2.236",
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
            SignalSectionLabel("Scan another network", pal)
            SignalText(
                "Search an address range for compatible soundbars. Only scan networks you manage.",
                pal.sub,
                13.sp,
                FontWeight.Normal,
                maxLines = 3,
                lineHeight = 18.sp,
            )
            ConsoleTextField(
                value = subnetPrefix,
                onValueChange = onSubnetPrefixChange,
                label = "Subnet",
                placeholder = "192.168.2",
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
            if (scanRunning) {
                ConsoleScanRule(active = true, pal = pal)
            }
            if (!scanError.isNullOrBlank()) {
                SignalText(scanError, pal.accentInk, 13.sp, FontWeight.Medium, maxLines = 3)
            }
        }
    }
}

@Composable
private fun ConsoleNoticePanel(
    title: String,
    body: String,
    pal: dev.sebastiano.bravissima.ui.components.SignalColors,
    accent: Color,
    actionLabel: String,
    onAction: () -> Unit,
) {
    ConsolePanel(colors = pal, padding = 0.dp) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).background(accent))
                Spacer(Modifier.width(8.dp))
                SignalText(title.uppercase(), accent, 11.sp, FontWeight.Bold, mono = true, letterSpacing = 1.4.sp, maxLines = 2)
            }
            SignalText(body, pal.ink, 14.sp, FontWeight.Normal, maxLines = 5, lineHeight = 19.sp)
            ConsoleActionKey(
                label = actionLabel,
                enabled = true,
                colors = pal,
                modifier = Modifier.widthIn(max = 220.dp).fillMaxWidth(),
                onClick = onAction,
            )
        }
    }
}

@Composable
private fun ConsentDialog(
    target: String,
    pal: dev.sebastiano.bravissima.ui.components.SignalColors,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier.fillMaxSize().padding(20.dp),
            contentAlignment = Alignment.Center,
        ) {
            ConsolePanel(colors = pal, padding = 0.dp) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(18.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SignalText(
                        "Allow local remote control?",
                        pal.ink,
                        24.sp,
                        FontWeight.Bold,
                        lineHeight = 27.sp,
                        maxLines = 2,
                    )
                    SignalText(
                        "Bravissima needs to enable External Control on $target.",
                        pal.ink,
                        15.sp,
                        FontWeight.Normal,
                        maxLines = 3,
                        lineHeight = 20.sp,
                    )
                    listOf(
                        "Commands aren't encrypted. Other devices that can reach $target may also control it without a password.",
                        "Only enable this on a trusted network.",
                        "You can turn External Control off in the soundbar's settings or when you forget the soundbar here.",
                    ).forEach { bullet ->
                        Row(verticalAlignment = Alignment.Top) {
                            Box(Modifier.padding(top = 6.dp).size(5.dp).background(pal.accent))
                            Spacer(Modifier.width(10.dp))
                            SignalText(bullet, pal.sub, 13.sp, FontWeight.Normal, maxLines = 5, lineHeight = 18.sp)
                        }
                    }
                    ConsoleKey(
                        label = "Enable and connect",
                        active = true,
                        enabled = true,
                        colors = pal,
                        modifier = Modifier.fillMaxWidth(),
                        semanticLabel = "Enable External Control and connect",
                        onClick = onConfirm,
                    )
                    ConsoleActionKey(
                        label = "Cancel",
                        enabled = true,
                        colors = pal,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onDismiss,
                    )
                }
            }
        }
    }
}
