package com.happypuppy.simpletinygarden.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Fast JVM unit guards enforcing the HappyPuppyApps Typography Standard:
 * - Complete 15/15 M3 slot coverage with bundled InterFontFamily (no silent FontFamily.Default fallback)
 * - Unspecified colors so M3 LocalContentColor works across surfaces and focus states
 * - Safe line-height ratios under Compose's default includeFontPadding = false
 * - Dark-mode readable weights (>= 400) on body and label slots
 * - Tabular and disambiguated OpenType helpers
 */
class TypographyGuardTest {

    private val expectedDisplayFontFamily: FontFamily = InterFontFamily
    private val expectedBodyFontFamily: FontFamily = InterFontFamily

    private val displaySlots: List<Pair<String, TextStyle>> = listOf(
        "displayLarge" to AppTypography.displayLarge,
        "displayMedium" to AppTypography.displayMedium,
        "displaySmall" to AppTypography.displaySmall,
        "headlineLarge" to AppTypography.headlineLarge,
        "headlineMedium" to AppTypography.headlineMedium,
        "headlineSmall" to AppTypography.headlineSmall,
        "titleLarge" to AppTypography.titleLarge,
    )

    private val bodyAndLabelSlots: List<Pair<String, TextStyle>> = listOf(
        "titleMedium" to AppTypography.titleMedium,
        "titleSmall" to AppTypography.titleSmall,
        "bodyLarge" to AppTypography.bodyLarge,
        "bodyMedium" to AppTypography.bodyMedium,
        "bodySmall" to AppTypography.bodySmall,
        "labelLarge" to AppTypography.labelLarge,
        "labelMedium" to AppTypography.labelMedium,
        "labelSmall" to AppTypography.labelSmall,
    )

    @Test
    fun all15Slots_useExpectedBundledFontFamilies() {
        displaySlots.forEach { (name, style) ->
            assertEquals("$name should use expected display FontFamily", expectedDisplayFontFamily, style.fontFamily)
            assertNotEquals("$name must not fall back to FontFamily.Default", FontFamily.Default, style.fontFamily)
        }
        bodyAndLabelSlots.forEach { (name, style) ->
            assertEquals("$name should use expected body FontFamily", expectedBodyFontFamily, style.fontFamily)
            assertNotEquals("$name must not fall back to FontFamily.Default", FontFamily.Default, style.fontFamily)
        }
    }

    @Test
    fun all15Slots_doNotHardcodeColor() {
        (displaySlots + bodyAndLabelSlots).forEach { (name, style) ->
            assertEquals(
                "$name must leave color as Color.Unspecified so LocalContentColor works",
                Color.Unspecified,
                style.color,
            )
        }
    }

    @Test
    fun all15Slots_defineSafeLineHeightAndDarkModeReadableWeights() {
        displaySlots.forEach { (name, style) ->
            assertTrue("$name must define explicit sp lineHeight", style.lineHeight.isSp)
            assertTrue(
                "$name lineHeight (${style.lineHeight}) should be >= 1.12x fontSize (${style.fontSize})",
                style.lineHeight.value >= style.fontSize.value * 1.12f,
            )
        }
        bodyAndLabelSlots.forEach { (name, style) ->
            assertTrue("$name must define explicit sp lineHeight", style.lineHeight.isSp)
            assertTrue(
                "$name lineHeight (${style.lineHeight}) should be >= 1.20x fontSize (${style.fontSize})",
                style.lineHeight.value >= style.fontSize.value * 1.20f,
            )
            val weight = style.fontWeight?.weight ?: FontWeight.Normal.weight
            assertTrue(
                "$name weight ($weight) must be >= 400 to prevent dark-mode optical halation",
                weight >= 400,
            )
        }
    }

    @Test
    fun numericHelpers_applyExpectedOpenTypeFeatures() {
        assertEquals("tnum", AppTypography.displayLarge.tabular().fontFeatureSettings)
        assertEquals("tnum, cv05, zero", AppTypography.titleMedium.disambiguated().fontFeatureSettings)
    }
}
