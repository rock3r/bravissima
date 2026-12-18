package dev.sebastiano.bravissima

import android.app.Application
import android.content.Context
import dev.sebastiano.bravissima.data.DeviceRepository
import dev.sebastiano.bravissima.data.DeviceStore
import dev.sebastiano.bravissima.discovery.DiscoveryManager
import dev.sebastiano.bravissima.protocol.SoundbarController
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.protocol.transport.TcpSoundbarTransport
import androidx.glance.appwidget.updateAll
import dev.sebastiano.bravissima.widget.SoundbarWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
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
    val repository = DeviceRepository(appScope, deviceStore, controller)
    val discovery = DiscoveryManager(context.applicationContext)
    private val appContext = context.applicationContext

    init {
        // Keep home-screen widgets in sync with the repository cache (only relevant state fields).
        appScope.launch {
            repository.state.map { state ->
                listOf(
                    state.link,
                    state.powerOn,
                    state.level(SoundbarFeature.VOLUME),
                    state.toggle(SoundbarFeature.MUTE),
                    state.choice(SoundbarFeature.INPUT),
                    state.toggle(SoundbarFeature.NIGHT_MODE),
                    state.toggle(SoundbarFeature.SOUND_FIELD),
                    state.text(SoundbarFeature.DEVICE_NAME),
                )
            }.distinctUntilChanged().collect {
                runCatching { SoundbarWidget().updateAll(appContext) }
            }
        }
    }
}
