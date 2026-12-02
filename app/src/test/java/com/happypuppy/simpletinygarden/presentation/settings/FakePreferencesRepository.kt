package com.happypuppy.simpletinygarden.presentation.settings

import com.happypuppy.simpletinygarden.domain.model.ThemeMode
import com.happypuppy.simpletinygarden.domain.model.UserPreferences
import com.happypuppy.simpletinygarden.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * In-memory [PreferencesRepository] fake for [SettingsViewModel] unit tests.
 */
class FakePreferencesRepository(
    initialPreferences: UserPreferences = UserPreferences(),
) : PreferencesRepository {

    private val prefsFlow = MutableStateFlow(initialPreferences)

    override val userPreferences: Flow<UserPreferences> = prefsFlow.asStateFlow()
    override val themeMode: Flow<ThemeMode> = prefsFlow.map { it.themeMode }
    override val soundEnabled: Flow<Boolean> = prefsFlow.map { it.soundEnabled }
    override val hapticsEnabled: Flow<Boolean> = prefsFlow.map { it.hapticsEnabled }

    override suspend fun setThemeMode(themeMode: ThemeMode) {
        prefsFlow.update { it.copy(themeMode = themeMode) }
    }

    override suspend fun setSoundEnabled(enabled: Boolean) {
        prefsFlow.update { it.copy(soundEnabled = enabled) }
    }

    override suspend fun setHapticsEnabled(enabled: Boolean) {
        prefsFlow.update { it.copy(hapticsEnabled = enabled) }
    }

    fun current(): UserPreferences = prefsFlow.value
}
