package com.happypuppy.simpletinygarden.domain.model

/**
 * Snapshot of user-configurable app preferences persisted locally.
 */
data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
)
