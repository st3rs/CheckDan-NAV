package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.MapEngineMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "checkdan_prefs")

data class UserNavPreferences(
    val darkModeEnabled: Boolean = true,
    val voiceGuidanceEnabled: Boolean = true,
    val alertRadiusMeters: Int = 1000,
    val offlineModeForced: Boolean = false,
    val showTrafficLayer: Boolean = true,
    val mapEngineMode: MapEngineMode = MapEngineMode.VECTOR_OFFLINE
)

class PreferencesManager(private val context: Context) {

    private object Keys {
        val DARK_MODE = booleanPreferencesKey("dark_mode_enabled")
        val VOICE_GUIDANCE = booleanPreferencesKey("voice_guidance_enabled")
        val ALERT_RADIUS = intPreferencesKey("alert_radius_meters")
        val OFFLINE_FORCED = booleanPreferencesKey("offline_mode_forced")
        val SHOW_TRAFFIC = booleanPreferencesKey("show_traffic_layer")
        val MAP_ENGINE = stringPreferencesKey("map_engine_mode")
    }

    val preferencesFlow: Flow<UserNavPreferences> = context.dataStore.data.map { prefs ->
        val rawEngine = prefs[Keys.MAP_ENGINE]
        val engine = MapEngineMode.entries.firstOrNull { it.name == rawEngine }
            ?: MapEngineMode.VECTOR_OFFLINE
        UserNavPreferences(
            darkModeEnabled = prefs[Keys.DARK_MODE] ?: true,
            voiceGuidanceEnabled = prefs[Keys.VOICE_GUIDANCE] ?: true,
            alertRadiusMeters = prefs[Keys.ALERT_RADIUS] ?: 1000,
            offlineModeForced = prefs[Keys.OFFLINE_FORCED] ?: false,
            showTrafficLayer = prefs[Keys.SHOW_TRAFFIC] ?: true,
            mapEngineMode = engine
        )
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setVoiceGuidance(enabled: Boolean) {
        context.dataStore.edit { it[Keys.VOICE_GUIDANCE] = enabled }
    }

    suspend fun setAlertRadius(meters: Int) {
        context.dataStore.edit { it[Keys.ALERT_RADIUS] = meters.coerceIn(200, 5000) }
    }

    suspend fun setOfflineModeForced(forced: Boolean) {
        context.dataStore.edit { it[Keys.OFFLINE_FORCED] = forced }
    }

    suspend fun setShowTrafficLayer(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_TRAFFIC] = show }
    }

    suspend fun setMapEngineMode(mode: MapEngineMode) {
        context.dataStore.edit { it[Keys.MAP_ENGINE] = mode.name }
    }
}
