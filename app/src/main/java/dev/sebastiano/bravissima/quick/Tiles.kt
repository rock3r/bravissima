package dev.sebastiano.bravissima.quick

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import dev.sebastiano.bravissima.BravissimaApplication
import dev.sebastiano.bravissima.R
import dev.sebastiano.bravissima.protocol.model.FeatureValue
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Tracks whether the main Soundbar tile has been added so Settings can hide the add button. */
object QuickTilePrefs {
    private const val PREFS = "quick_tile_state"
    private const val KEY_SOUNDBAR_ADDED = "soundbar_tile_added"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isSoundbarTileAdded(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SOUNDBAR_ADDED, false)

    fun setSoundbarTileAdded(context: Context, added: Boolean) {
        prefs(context).edit().putBoolean(KEY_SOUNDBAR_ADDED, added).apply()
    }
}

/**
 * Main Quick Settings tile: active when the soundbar is on, inactive in standby and when
 * unreachable (still tappable), unavailable during setup; always opens the popup.
 */
class SoundbarTileService : TileService() {
    private val container get() = (application as BravissimaApplication).container

    override fun onTileAdded() {
        super.onTileAdded()
        QuickTilePrefs.setSoundbarTileAdded(this, true)
    }

    override fun onTileRemoved() {
        super.onTileRemoved()
        QuickTilePrefs.setSoundbarTileAdded(this, false)
    }

    override fun onStartListening() {
        super.onStartListening()
        val tile = qsTile ?: return
        val snapshot = QuickSurfaceProjector.display(
            container.repository.state.value,
            container.surfaceCache.read(),
        )
        tile.label = getString(R.string.tile_soundbar)
        tile.subtitle = if (snapshot.available) QuickSurfaceProjector.statusLine(snapshot) else "Not set up"
        tile.state = when {
            !snapshot.available -> Tile.STATE_UNAVAILABLE
            snapshot.unreachable -> Tile.STATE_INACTIVE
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
 * Shared toggle-tile behavior driven by one shared snapshot. While checking after a fresh
 * shade open, tiles keep their last confirmed state; after a failed attempt or 3 seconds
 * without a connection they become unavailable instead of looking on.
 */
abstract class BaseToggleTileService : TileService() {
    protected abstract val feature: SoundbarFeature
    protected abstract val tileLabelRes: Int

    private val container get() = (application as BravissimaApplication).container
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var listenJob: Job? = null

    override fun onStartListening() {
        super.onStartListening()
        val tile = qsTile ?: return
        val repository = container.repository
        val snapshot = QuickSurfaceProjector.display(repository.state.value, container.surfaceCache.read())
        val state = repository.state.value
        val initialFailed = !snapshot.live && snapshot.available &&
            state.link == LinkPhase.DISCONNECTED && state.lastError != null
        tile.label = getString(tileLabelRes)
        applyTile(tile, snapshot, failed = initialFailed)
        listenJob?.cancel()
        if (snapshot.available && !snapshot.live && !initialFailed && !snapshot.unreachable) {
            val deadline = SystemClock.elapsedRealtime() + 3_000L
            listenJob = serviceScope.launch {
                if (repository.state.value.link == LinkPhase.DISCONNECTED) {
                    container.appScope.launch { repository.connectStored() }
                }
                while (isActive && SystemClock.elapsedRealtime() < deadline) {
                    val liveState = repository.state.value
                    val liveSnapshot = QuickSurfaceProjector.display(liveState, container.surfaceCache.read())
                    when {
                        liveSnapshot.live -> {
                            qsTile?.let { applyTile(it, liveSnapshot, failed = false) }
                            return@launch
                        }
                        liveState.link == LinkPhase.DISCONNECTED && liveState.lastError != null -> {
                            qsTile?.let { applyTile(it, liveSnapshot, failed = true) }
                            return@launch
                        }
                    }
                    delay(100)
                }
                val finalSnapshot = QuickSurfaceProjector.display(repository.state.value, container.surfaceCache.read())
                val finalFailed = !finalSnapshot.live || repository.state.value.lastError != null
                qsTile?.let { applyTile(it, finalSnapshot, failed = finalFailed) }
            }
        }
    }

    override fun onStopListening() {
        listenJob?.cancel()
        listenJob = null
        super.onStopListening()
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun applyTile(tile: Tile, snapshot: SurfaceSnapshot, failed: Boolean) {
        tile.state = QuickSurfaceProjector.tileState(feature, snapshot, failed = failed)
        tile.subtitle = QuickSurfaceProjector.tileSubtitle(feature, snapshot, failed = failed)
        tile.updateTile()
    }

    override fun onClick() {
        super.onClick()
        val tile = qsTile ?: return
        val repository = container.repository
        val snapshot = QuickSurfaceProjector.display(repository.state.value, container.surfaceCache.read())
        if (QuickSurfaceProjector.tileState(feature, snapshot) == Tile.STATE_UNAVAILABLE) return
        val current = snapshot.toggleOf(feature) ?: return
        val nextOn = !current
        tile.state = if (nextOn) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.subtitle = when {
            feature == SoundbarFeature.POWER && !nextOn -> "Standby"
            nextOn -> "On"
            else -> "Off"
        }
        tile.updateTile()
        container.appScope.launch {
            if (repository.state.value.link != LinkPhase.CONNECTED) {
                repository.connectStored()
            }
            if (repository.state.value.link == LinkPhase.CONNECTED) {
                repository.set(feature, FeatureValue.Toggle(nextOn))
                val refreshed = QuickSurfaceProjector.display(repository.state.value, container.surfaceCache.read())
                qsTile?.let { applyTile(it, refreshed, failed = false) }
            } else {
                val failedSnapshot = QuickSurfaceProjector.display(repository.state.value, container.surfaceCache.read())
                qsTile?.let { applyTile(it, failedSnapshot, failed = true) }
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
