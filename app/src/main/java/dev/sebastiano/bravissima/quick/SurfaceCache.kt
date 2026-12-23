package dev.sebastiano.bravissima.quick

import android.content.Context
import dev.sebastiano.bravissima.protocol.model.LinkPhase

/** Small synchronous cache so widgets/tiles show the last known state before reconnecting. */
class SurfaceCache(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("quick_surface_cache", Context.MODE_PRIVATE)

    fun read(): SurfaceSnapshot? {
        if (!prefs.getBoolean(KEY_SAVED, false)) return null
        return SurfaceSnapshot(
            available = true,
            live = false,
            link = runCatching { LinkPhase.valueOf(prefs.getString(KEY_LINK, null) ?: LinkPhase.DISCONNECTED.name) }
                .getOrDefault(LinkPhase.DISCONNECTED),
            name = prefs.getString(KEY_NAME, null)?.takeIf { it.isNotBlank() } ?: "Soundbar",
            powerOn = prefs.optBoolean(KEY_POWER),
            volume = if (prefs.contains(KEY_VOLUME)) prefs.getInt(KEY_VOLUME, 0) else null,
            muted = prefs.optBoolean(KEY_MUTED),
            nightMode = prefs.optBoolean(KEY_NIGHT),
            soundField = prefs.optBoolean(KEY_SOUND_FIELD),
            voiceEnhancer = prefs.optBoolean(KEY_VOICE_ENHANCER),
            input = prefs.getString(KEY_INPUT, null),
            supportsNightMode = prefs.getBoolean(KEY_SUPPORTS_NIGHT, false),
            supportsSoundField = prefs.getBoolean(KEY_SUPPORTS_SOUND_FIELD, false),
            supportsVoiceEnhancer = prefs.getBoolean(KEY_SUPPORTS_VOICE, false),
            updatedAtMillis = prefs.getLong(KEY_UPDATED, 0L),
            reconnecting = prefs.getBoolean(KEY_RECONNECTING, false),
            unreachable = prefs.getBoolean(KEY_UNREACHABLE, false),
        )
    }

    fun write(snapshot: SurfaceSnapshot) {
        prefs.edit()
            .putBoolean(KEY_SAVED, true)
            .putString(KEY_LINK, snapshot.link.name)
            .putString(KEY_NAME, snapshot.name)
            .putOptBoolean(KEY_POWER, snapshot.powerOn)
            .putOptInt(KEY_VOLUME, snapshot.volume)
            .putOptBoolean(KEY_MUTED, snapshot.muted)
            .putOptBoolean(KEY_NIGHT, snapshot.nightMode)
            .putOptBoolean(KEY_SOUND_FIELD, snapshot.soundField)
            .putOptBoolean(KEY_VOICE_ENHANCER, snapshot.voiceEnhancer)
            .putString(KEY_INPUT, snapshot.input)
            .putBoolean(KEY_SUPPORTS_NIGHT, snapshot.supportsNightMode)
            .putBoolean(KEY_SUPPORTS_SOUND_FIELD, snapshot.supportsSoundField)
            .putBoolean(KEY_SUPPORTS_VOICE, snapshot.supportsVoiceEnhancer)
            .putLong(KEY_UPDATED, snapshot.updatedAtMillis)
            .putBoolean(KEY_RECONNECTING, snapshot.reconnecting)
            .putBoolean(KEY_UNREACHABLE, snapshot.unreachable)
            .apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    private fun android.content.SharedPreferences.optBoolean(key: String): Boolean? =
        if (contains(key)) getBoolean(key, false) else null

    private fun android.content.SharedPreferences.Editor.putOptBoolean(key: String, value: Boolean?): android.content.SharedPreferences.Editor =
        if (value == null) remove(key) else putBoolean(key, value)

    private fun android.content.SharedPreferences.Editor.putOptInt(key: String, value: Int?): android.content.SharedPreferences.Editor =
        if (value == null) remove(key) else putInt(key, value)

    private companion object {
        const val KEY_SAVED = "saved"
        const val KEY_LINK = "link"
        const val KEY_NAME = "name"
        const val KEY_POWER = "power"
        const val KEY_VOLUME = "volume"
        const val KEY_MUTED = "muted"
        const val KEY_NIGHT = "night"
        const val KEY_SOUND_FIELD = "sound_field"
        const val KEY_VOICE_ENHANCER = "voice_enhancer"
        const val KEY_INPUT = "input"
        const val KEY_SUPPORTS_NIGHT = "supports_night"
        const val KEY_SUPPORTS_SOUND_FIELD = "supports_sound_field"
        const val KEY_SUPPORTS_VOICE = "supports_voice"
        const val KEY_UPDATED = "updated"
        const val KEY_RECONNECTING = "reconnecting"
        const val KEY_UNREACHABLE = "unreachable"
    }
}
