package dev.sebastiano.bravissima.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type

/** Treat the Escape key as dismiss/back on dialogs and dismissible surfaces. */
fun Modifier.dismissOnEscape(onEscape: () -> Unit): Modifier = onPreviewKeyEvent { event ->
    if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
        onEscape()
        true
    } else {
        false
    }
}
