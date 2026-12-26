package com.happypuppy.simpletinygarden.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

/**
 * WCAG 2.1 AA contrast guard tests for [GardenPaletteTokens] (F9) and system-locked
 * Reduced Motion behavior in [ReducedMotionPolicy] (F8).
 */
class ThemeContrastTest {

    private fun linearize(channel8Bit: Int): Double {
        val c = channel8Bit / 255.0
        return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }

    private fun relativeLuminance(rgb: Int): Double {
        val r = linearize((rgb shr 16) and 0xFF)
        val g = linearize((rgb shr 8) and 0xFF)
        val b = linearize(rgb and 0xFF)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    private fun compositeOver(fgRgb: Int, alpha: Float, bgRgb: Int): Int {
        val a = alpha.coerceIn(0f, 1f).toDouble()
        val r = (((fgRgb shr 16) and 0xFF) * a + ((bgRgb shr 16) and 0xFF) * (1.0 - a)).toInt().coerceIn(0, 255)
        val g = (((fgRgb shr 8) and 0xFF) * a + ((bgRgb shr 8) and 0xFF) * (1.0 - a)).toInt().coerceIn(0, 255)
        val b = ((fgRgb and 0xFF) * a + (bgRgb and 0xFF) * (1.0 - a)).toInt().coerceIn(0, 255)
        return (r shl 16) or (g shl 8) or b
    }

    private fun contrastRatio(fgRgb: Int, bgRgb: Int): Double {
        val l1 = relativeLuminance(fgRgb)
        val l2 = relativeLuminance(bgRgb)
        val lighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    @Test
    fun allTextAndSurfacePairsMeetWcagAaNormalTextContrast() {
        val meadowGreenMid = 0x4A8C3F
        val harvestOverCanvas = compositeOver(
            GardenPaletteTokens.HARVEST_BTN_BG,
            GardenPaletteTokens.HARVEST_BTN_ALPHA,
            GardenPaletteTokens.BG_CANVAS,
        )
        val harvestOverMeadow = compositeOver(
            GardenPaletteTokens.HARVEST_BTN_BG,
            GardenPaletteTokens.HARVEST_BTN_ALPHA,
            meadowGreenMid,
        )
        val waterOverMeadow = compositeOver(
            GardenPaletteTokens.WATER_BTN_BG,
            GardenPaletteTokens.WATER_BTN_ALPHA,
            meadowGreenMid,
        )
        val hudOverMeadow = compositeOver(
            GardenPaletteTokens.SURFACE_HUD,
            GardenPaletteTokens.SURFACE_HUD_ALPHA,
            meadowGreenMid,
        )

        val pairs = listOf(
            "TEXT_PRIMARY on HARVEST_BTN_BG (canvas)" to (GardenPaletteTokens.TEXT_PRIMARY to harvestOverCanvas),
            "TEXT_PRIMARY on HARVEST_BTN_BG (meadow)" to (GardenPaletteTokens.TEXT_PRIMARY to harvestOverMeadow),
            "TEXT_PRIMARY on WATER_BTN_BG (meadow)" to (GardenPaletteTokens.TEXT_PRIMARY to waterOverMeadow),
            "TEXT_PRIMARY on SURFACE_HUD (meadow)" to (GardenPaletteTokens.TEXT_PRIMARY to hudOverMeadow),
            "TEXT_PRIMARY on SURFACE_CARD" to (GardenPaletteTokens.TEXT_PRIMARY to GardenPaletteTokens.SURFACE_CARD),
            "TEXT_PRIMARY on SURFACE_ELEVATED" to (GardenPaletteTokens.TEXT_PRIMARY to GardenPaletteTokens.SURFACE_ELEVATED),
            "TEXT_PRIMARY on MUTED_GREEN" to (GardenPaletteTokens.TEXT_PRIMARY to GardenPaletteTokens.MUTED_GREEN),
            "TEXT_SECONDARY on SURFACE_DISABLED" to (GardenPaletteTokens.TEXT_SECONDARY to GardenPaletteTokens.SURFACE_DISABLED),
            "TEXT_SECONDARY on SURFACE_CARD" to (GardenPaletteTokens.TEXT_SECONDARY to GardenPaletteTokens.SURFACE_CARD),
            "TEXT_SECONDARY on SURFACE_ELEVATED" to (GardenPaletteTokens.TEXT_SECONDARY to GardenPaletteTokens.SURFACE_ELEVATED),
            "TEXT_SECONDARY on UNAFFORDABLE_CARD_BG" to (GardenPaletteTokens.TEXT_SECONDARY to GardenPaletteTokens.UNAFFORDABLE_CARD_BG),
            "BG_CANVAS on ACCENT_PRIMARY" to (GardenPaletteTokens.BG_CANVAS to GardenPaletteTokens.ACCENT_PRIMARY),
            "BG_CANVAS on ACCENT_SKY" to (GardenPaletteTokens.BG_CANVAS to GardenPaletteTokens.ACCENT_SKY),
            "BG_CANVAS on ACCENT_WARN" to (GardenPaletteTokens.BG_CANVAS to GardenPaletteTokens.ACCENT_WARN),
            "BG_CANVAS on ACCENT_DANGER" to (GardenPaletteTokens.BG_CANVAS to GardenPaletteTokens.ACCENT_DANGER),
            "ACCENT_PRIMARY on SURFACE_CARD" to (GardenPaletteTokens.ACCENT_PRIMARY to GardenPaletteTokens.SURFACE_CARD),
            "ACCENT_PRIMARY on SURFACE_ELEVATED" to (GardenPaletteTokens.ACCENT_PRIMARY to GardenPaletteTokens.SURFACE_ELEVATED),
            "ACCENT_WARN on SURFACE_ELEVATED" to (GardenPaletteTokens.ACCENT_WARN to GardenPaletteTokens.SURFACE_ELEVATED),
            "ACCENT_WARN on MUTED_GOLD" to (GardenPaletteTokens.ACCENT_WARN to GardenPaletteTokens.MUTED_GOLD),
            "ACCENT_DANGER on SURFACE_ELEVATED" to (GardenPaletteTokens.ACCENT_DANGER to GardenPaletteTokens.SURFACE_ELEVATED),
            "ACCENT_DANGER on UNAFFORDABLE_CARD_BG" to (GardenPaletteTokens.ACCENT_DANGER to GardenPaletteTokens.UNAFFORDABLE_CARD_BG),
            "ACCENT_SUCCESS on MUTED_GREEN" to (GardenPaletteTokens.ACCENT_SUCCESS to GardenPaletteTokens.MUTED_GREEN),
        )

        for ((label, pair) in pairs) {
            val ratio = contrastRatio(pair.first, pair.second)
            assertTrue(
                "$label contrast ${"%.2f".format(ratio)}:1 must be >= 4.50:1 (WCAG AA)",
                ratio >= 4.5,
            )
        }
    }

    @Test
    fun interactiveBordersAndProgressTracksMeetWcagNonTextContrast() {
        val surfaces = listOf(
            "SURFACE_ELEVATED" to GardenPaletteTokens.SURFACE_ELEVATED,
            "SURFACE_CARD" to GardenPaletteTokens.SURFACE_CARD,
            "SURFACE_HUD" to GardenPaletteTokens.SURFACE_HUD,
            "SURFACE_DISABLED" to GardenPaletteTokens.SURFACE_DISABLED,
            "BG_CANVAS" to GardenPaletteTokens.BG_CANVAS,
        )
        for ((name, bg) in surfaces) {
            val ratio = contrastRatio(GardenPaletteTokens.BORDER_SUBTLE, bg)
            assertTrue(
                "BORDER_SUBTLE on $name contrast ${"%.2f".format(ratio)}:1 must be >= 3.00:1 (WCAG 1.4.11)",
                ratio >= 3.0,
            )
        }
    }

    @Test
    fun reducedMotionPolicyShowsSystemLockAndBlocksHiddenPrefMutation() {
        // When Android ANIMATOR_DURATION_SCALE == 0, row shows ON (SYS) and tap does not flip userPref
        assertTrue(ReducedMotionPolicy.isEffective(userPref = false, systemLocked = true))
        assertEquals("ON (SYS)", ReducedMotionPolicy.rowValueLabel(userPref = false, systemLocked = true))
        assertEquals("ON (SYS)", ReducedMotionPolicy.rowValueLabel(userPref = true, systemLocked = true))
        assertFalse(ReducedMotionPolicy.nextUserPrefOnTap(userPref = false, systemLocked = true))
        assertTrue(ReducedMotionPolicy.nextUserPrefOnTap(userPref = true, systemLocked = true))

        // When system lock is off, row shows ON/OFF and toggles normally
        assertFalse(ReducedMotionPolicy.isEffective(userPref = false, systemLocked = false))
        assertTrue(ReducedMotionPolicy.isEffective(userPref = true, systemLocked = false))
        assertEquals("OFF", ReducedMotionPolicy.rowValueLabel(userPref = false, systemLocked = false))
        assertEquals("ON", ReducedMotionPolicy.rowValueLabel(userPref = true, systemLocked = false))
        assertTrue(ReducedMotionPolicy.nextUserPrefOnTap(userPref = false, systemLocked = false))
        assertFalse(ReducedMotionPolicy.nextUserPrefOnTap(userPref = true, systemLocked = false))
    }
}
