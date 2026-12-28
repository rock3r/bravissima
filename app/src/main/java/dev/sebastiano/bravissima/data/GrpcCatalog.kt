package dev.sebastiano.bravissima.data

import dev.sebastiano.bravissima.protocol.grpc.GrpcValue

/** Curated safe subset of the authenticated gRPC capability catalogue. */
object GrpcCatalog {
    enum class Kind { TOGGLE, LEVEL, CHOICE, READONLY }
    enum class Group(val title: String) {
        NOW_PLAYING("Now playing"),
        SOUND("Sound"),
        SPEAKERS("Speakers"),
        BLUETOOTH("Bluetooth"),
        SYSTEM("System"),
        STATUS("Wireless speakers"),
    }

    const val BLUETOOTH_PAIRING_MODE_PATH = "bluetooth_setting.pairing_mode"
    const val BLUETOOTH_PAIRING_STATUS_PATH = "bluetooth_setting.pairing_a2dp_0.status"
    const val BLUETOOTH_PAIRING_RESULT_PATH = "bluetooth_setting.pairing_a2dp_0.result"
    const val SPOTIFY_STATUS_PATH = "playback_control.spotify.status"
    const val SPOTIFY_PLAYLIST_PATH = "playback_control.spotify_playlist_name"
    const val VOICE_ZOOM_ON_OFF_PATH = "sound_setting.voice_zoom.on_off"
    const val VOICE_ZOOM_LEVEL_PATH = "sound_setting.voice_zoom"
    const val VOICE_ZOOM_AVAILABILITY_PATH = "sound_setting.voice_zoom.availability"
    const val VOICE_ZOOM_UNAVAILABLE_REASON_PATH = "sound_setting.voice_zoom.unavailable_reason"
    const val VIRTUALIZER_PATH = "playback_control.virtualizer"
    const val AV_SYNC_HDMI_AUTO_PATH = "sound_setting.av_sync.hdmi_auto"
    const val SPEAKER_LINK_STATE_PATH = "speaker_connection_setting.manuallink_state"
    const val SPEAKER_START_LINK_PATH = "speaker_connection_setting.start_manuallink_enum"
    const val SPEAKER_COMPLETE_LINK_PATH = "speaker_connection_setting.complete_manuallink"
    const val SPEAKER_CANCEL_LINK_PATH = "speaker_connection_setting.cancel_manuallink"

    data class Setting(
        val path: String,
        val label: String,
        val hint: String? = null,
        val kind: Kind,
        val group: Group,
        val options: List<String> = emptyList(),
        val optionLabels: Map<String, String> = emptyMap(),
        val min: Int = 0,
        val max: Int = 100,
    ) {
        fun labelFor(value: String): String = optionLabels[value] ?: value
    }

    val nowPlaying: List<Setting> = listOf(
        Setting("playback_control.title", "Title", kind = Kind.READONLY, group = Group.NOW_PLAYING),
        Setting("playback_control.artist", "Artist", kind = Kind.READONLY, group = Group.NOW_PLAYING),
        Setting("playback_control.album", "Album", kind = Kind.READONLY, group = Group.NOW_PLAYING),
        Setting("playback_control.playback_state", "Playback", kind = Kind.READONLY, group = Group.NOW_PLAYING),
        Setting("playback_control.audio_format", "Format", kind = Kind.READONLY, group = Group.NOW_PLAYING),
        Setting("playback_control.service_name", "Service", kind = Kind.READONLY, group = Group.NOW_PLAYING),
        Setting("playback_control.function", "Input", kind = Kind.READONLY, group = Group.NOW_PLAYING),
        Setting(SPOTIFY_STATUS_PATH, "Spotify", kind = Kind.READONLY, group = Group.NOW_PLAYING),
        Setting(SPOTIFY_PLAYLIST_PATH, "Spotify playlist", kind = Kind.READONLY, group = Group.NOW_PLAYING),
    )

