package dev.sebastiano.bravissima.ui.components

import dev.sebastiano.bravissima.protocol.grpc.GrpcValue
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarState

/**
 * Hardware LED state for the 3D stage. Soundbar LEDs go dark in standby; satellites and subs
 * show a red power LED when off and green when on; rear satellites additionally expose their
 * white battery-level bars when signed-in gRPC reports a battery percentage.
 */
internal data class SceneLedState(
    val soundbarOn: Boolean = false,
    val bluetoothMode: Boolean = false,
    val pairing: Boolean = false,
    val commandPulse: Int = 0,
    val error: Boolean = false,
    val subwooferOn: Boolean = false,
    val subwoofer2On: Boolean = false,
    val rearLeftOn: Boolean = false,
    val rearRightOn: Boolean = false,
    val rearLeftBattery: Int? = null,
    val rearRightBattery: Int? = null,
) {
    val accessoryBattery: Boolean get() = rearLeftBattery != null || rearRightBattery != null

    companion object {
        val Off = SceneLedState()

        fun from(
            state: SoundbarState,
            system: ConnectedSpeakerSystem,
            grpcValues: Map<String, GrpcValue>,
            shownInput: String,
            pairingActive: Boolean,
            commandPulse: Int,
        ): SceneLedState {
            val powered = state.link == LinkPhase.CONNECTED && state.powerOn == true
            fun battery(key: String): Int? {
                val value = (grpcValues["battery.life.$key"] as? GrpcValue.Integer)?.value ?: return null
                return value.takeIf { it in 0..100 }
            }
            return SceneLedState(
                soundbarOn = powered,
                bluetoothMode = shownInput == "bluetooth",
                pairing = powered && pairingActive,
                commandPulse = commandPulse,
                error = powered && !state.lastError.isNullOrBlank(),
                subwooferOn = powered && system.subwoofer,
                subwoofer2On = powered && system.subwoofer2,
                rearLeftOn = powered && system.rearLeft,
                rearRightOn = powered && system.rearRight,
                rearLeftBattery = battery("rl"),
                rearRightBattery = battery("rr"),
            )
        }
    }
}

/** 0% = no bars; up to three white LEDs for the remaining range. */
internal fun batteryWhiteLedCount(percent: Int?): Int {
    if (percent == null || percent <= 0) return 0
    if (percent >= 100) return 3
    return when {
        percent <= 33 -> 1
        percent <= 66 -> 2
        else -> 3
    }
}
