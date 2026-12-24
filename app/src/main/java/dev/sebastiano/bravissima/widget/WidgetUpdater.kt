package dev.sebastiano.bravissima.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.appwidget.AppWidgetId
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Glance only recomposes observed state. Cache contents live in SharedPreferences so a cold
 * process renders immediately; bumping a small per-widget revision in Glance state makes an
 * open session recompose and re-read that cache instead of waiting for the session to expire.
 */
object WidgetUpdater {
    internal val RevisionKey = intPreferencesKey("surface_revision")
    private val mutex = Mutex()

    suspend fun refreshOne(context: Context, glanceId: GlanceId) = mutex.withLock {
        runCatching {
            updateAppWidgetState(context, glanceId) { prefs ->
                prefs[RevisionKey] = (prefs[RevisionKey] ?: 0) + 1
            }
        }
        runCatching { SoundbarWidget().update(context, glanceId) }
    }

    suspend fun refreshAll(context: Context) = mutex.withLock {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, SoundbarWidgetReceiver::class.java))
        ids.forEach { id ->
            runCatching {
                updateAppWidgetState(context, AppWidgetId(id)) { prefs ->
                    prefs[RevisionKey] = (prefs[RevisionKey] ?: 0) + 1
                }
            }
        }
        runCatching { SoundbarWidget().updateAll(context) }
    }
}
