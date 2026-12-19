package dev.sebastiano.bravissima.quick

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import dev.sebastiano.bravissima.BravissimaApplication
import dev.sebastiano.bravissima.R
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import kotlinx.coroutines.launch

/** Main Quick Settings tile: shows cached/live status and opens the compact control popup. */
class SoundbarTileService : TileService() {
    private val container get() = (application as BravissimaApplication).container

    override fun onStartListening() {
        super.onStartListening()
        val tile = qsTile ?: return
        val snapshot = QuickSurfaceProjector.display(
            container.repository.state.value,
            container.surfaceCache.read(),
        )
        tile.label = getString(R.string.tile_soundbar)
        // Use the shared projector so cached/offline state is always labelled "Last seen"
        // instead of masquerading as a live "On · Volume 27".
        tile.subtitle = QuickSurfaceProjector.statusLine(snapshot).let { line ->
            if (!snapshot.live && snapshot.available && line == "Last seen") "Last seen" else line
        }
        tile.state = when {
            !snapshot.available -> Tile.STATE_INACTIVE
            !snapshot.live -> Tile.STATE_INACTIVE
            snapshot.powerOn == false -> Tile.STATE_INACTIVE
            snapshot.powerOn == true -> Tile.STATE_ACTIVE
            else -> Tile.STATE_INACTIVE
        }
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
 * Shared toggle-tile behavior: optimistic tile state from the warm cache/live snapshot,
 * then connect/toggle on the application-scoped repository so work outlives the short
 * TileService lifecycle. Never shows a false Connecting state over warm data.
 */
abstract class BaseToggleTileService : TileService() {
    protected abstract val feature: SoundbarFeature
    protected abstract val tileLabelRes: Int

    private val container get() = (application as BravissimaApplication).container

    override fun onStartListening() {
        super.onStartListening()
        val tile = qsTile ?: return
        val snapshot = QuickSurfaceProjector.display(
            container.repository.state.value,
            container.surfaceCache.read(),
        )
        tile.label = getString(tileLabelRes)
        tile.state = QuickSurfaceProjector.tileState(feature, snapshot)
        tile.subtitle = QuickSurfaceProjector.tileSubtitle(feature, snapshot)
        tile.updateTile()
    }

    override fun onClick() {
        super.onClick()
        val tile = qsTile
        val snapshot = QuickSurfaceProjector.display(
            container.repository.state.value,
            container.surfaceCache.read(),
        )
        val current = snapshot.toggleOf(feature)
        if (tile != null && current != null && snapshot.supports(feature)) {
            val nextOn = !current
            tile.state = if (nextOn) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            tile.subtitle = if (nextOn) "On" else "Off"
            tile.updateTile()
        }
        container.appScope.launch {
            val repository = container.repository
            if (repository.state.value.link != LinkPhase.CONNECTED) {
                repository.connectStored()
            }
            if (repository.state.value.link == LinkPhase.CONNECTED) {
                repository.toggle(feature)
            }
            val refreshed = QuickSurfaceProjector.display(repository.state.value, container.surfaceCache.read())
            qsTile?.let { tileNow ->
                tileNow.state = QuickSurfaceProjector.tileState(feature, refreshed)
                tileNow.subtitle = QuickSurfaceProjector.tileSubtitle(feature, refreshed)
                tileNow.updateTile()
            }
        }
    }
}

/** Asks System UI to redraw all Bravissima tiles after cached surface state is cleared. */
fun requestTileRefresh(context: Context) {
    listOf(
        SoundbarTileService::class.java,
        NightModeTileService::class.java,
        SoundFieldTileService::class.java,
        VoiceEnhancerTileService::class.java,
        PowerTileService::class.java,
    ).forEach { service ->
        runCatching {
            TileService.requestListeningState(context, ComponentName(context, service))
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