    val settings: List<Setting> = listOf(
        Setting(
            BLUETOOTH_PAIRING_MODE_PATH,
            "Pairing mode",
            null,
            Kind.CHOICE,
            Group.BLUETOOTH,
            options = listOf("pairing", "off"),
            optionLabels = mapOf("pairing" to "On", "off" to "Off"),
        ),
        Setting(BLUETOOTH_PAIRING_STATUS_PATH, "Bluetooth connection", kind = Kind.READONLY, group = Group.BLUETOOTH),
        Setting(BLUETOOTH_PAIRING_RESULT_PATH, "Last pairing result", kind = Kind.READONLY, group = Group.BLUETOOTH),
        Setting(
            "sound_setting.sound_effect",
            "Sound effect mode",
            "Choose how the soundbar creates surround sound",
            Kind.CHOICE, Group.SOUND,
            options = listOf("360SSM", "Dolby Speaker Virtualizer", "Neural:X"),
            optionLabels = mapOf(
                "360SSM" to "360 Spatial Sound Mapping",
                "Dolby Speaker Virtualizer" to "Dolby Speaker Virtualizer",
                "Neural:X" to "DTS Neural:X",
            ),
        ),
        Setting(
            VOICE_ZOOM_ON_OFF_PATH,
            "Voice zoom",
            "Enhance dialogue when a compatible BRAVIA TV is connected",
            Kind.TOGGLE,
            Group.SOUND,
        ),
        Setting(
            VOICE_ZOOM_LEVEL_PATH,
            "Voice zoom level",
            null,
            Kind.LEVEL,
            Group.SOUND,
            min = -15,
            max = 15,
        ),
        Setting("sound_setting.volume.subwoofer", "Subwoofer level", null, Kind.LEVEL, Group.SOUND, min = -10, max = 10),
        Setting("sound_setting.dts_dialog_control", "DTS Dialog Control", null, Kind.LEVEL, Group.SOUND, min = 0, max = 6),
        Setting("sound_setting.av_sync.arc", "A/V sync (TV ARC)", null, Kind.LEVEL, Group.SOUND, min = 0, max = 300),
        Setting("sound_setting.av_sync.hdmi_0", "A/V sync (HDMI)", null, Kind.LEVEL, Group.SOUND, min = 0, max = 300),
        Setting(
            AV_SYNC_HDMI_AUTO_PATH,
            "HDMI A/V sync automatic",
            "Match the TV's audio delay automatically",
            Kind.TOGGLE,
            Group.SOUND,
        ),
        Setting("speaker_sound_setting.center_speaker_mode", "Center Speaker Mode", "Use the TV as the center channel", Kind.TOGGLE, Group.SPEAKERS),
        Setting(
            "speaker_sound_setting.center_speaker_distance", "Center speaker distance", null, Kind.CHOICE, Group.SPEAKERS,
            options = listOf("far_front_from_tv", "near_front_from_tv", "under_tv", "near_back_from_tv", "far_back_from_tv"),
            optionLabels = mapOf(
                "far_front_from_tv" to "Far in front of TV",
                "near_front_from_tv" to "Near in front of TV",
                "under_tv" to "Under TV",
                "near_back_from_tv" to "Near behind TV",
                "far_back_from_tv" to "Far behind TV",
            ),
        ),
        Setting(
            "speaker_sound_setting.sw_phase", "Subwoofer phase", null, Kind.CHOICE, Group.SPEAKERS,
            options = listOf("0", "180", "0,0", "180,180", "0,180", "180,0"),
            optionLabels = mapOf("0" to "0°", "180" to "180°", "0,0" to "0° / 0°", "180,180" to "180° / 180°", "0,180" to "0° / 180°", "180,0" to "180° / 0°"),
        ),
        Setting(
            "speaker_sound_setting.easylocation.sw", "Subwoofer position", null, Kind.CHOICE, Group.SPEAKERS,
            options = listOf("far", "mid", "near"),
            optionLabels = mapOf("far" to "Far", "mid" to "Mid", "near" to "Near"),
        ),
        Setting(
            "speaker_connection_setting.wireless_frequency_band", "Wireless speaker band", null, Kind.CHOICE, Group.SYSTEM,
            options = listOf("auto", "band1", "band2", "band3", "band4"),
            optionLabels = mapOf("auto" to "Auto", "band1" to "Band 1", "band2" to "Band 2", "band3" to "Band 3", "band4" to "Band 4"),
        ),
        Setting(
            "system_setting.cec_power_off_sync", "CEC power-off sync", null, Kind.CHOICE, Group.SYSTEM,
            options = listOf("auto", "on", "off"),
            optionLabels = mapOf("auto" to "Auto", "on" to "On", "off" to "Off"),
        ),
        Setting("speaker_connection_setting.connection_status.sw", "Subwoofer", kind = Kind.READONLY, group = Group.STATUS),
        Setting("speaker_connection_setting.connection_status.rr", "Rear right", kind = Kind.READONLY, group = Group.STATUS),
        Setting("speaker_connection_setting.connection_status.rl", "Rear left", kind = Kind.READONLY, group = Group.STATUS),
        Setting("speaker_connection_setting.connection_status.sw2", "Second subwoofer", kind = Kind.READONLY, group = Group.STATUS),
    )

