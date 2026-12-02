package com.happypuppy.simpletinygarden.domain.model

/** User-selectable theme preference. */
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK;

    /** Resolves whether dark colors should be active given the system theme state. */
    fun isDark(systemDark: Boolean): Boolean = when (this) {
        SYSTEM -> systemDark
        LIGHT -> false
        DARK -> true
    }
}
