package dev.sebastiano.bravissima.quick

import android.app.PendingIntent
import android.content.Intent
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import dev.sebastiano.bravissima.BravissimaApplication
import dev.sebastiano.bravissima.R
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.protocol.model.levelOrNull
import dev.sebastiano.bravissima.protocol.model.toggleOnOrNull
import kotlinx.coroutines.launch

/** Main Quick Settings tile: shows status and opens the compact control popup. */
class SoundbarTileService : TileService() {
    private val container get() = (application as BravissimaApplication).container

    override fun onStartListening() {
        super.onStartListening()
        val tile = qsTile ?: return
        val state = container.repository.state.value
        tile.label = getString(R.string.tile_soundbar)
        tile.subtitle = when {
            state.link == LinkPhase.CONNECTED && state.powerOn == true -> {
                val volume = state.level(SoundbarFeature.VOLUME)
                if (volume != null) "On · Volume $volume" else "On"
            }
            state.link == LinkPhase.CONNECTED && state.powerOn == false -> "Standby"
            state.link == LinkPhase.CONNECTING -> "Connecting…"
            else -> "Offline"
        }
        tile.state = if (state.link == LinkPhase.CONNECTED) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }

    override fun onClick() {
        super.onClick()
        val intent = Intent(this, QuickControlsActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        startActivityAndCollapse(pendingIntent)
    }
}

/**
 * Shared toggle-tile behavior: optimistic tile state immediately, then connect/toggle on the
 * application-scoped repository so work outlives the short TileService lifecycle.
 */
abstract class BaseToggleTileService : TileService() {
    protected abstract val feature: SoundbarFeature
    protected abstract val tileLabelRes: Int

    private val container get() = (application as BravissimaApplication).container

    override fun onStartListening() {
        super.onStartListening()
        val tile = qsTile ?: return
        val state = container.repository.state.value
        tile.label = getString(tileLabelRes)
        val supported = state.supports(feature)
        val on = state.toggle(feature)
        tile.state = when {
            !supported -> Tile.STATE_UNAVAILABLE
            state.link != LinkPhase.CONNECTED -> Tile.STATE_INACTIVE
            on == true -> Tile.STATE_ACTIVE
            else -> Tile.STATE_INACTIVE
        }
        tile.subtitle = when {
            state.link != LinkPhase.CONNECTED -> "Offline"
            on == true -> "On"
            on == false -> "Off"
            else -> ""
        }
        tile.updateTile()
    }

    override fun onClick() {
        super.onClick()
        val tile = qsTile
        val repository = container.repository
        val current = repository.state.value.toggle(feature)
        if (tile != null && current != null) {
            tile.state = if (current) Tile.STATE_INACTIVE else Tile.STATE_ACTIVE
            tile.subtitle = if (current) "Off" else "On"
            tile.updateTile()
        }
        container.appScope.launch {
            if (repository.state.value.link != LinkPhase.CONNECTED) {
                repository.connectStored()
            }
            if (repository.state.value.link == LinkPhase.CONNECTED) {
                repository.toggle(feature)
            }
        }
    }
}

class NightModeTileService : BaseToggleTileService() {
    override val feature = SoundbarFeature.NIGHT_MODE
    override val tileLabelRes = R.string.tile_night_mode
}

class SoundFieldTileService : BaseToggleTileService() {
    override val feature = SoundbarFeature.SOUND_FIELD
    override val tileLabelRes = R.string.tile_sound_field
}

class VoiceEnhancerTileService : BaseToggleTileService() {
    override val feature = SoundbarFeature.VOICE_ENHANCER
    override val tileLabelRes = R.string.tile_voice_enhancer
}

class PowerTileService : BaseToggleTileService() {
    override val feature = SoundbarFeature.POWER
    override val tileLabelRes = R.string.tile_power
}