    /** Voice zoom has its own Dialogue control in Sound, so keep it out of generic groups. */
    val VOICE_ZOOM_PATHS: Set<String> = setOf(
        VOICE_ZOOM_ON_OFF_PATH,
        VOICE_ZOOM_LEVEL_PATH,
        VOICE_ZOOM_AVAILABILITY_PATH,
        VOICE_ZOOM_UNAVAILABLE_REASON_PATH,
    )

    fun availabilityPath(path: String): String = "$path.availability"
    fun unavailableReasonPath(path: String): String = "$path.unavailable_reason"

    private val auxiliaryPaths: List<String> = listOf(
        VOICE_ZOOM_AVAILABILITY_PATH,
        VOICE_ZOOM_UNAVAILABLE_REASON_PATH,
        VIRTUALIZER_PATH,
        availabilityPath(AV_SYNC_HDMI_AUTO_PATH),
        unavailableReasonPath(AV_SYNC_HDMI_AUTO_PATH),
        SPEAKER_LINK_STATE_PATH,
        "speaker_connection_setting.modelname.sw",
        "speaker_connection_setting.modelname.sw2",
        "speaker_connection_setting.modelname.rl",
        "speaker_connection_setting.modelname.rr",
        "speaker_connection_setting.version.sw",
        "speaker_connection_setting.version.sw2",
        "speaker_connection_setting.version.rl",
        "speaker_connection_setting.version.rr",
        "battery.life.rl",
        "battery.life.rr",
        "battery.life.rl.availability",
        "battery.life.rr.availability",
    )

    val allPaths: List<String> = ((nowPlaying + settings).map { it.path } + auxiliaryPaths).distinct()
    val writablePaths: Set<String> = settings.filter { it.kind != Kind.READONLY }.map { it.path }.toSet()
    const val TRANSPORT_PATH = "playback_control.playback_command"

    fun groupSettings(group: Group): List<Setting> =
        settings.filter { it.group == group && it.path !in VOICE_ZOOM_PATHS }

    fun connectionStatusPath(key: String): String = "speaker_connection_setting.connection_status.$key"
    fun speakerModelPath(key: String): String = "speaker_connection_setting.modelname.$key"
    fun speakerVersionPath(key: String): String = "speaker_connection_setting.version.$key"

    fun setting(path: String): Setting? =
        settings.firstOrNull { it.path == path } ?: nowPlaying.firstOrNull { it.path == path }

    fun encodeValue(setting: Setting, raw: Any): GrpcValue = when (setting.kind) {
        Kind.TOGGLE -> GrpcValue.Bool(raw as? Boolean ?: raw.toString().toBoolean())
        Kind.LEVEL -> GrpcValue.Integer((raw as? Int) ?: raw.toString().toInt())
        else -> GrpcValue.Text(raw.toString())
    }

    fun displayValue(setting: Setting, value: GrpcValue?): String = when (value) {
        null -> "—"
        is GrpcValue.Bool -> if (value.value) "On" else "Off"
        is GrpcValue.Integer -> value.value.toString()
        is GrpcValue.Text -> setting.labelFor(value.value)
        GrpcValue.Void -> "—"
    }
}
