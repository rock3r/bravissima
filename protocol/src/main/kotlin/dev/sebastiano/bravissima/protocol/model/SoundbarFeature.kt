package dev.sebastiano.bravissima.protocol.model

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive

/** How the value for a feature is shaped on the TCP 33336 wire. */
sealed interface ValueSpec {
    /** Toggle with wire strings; most use "on"/"off". */
    data class Toggle(val on: String = "on", val off: String = "off") : ValueSpec

    /** Integer level; sent as a JSON number on `set`. */
    data class Level(val min: Int, val max: Int, val step: Int = 1) : ValueSpec

    /** Enum/choice value; [selectable] omits detect-only options from pickers. */
    data class Choice(
        val options: List<String>,
        val selectable: List<String> = options,
    ) : ValueSpec

    /** Free text or read-only text (read-only-ness comes from [SoundbarFeature.writable]). */
    data object Text : ValueSpec
}

/** Typed value, independent of the wire string representation. */
sealed interface FeatureValue {
    data class Toggle(val on: Boolean) : FeatureValue
    data class Level(val value: Int) : FeatureValue
    data class Choice(val value: String) : FeatureValue
    data class Text(val value: String) : FeatureValue
}

enum class FeatureGroup { QUICK, SOUND, HDMI, BLUETOOTH, SYSTEM, NETWORK, HIDDEN }

/**
 * Feature catalogue for the HT-A9000 / BRAVIA Theatre Bar 9, verified against TCP 33336 on
 * firmware 001.441 (see docs/protocol/lan-tcp.md and fixtures/tcp_feature_probe_bar9.json).
 *
 * Only features the Bar 9 actually answered on `get` are listed; the UI hides unsupported
 * capabilities by never showing features absent here or marked REFUSED at connect time.
 */
