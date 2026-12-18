package dev.sebastiano.bravissima.discovery

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.util.Log
import androidx.core.content.ContextCompat
import dev.sebastiano.bravissima.protocol.discovery.DiscoveredSoundbar
import dev.sebastiano.bravissima.protocol.discovery.DiscoveryParser
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withTimeoutOrNull

/**
 * mDNS discovery for `_sonysmarthome._tcp` via Android's NsdManager. Resolves TXT records
 * with registerServiceInfoCallback (API 34+, minSdk 36) so we get `imName`, `ipAddr`, etc.
 * Holds a Wi-Fi MulticastLock only while a discovery run is active.
 */
class DiscoveryManager(context: Context) {
    private val appContext = context.applicationContext
    private val nsd = appContext.getSystemService(NsdManager::class.java)
    private val mainExecutor = ContextCompat.getMainExecutor(appContext)
    private val wifiManager = appContext.getSystemService(WifiManager::class.java)

    private val _found = MutableStateFlow<List<DiscoveredSoundbar>>(emptyList())
    val found: StateFlow<List<DiscoveredSoundbar>> = _found.asStateFlow()

    private val _active = MutableStateFlow(false)
    val active: StateFlow<Boolean> = _active.asStateFlow()

    private var listener: NsdManager.DiscoveryListener? = null
    private var multicastLock: WifiManager.MulticastLock? = null
    private val callbacks = ConcurrentHashMap<String, NsdManager.ServiceInfoCallback>()

    @Synchronized
    fun start() {
        if (listener != null) return
        try {
            multicastLock = wifiManager?.createMulticastLock("bravissima-mdns")?.apply {
                setReferenceCounted(false)
                acquire()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Multicast lock unavailable", e)
        }
        _found.value = emptyList()
        val discoveryListener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) {
                _active.value = true
            }

            override fun onServiceFound(service: NsdServiceInfo) {
                if (service.serviceType?.contains(DiscoveredSoundbar.SERVICE_TYPE, ignoreCase = true) == false) return
                resolve(service)
            }

            override fun onServiceLost(service: NsdServiceInfo) {
                val name = service.serviceName ?: return
                unregister(name)
                _found.update { list -> list.filterNot { it.instanceName == name } }
            }

            override fun onDiscoveryStopped(serviceType: String) {
                _active.value = false
            }

            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                Log.w(TAG, "Discovery start failed: $errorCode")
                _active.value = false
                stopInternal()
            }

            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
                Log.w(TAG, "Discovery stop failed: $errorCode")
            }
        }
        listener = discoveryListener
        try {
            nsd.discoverServices(DiscoveredSoundbar.SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, discoveryListener)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to start mDNS discovery", e)
            listener = null
            stopInternal()
        }
    }

    /**
     * Looks up a previously seen device by its stable mDNS unique id after its saved address
     * stops answering (DHCP drift). Only used for an already-saved device and only resolves
     * a record with the exact same unique id; stops its own discovery run when done.
     */
    suspend fun findMatching(uniqueId: String, timeoutMs: Long = 5_000L): DiscoveredSoundbar? {
        if (uniqueId.isBlank()) return null
        val alreadyRunning = listener != null
        if (!alreadyRunning) start() else _found.value = emptyList()
        try {
            return withTimeoutOrNull(timeoutMs) {
                _found.filter { list ->
                    list.any { it.uniqueId.equals(uniqueId, ignoreCase = true) && !it.address.isNullOrBlank() }
                }.firstOrNull()?.firstOrNull { it.uniqueId.equals(uniqueId, ignoreCase = true) }
            }
        } finally {
            if (!alreadyRunning) stop()
        }
    }

    private fun resolve(service: NsdServiceInfo) {
        val key = service.serviceName ?: return
        if (callbacks.containsKey(key)) return
        val callback = object : NsdManager.ServiceInfoCallback {
            override fun onServiceInfoCallbackRegistrationFailed(errorCode: Int) {
                Log.w(TAG, "mDNS resolve failed ($errorCode) for $key")
                callbacks.remove(key)
            }

            override fun onServiceUpdated(serviceInfo: NsdServiceInfo) {
                publish(serviceInfo)
            }

            override fun onServiceLost() {
                callbacks.remove(key)
                _found.update { list -> list.filterNot { it.instanceName == key } }
            }

            override fun onServiceInfoCallbackUnregistered() {
                callbacks.remove(key)
            }
        }
        callbacks[key] = callback
        try {
            nsd.registerServiceInfoCallback(service, mainExecutor, callback)
        } catch (e: Exception) {
            callbacks.remove(key)
            Log.w(TAG, "registerServiceInfoCallback failed for $key", e)
        }
    }

    @Suppress("DEPRECATION")
    private fun publish(serviceInfo: NsdServiceInfo) {
        val name = serviceInfo.serviceName ?: return
        val host = serviceInfo.hostAddresses?.firstOrNull()?.hostAddress
            ?: runCatching { serviceInfo.host?.hostAddress }.getOrNull()
        val attrs = serviceInfo.attributes.orEmpty().mapValues { (_, bytes) ->
            bytes.toString(Charsets.UTF_8)
        }
        val parsed = DiscoveryParser.fromNsd(name, host, serviceInfo.port, attrs) ?: return
        _found.update { list ->
            (list.filterNot { it.instanceName == parsed.instanceName } + parsed)
                .sortedWith(compareBy({ !it.isSupportedModel }, { it.displayName.lowercase() }))
        }
    }

    private fun unregister(name: String) {
        val cb = callbacks.remove(name) ?: return
        runCatching { nsd.unregisterServiceInfoCallback(cb) }
    }

    @Synchronized
    fun stop() {
        val l = listener
        listener = null
        if (l != null) runCatching { nsd.stopServiceDiscovery(l) }
        stopInternal()
    }

    private fun stopInternal() {
        callbacks.keys.toList().forEach(::unregister)
        _active.value = false
        multicastLock?.let { lock ->
            runCatching { if (lock.isHeld) lock.release() }
        }
        multicastLock = null
    }

    private companion object {
        const val TAG = "BravissimaDiscovery"
    }
}
