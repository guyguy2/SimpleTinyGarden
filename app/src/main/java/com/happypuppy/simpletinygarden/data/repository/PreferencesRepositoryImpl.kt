package com.happypuppy.simpletinygarden.data.repository

import com.happypuppy.simpletinygarden.data.local.UserPreferencesDataStore
import com.happypuppy.simpletinygarden.domain.model.ThemeMode
import com.happypuppy.simpletinygarden.domain.model.UserPreferences
import com.happypuppy.simpletinygarden.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow

/**
 * DataStore-backed implementation of [PreferencesRepository].
 */
class PreferencesRepositoryImpl(
    private val preferencesDataStore: UserPreferencesDataStore,
) : PreferencesRepository {

    override val userPreferences: Flow<UserPreferences> = preferencesDataStore.userPreferences

    override val themeMode: Flow<ThemeMode> = preferencesDataStore.themeMode

    override val soundEnabled: Flow<Boolean> = preferencesDataStore.soundEnabled

    override val hapticsEnabled: Flow<Boolean> = preferencesDataStore.hapticsEnabled

    override suspend fun setThemeMode(themeMode: ThemeMode) {
        preferencesDataStore.setThemeMode(themeMode)
    }

    override suspend fun setSoundEnabled(enabled: Boolean) {
        preferencesDataStore.setSoundEnabled(enabled)
    }

    override suspend fun setHapticsEnabled(enabled: Boolean) {
        preferencesDataStore.setHapticsEnabled(enabled)
    }
}
