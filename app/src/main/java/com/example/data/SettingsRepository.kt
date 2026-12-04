package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import com.example.model.AppSettings
import com.example.model.OrientationPref
import com.example.model.RenderQuality
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.mtVistDataStore: DataStore<Preferences> by preferencesDataStore(name = "mt_vist_ar_prefs")

class SettingsRepository(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val ORIENTATION = stringPreferencesKey("orientation")
        val SOUND = booleanPreferencesKey("sound_enabled")
        val VIBRATION = booleanPreferencesKey("vibration_enabled")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val IPD_METERS = floatPreferencesKey("ipd_meters")
        val QUALITY = stringPreferencesKey("render_quality")
        val FAVORITES = stringSetPreferencesKey("favorite_ids")
    }

    val settingsFlow: Flow<AppSettings> = context.mtVistDataStore.data.map { prefs ->
        val langCode = prefs[Keys.LANGUAGE] ?: AppLanguage.AR.code
        val orientKey = prefs[Keys.ORIENTATION] ?: OrientationPref.AUTO.key
        val qualityKey = prefs[Keys.QUALITY] ?: RenderQuality.HIGH.key
        AppSettings(
            language = AppLanguage.entries.firstOrNull { it.code == langCode } ?: AppLanguage.AR,
            orientation = OrientationPref.entries.firstOrNull { it.key == orientKey } ?: OrientationPref.AUTO,
            soundEnabled = prefs[Keys.SOUND] ?: true,
            vibrationEnabled = prefs[Keys.VIBRATION] ?: true,
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            ipdMeters = prefs[Keys.IPD_METERS] ?: 0.064f,
            quality = RenderQuality.entries.firstOrNull { it.key == qualityKey } ?: RenderQuality.HIGH,
            favoriteIds = prefs[Keys.FAVORITES] ?: setOf("panda", "trex", "earth")
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.mtVistDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setOrientation(orientation: OrientationPref) {
        context.mtVistDataStore.edit { it[Keys.ORIENTATION] = orientation.key }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.mtVistDataStore.edit { it[Keys.SOUND] = enabled }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        context.mtVistDataStore.edit { it[Keys.VIBRATION] = enabled }
    }

    suspend fun setDarkTheme(dark: Boolean) {
        context.mtVistDataStore.edit { it[Keys.DARK_THEME] = dark }
    }

    suspend fun setIpdMeters(ipd: Float) {
        context.mtVistDataStore.edit { it[Keys.IPD_METERS] = ipd.coerceIn(0.052f, 0.076f) }
    }

    suspend fun setQuality(quality: RenderQuality) {
        context.mtVistDataStore.edit { it[Keys.QUALITY] = quality.key }
    }

    suspend fun toggleFavorite(entityId: String) {
        context.mtVistDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITES]?.toMutableSet() ?: mutableSetOf("panda", "trex", "earth")
            if (!current.add(entityId)) {
                current.remove(entityId)
            }
            prefs[Keys.FAVORITES] = current
        }
    }

    suspend fun resetToDefaults() {
        context.mtVistDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = AppLanguage.AR.code
            prefs[Keys.ORIENTATION] = OrientationPref.AUTO.key
            prefs[Keys.SOUND] = true
            prefs[Keys.VIBRATION] = true
            prefs[Keys.DARK_THEME] = true
            prefs[Keys.IPD_METERS] = 0.064f
            prefs[Keys.QUALITY] = RenderQuality.HIGH.key
            prefs[Keys.FAVORITES] = setOf("panda", "trex", "earth")
        }
    }
}
