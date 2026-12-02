package com.happypuppy.simpletinygarden.presentation.settings

/**
 * One-shot feedback and navigation events emitted by [SettingsViewModel].
 */
sealed interface SettingsEvent {
    data object GardenResetCompleted : SettingsEvent
    data object NavigateToAbout : SettingsEvent
}
