package dev.sebastiano.bravissima.quick

import android.os.SystemClock
import androidx.glance.GlanceId
import dev.sebastiano.bravissima.data.DeviceRepository
import dev.sebastiano.bravissima.protocol.model.FeatureValue
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Coalesces widget taps into one final device write while showing the target immediately.
 * The cache holds the last confirmed state; attempts overlay optimistic values, show
 * Reconnecting… while waiting for a cold connection, restore confirmed values on failure
 * and only then mark the widget Unreachable.
 */
class SurfaceActionCoordinator(
    private val scope: CoroutineScope,
    private val repository: DeviceRepository,
    private val cache: SurfaceCache,
    private val updateWidget: suspend (GlanceId?) -> Unit,
) {
    private val lock = Any()
    private val networkMutex = Mutex()

    private var volumeDesired: Int? = null
    private var volumeConfirmed: SurfaceSnapshot? = null
    private var volumeJob: Job? = null

    private data class ToggleRunner(var desired: Boolean, val confirmed: SurfaceSnapshot)
    private val toggleRunners = mutableMapOf<SoundbarFeature, ToggleRunner>()
    private val toggleJobs = mutableMapOf<SoundbarFeature, Job>()

    /** Update after the Glance ActionCallback returns so its session never waits on itself. */
    private fun scheduleUpdate(glanceId: GlanceId?) {
        scope.launch {
            delay(20)
            runCatching { updateWidget(glanceId) }
        }
    }

    suspend fun adjustVolume(delta: Int, glanceId: GlanceId? = null) {
        val started: Boolean
        val attemptStart: Long
        synchronized(lock) {
            val snapshot = cache.read() ?: return
            if (!snapshot.available || snapshot.powerOn == false) return
            val base = volumeDesired ?: snapshot.volume ?: return
            val target = QuickSurfaceProjector.adjustVolume(base, delta, snapshot.powerOn ?: true) ?: return
            if (target == base) return
            if (volumeDesired == null) {
                volumeConfirmed = snapshot.copy(reconnecting = false, unreachable = false)
            }
            volumeDesired = target
            val needsReconnect = repository.state.value.link != LinkPhase.CONNECTED
            attemptStart = SystemClock.elapsedRealtime()
            val optimistic = snapshot.copy(
                volume = target,
                muted = if (target > base) false else snapshot.muted,
                reconnecting = needsReconnect || snapshot.reconnecting,
                unreachable = false,
            )
            cache.write(optimistic)
            started = volumeJob?.isActive != true
            if (started) {
                volumeJob = scope.launch { runVolumeLoop(glanceId, attemptStart) }
            }
        }
        scheduleUpdate(glanceId)
    }

    private suspend fun runVolumeLoop(glanceId: GlanceId?, attemptStart: Long) {
        delay(180)
        while (true) {
            val target = synchronized(lock) { volumeDesired } ?: break
            val ok = networkMutex.withLock {
                if (repository.state.value.link != LinkPhase.CONNECTED) {
                    val waiting = cache.read()?.copy(reconnecting = true, unreachable = false)
                    if (waiting != null) {
                        cache.write(waiting)
                        updateWidget(glanceId)
                    }
                    repository.connectStored()
                }
                if (repository.state.value.link != LinkPhase.CONNECTED) {
                    false
                } else {
                    repository.set(SoundbarFeature.VOLUME, FeatureValue.Level(target))
                }
            }
            if (ok) {
                val fresh = freshSnapshot()?.copy(
                    volume = target,
                    reconnecting = false,
                    unreachable = false,
                )
                if (fresh != null) cache.write(fresh)
                updateWidget(glanceId)
                val finished = synchronized(lock) {
                    if (volumeDesired == target) {
                        volumeDesired = null
                        volumeConfirmed = null
                        true
                    } else {
                        false
                    }
                }
                if (finished) break
                delay(40)
            } else {
                val restore: SurfaceSnapshot?
                synchronized(lock) {
                    restore = volumeConfirmed
                    volumeDesired = null
                    volumeConfirmed = null
                }
                val remaining = 1_000L - (SystemClock.elapsedRealtime() - attemptStart)
                if (remaining > 0) delay(remaining)
                if (restore != null) {
                    cache.write(restore.copy(reconnecting = false, unreachable = true))
                    updateWidget(glanceId)
                }
                break
            }
        }
    }

    suspend fun toggleFeature(feature: SoundbarFeature, glanceId: GlanceId? = null) {
        val started: Boolean
        val attemptStart: Long
        synchronized(lock) {
            val snapshot = cache.read() ?: return
            if (!snapshot.available) return
            val current = snapshot.toggleOf(feature) ?: return
            val target = !current
            val runner = toggleRunners[feature] ?: ToggleRunner(
                desired = target,
                confirmed = snapshot.copy(reconnecting = false, unreachable = false),
            ).also { toggleRunners[feature] = it }
            runner.desired = target
            val needsReconnect = repository.state.value.link != LinkPhase.CONNECTED
            attemptStart = SystemClock.elapsedRealtime()
            val optimistic = snapshot.copy(
                powerOn = if (feature == SoundbarFeature.POWER) target else snapshot.powerOn,
                muted = if (feature == SoundbarFeature.MUTE) target else snapshot.muted,
                reconnecting = needsReconnect || snapshot.reconnecting,
                unreachable = false,
            )
            cache.write(optimistic)
            started = toggleJobs[feature]?.isActive != true
            if (started) {
                toggleJobs[feature] = scope.launch { runToggleLoop(feature, glanceId, attemptStart) }
            }
        }
        scheduleUpdate(glanceId)
    }

    private suspend fun runToggleLoop(feature: SoundbarFeature, glanceId: GlanceId?, attemptStart: Long) {
        delay(80)
        while (true) {
            val desired = synchronized(lock) { toggleRunners[feature]?.desired } ?: break
            val ok = networkMutex.withLock {
                if (repository.state.value.link != LinkPhase.CONNECTED) {
                    val waiting = cache.read()?.copy(reconnecting = true, unreachable = false)
                    if (waiting != null) {
                        cache.write(waiting)
                        updateWidget(glanceId)
                    }
                    repository.connectStored()
                }
                if (repository.state.value.link != LinkPhase.CONNECTED) {
                    false
                } else {
                    repository.set(feature, FeatureValue.Toggle(desired))
                }
            }
            if (ok) {
                val base = freshSnapshot()
                val fresh = base?.copy(
                    powerOn = if (feature == SoundbarFeature.POWER) desired else base.powerOn,
                    muted = if (feature == SoundbarFeature.MUTE) desired else base.muted,
                    reconnecting = false,
                    unreachable = false,
                )
                if (fresh != null) cache.write(fresh)
                updateWidget(glanceId)
                val finished = synchronized(lock) {
                    val runner = toggleRunners[feature]
                    if (runner?.desired == desired) {
                        toggleRunners.remove(feature)
                        true
                    } else {
                        false
                    }
                }
                if (finished) break
                delay(40)
            } else {
                val restore = synchronized(lock) {
                    val confirmed = toggleRunners.remove(feature)?.confirmed
                    confirmed
                }
                val remaining = 1_000L - (SystemClock.elapsedRealtime() - attemptStart)
                if (remaining > 0) delay(remaining)
                if (restore != null) {
                    cache.write(restore.copy(reconnecting = false, unreachable = true))
                    updateWidget(glanceId)
                }
                break
            }
        }
    }

    suspend fun retry(glanceId: GlanceId? = null) {
        val snapshot = cache.read() ?: return
        if (!snapshot.available) return
        val attemptStart = SystemClock.elapsedRealtime()
        cache.write(snapshot.copy(reconnecting = true, unreachable = false))
        scheduleUpdate(glanceId)
        scope.launch {
            val ok = networkMutex.withLock {
                if (repository.state.value.link != LinkPhase.CONNECTED) {
                    repository.connectStored()
                }
                repository.state.value.link == LinkPhase.CONNECTED
            }
            if (ok) {
                val fresh = freshSnapshot()?.copy(reconnecting = false, unreachable = false)
                if (fresh != null) cache.write(fresh)
            } else {
                val remaining = 1_000L - (SystemClock.elapsedRealtime() - attemptStart)
                if (remaining > 0) delay(remaining)
                cache.write((cache.read() ?: snapshot).copy(reconnecting = false, unreachable = true))
            }
            delay(40)
            runCatching { updateWidget(glanceId) }
        }
    }

    private fun freshSnapshot(): SurfaceSnapshot? {
        val projected = QuickSurfaceProjector.fromState(repository.state.value, cache.read())
        return if (projected.live) projected else null
    }
}
