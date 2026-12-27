package dev.sebastiano.bravissima.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.LocalIndication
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.sebastiano.bravissima.BravissimaViewModel
import dev.sebastiano.bravissima.protocol.discovery.SubnetScanner
import dev.sebastiano.bravissima.protocol.discovery.DiscoveredSoundbar
import dev.sebastiano.bravissima.protocol.discovery.ModelSupport
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.ui.DiscoveryHit
import dev.sebastiano.bravissima.ui.DiscoveryMerger
import dev.sebastiano.bravissima.ui.components.ConsoleActionKey
import dev.sebastiano.bravissima.ui.components.ConsoleArrow
import dev.sebastiano.bravissima.ui.components.ConsolePanel
import dev.sebastiano.bravissima.ui.components.ConsoleScanRule
import dev.sebastiano.bravissima.ui.components.SearchMotif
import dev.sebastiano.bravissima.ui.components.SetupPanes
import dev.sebastiano.bravissima.ui.components.SignalColors
import dev.sebastiano.bravissima.ui.components.SignalSectionLabel
import dev.sebastiano.bravissima.ui.components.SignalText
import dev.sebastiano.bravissima.ui.components.bravissimaFocusRing
import dev.sebastiano.bravissima.ui.components.consoleKeySurface
import dev.sebastiano.bravissima.ui.components.signalColors
import dev.sebastiano.bravissima.ui.motion.AppMotion
import dev.sebastiano.bravissima.ui.theme.MonoFontFamily
import kotlinx.coroutines.delay

private enum class ManualEntryMode { IP, SUBNET }

private val SubnetPrefixChoices = SubnetScanner.MIN_PREFIX..SubnetScanner.MAX_PREFIX

internal fun isValidIpv4(value: String): Boolean {
    val parts = value.split('.')
    return parts.size == 4 && parts.all { part ->
        part.isNotEmpty() && part.length <= 3 && part.all { it.isDigit() } &&
            (part.toIntOrNull() ?: return@all false) in 0..255
    }
}

internal fun ipv4Groups(value: String): List<String> {
    val parts = value.split('.')
    return List(4) { parts.getOrNull(it).orEmpty().filter { ch -> ch.isDigit() }.take(3) }
}

internal fun updateIpv4Group(value: String, index: Int, raw: String): String {
    val groups = ipv4Groups(value).toMutableList()
    val digits = raw.filter { it.isDigit() }.take(3)
    if (digits.isNotEmpty() && (digits.toIntOrNull() ?: 999) > 255) {
        return groups.joinToString(".")
    }
    groups[index] = digits
    return groups.joinToString(".")
}

internal fun subnetHostCount(prefix: Int): Int =
    if (prefix in 0..30) (1 shl (32 - prefix)) - 2 else 0

