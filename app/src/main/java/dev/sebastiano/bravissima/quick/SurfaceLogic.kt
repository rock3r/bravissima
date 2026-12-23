package dev.sebastiano.bravissima.quick

import android.view.KeyEvent
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.protocol.model.SoundbarState

/**
 * Pure state projection and action policy shared by Glance widgets, Quick Settings tiles and
 * their unit tests. The cached values are the last confirmed state; age alone never changes
 * [SurfaceSnapshot.reconnecting] or [SurfaceSnapshot.unreachable] — only an explicit attempt
 * and its failure do.
 */
data class SurfaceSnapshot(
    val available: Boolean = false,
    val live: Boolean = false,
    val link: LinkPhase = LinkPhase.DISCONNECTED,
    val name: String = "Soundbar",
    val powerOn: Boolean? = null,
    val volume: Int? = null,
    val muted: Boolean? = null,
    val nightMode: Boolean? = null,
    val soundField: Boolean? = null,
    val voiceEnhancer: Boolean? = null,
    val input: String? = null,
    val supportsNightMode: Boolean = false,
    val supportsSoundField: Boolean = false,
    val supportsVoiceEnhancer: Boolean = false,
    val updatedAtMillis: Long = 0,
    /** True only while a user-initiated widget/popup action is waiting for the soundbar. */
    val reconnecting: Boolean = false,
    /** True only after a user-initiated attempt actually failed. */
    val unreachable: Boolean = false,
) {
    fun toggleOf(feature: SoundbarFeature): Boolean? = when (feature) {
        SoundbarFeature.POWER -> powerOn
        SoundbarFeature.MUTE -> muted
        SoundbarFeature.NIGHT_MODE -> nightMode
        SoundbarFeature.SOUND_FIELD -> soundField
        SoundbarFeature.VOICE_ENHANCER -> voiceEnhancer
        else -> null
    }

    fun supports(feature: SoundbarFeature): Boolean = when (feature) {
        SoundbarFeature.POWER, SoundbarFeature.MUTE, SoundbarFeature.VOLUME -> true
        SoundbarFeature.NIGHT_MODE -> supportsNightMode
        SoundbarFeature.SOUND_FIELD -> supportsSoundField
        SoundbarFeature.VOICE_ENHANCER -> supportsVoiceEnhancer
        else -> true
    }
}

object QuickSurfaceProjector {
    fun fromState(state: SoundbarState, previous: SurfaceSnapshot? = null, now: Long = System.currentTimeMillis()): SurfaceSnapshot {
        val hasFeatures = state.features.isNotEmpty()
        val live = state.link == LinkPhase.CONNECTED && hasFeatures
        val name = state.text(SoundbarFeature.DEVICE_NAME)?.takeIf { it.isNotBlank() }
            ?: previous?.name?.takeIf { it.isNotBlank() }
            ?: "Soundbar"
        return SurfaceSnapshot(
            available = live || previous?.available == true,
            live = live,
            link = state.link,
            name = name,
            powerOn = if (state.powerOn != null || !live) state.powerOn ?: previous?.powerOn else state.powerOn,
            volume = state.level(SoundbarFeature.VOLUME) ?: previous?.volume,
            muted = state.toggle(SoundbarFeature.MUTE) ?: previous?.muted,
            nightMode = state.toggle(SoundbarFeature.NIGHT_MODE) ?: previous?.nightMode,
            soundField = state.toggle(SoundbarFeature.SOUND_FIELD) ?: previous?.soundField,
            voiceEnhancer = state.toggle(SoundbarFeature.VOICE_ENHANCER) ?: previous?.voiceEnhancer,
            input = state.choice(SoundbarFeature.INPUT) ?: previous?.input,
            supportsNightMode = if (hasFeatures) state.supports(SoundbarFeature.NIGHT_MODE) else previous?.supportsNightMode == true,
            supportsSoundField = if (hasFeatures) state.supports(SoundbarFeature.SOUND_FIELD) else previous?.supportsSoundField == true,
            supportsVoiceEnhancer = if (hasFeatures) state.supports(SoundbarFeature.VOICE_ENHANCER) else previous?.supportsVoiceEnhancer == true,
            updatedAtMillis = if (live) now else previous?.updatedAtMillis ?: now,
            reconnecting = if (live) false else previous?.reconnecting == true,
            unreachable = if (live) false else previous?.unreachable == true,
        )
    }

