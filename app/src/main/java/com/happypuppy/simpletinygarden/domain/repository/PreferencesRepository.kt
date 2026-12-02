package com.happypuppy.simpletinygarden.domain.repository

import com.happypuppy.simpletinygarden.domain.model.ThemeMode
import com.happypuppy.simpletinygarden.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow

/**
 * Contract for reading and persisting offline user preferences.
 */
interface PreferencesRepository {
    val userPreferences: Flow<UserPreferences>
    val themeMode: Flow<ThemeMode>
    val soundEnabled: Flow<Boolean>
    val hapticsEnabled: Flow<Boolean>

    suspend fun setThemeMode(themeMode: ThemeMode)
    suspend fun setSoundEnabled(enabled: Boolean)
    suspend fun setHapticsEnabled(enabled: Boolean)
}