@Composable
internal fun OnboardingScreen(
    vm: BravissimaViewModel,
    onStepComplete: () -> Unit,
    onSearchMotifChange: (SearchMotif) -> Unit = {},
) {
    val discovered by vm.discovered.collectAsStateWithLifecycle()
    val scanning by vm.discoveryActive.collectAsStateWithLifecycle()
    val pendingConsent by vm.pendingConsent.collectAsStateWithLifecycle()
    val state by vm.state.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val scanRunning by vm.scanRunning.collectAsStateWithLifecycle()
    val scanResults by vm.scanResults.collectAsStateWithLifecycle()
    val scanError by vm.scanError.collectAsStateWithLifecycle()
    val forgetNotice by vm.forgetNotice.collectAsStateWithLifecycle()
    val addressNotice by vm.addressNotice.collectAsStateWithLifecycle()
    val pal = signalColors(state)

    var manualMode by rememberSaveable { mutableStateOf(ManualEntryMode.IP) }
    var manualIp by rememberSaveable { mutableStateOf("") }
    var subnetIp by rememberSaveable { mutableStateOf("") }
    var subnetPrefix by rememberSaveable { mutableIntStateOf(SubnetScanner.DEFAULT_PREFIX) }
    var showOptions by rememberSaveable { mutableStateOf(false) }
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
        vm.connectFromOnboarding(host, device)
    }

    pendingConsent?.let { request ->
        ConsentDialog(
            target = request.host.ifBlank { "your soundbar" },
            pal = pal,
            onDismiss = vm::cancelPendingConnect,
            onConfirm = vm::confirmPendingConnect,
        )
    }

    val searchingAny = searchPending || scanning || scanRunning
    val linkState = localLinkState(
        connecting = connecting,
        searching = searchingAny,
        hitCount = hits.size,
    )
    val searchMotif = when (linkState) {
        LinkState.SEARCHING -> SearchMotif.SEARCHING
        LinkState.NOT_FOUND -> SearchMotif.NOT_FOUND
        LinkState.FOUND, LinkState.CONNECTING -> SearchMotif.NONE
    }
    SideEffect { onSearchMotifChange(searchMotif) }
    DisposableEffect(Unit) { onDispose { onSearchMotifChange(SearchMotif.NONE) } }

    SetupPanes(
        overview = {
            SignalText(
                "Find your soundbar", pal.ink, 32.sp, FontWeight.Bold,
                lineHeight = 36.sp, maxLines = Int.MAX_VALUE,
                modifier = Modifier.semantics { heading() },
            )
        },
        controls = {
            val canSearch = !connecting && !scanRunning
            SplitSearchAction(
                pal = pal,
                searchEnabled = canSearch,
                optionsEnabled = !connecting && !scanRunning,
                onSearchAgain = {
                    vm.clearScanResults()
                    searchTick += 1
                },
                onOpenOptions = { showOptions = true },
            )
            when (linkState) {
                LinkState.SEARCHING, LinkState.CONNECTING -> {
                    Column(
                        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {
                            liveRegion = LiveRegionMode.Polite
                        },
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ConsoleScanRule(pal)
                        SignalText(
                            when {
                                connecting -> "Connecting…"
                                scanRunning -> "Scanning subnet…"
                                else -> "Searching…"
                            },
                            pal.sub, 14.sp, FontWeight.Medium, maxLines = Int.MAX_VALUE,
                        )
                    }
                }
                LinkState.NOT_FOUND -> {
                    SignalText(
                        "Nothing found. Check the network, or open search options to try a subnet or IP.",
                        pal.sub, 15.sp, FontWeight.Normal, lineHeight = 21.sp, maxLines = Int.MAX_VALUE,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
                LinkState.FOUND -> Unit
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
            }
            if (!scanError.isNullOrBlank()) {
                ConsoleNoticePanel(
                    title = "Subnet scan failed",
                    body = scanError.orEmpty(),
                    pal = pal,
                    onAction = vm::dismissScanError,
                )
            }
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
        },
    )

    if (showOptions) {
        SearchOptionsSheet(
            pal = pal,
            mode = manualMode,
            onModeChange = { manualMode = it },
            ipValue = manualIp,
            onIpChange = { manualIp = it },
            subnetValue = subnetIp,
            onSubnetChange = { subnetIp = it },
            prefix = subnetPrefix,
            onPrefixChange = { subnetPrefix = it },
            enabled = !connecting && !scanRunning,
            onDismiss = { showOptions = false },
            onConnect = { host ->
                showOptions = false
                startConnect(host, null)
            },
            onScanSubnet = { cidr ->
                showOptions = false
                vm.stopDiscovery()
                searchPending = false
                vm.clearScanResults()
                vm.scanSubnet(cidr)
            },
        )
    }
}

internal enum class LinkState { SEARCHING, NOT_FOUND, FOUND, CONNECTING }

internal fun localLinkState(connecting: Boolean, searching: Boolean, hitCount: Int): LinkState = when {
    connecting -> LinkState.CONNECTING
    searching -> LinkState.SEARCHING
    hitCount > 0 -> LinkState.FOUND
    else -> LinkState.NOT_FOUND
}

@Composable
private fun SplitSearchAction(
    pal: SignalColors,
    searchEnabled: Boolean,
    optionsEnabled: Boolean,
    onSearchAgain: () -> Unit,
    onOpenOptions: () -> Unit,
) {
    val searchSource = remember { MutableInteractionSource() }
    val searchPressed by searchSource.collectIsPressedAsState()
    val optionsSource = remember { MutableInteractionSource() }
    val optionsPressed by optionsSource.collectIsPressedAsState()
    val leftShape = RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp)
    val rightShape = RoundedCornerShape(topEnd = 6.dp, bottomEnd = 6.dp)
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.weight(1f).heightIn(min = 52.dp)
                .bravissimaFocusRing(searchSource, 6.dp)
                .consoleKeySurface(
                    fill = if (searchPressed && searchEnabled) pal.panelHigh else pal.panel,
                    colors = pal,
                    corner = 6.dp,
                    topEnd = 0.dp,
                    bottomEnd = 0.dp,
                    pressed = searchPressed,
                    enabled = searchEnabled,
                    borderColor = if (searchEnabled) pal.ink.copy(alpha = 0.55f) else pal.line,
                    borderWidth = 1.dp,
                )
                .clip(leftShape)
                .clickable(
                    enabled = searchEnabled,
                    role = Role.Button,
                    interactionSource = searchSource,
                    indication = LocalIndication.current,
                    onClick = onSearchAgain,
                ).clearAndSetSemantics {
                    role = Role.Button
                    contentDescription = "Search again"
                    if (!searchEnabled) disabled()
                    onClick(label = "Search again") { if (searchEnabled) onSearchAgain(); searchEnabled }
                }.padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            SignalText(
                "Search again",
                if (searchEnabled) pal.ink else pal.sub.copy(alpha = 0.45f),
                15.sp, FontWeight.SemiBold, maxLines = Int.MAX_VALUE, textAlign = TextAlign.Center,
            )
        }
        Box(
            Modifier.width(58.dp).heightIn(min = 52.dp)
                .bravissimaFocusRing(optionsSource, 6.dp)
                .consoleKeySurface(
                    fill = if (optionsPressed && optionsEnabled) pal.panelHigh else pal.panel,
                    colors = pal,
                    corner = 6.dp,
                    topStart = 0.dp,
                    bottomStart = 0.dp,
                    pressed = optionsPressed,
                    enabled = optionsEnabled,
                    borderColor = if (optionsEnabled) pal.ink.copy(alpha = 0.55f) else pal.line,
                    borderWidth = 1.dp,
                )
                .clip(rightShape)
                .clickable(
                    enabled = optionsEnabled,
                    role = Role.Button,
                    interactionSource = optionsSource,
                    indication = LocalIndication.current,
                    onClick = onOpenOptions,
                ).clearAndSetSemantics {
                    role = Role.Button
                    contentDescription = "Search options"
                    if (!optionsEnabled) disabled()
                    onClick(label = "Search options") { if (optionsEnabled) onOpenOptions(); optionsEnabled }
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.Settings,
                contentDescription = null,
                tint = if (optionsEnabled) pal.ink else pal.sub.copy(alpha = 0.45f),
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchOptionsSheet(
    pal: SignalColors,
    mode: ManualEntryMode,
    onModeChange: (ManualEntryMode) -> Unit,
    ipValue: String,
    onIpChange: (String) -> Unit,
    subnetValue: String,
    onSubnetChange: (String) -> Unit,
    prefix: Int,
    onPrefixChange: (Int) -> Unit,
    enabled: Boolean,
    onDismiss: () -> Unit,
    onConnect: (String) -> Unit,
    onScanSubnet: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
        containerColor = pal.bg,
        contentColor = pal.ink,
        tonalElevation = 0.dp,
        dragHandle = {
            Box(
                Modifier.padding(top = 10.dp, bottom = 6.dp).width(36.dp).height(4.dp)
                    .background(pal.line, RoundedCornerShape(2.dp)),
            )
        },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().imePadding().navigationBarsPadding(),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp).padding(top = 4.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SignalText(
                    "Search options", pal.ink, 24.sp, FontWeight.Bold,
                    maxLines = Int.MAX_VALUE, modifier = Modifier.semantics { heading() },
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ConsoleActionKey(
                        label = "IP address",
                        enabled = enabled,
                        colors = pal,
                        primary = mode == ManualEntryMode.IP,
                        modifier = Modifier.weight(1f),
                        onClick = { onModeChange(ManualEntryMode.IP) },
                    )
                    ConsoleActionKey(
                        label = "Subnet",
                        enabled = enabled,
                        colors = pal,
                        primary = mode == ManualEntryMode.SUBNET,
                        modifier = Modifier.weight(1f),
                        onClick = { onModeChange(ManualEntryMode.SUBNET) },
                    )
                }
                when (mode) {
                    ManualEntryMode.IP -> {
                        Ipv4Field(
                            value = ipValue,
                            onValueChange = onIpChange,
                            label = "IP address",
                            placeholder = "192.0.2.25",
                            pal = pal,
                            enabled = enabled,
                        )
                    }
                    ManualEntryMode.SUBNET -> {
                        Ipv4Field(
                            value = subnetValue,
                            onValueChange = onSubnetChange,
                            label = "Subnet address",
                            placeholder = "192.0.2.0",
                            pal = pal,
                            enabled = enabled,
                        )
                        SignalText(
                            "RANGE · ${subnetHostCount(prefix)} ADDRESSES", pal.sub, 11.sp, FontWeight.Bold,
                            mono = true, maxLines = Int.MAX_VALUE,
                            modifier = Modifier.clearAndSetSemantics { },
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SubnetPrefixChoices.forEach { choice ->
                                PrefixChoice(
                                    prefix = choice,
                                    selected = choice == prefix,
                                    enabled = enabled,
                                    pal = pal,
                                    onSelect = { onPrefixChange(choice) },
                                )
                            }
                        }
                    }
                }
            }
            Box(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 2.dp, bottom = 16.dp),
            ) {
                when (mode) {
                    ManualEntryMode.IP -> ConsoleActionKey(
                        label = "Connect",
                        primary = true,
                        enabled = enabled && isValidIpv4(ipValue),
                        colors = pal,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onConnect(ipValue) },
                    )
                    ManualEntryMode.SUBNET -> ConsoleActionKey(
                        label = "Scan subnet",
                        primary = true,
                        enabled = enabled && isValidIpv4(subnetValue),
                        colors = pal,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onScanSubnet("$subnetValue/$prefix") },
                    )
                }
            }
        }
    }

}

