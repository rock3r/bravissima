package dev.sebastiano.bravissima.ui.components

import kotlinx.coroutines.isActive

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.sebastiano.bravissima.ui.motion.AppMotion
import dev.sebastiano.bravissima.ui.theme.MonoFontFamily

/** Keep the explanation and its controls reachable even in a short window with the IME open. */
@Composable
internal fun SetupPanes(
    overview: @Composable () -> Unit,
    controls: @Composable () -> Unit,
) {
    val overviewScroll = rememberScrollState()
    val controlsScroll = rememberScrollState()
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val spaced = Arrangement.spacedBy(14.dp)
        if (maxWidth >= 600.dp) {
            Row(
                Modifier.widthIn(max = 1080.dp).fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f).verticalScroll(overviewScroll).padding(8.dp, 20.dp), spaced) {
                    overview()
                }
                Column(Modifier.weight(1f).verticalScroll(controlsScroll).padding(8.dp, 20.dp), spaced) {
                    controls()
                }
            }
        } else {
            Column(Modifier.fillMaxWidth().verticalScroll(overviewScroll).padding(20.dp, 16.dp), spaced) {
                overview()
                controls()
            }
        }
    }
}

@Composable
internal fun ConsoleTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    pal: SignalColors,
    enabled: Boolean,
    keyboardOptions: KeyboardOptions,
) {
    var focused by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
        SignalText(
            label.uppercase(), pal.sub, 11.sp, FontWeight.Bold, mono = true, maxLines = Int.MAX_VALUE,
            modifier = Modifier.clearAndSetSemantics { },
        )
        Spacer(Modifier.height(6.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = true,
            textStyle = TextStyle(
                color = if (enabled) pal.ink else pal.sub,
                fontSize = 16.sp,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Medium,
            ),
            cursorBrush = SolidColor(pal.accentInk),
            keyboardOptions = keyboardOptions,
            modifier = Modifier.fillMaxWidth()
                .bravissimaFocusRing(focused, 5.dp)
                .onFocusChanged { focused = it.isFocused }
                .semantics { contentDescription = label },
            decorationBox = { innerTextField ->
                val shape = RoundedCornerShape(5.dp)
                Box(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                        .background(pal.bg, shape)
                        .border(1.dp, if (focused) pal.accentInk else pal.line, shape)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (value.isEmpty()) {
                        SignalText(
                            placeholder, pal.sub, 15.sp, FontWeight.Normal,
                            mono = true, letterSpacing = 0.sp, maxLines = Int.MAX_VALUE,
                        )
                    }
                    innerTextField()
                }
            },
        )
    }
}

/** A short scan settles to a lit rule. The adjacent status, not its motion, indicates work. */
@Composable
internal fun ConsoleScanRule(pal: SignalColors) {
    val reduced = rememberReducedMotion()
    val sweep = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(reduced) {
        if (reduced) {
            sweep.snapTo(1f)
            return@LaunchedEffect
        }
        while (isActive) {
            sweep.animateTo(1f, AppMotion.scanSweep)
            sweep.animateTo(0f, AppMotion.scanSweep)
        }
    }
    Canvas(Modifier.fillMaxWidth().height(3.dp)) {
        val t = sweep.value
        drawRect(pal.line)
        val width = size.width * 0.32f
        drawRect(pal.accent, Offset((size.width - width) * t, 0f), Size(width, size.height))
    }
}
