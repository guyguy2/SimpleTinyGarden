package com.happypuppy.simpletinygarden.ui

/**
 * Pure-Kotlin sRGB palette tokens (0xRRGGBB) shared between [GameUiPalette] and JVM WCAG
 * contrast guard tests. Zero `android.*` or `com.badlogic.gdx.*` imports.
 */
object GardenPaletteTokens {
    const val BG_CANVAS: Int = 0x0B1020
    const val SURFACE_HUD: Int = 0x11182C
    const val SURFACE_HUD_ALPHA: Float = 0.94f
    const val SURFACE_CARD: Int = 0x11182C
    const val SURFACE_ELEVATED: Int = 0x18223D
    const val SURFACE_DISABLED: Int = 0x1E293B
    const val BORDER_SUBTLE: Int = 0x64748B

    const val TEXT_PRIMARY: Int = 0xF8FAFC
    const val TEXT_SECONDARY: Int = 0x94A3B8

    const val ACCENT_PRIMARY: Int = 0x34D399
    const val ACCENT_SKY: Int = 0x38BDF8
    const val ACCENT_WARN: Int = 0xF59E0B
    const val ACCENT_DANGER: Int = 0xFB7185
    const val ACCENT_SUCCESS: Int = 0x34D399
    const val WOOD_FRAME: Int = 0x5C3A21
    const val WOOD_HIGHLIGHT: Int = 0x8B5A2B

    const val MUTED_GREEN: Int = 0x143D30
    const val MUTED_GOLD: Int = 0x47330F
    const val WATER_BTN_BG: Int = 0x174D7A
    const val WATER_BTN_ALPHA: Float = 0.96f
    const val HARVEST_BTN_BG: Int = 0x145738
    const val HARVEST_BTN_ALPHA: Float = 0.96f
    const val UNAFFORDABLE_CARD_BG: Int = 0x141C33
    const val UNAFFORDABLE_CARD_ALPHA: Float = 0.92f
}

/**
 * Pure-Kotlin policy for the Settings Reduced Motion row when Android's
 * `ANIMATOR_DURATION_SCALE == 0` system lock is active.
 */
object ReducedMotionPolicy {
    fun isEffective(userPref: Boolean, systemLocked: Boolean): Boolean =
        userPref || systemLocked

    fun rowValueLabel(userPref: Boolean, systemLocked: Boolean): String = when {
        systemLocked -> "ON (SYS)"
        userPref -> "ON"
        else -> "OFF"
    }

    fun nextUserPrefOnTap(userPref: Boolean, systemLocked: Boolean): Boolean =
        if (systemLocked) userPref else !userPref
}
