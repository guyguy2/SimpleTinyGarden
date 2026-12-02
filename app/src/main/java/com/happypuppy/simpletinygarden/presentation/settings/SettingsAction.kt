package com.happypuppy.simpletinygarden.presentation.settings

import com.happypuppy.simpletinygarden.domain.model.ThemeMode

/**
 * User actions processed by [SettingsViewModel].
 */
sealed interface SettingsAction {
    data class OnThemeModeSelected(val themeMode: ThemeMode) : SettingsAction
    data class OnSoundEnabledChanged(val enabled: Boolean) : SettingsAction
    data class OnHapticsEnabledChanged(val enabled: Boolean) : SettingsAction
    data object OnResetGardenClick : SettingsAction
    data object OnDismissResetDialog : SettingsAction
    data object OnConfirmResetGarden : SettingsAction
    data object OnOpenAboutClick : SettingsAction
}
