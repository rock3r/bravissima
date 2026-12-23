package dev.sebastiano.bravissima.ui

import dev.sebastiano.bravissima.protocol.model.SoundbarFeature

object FeatureLabels {
    fun label(feature: SoundbarFeature): String = when (feature) {
        SoundbarFeature.POWER -> "Power"
        SoundbarFeature.VOLUME -> "Volume"
        SoundbarFeature.MUTE -> "Mute"
        SoundbarFeature.INPUT -> "Input"
        SoundbarFeature.BASS -> "Bass level"
        SoundbarFeature.REAR_VOLUME -> "Rear speaker level"
        SoundbarFeature.SOUND_FIELD -> "Sound field"
        SoundbarFeature.SPATIAL_360 -> "360 Spatial Sound Mapping"
        SoundbarFeature.VIRTUALIZER -> "Vertical surround engine"
        SoundbarFeature.VOICE_ENHANCER -> "Voice enhancer"
        SoundbarFeature.NIGHT_MODE -> "Night mode"
        SoundbarFeature.VOICE_ZOOM -> "Voice zoom"
        SoundbarFeature.VOICE_ZOOM_LEVEL -> "Voice zoom"
        SoundbarFeature.IMAX_ENHANCED -> "IMAX Enhanced"
        SoundbarFeature.AV_SYNC -> "A/V sync"
        SoundbarFeature.DUAL_MONO -> "Dual mono"
        SoundbarFeature.DRC -> "Dynamic range"
        SoundbarFeature.AUTO_VOLUME -> "Auto volume"
        SoundbarFeature.HDMI_CEC -> "HDMI control (CEC)"
        SoundbarFeature.HDMI_PASSTHROUGH -> "HDMI standby passthrough"
        SoundbarFeature.HDMI_STANDBY_LINK -> "TV power sync"
        SoundbarFeature.HDMI_ARC -> "TV audio (ARC/eARC)"
        SoundbarFeature.BT_CONNECTION_QUALITY -> "Connection priority"
        SoundbarFeature.BT_MODE -> "Bluetooth mode"
        SoundbarFeature.AUTO_STANDBY -> "Auto standby"
        SoundbarFeature.NETWORK_BT_STANDBY -> "Network and Bluetooth standby"
        SoundbarFeature.AUTO_UPDATE -> "Automatic firmware updates"
        SoundbarFeature.DEVICE_NAME -> "Soundbar name"
        SoundbarFeature.EXTERNAL_CONTROL -> "External Control"
        SoundbarFeature.MODEL -> "Model"
        SoundbarFeature.FIRMWARE -> "Firmware version"
        SoundbarFeature.SERIAL -> "Serial number"
        SoundbarFeature.DESTINATION -> "Region"
        SoundbarFeature.LANGUAGE -> "Language"
        SoundbarFeature.MANUFACTURER -> "Manufacturer"
        SoundbarFeature.TIMEZONE -> "Time zone"
        SoundbarFeature.TEMPERATURE -> "Temperature"
        SoundbarFeature.NETWORK_MODE -> "Network connection"
        SoundbarFeature.NETWORK_DHCP -> "DHCP"
        SoundbarFeature.IP_ADDRESS -> "IP address"
        SoundbarFeature.MAC_ADDRESS -> "MAC address"
    }

    /** Compact tile label used where space is tight (2×2 toggle tiles, QC sheet). */
    fun shortLabel(feature: SoundbarFeature): String = when (feature) {
        SoundbarFeature.SPATIAL_360 -> "360 Spatial Mapping"
        else -> label(feature)
    }

    fun choice(feature: SoundbarFeature, option: String): String = when (feature) {
        SoundbarFeature.INPUT -> when (option) {
            "tv" -> "TV"
            "hdmi1" -> "HDMI"
            "spotify" -> "Spotify"
            "bluetooth" -> "Bluetooth"
            "airplay2" -> "AirPlay"
            else -> option.replaceFirstChar { it.uppercase() }
        }
        SoundbarFeature.DUAL_MONO -> when (option) {
            "main" -> "Main"
            "sub" -> "Sub"
            "main_sub" -> "Main + Sub"
            else -> option
        }
        SoundbarFeature.BT_CONNECTION_QUALITY -> when (option) {
            "prioritysound" -> "Sound quality"
            "priorityconnection" -> "Stable connection"
            else -> option
        }
        SoundbarFeature.HDMI_PASSTHROUGH, SoundbarFeature.HDMI_STANDBY_LINK,
        SoundbarFeature.IMAX_ENHANCED, SoundbarFeature.DRC -> when (option) {
            "auto" -> "Auto"
            "on" -> "On"
            "off" -> "Off"
            else -> option
        }
        SoundbarFeature.HDMI_ARC -> when (option) {
            "off" -> "Off"
            "arc" -> "ARC"
            "earc" -> "eARC"
            else -> option
        }
        else -> option.replaceFirstChar { it.uppercase() }
    }

    fun hint(feature: SoundbarFeature): String? = when (feature) {
        SoundbarFeature.BASS -> null
        SoundbarFeature.REAR_VOLUME -> null
        SoundbarFeature.SOUND_FIELD -> "Adds a surround sound effect"
        SoundbarFeature.SPATIAL_360 -> "Creates the impression of sound around and above you"
        SoundbarFeature.VIRTUALIZER -> "Adds a sense of height to regular surround sound"
        SoundbarFeature.VOICE_ENHANCER -> "Makes dialogue easier to hear"
        SoundbarFeature.NIGHT_MODE -> "Reduces sudden loud sounds"
        SoundbarFeature.VOICE_ZOOM -> "Boosts dialogue clarity"
        SoundbarFeature.VOICE_ZOOM_LEVEL -> null
        SoundbarFeature.IMAX_ENHANCED -> null
        SoundbarFeature.AV_SYNC -> "Delays audio to match the picture"
        SoundbarFeature.DUAL_MONO -> "Choose which audio feeds each speaker channel"
        SoundbarFeature.DRC -> "Compresses loud peaks on Dolby content"
        SoundbarFeature.AUTO_VOLUME -> "Keeps volume consistent between sources"
        SoundbarFeature.HDMI_CEC -> "Control the soundbar with your TV remote"
        SoundbarFeature.HDMI_PASSTHROUGH -> "Sends video and audio to the TV while the soundbar is in standby"
        SoundbarFeature.HDMI_STANDBY_LINK -> "Turns the soundbar on and off with the TV"
        SoundbarFeature.HDMI_ARC -> "Uses the HDMI connection to send TV audio to the soundbar"
        SoundbarFeature.BT_CONNECTION_QUALITY -> "Prioritize sound quality or a stable connection"
        SoundbarFeature.AUTO_STANDBY -> "Powers the soundbar off after a period of inactivity"
        SoundbarFeature.NETWORK_BT_STANDBY -> "Keeps the soundbar reachable on the network or Bluetooth"
        SoundbarFeature.AUTO_UPDATE -> null
        SoundbarFeature.DEVICE_NAME -> null
        else -> null
    }
}
