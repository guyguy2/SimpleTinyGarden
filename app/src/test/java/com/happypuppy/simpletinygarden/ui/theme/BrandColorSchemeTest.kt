package com.happypuppy.simpletinygarden.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import com.happypuppy.simpletinygarden.domain.model.ThemeMode
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Verifies WCAG 2.1 AA contrast ratios across light and dark brand color schemes
 * and validates [ThemeMode.isDark] resolution.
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
            "onSurface on surfaceContainer" to (scheme.onSurface to scheme.surfaceContainer),
            "onSurfaceVariant on surfaceContainer" to (scheme.onSurfaceVariant to scheme.surfaceContainer),
            "onSurface on surfaceContainerHigh" to (scheme.onSurface to scheme.surfaceContainerHigh),
            "onSurfaceVariant on surfaceContainerHigh" to (scheme.onSurfaceVariant to scheme.surfaceContainerHigh),
            "onSurface on surfaceContainerHighest" to (scheme.onSurface to scheme.surfaceContainerHighest),
            "onSurfaceVariant on surfaceContainerHighest" to (scheme.onSurfaceVariant to scheme.surfaceContainerHighest),
            "inverseOnSurface on inverseSurface" to (scheme.inverseOnSurface to scheme.inverseSurface),
            "onError on error" to (scheme.onError to scheme.error),
            "onErrorContainer on errorContainer" to (scheme.onErrorContainer to scheme.errorContainer),
            "primary on surface" to (scheme.primary to scheme.surface),
            "primary on surfaceContainer" to (scheme.primary to scheme.surfaceContainer),
        )

        textPairs.forEach { (pairName, colors) ->
            val ratio = contrastRatio(colors.first, colors.second)
            assertTrue(
                "$label scheme $pairName contrast $ratio < 4.5:1",
                ratio >= 4.5,
            )
        }

        val outlineRatio = contrastRatio(scheme.outline, scheme.surface)
        assertTrue(
            "$label scheme outline on surface contrast $outlineRatio < 3.0:1",
            outlineRatio >= 3.0,
        )
    }

    private fun contrastRatio(fg: Color, bg: Color): Double {
        val l1 = relativeLuminance(fg)
        val l2 = relativeLuminance(bg)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    private fun relativeLuminance(color: Color): Double {
        fun linearize(channel: Float): Double {
            val c = channel.toDouble()
            return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * linearize(color.red) +
            0.7152 * linearize(color.green) +
            0.0722 * linearize(color.blue)
    }
}
