package dev.sebastiano.bravissima

import android.app.Application
import android.content.Context
import dev.sebastiano.bravissima.data.DeviceRepository
import dev.sebastiano.bravissima.data.DeviceStore
import dev.sebastiano.bravissima.discovery.DiscoveryManager
import dev.sebastiano.bravissima.protocol.SoundbarController
import dev.sebastiano.bravissima.protocol.transport.TcpSoundbarTransport
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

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
}
