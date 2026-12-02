package com.happypuppy.simpletinygarden.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.happypuppy.simpletinygarden.domain.model.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.max
import kotlin.math.min

/**
 * Verifies WCAG 2.1 AA contrast ratios across light and dark brand color schemes,
 * dark-mode surface container luminance progression, splash window background parity,
 * and [ThemeMode.isDark] resolution.
 */
class BrandColorSchemeTest {

    @Test
    fun lightColorScheme_meetsWcagAaContrast() {
        assertSchemeContrast(TinyGardenLightColorScheme, "Light")
    }

    @Test
    fun darkColorScheme_meetsWcagAaContrast() {
        assertSchemeContrast(TinyGardenDarkColorScheme, "Dark")
    }

    @Test
    fun darkSurfaceContainers_stepUpMonotonicallyInLuminance() {
        val ladder = listOf(
            TinyGardenDarkColorScheme.surfaceContainerLowest,
            TinyGardenDarkColorScheme.surfaceContainerLow,
            TinyGardenDarkColorScheme.surfaceContainer,
            TinyGardenDarkColorScheme.surfaceContainerHigh,
            TinyGardenDarkColorScheme.surfaceContainerHighest,
        ).map { it.luminance() }
        assertTrue(
            "Dark surface containers should brighten upward: $ladder",
            ladder.zipWithNext().all { (a, b) -> b >= a },
        )
    }

    @Test
    fun splashWindowBackgroundColors_matchThemeBackgrounds() {
        val lightHex = readWindowBackgroundHex("src/main/res/values/colors.xml")
        val darkHex = readWindowBackgroundHex("src/main/res/values-night/colors.xml")

        assertEquals(
            "Light window_background must match TinyGardenLightColorScheme.background",
            TinyGardenLightColorScheme.background,
            parseHexColor(lightHex),
        )
        assertEquals(
            "Dark window_background must match TinyGardenDarkColorScheme.background",
            TinyGardenDarkColorScheme.background,
            parseHexColor(darkHex),
        )
    }

    @Test
    fun themeMode_resolvesDarkFlagCorrectly() {
        assertFalse(ThemeMode.SYSTEM.isDark(systemDark = false))
        assertTrue(ThemeMode.SYSTEM.isDark(systemDark = true))
        assertFalse(ThemeMode.LIGHT.isDark(systemDark = false))
        assertFalse(ThemeMode.LIGHT.isDark(systemDark = true))
        assertTrue(ThemeMode.DARK.isDark(systemDark = false))
        assertTrue(ThemeMode.DARK.isDark(systemDark = true))
    }

    private fun assertSchemeContrast(scheme: ColorScheme, label: String) {
        val textPairs = listOf(
            "onPrimary on primary" to (scheme.onPrimary to scheme.primary),
            "onPrimaryContainer on primaryContainer" to (scheme.onPrimaryContainer to scheme.primaryContainer),
            "onSecondary on secondary" to (scheme.onSecondary to scheme.secondary),
            "onSecondaryContainer on secondaryContainer" to (scheme.onSecondaryContainer to scheme.secondaryContainer),
            "onTertiary on tertiary" to (scheme.onTertiary to scheme.tertiary),
            "onTertiaryContainer on tertiaryContainer" to (scheme.onTertiaryContainer to scheme.tertiaryContainer),
            "onBackground on background" to (scheme.onBackground to scheme.background),
            "onSurface on surface" to (scheme.onSurface to scheme.surface),
            "onSurfaceVariant on surfaceVariant" to (scheme.onSurfaceVariant to scheme.surfaceVariant),
            "onSurfaceVariant on surface" to (scheme.onSurfaceVariant to scheme.surface),
            "onSurface on surfaceContainerLowest" to (scheme.onSurface to scheme.surfaceContainerLowest),
            "onSurface on surfaceContainerLow" to (scheme.onSurface to scheme.surfaceContainerLow),
            "onSurfaceVariant on surfaceContainerLow" to (scheme.onSurfaceVariant to scheme.surfaceContainerLow),
            "onSurface on surfaceContainer" to (scheme.onSurface to scheme.surfaceContainer),
            "onSurfaceVariant on surfaceContainer" to (scheme.onSurfaceVariant to scheme.surfaceContainer),
            "onSurface on surfaceContainerHigh" to (scheme.onSurface to scheme.surfaceContainerHigh),
            "onSurfaceVariant on surfaceContainerHigh" to (scheme.onSurfaceVariant to scheme.surfaceContainerHigh),
            "onSurface on surfaceContainerHighest" to (scheme.onSurface to scheme.surfaceContainerHighest),
            "onSurfaceVariant on surfaceContainerHighest" to (scheme.onSurfaceVariant to scheme.surfaceContainerHighest),
            "inverseOnSurface on inverseSurface" to (scheme.inverseOnSurface to scheme.inverseSurface),
            "onError on error" to (scheme.onError to scheme.error),
            "onErrorContainer on errorContainer" to (scheme.onErrorContainer to scheme.errorContainer),
            "error on surface" to (scheme.error to scheme.surface),
            "error on surfaceContainerLow" to (scheme.error to scheme.surfaceContainerLow),
            "primary on surface" to (scheme.primary to scheme.surface),
            "primary on surfaceContainerLow" to (scheme.primary to scheme.surfaceContainerLow),
            "primary on surfaceContainer" to (scheme.primary to scheme.surfaceContainer),
        )

        textPairs.forEach { (pairName, colors) ->
            val ratio = contrastRatio(colors.first, colors.second)
            assertTrue(
                "$label scheme $pairName contrast %.2f:1 < 4.5:1".format(ratio),
                ratio >= 4.5,
            )
        }

        val uiPairs = listOf(
            "outline on surface" to (scheme.outline to scheme.surface),
            "outline on surfaceContainerLow" to (scheme.outline to scheme.surfaceContainerLow),
            "outline on surfaceContainer" to (scheme.outline to scheme.surfaceContainer),
        )

        uiPairs.forEach { (pairName, colors) ->
            val ratio = contrastRatio(colors.first, colors.second)
            assertTrue(
                "$label scheme $pairName contrast %.2f:1 < 3.0:1".format(ratio),
                ratio >= 3.0,
            )
        }
    }

    private fun contrastRatio(fg: Color, bg: Color): Double {
        val effectiveFg = fg.compositeOver(bg)
        val l1 = effectiveFg.luminance().toDouble() + 0.05
        val l2 = bg.luminance().toDouble() + 0.05
        return max(l1, l2) / min(l1, l2)
    }

    private fun readWindowBackgroundHex(relativePath: String): String {
        val file = File(relativePath)
        assertTrue("Expected resource file at ${file.absolutePath}", file.isFile)
        val match = Regex("""<color\s+name="window_background">\s*(#[0-9A-Fa-f]{6,8})\s*</color>""")
            .find(file.readText())
        assertNotNull("Missing window_background color in $relativePath", match)
        return match!!.groupValues[1]
    }

    private fun parseHexColor(hex: String): Color {
        val digits = hex.removePrefix("#")
        val argb = when (digits.length) {
            6 -> 0xFF000000L or digits.toLong(16)
            8 -> digits.toLong(16)
            else -> error("Unsupported hex color: $hex")
        }
        return Color(argb)
    }
}
