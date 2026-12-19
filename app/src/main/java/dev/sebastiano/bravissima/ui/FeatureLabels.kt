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
        SoundbarFeature.VIRTUALIZER -> "Vertical Surround Engine"
        SoundbarFeature.VOICE_ENHANCER -> "Voice Enhancer"
        SoundbarFeature.NIGHT_MODE -> "Night mode"
        SoundbarFeature.VOICE_ZOOM -> "Voice Zoom"
        SoundbarFeature.VOICE_ZOOM_LEVEL -> "Voice Zoom level"
        SoundbarFeature.IMAX_ENHANCED -> "IMAX Enhanced"
        SoundbarFeature.AV_SYNC -> "A/V sync"
        SoundbarFeature.DUAL_MONO -> "Dual mono"
        SoundbarFeature.DRC -> "Dynamic Range Compressor"
        SoundbarFeature.AUTO_VOLUME -> "Auto Volume"
        SoundbarFeature.HDMI_CEC -> "Control for HDMI (CEC)"
        SoundbarFeature.HDMI_PASSTHROUGH -> "HDMI passthrough"
        SoundbarFeature.HDMI_STANDBY_LINK -> "HDMI standby link"
        SoundbarFeature.HDMI_ARC -> "Audio return channel"
        SoundbarFeature.BT_CONNECTION_QUALITY -> "Bluetooth sound quality"
        SoundbarFeature.BT_MODE -> "Bluetooth mode"
        SoundbarFeature.AUTO_STANDBY -> "Auto standby"
        SoundbarFeature.NETWORK_BT_STANDBY -> "Network / Bluetooth standby"
        SoundbarFeature.AUTO_UPDATE -> "Automatic software update"
        SoundbarFeature.DEVICE_NAME -> "Device name"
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
        SoundbarFeature.SPATIAL_360 -> "360 Sound Mapping"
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
        SoundbarFeature.BASS -> "Adjust bass from −10 to +10"
        SoundbarFeature.REAR_VOLUME -> "Adjust rear speakers from −10 to +10"
        SoundbarFeature.SOUND_FIELD -> "Turns the sound field processing on or off"
        SoundbarFeature.SPATIAL_360 -> "Virtualizes overhead channels from your bar and rear speakers"
        SoundbarFeature.VIRTUALIZER -> "Vertical surround processing for non-height sources"
        SoundbarFeature.VOICE_ENHANCER -> "Makes dialogue easier to hear"
        SoundbarFeature.NIGHT_MODE -> "Compresses loud peaks for late listening"
        SoundbarFeature.VOICE_ZOOM -> "Boosts dialogue clarity"
        SoundbarFeature.VOICE_ZOOM_LEVEL -> "Dialogue boost strength from 0 to 2"
        SoundbarFeature.IMAX_ENHANCED -> "Optimized IMAX sound mode"
        SoundbarFeature.AV_SYNC -> "Delays audio to match the picture, in milliseconds"
        SoundbarFeature.DUAL_MONO -> "Choose which audio feeds each speaker channel"
        SoundbarFeature.DRC -> "Compresses loud peaks on Dolby content"
        SoundbarFeature.AUTO_VOLUME -> "Keeps volume consistent between sources"
        SoundbarFeature.HDMI_CEC -> "Control the bar with your TV remote"
        SoundbarFeature.HDMI_PASSTHROUGH -> "Passes the HDMI input through when the bar is in standby"
        SoundbarFeature.HDMI_STANDBY_LINK -> "Lets the TV turn the bar on and off"
        SoundbarFeature.HDMI_ARC -> "Returns TV audio over HDMI (ARC or eARC)"
        SoundbarFeature.BT_CONNECTION_QUALITY -> "Prioritize sound quality or a stable connection"
        SoundbarFeature.AUTO_STANDBY -> "Powers the bar off after a period of inactivity"
        SoundbarFeature.NETWORK_BT_STANDBY -> "Keeps the bar reachable on the network or Bluetooth"
        SoundbarFeature.AUTO_UPDATE -> "Installs software updates automatically"
        SoundbarFeature.DEVICE_NAME -> "Name shown on Bluetooth and the network"
        else -> null
    }
}
