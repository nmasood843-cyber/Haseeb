package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "dark_secret_settings")

data class GameSettings(
    val lookSensitivity: Float = 1.0f,
    val masterVolume: Float = 0.85f,
    val musicVolume: Float = 0.75f,
    val sfxVolume: Float = 0.90f,
    val brightness: Float = 0.55f,
    val invertY: Boolean = false,
    val hapticsEnabled: Boolean = true
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val LOOK_SENSITIVITY = floatPreferencesKey("look_sensitivity")
        val MASTER_VOLUME = floatPreferencesKey("master_volume")
        val MUSIC_VOLUME = floatPreferencesKey("music_volume")
        val SFX_VOLUME = floatPreferencesKey("sfx_volume")
        val BRIGHTNESS = floatPreferencesKey("brightness")
        val INVERT_Y = booleanPreferencesKey("invert_y")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
    }

    val settingsFlow: Flow<GameSettings> = context.settingsDataStore.data.map { prefs ->
        GameSettings(
            lookSensitivity = prefs[Keys.LOOK_SENSITIVITY] ?: 1.0f,
            masterVolume = prefs[Keys.MASTER_VOLUME] ?: 0.85f,
            musicVolume = prefs[Keys.MUSIC_VOLUME] ?: 0.75f,
            sfxVolume = prefs[Keys.SFX_VOLUME] ?: 0.90f,
            brightness = prefs[Keys.BRIGHTNESS] ?: 0.55f,
            invertY = prefs[Keys.INVERT_Y] ?: false,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true
        )
    }

    suspend fun updateSettings(transform: (GameSettings) -> GameSettings) {
        context.settingsDataStore.edit { prefs ->
            val current = GameSettings(
                lookSensitivity = prefs[Keys.LOOK_SENSITIVITY] ?: 1.0f,
                masterVolume = prefs[Keys.MASTER_VOLUME] ?: 0.85f,
                musicVolume = prefs[Keys.MUSIC_VOLUME] ?: 0.75f,
                sfxVolume = prefs[Keys.SFX_VOLUME] ?: 0.90f,
                brightness = prefs[Keys.BRIGHTNESS] ?: 0.55f,
                invertY = prefs[Keys.INVERT_Y] ?: false,
                hapticsEnabled = prefs[Keys.HAPTICS] ?: true
            )
            val next = transform(current)
            prefs[Keys.LOOK_SENSITIVITY] = next.lookSensitivity.coerceIn(0.3f, 2.5f)
            prefs[Keys.MASTER_VOLUME] = next.masterVolume.coerceIn(0f, 1f)
            prefs[Keys.MUSIC_VOLUME] = next.musicVolume.coerceIn(0f, 1f)
            prefs[Keys.SFX_VOLUME] = next.sfxVolume.coerceIn(0f, 1f)
            prefs[Keys.BRIGHTNESS] = next.brightness.coerceIn(0.15f, 1.0f)
            prefs[Keys.INVERT_Y] = next.invertY
            prefs[Keys.HAPTICS] = next.hapticsEnabled
        }
    }
}
