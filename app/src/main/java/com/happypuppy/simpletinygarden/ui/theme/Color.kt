package com.happypuppy.simpletinygarden.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Cozy miniature garden brand palette
val LeafGreen = Color(0xFF65A30D)
val ForestGreen = Color(0xFF3F6212)
val GardenCream = Color(0xFFFFF8E7)
val SoilBrown = Color(0xFFA16207)
val SkyBlue = Color(0xFFBAE6FD)
val SoftPink = Color(0xFFF9A8D4)
val SunshineYellow = Color(0xFFFDE047)

/** Explicit WCAG-AA light color scheme built around Forest Green, Cream, Soil, and Blossom tones. */
internal val TinyGardenLightColorScheme = lightColorScheme(
    primary = ForestGreen,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE6F4C8),
    onPrimaryContainer = Color(0xFF1E3306),
    inversePrimary = Color(0xFFA8DC54),
    secondary = Color(0xFF7D4C05),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF9E7C4),
    onSecondaryContainer = Color(0xFF341F00),
    tertiary = Color(0xFF9B3468),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFDE2EF),
    onTertiaryContainer = Color(0xFF3E0A25),
    background = GardenCream,
    onBackground = Color(0xFF231F16),
    surface = GardenCream,
    onSurface = Color(0xFF231F16),
    surfaceVariant = Color(0xFFEFE5CC),
    onSurfaceVariant = Color(0xFF524A38),
    surfaceTint = ForestGreen,
    inverseSurface = Color(0xFF363024),
    inverseOnSurface = Color(0xFFFAF2DE),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFF786E58),
    outlineVariant = Color(0xFFD6CBB0),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFBF0),
    surfaceDim = Color(0xFFE8DEC4),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFCF4DF),
    surfaceContainer = Color(0xFFF6EDD5),
    surfaceContainerHigh = Color(0xFFEFE5CA),
    surfaceContainerHighest = Color(0xFFE8DEC0),
)

/** Explicit WCAG-AA dark color scheme with night-garden charcoal-green surfaces and crisp contrast. */
internal val TinyGardenDarkColorScheme = darkColorScheme(
    primary = Color(0xFFA8DC54),
    onPrimary = Color(0xFF1D3304),
    primaryContainer = Color(0xFF35530E),
    onPrimaryContainer = Color(0xFFE3F6BD),
    inversePrimary = ForestGreen,
    secondary = Color(0xFFE5B869),
    onSecondary = Color(0xFF3D2600),
    secondaryContainer = Color(0xFF5A3A06),
    onSecondaryContainer = Color(0xFFFDE6BD),
    tertiary = SoftPink,
    onTertiary = Color(0xFF4A0F2E),
    tertiaryContainer = Color(0xFF6D2048),
    onTertiaryContainer = Color(0xFFFFE0EF),
    background = Color(0xFF181B13),
    onBackground = Color(0xFFECE9DC),
    surface = Color(0xFF181B13),
    onSurface = Color(0xFFECE9DC),
    surfaceVariant = Color(0xFF3B4030),
    onSurfaceVariant = Color(0xFFC4C8B4),
    surfaceTint = Color(0xFFA8DC54),
    inverseSurface = Color(0xFFECE9DC),
    inverseOnSurface = Color(0xFF2E3226),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF939884),
    outlineVariant = Color(0xFF454A39),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF3E4334),
    surfaceDim = Color(0xFF141710),
    surfaceContainerLowest = Color(0xFF10130C),
    surfaceContainerLow = Color(0xFF20241A),
    surfaceContainer = Color(0xFF25291E),
    surfaceContainerHigh = Color(0xFF2F3427),
    surfaceContainerHighest = Color(0xFF3A3F30),
)

/**
 * Extended botanical and environmental tokens used by garden plots, canvas art,
 * coin badges, and hydration states.
 */
@Immutable
data class GardenExtendedColors(
    val leafAccent: Color,
    val soilDry: Color,
    val soilWet: Color,
    val waterAccent: Color,
    val sunshineAccent: Color,
    val blossomAccent: Color,
)

internal val LightGardenColors = GardenExtendedColors(
    leafAccent = LeafGreen,
    soilDry = SoilBrown,
    soilWet = Color(0xFF6B3E06),
    waterAccent = SkyBlue,
    sunshineAccent = SunshineYellow,
    blossomAccent = SoftPink,
)

internal val DarkGardenColors = GardenExtendedColors(
    leafAccent = Color(0xFF84CC16),
    soilDry = Color(0xFF855209),
    soilWet = Color(0xFF543205),
    waterAccent = Color(0xFF7DD3FC),
    sunshineAccent = Color(0xFFFACC15),
    blossomAccent = SoftPink,
)

/** Provides [GardenExtendedColors] matching the active light or dark theme. */
val LocalGardenColors = staticCompositionLocalOf { LightGardenColors }
