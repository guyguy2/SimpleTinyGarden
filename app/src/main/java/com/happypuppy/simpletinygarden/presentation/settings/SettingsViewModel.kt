package com.happypuppy.simpletinygarden.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.happypuppy.simpletinygarden.domain.model.ThemeMode
import com.happypuppy.simpletinygarden.domain.model.UserPreferences
import com.happypuppy.simpletinygarden.domain.repository.GardenRepository
import com.happypuppy.simpletinygarden.domain.repository.PreferencesRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel managing appearance, audio/haptic preferences, and confirmed garden reset.
 */
class SettingsViewModel(
    private val preferencesRepository: PreferencesRepository,
    private val gardenRepository: GardenRepository,
) : ViewModel() {

    private val persistedPrefs = MutableStateFlow<UserPreferences?>(null)
    private val showResetConfirmation = MutableStateFlow(false)
    private val isResetting = MutableStateFlow(false)

    private val _events = Channel<SettingsEvent>(Channel.BUFFERED)
    val events: Flow<SettingsEvent> = _events.receiveAsFlow()

    val uiState: StateFlow<SettingsUiState> = combine(
        persistedPrefs,
        showResetConfirmation,
        isResetting,
    ) { prefs, showDialog, resetting ->
        val activePrefs = prefs ?: UserPreferences()
        SettingsUiState(
            isLoaded = prefs != null,
            themeMode = activePrefs.themeMode,
            soundEnabled = activePrefs.soundEnabled,
            hapticsEnabled = activePrefs.hapticsEnabled,
            showResetConfirmation = showDialog,
            isResetting = resetting,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = SettingsUiState(isLoaded = false),
    )

    init {
        viewModelScope.launch {
            preferencesRepository.userPreferences.collect { prefs ->
                persistedPrefs.value = prefs
            }
        }
    }

    /** Processes user interactions on the Settings screen. */
    fun onAction(action: SettingsAction) {
        when (action) {
            is SettingsAction.OnThemeModeSelected -> setThemeMode(action.themeMode)
            is SettingsAction.OnSoundEnabledChanged -> setSoundEnabled(action.enabled)
            is SettingsAction.OnHapticsEnabledChanged -> setHapticsEnabled(action.enabled)
            SettingsAction.OnResetGardenClick -> {
                showResetConfirmation.value = true
            }
            SettingsAction.OnDismissResetDialog -> {
                if (!isResetting.value) {
                    showResetConfirmation.value = false
                }
            }
            SettingsAction.OnConfirmResetGarden -> confirmResetGarden()
            SettingsAction.OnOpenAboutClick -> {
                viewModelScope.launch {
                    _events.send(SettingsEvent.NavigateToAbout)
                }
            }
        }
    }

    private fun setThemeMode(themeMode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(themeMode)
        }
    }

    private fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setSoundEnabled(enabled)
        }
    }

    private fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setHapticsEnabled(enabled)
        }
    }

    private fun confirmResetGarden() {
        if (isResetting.value) return
        isResetting.value = true
        viewModelScope.launch {
            try {
                gardenRepository.resetGarden()
                showResetConfirmation.value = false
                _events.send(SettingsEvent.GardenResetCompleted)
            } finally {
                isResetting.value = false
            }
        }
    }
}
