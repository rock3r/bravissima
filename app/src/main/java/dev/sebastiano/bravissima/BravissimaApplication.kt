package dev.sebastiano.bravissima

import android.app.Application
import android.content.Context
import dev.sebastiano.bravissima.data.DeviceRepository
import dev.sebastiano.bravissima.data.DeviceStore
import dev.sebastiano.bravissima.data.GrpcKeyStore
import dev.sebastiano.bravissima.data.GrpcRefreshScheduler
import dev.sebastiano.bravissima.data.GrpcRepository
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import dev.sebastiano.bravissima.discovery.DiscoveryManager
import dev.sebastiano.bravissima.protocol.SoundbarController
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.protocol.transport.TcpSoundbarTransport
import androidx.glance.appwidget.updateAll
import dev.sebastiano.bravissima.quick.QuickSurfaceProjector
import dev.sebastiano.bravissima.quick.SurfaceActionCoordinator
import dev.sebastiano.bravissima.quick.SurfaceCache
import dev.sebastiano.bravissima.quick.requestTileRefresh
import dev.sebastiano.bravissima.widget.SoundbarWidget
import dev.sebastiano.bravissima.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class BravissimaApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

/** Application-wide manual dependency graph (no DI framework needed for this size). */
class AppContainer(context: Context) {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val deviceStore = DeviceStore(context.applicationContext)
    val controller = SoundbarController(
        scope = appScope,
        transportFactory = { endpoint -> TcpSoundbarTransport(endpoint, appScope) },
    )
    val discovery = DiscoveryManager(context.applicationContext)
    val surfaceCache = SurfaceCache(context.applicationContext)
    private val appContext = context.applicationContext
    private val grpcKeyStore = GrpcKeyStore(appContext)
    val repository: DeviceRepository = DeviceRepository(
        scope = appScope,
        store = deviceStore,
        controller = controller,
        healLookup = { device -> device.uniqueId?.let { discovery.findMatching(it) } },
        onForgetCleanup = {
            grpcRepository.removeKeys()
            surfaceCache.clear()
            requestTileRefresh(appContext)
            runCatching { WidgetUpdater.refreshAll(appContext) }
        },
    )
    val grpcRepository: GrpcRepository = GrpcRepository(
        scope = appScope,
        keyStore = grpcKeyStore,
        uniqueIdProvider = { repository.stored.value?.uniqueId },
        scheduleBackgroundRefresh = { GrpcRefreshScheduler.schedule(appContext) },
        cancelBackgroundRefresh = { GrpcRefreshScheduler.cancel(appContext) },
    )
    val surfaceActions: SurfaceActionCoordinator = SurfaceActionCoordinator(
        scope = appScope,
        repository = repository,
        cache = surfaceCache,
        updateWidget = { glanceId ->
            if (glanceId != null) {
                WidgetUpdater.refreshOne(appContext, glanceId)
            } else {
                WidgetUpdater.refreshAll(appContext)
            }
        },
    )

    init {
        // Resume background key refresh for existing signed-in installs after upgrade/boot.
        if (grpcKeyStore.hasStoredKeyMaterial()) GrpcRefreshScheduler.schedule(context.applicationContext)
        // Observe link *and* stored host: on first setup the link becomes CONNECTED just before
        // the device is persisted, so watching link alone misses the initial authenticated attach.
        appScope.launch {
            combine(
                repository.state.map { it.link }.distinctUntilChanged(),
                repository.stored.map { it?.host }.distinctUntilChanged(),
            ) { link, host -> link to host }
                .distinctUntilChanged()
                .collect { (link, host) ->
                    when (link) {
                        LinkPhase.CONNECTED -> host?.let { grpcRepository.onDeviceConnected(it) }
                        LinkPhase.DISCONNECTED -> grpcRepository.onDeviceDisconnected()
                        LinkPhase.CONNECTING -> Unit
                    }
                }
        }
        appScope.launch {
            repository.state
                .map { state -> QuickSurfaceProjector.fromState(state, surfaceCache.read()) }
                .distinctUntilChanged { a, b ->
                    a.link == b.link && a.available == b.available && a.powerOn == b.powerOn &&
                        a.volume == b.volume && a.muted == b.muted && a.nightMode == b.nightMode &&
                        a.soundField == b.soundField && a.voiceEnhancer == b.voiceEnhancer &&
                        a.input == b.input && a.name == b.name &&
                        a.supportsNightMode == b.supportsNightMode &&
                        a.supportsSoundField == b.supportsSoundField &&
                        a.supportsVoiceEnhancer == b.supportsVoiceEnhancer &&
                        a.reconnecting == b.reconnecting &&
                        a.unreachable == b.unreachable
                }
                .collect { snapshot ->
                    if (snapshot.available || snapshot.live) surfaceCache.write(snapshot)
                    runCatching { WidgetUpdater.refreshAll(appContext) }
                }
        }
    }
}