enum class SoundbarFeature(
    val wireKey: String,
    val spec: ValueSpec,
    val group: FeatureGroup,
    val writable: Boolean,
    val notifies: Boolean = true,
) {
    // --- Quick controls ---------------------------------------------------------------
    POWER("main.power", ValueSpec.Toggle(), FeatureGroup.QUICK, writable = true),
    VOLUME("main.volumestep", ValueSpec.Level(0, 100), FeatureGroup.QUICK, writable = true),
    MUTE("main.mute", ValueSpec.Toggle(), FeatureGroup.QUICK, writable = true),
    INPUT(
        "main.input",
        ValueSpec.Choice(
            options = listOf("tv", "hdmi1", "spotify", "bluetooth", "airplay2"),
            // AirPlay appears when a client casts; it is not selectable through this API.
            selectable = listOf("tv", "hdmi1", "spotify", "bluetooth"),
        ),
        FeatureGroup.QUICK,
        writable = true,
    ),

    // --- Sound ------------------------------------------------------------------------
    BASS("main.bassstep", ValueSpec.Level(-10, 10), FeatureGroup.SOUND, writable = true),
    REAR_VOLUME("main.rearvolumestep", ValueSpec.Level(-10, 10), FeatureGroup.SOUND, writable = true),
    SOUND_FIELD("audio.soundfield", ValueSpec.Toggle(), FeatureGroup.SOUND, writable = true),
    SPATIAL_360("audio.360ssm", ValueSpec.Toggle(), FeatureGroup.SOUND, writable = false),
    // Observed read-only on Bar 9 001.441: the Virtualizer is a status (gRPC playback_control.virtualizer),
    // not a separate writable toggle. Sound Mode On / Vertical Surround Engine is selected by Sound effect.
    VIRTUALIZER("audio.virtualizer", ValueSpec.Toggle(), FeatureGroup.SOUND, writable = false),
    VOICE_ENHANCER(
        "audio.voiceenhancer",
        ValueSpec.Toggle(on = "upon", off = "upoff"),
        FeatureGroup.SOUND,
        writable = true,
    ),
    NIGHT_MODE("audio.nightmode", ValueSpec.Toggle(), FeatureGroup.SOUND, writable = true),
    VOICE_ZOOM("audio.voicezoom3", ValueSpec.Toggle(), FeatureGroup.SOUND, writable = true),
    VOICE_ZOOM_LEVEL("audio.voicezoom3step", ValueSpec.Level(0, 2), FeatureGroup.SOUND, writable = true),
    IMAX_ENHANCED("audio.imaxmode", ValueSpec.Choice(listOf("auto", "on", "off")), FeatureGroup.SOUND, writable = true),
    AV_SYNC("audio.avsync", ValueSpec.Level(0, 300, step = 10), FeatureGroup.SOUND, writable = true),
    DUAL_MONO("audio.dualmono", ValueSpec.Choice(listOf("main", "sub", "main_sub")), FeatureGroup.SOUND, writable = true),
    DRC("audio.drangecomp", ValueSpec.Choice(listOf("auto", "on", "off")), FeatureGroup.SOUND, writable = true, notifies = false),
    AUTO_VOLUME("audio.aav", ValueSpec.Toggle(), FeatureGroup.SOUND, writable = true, notifies = false),

    // --- HDMI -------------------------------------------------------------------------
    HDMI_CEC("hdmi.cec", ValueSpec.Toggle(), FeatureGroup.HDMI, writable = true),
    HDMI_PASSTHROUGH("hdmi.passthrough", ValueSpec.Choice(listOf("auto", "on", "off")), FeatureGroup.HDMI, writable = true),
    HDMI_STANDBY_LINK("hdmi.standbylink", ValueSpec.Choice(listOf("auto", "on", "off")), FeatureGroup.HDMI, writable = true),
    HDMI_ARC(
        "hdmi.audioreturnchannel",
        ValueSpec.Choice(listOf("off", "arc", "earc")),
        FeatureGroup.HDMI,
        writable = true,
    ),

    // --- Bluetooth --------------------------------------------------------------------
    BT_CONNECTION_QUALITY(
        "bluetooth.connectionquality",
        ValueSpec.Choice(listOf("prioritysound", "priorityconnection")),
        FeatureGroup.BLUETOOTH,
        writable = true,
    ),
    BT_MODE("bluetooth.mode", ValueSpec.Text, FeatureGroup.BLUETOOTH, writable = true),

    // --- System -----------------------------------------------------------------------
    AUTO_STANDBY("system.autostandby", ValueSpec.Toggle(), FeatureGroup.SYSTEM, writable = true),
    NETWORK_BT_STANDBY("system.netbtstandby", ValueSpec.Toggle(), FeatureGroup.SYSTEM, writable = true),
    AUTO_UPDATE("system.autoupdate", ValueSpec.Toggle(), FeatureGroup.SYSTEM, writable = true),
    DEVICE_NAME("system.devicename", ValueSpec.Text, FeatureGroup.SYSTEM, writable = true),
    EXTERNAL_CONTROL("system.externalcontrol", ValueSpec.Toggle(), FeatureGroup.HIDDEN, writable = true),
    MODEL("system.modeltype", ValueSpec.Text, FeatureGroup.SYSTEM, writable = false, notifies = false),
    FIRMWARE("system.version", ValueSpec.Text, FeatureGroup.SYSTEM, writable = false, notifies = false),
    SERIAL("system.serialnumber", ValueSpec.Text, FeatureGroup.SYSTEM, writable = false, notifies = false),
    DESTINATION("system.destination", ValueSpec.Text, FeatureGroup.SYSTEM, writable = false, notifies = false),
    LANGUAGE("system.language", ValueSpec.Text, FeatureGroup.SYSTEM, writable = false, notifies = false),
    MANUFACTURER("system.manufacturer", ValueSpec.Text, FeatureGroup.SYSTEM, writable = false, notifies = false),
    TIMEZONE("system.timezone", ValueSpec.Text, FeatureGroup.SYSTEM, writable = false, notifies = false),
    TEMPERATURE("system.temperature", ValueSpec.Text, FeatureGroup.SYSTEM, writable = false, notifies = false),

    // --- Network (read-only diagnostics; also available via HTTP 54545) ---------------
    NETWORK_MODE("network.mode", ValueSpec.Text, FeatureGroup.NETWORK, writable = false, notifies = false),
    NETWORK_DHCP("network.dhcp", ValueSpec.Text, FeatureGroup.NETWORK, writable = false, notifies = false),
    IP_ADDRESS("network.ipaddress", ValueSpec.Text, FeatureGroup.NETWORK, writable = false, notifies = false),
    MAC_ADDRESS("network.macaddress", ValueSpec.Text, FeatureGroup.NETWORK, writable = false, notifies = false);

    /** Features the bar does not push and that must be polled while connected. */
    val polls: Boolean get() = !notifies && writable

    companion object {
        val byWireKey: Map<String, SoundbarFeature> = entries.associateBy { it.wireKey }

        /** Every feature the app probes on connect, everyday controls first. */
        val probeOrder: List<SoundbarFeature> = entries.sortedBy {
            when (it.group) {
                FeatureGroup.QUICK -> 0
                FeatureGroup.SOUND -> 1
                FeatureGroup.HDMI -> 2
                FeatureGroup.BLUETOOTH -> 3
                FeatureGroup.SYSTEM -> 4
                FeatureGroup.NETWORK -> 5
                FeatureGroup.HIDDEN -> 6
            }
        }

        /** Features grouped for the Sound/Settings/Device screens. */
        val visibleGroups: List<FeatureGroup> = listOf(
            FeatureGroup.QUICK, FeatureGroup.SOUND, FeatureGroup.HDMI,
            FeatureGroup.BLUETOOTH, FeatureGroup.SYSTEM, FeatureGroup.NETWORK,
        )
    }
}

