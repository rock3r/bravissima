package dev.sebastiano.bravissima.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.protocol.model.SoundbarState
import dev.sebastiano.bravissima.ui.SoundbarPresentationFormatter

/**
 * Announces confirmed state changes (pending write -> acknowledged or failed) through the
 * platform accessibility service so TalkBack/Switch Access users hear the outcome.
 */
@Composable
fun StateChangeAnnouncer(state: SoundbarState) {
    val view = LocalView.current
    var lastPending by remember { mutableStateOf(emptySet<SoundbarFeature>()) }
    var lastPower by remember { mutableStateOf<Boolean?>(null) }
    var lastLink by remember { mutableStateOf(state.link) }

    LaunchedEffect(state.pendingWrites, state.lastError) {
        val completed = lastPending - state.pendingWrites
        if (completed.isNotEmpty() && state.pendingWrites.isEmpty()) {
            val feature = completed.first()
            if (state.lastError != null) {
                @Suppress("DEPRECATION")
                view.announceForAccessibility("${dev.sebastiano.bravissima.ui.FeatureLabels.label(feature)} change failed")
            } else {
                val value = state.snapshot(feature).value
                val description = SoundbarPresentationFormatter.describeState(feature, value)
                @Suppress("DEPRECATION")
                view.announceForAccessibility(description)
            }
        }
        lastPending = state.pendingWrites
    }

    LaunchedEffect(state.powerOn) {
        val power = state.powerOn
        if (lastPower != null && power != null && power != lastPower) {
            @Suppress("DEPRECATION")
            view.announceForAccessibility(if (power) "Soundbar on" else "Soundbar standby")
        }
        lastPower = power
    }

    LaunchedEffect(state.link) {
        if (lastLink != state.link) {
            val message = when (state.link) {
                LinkPhase.CONNECTED -> "Soundbar connected"
                LinkPhase.CONNECTING -> "Connecting to soundbar"
                LinkPhase.DISCONNECTED -> "Soundbar disconnected"
            }
            @Suppress("DEPRECATION")
            view.announceForAccessibility(message)
        }
        lastLink = state.link
    }
}