    /** Combines the live repository state with the on-disk warm cache for surfaces. */
    fun display(state: SoundbarState, cached: SurfaceSnapshot?): SurfaceSnapshot {
        val projected = fromState(state, cached)
        return if (projected.live) projected else {
            cached?.copy(
                live = false,
                link = state.link,
                name = if (state.link == LinkPhase.CONNECTING) cached.name else projected.name,
                reconnecting = cached.reconnecting && !projected.live,
                unreachable = cached.unreachable,
            ) ?: projected
        }
    }

    /** Compact state name for the widget: On, Muted, Standby, Reconnecting…, Unreachable. */
    fun widgetStatus(snapshot: SurfaceSnapshot): String = when {
        snapshot.unreachable -> "Unreachable"
        snapshot.reconnecting -> "Reconnecting…"
        snapshot.muted == true && snapshot.powerOn == true -> "Muted"
        snapshot.powerOn == false -> "Standby"
        snapshot.powerOn == true -> "On"
        else -> "On"
    }

    /** Shared status line for the Soundbar launcher tile; no "Last seen" and no "Connected". */
    fun statusLine(snapshot: SurfaceSnapshot): String = when {
        !snapshot.available -> ""
        snapshot.unreachable -> "Unreachable"
        snapshot.reconnecting -> "Reconnecting…"
        snapshot.muted == true && snapshot.powerOn == true -> "Muted"
        snapshot.powerOn == true -> buildString {
            append("On")
            snapshot.volume?.let { append(" · Volume $it") }
        }
        snapshot.powerOn == false -> "Standby"
        else -> "On"
    }

    /**
     * Toggle-tile projection. While a check is in flight [failed] stays false so tiles keep
     * the last confirmed state; once it fails or the 3-second deadline passes they become
     * unavailable. Before setup every toggle is unavailable; sound toggles are unavailable
     * in standby.
     */
    fun tileState(feature: SoundbarFeature, snapshot: SurfaceSnapshot, failed: Boolean = false): Int {
        if (!snapshot.available) return android.service.quicksettings.Tile.STATE_UNAVAILABLE
        if (snapshot.unreachable || failed) return android.service.quicksettings.Tile.STATE_UNAVAILABLE
        if (!snapshot.supports(feature)) return android.service.quicksettings.Tile.STATE_UNAVAILABLE
        if (feature != SoundbarFeature.POWER && snapshot.powerOn == false) {
            return android.service.quicksettings.Tile.STATE_UNAVAILABLE
        }
        if (feature == SoundbarFeature.POWER) {
            return if (snapshot.powerOn == true) android.service.quicksettings.Tile.STATE_ACTIVE
            else android.service.quicksettings.Tile.STATE_INACTIVE
        }
        val on = snapshot.toggleOf(feature) ?: return android.service.quicksettings.Tile.STATE_UNAVAILABLE
        return if (on) android.service.quicksettings.Tile.STATE_ACTIVE else android.service.quicksettings.Tile.STATE_INACTIVE
    }

    fun tileSubtitle(feature: SoundbarFeature, snapshot: SurfaceSnapshot, failed: Boolean = false): String {
        if (!snapshot.available) return "Not set up"
        if (snapshot.unreachable || failed) return "Unreachable"
        if (!snapshot.supports(feature)) return "Unavailable"
        if (feature == SoundbarFeature.POWER) {
            return if (snapshot.powerOn == true) "On" else "Standby"
        }
        if (snapshot.powerOn == false) return "Standby"
        return if (snapshot.toggleOf(feature) == true) "On" else "Off"
    }

    fun adjustVolume(volume: Int?, delta: Int, powerOn: Boolean?): Int? {
        if (volume == null || powerOn == false) return null
        return (volume + delta).coerceIn(0, 100)
    }

    fun canStepVolume(volume: Int?, powerOn: Boolean?): Boolean = volume != null && powerOn != false
}

/** Maps hardware volume rockers to ±1 steps of the soundbar volume while the app is open. */
object VolumeKeyStepper {
    fun targetLevel(keyCode: Int, state: SoundbarState): Int? {
        if (state.link != LinkPhase.CONNECTED || state.powerOn == false) return null
        if (!state.supports(SoundbarFeature.VOLUME)) return null
        val current = state.level(SoundbarFeature.VOLUME) ?: return null
        val delta = when (keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP -> 1
            KeyEvent.KEYCODE_VOLUME_DOWN -> -1
            else -> return null
        }
        return (current + delta).coerceIn(0, 100)
    }

    fun stepForKeyEvent(event: KeyEvent, state: SoundbarState): Int? {
        if (event.action != KeyEvent.ACTION_DOWN) return null
        return targetLevel(event.keyCode, state)
    }
}
