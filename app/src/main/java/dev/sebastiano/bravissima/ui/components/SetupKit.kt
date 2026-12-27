package dev.sebastiano.bravissima.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.sebastiano.bravissima.ui.theme.MonoFontFamily
import kotlinx.coroutines.delay

/** Shared onboarding wordmark row, identical on permission, discovery and setup steps. */
@Composable
fun SetupWordmark(
    pal: SignalColors,
    trailing: String = "NO ACCOUNT REQUIRED",
    modifier: Modifier = Modifier,
) {
    val stacked = LocalDensity.current.fontScale >= 1.5f
    if (stacked) {
        Column(modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).background(pal.hot))
                Spacer(Modifier.width(8.dp))
                SignalText("BRAVISSIMA", pal.ink, 12.sp, FontWeight.Black, mono = true, letterSpacing = 2.2.sp)
            }
            Spacer(Modifier.height(3.dp))
            SignalText(trailing, pal.sub, 11.sp, FontWeight.Bold, mono = true, letterSpacing = 1.2.sp, maxLines = 2)
        }
    } else {
        Row(
            modifier = modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(8.dp).background(pal.hot))
            Spacer(Modifier.width(8.dp))
            SignalText("BRAVISSIMA", pal.ink, 12.sp, FontWeight.Black, mono = true, letterSpacing = 2.2.sp)
            Spacer(Modifier.weight(1f))
            SignalText(trailing, pal.sub, 11.sp, FontWeight.Bold, mono = true, letterSpacing = 1.2.sp, maxLines = 1)
        }
    }
}

/** Console-framed text field used by discovery's IP and subnet forms. */
@Composable
fun ConsoleTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    pal: SignalColors,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    mono: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    var focused by remember { mutableStateOf(false) }
    Column(modifier.fillMaxWidth()) {
        SignalText(
            label.uppercase(),
            pal.sub,
            11.sp,
            FontWeight.Bold,
            mono = true,
            letterSpacing = 1.4.sp,
        )
        Spacer(Modifier.height(6.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = true,
            textStyle = TextStyle(
                color = if (enabled) pal.ink else pal.sub,
                fontSize = 17.sp,
                fontFamily = if (mono) MonoFontFamily else null,
                fontWeight = FontWeight.Medium,
                letterSpacing = if (mono) 0.6.sp else 0.sp,
            ),
            cursorBrush = SolidColor(pal.accent),
            keyboardOptions = keyboardOptions,
            modifier = Modifier.fillMaxWidth()
                .onFocusChanged { focused = it.isFocused }
                .semantics { contentDescription = label },
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(pal.panel)
                        .border(
                            if (focused) 2.dp else 1.dp,
                            if (focused) pal.accent else pal.line,
                            RoundedCornerShape(5.dp),
                        )
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (value.isEmpty()) {
                        SignalText(
                            placeholder,
                            pal.sub.copy(alpha = 0.55f),
                            16.sp,
                            FontWeight.Normal,
                            mono = mono,
                            letterSpacing = if (mono) 0.4.sp else 0.sp,
                        )
                    }
                    innerTextField()
                }
            },
        )
    }
}

/** Calm stepped progress rule for nearby search and subnet scan; no Material spinner. */
@Composable
fun ConsoleScanRule(
    active: Boolean,
    pal: SignalColors,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = rememberReducedMotion()
    var phase by remember { mutableIntStateOf(0) }
    LaunchedEffect(active, reducedMotion) {
        phase = 0
        if (active && !reducedMotion) {
            while (true) {
                delay(320L)
                phase = (phase + 1) % 3
            }
        }
    }
    Row(
        modifier = modifier.fillMaxWidth().height(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        repeat(3) { index ->
            Box(
                Modifier.weight(1f).fillMaxHeight()
                    .background(if (active && (reducedMotion || index == phase)) pal.accent else pal.line),
            )
        }
    }
}
