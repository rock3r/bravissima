package dev.sebastiano.bravissima.ui

import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.protocol.model.SoundbarState

/** Single source for the compact live state line used across bars and contexts. */
fun soundbarStatusLine(state: SoundbarState, includeInput: Boolean = false): String {
    val volume = state.level(SoundbarFeature.VOLUME)
    val muted = state.toggle(SoundbarFeature.MUTE)
    val input = state.choice(SoundbarFeature.INPUT)
    return buildString {
        when {
            state.link == LinkPhase.CONNECTING -> append("Reconnecting…")
            state.link != LinkPhase.CONNECTED -> append("Reconnecting…")
            state.powerOn == true && muted == true -> append("Muted")
            state.powerOn == true -> {
                append("On")
                if (includeInput && input != null) {
                    append(" · ").append(FeatureLabels.choice(SoundbarFeature.INPUT, input))
                }
                volume?.let { append(" · Volume $it") }
            }
            state.powerOn == false -> append("Standby")
            else -> append("On")
        }
    }
}