@Composable
private fun Ipv4Field(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    pal: SignalColors,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val groups = ipv4Groups(value)
    val focusRequesters = remember { List(4) { FocusRequester() } }
    var focusedIndex by remember { mutableStateOf<Int?>(null) }
    val keyboard = LocalSoftwareKeyboardController.current
    Column(modifier.fillMaxWidth()) {
        SignalText(
            label.uppercase(), pal.sub, 11.sp, FontWeight.Bold, mono = true,
            maxLines = Int.MAX_VALUE, modifier = Modifier.clearAndSetSemantics { },
        )
        Spacer(Modifier.height(6.dp))
        val placeholderGroups = remember(placeholder) { placeholder.split('.') }
        val showPlaceholders = groups.all { it.isEmpty() }
        Box(
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                .bravissimaFocusRing(focusedIndex != null, 5.dp)
                .background(pal.bg, RoundedCornerShape(5.dp))
                .border(
                    1.dp,
                    if (focusedIndex != null) pal.accentInk else pal.line,
                    RoundedCornerShape(5.dp),
                ).padding(horizontal = 8.dp, vertical = 8.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (index in 0..3) {
                    val placeholderGroup = placeholderGroups.getOrNull(index).orEmpty()
                    BasicTextField(
                        value = groups[index],
                        onValueChange = { raw ->
                            if (!enabled) return@BasicTextField
                            val pasted = raw.trim()
                            if (pasted.contains('.') && isValidIpv4(pasted)) {
                                onValueChange(pasted)
                                return@BasicTextField
                            }
                            val separatorTyped = raw.any { it == '.' || it == ',' }
                            val digits = raw.filter { it.isDigit() }.take(3)
                            if (!separatorTyped && digits.isNotEmpty() &&
                                (digits.toIntOrNull() ?: 999) > 255
                            ) {
                                return@BasicTextField
                            }
                            if (!separatorTyped) {
                                onValueChange(updateIpv4Group(value, index, digits))
                            }
                            if (index < 3 && (separatorTyped || digits.length == 3)) {
                                focusRequesters[index + 1].requestFocus()
                            }
                        },
                        enabled = enabled,
                        singleLine = true,
                        textStyle = TextStyle(
                            color = if (enabled) pal.ink else pal.sub,
                            fontSize = 16.sp,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                        ),
                        cursorBrush = SolidColor(pal.accentInk),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = if (index == 3) ImeAction.Done else ImeAction.Next,
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusRequesters.getOrNull(index + 1)?.requestFocus() },
                            onDone = { keyboard?.hide() },
                        ),
                        modifier = Modifier.weight(1f)
                            .focusRequester(focusRequesters[index])
                            .onFocusChanged { state ->
                                if (state.isFocused) {
                                    focusedIndex = index
                                } else if (focusedIndex == index) {
                                    focusedIndex = null
                                }
                            }
                            .semantics { contentDescription = "$label, group ${index + 1} of 4" },
                        decorationBox = { innerTextField ->
                            Box(
                                modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (showPlaceholders && placeholderGroup.isNotEmpty()) {
                                    SignalText(
                                        placeholderGroup, pal.sub.copy(alpha = 0.45f), 16.sp, FontWeight.Normal,
                                        mono = true, letterSpacing = 0.sp, maxLines = 1,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                Box(Modifier.fillMaxWidth()) { innerTextField() }
                            }
                        },
                    )
                    if (index < 3) {
                        SignalText(
                            ".", pal.sub, 18.sp, FontWeight.Bold, mono = true,
                            maxLines = 1, modifier = Modifier.padding(horizontal = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PrefixChoice(
    prefix: Int,
    selected: Boolean,
    enabled: Boolean,
    pal: SignalColors,
    onSelect: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val corner by animateDpAsState(
        targetValue = if (selected) 18.dp else 6.dp,
        animationSpec = AppMotion.fastSpatial(),
        label = "prefix-corner",
    )
    val shape = RoundedCornerShape(corner)
    Box(
        modifier = Modifier.heightIn(min = 48.dp).widthIn(min = 62.dp)
            .bravissimaFocusRing(interaction, corner)
            .consoleKeySurface(
                fill = if (selected) pal.accent else if (pressed && enabled) pal.panelHigh else pal.panel,
                colors = pal,
                corner = corner,
                pressed = pressed,
                enabled = enabled,
                borderColor = if (selected) null else if (enabled) pal.line else pal.line.copy(alpha = 0.5f),
                borderWidth = 1.dp,
            )
            .clip(shape)
            .selectable(
                selected = selected,
                enabled = enabled,
                role = Role.RadioButton,
                interactionSource = interaction,
                indication = LocalIndication.current,
                onClick = onSelect,
            ).clearAndSetSemantics {
                role = Role.RadioButton
                contentDescription = "/$prefix"
                this.selected = selected
                if (!enabled) disabled()
                onClick(label = "/$prefix") { if (enabled) onSelect(); enabled }
            }.padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        SignalText(
            "/$prefix",
            if (selected) pal.onAccent else if (enabled) pal.ink else pal.sub.copy(alpha = 0.45f),
            15.sp, FontWeight.Bold, mono = true, maxLines = 1, textAlign = TextAlign.Center,
        )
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
    val name = hit.mdnsDevice?.friendlyName?.takeIf { it.isNotBlank() }
        ?: hit.displayName.takeIf { it.isNotBlank() }
        ?: "Soundbar"
    val details = buildList {
        (hit.identifiedModel ?: hit.modelName).takeIf { it.isNotBlank() && it != name }?.let(::add)
        hit.firmware?.let { add("Firmware $it") }
        add(hit.address)
    }.joinToString(" · ")
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)
            .bravissimaFocusRing(source, 6.dp)
            .consoleKeySurface(
                fill = if (pressed) pal.panelHigh else pal.panel,
                colors = pal,
                corner = if (pressed) 18.dp else 6.dp,
                pressed = pressed,
                enabled = enabled && hit.supported,
                borderColor = pal.line,
                borderWidth = 1.dp,
            )
            .clip(shape)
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
            if (hit.experimental) {
                SignalText(
                    "Experimental model — untested; some controls may be missing or behave differently.",
                    pal.sub, 14.sp, FontWeight.Medium, maxLines = Int.MAX_VALUE,
                )
            } else if (!hit.supported) {
                val reason = when (hit.support) {
                    ModelSupport.GRPC_ONLY ->
                        "Needs a Sony account over gRPC — accountless LAN control is not available for this model."
                    ModelSupport.BLUETOOTH_ONLY ->
                        "Bluetooth-only model — LAN control is not available."
                    else -> "Not supported."
                }
                SignalText(reason, pal.sub, 14.sp, FontWeight.Medium, maxLines = Int.MAX_VALUE)
            }
        }
        if (hit.supported) {
            Spacer(Modifier.width(10.dp))
            ConsoleArrow(pal.ink)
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
