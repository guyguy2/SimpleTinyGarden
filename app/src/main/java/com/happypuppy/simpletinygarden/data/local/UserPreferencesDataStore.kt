package com.happypuppy.simpletinygarden.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.happypuppy.simpletinygarden.domain.model.ThemeMode
import com.happypuppy.simpletinygarden.domain.model.UserPreferences
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

const val USER_PREFERENCES_DATASTORE_NAME: String = "tiny_garden_preferences"

val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = USER_PREFERENCES_DATASTORE_NAME,
)

/**
 * Preferences DataStore wrapper managing theme, sound, and haptics settings offline.
 */
class UserPreferencesDataStore(
    private val dataStore: DataStore<Preferences>,
) {
    private val safeData: Flow<Preferences> = dataStore.data
        .catch { error ->
            if (error is IOException) {
                emit(emptyPreferences())
            } else {
                throw error
            }
        }

    val userPreferences: Flow<UserPreferences> = safeData
        .map { prefs ->
            UserPreferences(
                themeMode = parseThemeMode(prefs[THEME_MODE_KEY]),
                soundEnabled = prefs[SOUND_ENABLED_KEY] ?: DEFAULT_SOUND_ENABLED,
                hapticsEnabled = prefs[HAPTICS_ENABLED_KEY] ?: DEFAULT_HAPTICS_ENABLED,
            )
        }
        .distinctUntilChanged()

    val themeMode: Flow<ThemeMode> = safeData
        .map { prefs -> parseThemeMode(prefs[THEME_MODE_KEY]) }
        .distinctUntilChanged()

    val soundEnabled: Flow<Boolean> = safeData
        .map { prefs -> prefs[SOUND_ENABLED_KEY] ?: DEFAULT_SOUND_ENABLED }
        .distinctUntilChanged()

    val hapticsEnabled: Flow<Boolean> = safeData
        .map { prefs -> prefs[HAPTICS_ENABLED_KEY] ?: DEFAULT_HAPTICS_ENABLED }
        .distinctUntilChanged()

    suspend fun setThemeMode(themeMode: ThemeMode) {
        dataStore.edit { prefs ->
            prefs[THEME_MODE_KEY] = themeMode.name
        }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[SOUND_ENABLED_KEY] = enabled
        }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[HAPTICS_ENABLED_KEY] = enabled
        }
    }

    private fun parseThemeMode(rawValue: String?): ThemeMode =
        ThemeMode.entries.firstOrNull { it.name == rawValue } ?: ThemeMode.SYSTEM

    companion object {
        val THEME_MODE_KEY: Preferences.Key<String> = stringPreferencesKey("theme_mode")
        val SOUND_ENABLED_KEY: Preferences.Key<Boolean> = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED_KEY: Preferences.Key<Boolean> = booleanPreferencesKey("haptics_enabled")

        const val DEFAULT_SOUND_ENABLED: Boolean = true
        const val DEFAULT_HAPTICS_ENABLED: Boolean = true
    }
}