/** Codec between wire strings / JSON values and typed [FeatureValue]s. */
object FeatureCodec {
    /** Returns null when the wire value is a refusal (`ERR`/`NAK`). */
    fun parse(feature: SoundbarFeature, raw: String): FeatureValue? {
        if (isRefusal(raw)) return null
        return when (val spec = feature.spec) {
            is ValueSpec.Toggle -> when {
                raw.equals(spec.on, ignoreCase = true) -> FeatureValue.Toggle(true)
                raw.equals(spec.off, ignoreCase = true) -> FeatureValue.Toggle(false)
                else -> null
            }
            is ValueSpec.Level -> raw.toIntOrNull()?.let(FeatureValue::Level)
            is ValueSpec.Choice -> if (raw.isEmpty()) null else FeatureValue.Choice(raw)
            ValueSpec.Text -> FeatureValue.Text(raw)
        }
    }

    /** Wire string representation for an optimistic snapshot after a write. */
    fun encodeRaw(spec: ValueSpec, value: FeatureValue): String? = when (spec) {
        is ValueSpec.Toggle -> when (value) {
            is FeatureValue.Toggle -> if (value.on) spec.on else spec.off
            else -> null
        }
        is ValueSpec.Level -> (value as? FeatureValue.Level)?.value?.toString()
        is ValueSpec.Choice -> (value as? FeatureValue.Choice)?.value
        ValueSpec.Text -> (value as? FeatureValue.Text)?.value
    }

    /** JSON value sent in a `set` request: numbers for levels, strings otherwise. */
    fun encodeJson(feature: SoundbarFeature, value: FeatureValue): JsonElement? {
        if (!feature.writable) return null
        val compatible = when (feature.spec) {
            is ValueSpec.Toggle -> value is FeatureValue.Toggle
            is ValueSpec.Level -> value is FeatureValue.Level
            is ValueSpec.Choice -> value is FeatureValue.Choice
            ValueSpec.Text -> value is FeatureValue.Text
        }
        if (!compatible) return null
        return when (val spec = feature.spec) {
            is ValueSpec.Toggle -> JsonPrimitive((value as FeatureValue.Toggle).let { if (it.on) spec.on else spec.off })
            is ValueSpec.Level -> JsonPrimitive((value as FeatureValue.Level).value)
            is ValueSpec.Choice -> JsonPrimitive((value as FeatureValue.Choice).value)
            ValueSpec.Text -> JsonPrimitive((value as FeatureValue.Text).value)
        }
    }

    fun isRefusal(raw: String): Boolean =
        raw.equals("ERR", ignoreCase = true) || raw.equals("NAK", ignoreCase = true)
}

val FeatureValue.toggleOnOrNull: Boolean?
    get() = (this as? FeatureValue.Toggle)?.on

val FeatureValue.levelOrNull: Int?
    get() = (this as? FeatureValue.Level)?.value

val FeatureValue.choiceOrNull: String?
    get() = (this as? FeatureValue.Choice)?.value

val FeatureValue.textOrNull: String?
    get() = (this as? FeatureValue.Text)?.value
