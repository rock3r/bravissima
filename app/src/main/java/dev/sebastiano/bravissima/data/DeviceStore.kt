package dev.sebastiano.bravissima.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class StoredDevice(
    val host: String,
    val uniqueId: String? = null,
    val modelName: String? = null,
    val displayName: String? = null,
)

private val Context.bravissimaDataStore: DataStore<Preferences> by preferencesDataStore(name = "bravissima")

class DeviceStore(private val context: Context) {
    private object Keys {
        val host = stringPreferencesKey("device_host")
        val uniqueId = stringPreferencesKey("device_unique_id")
        val modelName = stringPreferencesKey("device_model_name")
        val displayName = stringPreferencesKey("device_display_name")
        val noticeAccepted = booleanPreferencesKey("external_control_notice_accepted")
        val dynamicColor = booleanPreferencesKey("pref_dynamic_color")
        val autoDiscovery = booleanPreferencesKey("pref_auto_discovery")
    }

    val device: Flow<StoredDevice?> = context.bravissimaDataStore.data.map { prefs ->
        val host = prefs[Keys.host]?.takeIf { it.isNotBlank() } ?: return@map null
        StoredDevice(
            host = host,
            uniqueId = prefs[Keys.uniqueId],
            modelName = prefs[Keys.modelName],
            displayName = prefs[Keys.displayName],
        )
    }

    val noticeAccepted: Flow<Boolean> = context.bravissimaDataStore.data.map { prefs ->
        prefs[Keys.noticeAccepted] == true
    }

    val dynamicColor: Flow<Boolean> = context.bravissimaDataStore.data.map { prefs ->
        prefs[Keys.dynamicColor] ?: true
    }

    val autoDiscovery: Flow<Boolean> = context.bravissimaDataStore.data.map { prefs ->
        prefs[Keys.autoDiscovery] ?: true
    }

    suspend fun saveDevice(device: StoredDevice) {
        context.bravissimaDataStore.edit { prefs ->
            prefs[Keys.host] = device.host
            device.uniqueId?.let { prefs[Keys.uniqueId] = it } ?: prefs.remove(Keys.uniqueId)
            device.modelName?.let { prefs[Keys.modelName] = it } ?: prefs.remove(Keys.modelName)
            device.displayName?.let { prefs[Keys.displayName] = it } ?: prefs.remove(Keys.displayName)
        }
    }

    suspend fun updateDisplayName(name: String) {
        context.bravissimaDataStore.edit { prefs ->
            if (prefs[Keys.host] != null) prefs[Keys.displayName] = name
        }
    }

    suspend fun clearDevice() {
        context.bravissimaDataStore.edit { prefs ->
            prefs.remove(Keys.host)
            prefs.remove(Keys.uniqueId)
            prefs.remove(Keys.modelName)
            prefs.remove(Keys.displayName)
        }
    }

    suspend fun setNoticeAccepted(accepted: Boolean) {
        context.bravissimaDataStore.edit { prefs -> prefs[Keys.noticeAccepted] = accepted }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.bravissimaDataStore.edit { prefs -> prefs[Keys.dynamicColor] = enabled }
    }

    suspend fun setAutoDiscovery(enabled: Boolean) {
        context.bravissimaDataStore.edit { prefs -> prefs[Keys.autoDiscovery] = enabled }
    }
}
