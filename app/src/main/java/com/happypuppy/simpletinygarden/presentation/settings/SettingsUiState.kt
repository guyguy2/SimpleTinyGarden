package com.happypuppy.simpletinygarden.presentation.settings

import androidx.compose.runtime.Immutable
import com.happypuppy.simpletinygarden.domain.model.ThemeMode

/**
 * Immutable UI state rendered by [SettingsScreen].
 */
@Immutable
data class SettingsUiState(
    val isLoaded: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val showResetConfirmation: Boolean = false,
    val isResetting: Boolean = false,
)
