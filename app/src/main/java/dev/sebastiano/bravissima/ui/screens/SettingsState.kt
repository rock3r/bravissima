package dev.sebastiano.bravissima.ui.screens

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.runtime.Composable

/**
 * Transient Settings state kept above the compact/wide layout switch so an open rename
 * dialog, its draft text and cursor, Technical details, confirmation dialogs and every
 * detail's scroll position survive fold, resize and process recreation.
 */
@Stable
class SettingsState {
    var selectedId by mutableStateOf<String?>("soundbar")
    var renameOpen by mutableStateOf(false)
    var renameValue by mutableStateOf(TextFieldValue(""))
    var technicalExpanded by mutableStateOf(false)
    var confirmForget by mutableStateOf(false)
    var turnOffExternalOnForget by mutableStateOf(true)
    var pairingTarget by mutableStateOf("other")
    var networkStandbyConfirm by mutableStateOf(false)
    val detailScroll = mutableStateMapOf<String, Int>()

    fun beginRename(currentName: String) {
        renameValue = TextFieldValue(currentName, selection = TextRange(currentName.length))
        renameOpen = true
    }
}

private val SettingsStateSaver: Saver<SettingsState, List<String>> = Saver(
    save = { state ->
        ArrayList<String>().apply {
            add(state.selectedId ?: "")
            add(if (state.renameOpen) "1" else "0")
            add(state.renameValue.text)
            add(state.renameValue.selection.start.toString())
            add(state.renameValue.selection.end.toString())
            add(if (state.technicalExpanded) "1" else "0")
            add(if (state.confirmForget) "1" else "0")
            add(if (state.turnOffExternalOnForget) "1" else "0")
            add(state.pairingTarget)
            add(if (state.networkStandbyConfirm) "1" else "0")
            state.detailScroll.forEach { (key, value) ->
                add(key)
                add(value.toString())
            }
        }
    },
    restore = { list ->
        SettingsState().apply {
            if (list.isNotEmpty()) selectedId = list.getOrNull(0)?.takeIf { it.isNotEmpty() }
            renameOpen = list.getOrNull(1) == "1"
            val text = list.getOrNull(2).orEmpty()
            val start = list.getOrNull(3)?.toIntOrNull() ?: text.length
            val end = list.getOrNull(4)?.toIntOrNull() ?: start
            renameValue = TextFieldValue(text, selection = TextRange(start.coerceIn(0, text.length), end.coerceIn(0, text.length)))
            technicalExpanded = list.getOrNull(5) == "1"
            confirmForget = list.getOrNull(6) == "1"
            turnOffExternalOnForget = list.getOrNull(7) != "0"
            pairingTarget = list.getOrNull(8) ?: "other"
            networkStandbyConfirm = list.getOrNull(9) == "1"
            var index = 10
            while (index + 1 < list.size) {
                detailScroll[list[index]] = list[index + 1].toIntOrNull() ?: 0
                index += 2
            }
        }
    },
)

@Composable
fun rememberSettingsState(): SettingsState = rememberSaveable(saver = SettingsStateSaver) { SettingsState() }
