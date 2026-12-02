package com.happypuppy.simpletinygarden.ui.theme

import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/**
 * Shared 8dp-grid spacing scale for Simple Tiny Garden screens and components.
 */
object AppSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp

    /** Maximum centered width for Settings, About, and reading screens on tablets. */
    val maxContentWidth = 840.dp

    /** Maximum width for centered dialogs and adaptive sheet-to-dialog fallbacks. */
    val maxDialogWidth = 560.dp

    /** Minimum accessible interactive touch target size. */
    val minTouchTarget = 48.dp
}

/**
 * Shared Material 3 shape scale for Option A (M3 Expressive Grouped Cards).
 * Settings and About grouped cards use [Shapes.large] (16.dp).
 */
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** Whether the currently rendered theme uses dark surfaces. */
val LocalIsDarkTheme = staticCompositionLocalOf { false }

/** Whether Android reduced motion (ANIMATOR_DURATION_SCALE == 0f) is active. */
val LocalReducedMotion = staticCompositionLocalOf { false }

/** Whether in-app tactile haptics are enabled by user preference. */
val LocalHapticsEnabled = staticCompositionLocalOf { true }

/**
 * Reads Android's global animator duration scale to honor user reduced-motion preferences.
 */
@Composable
fun rememberIsReducedMotionEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) == 0f
    }
}

/**
 * Subtle 1.dp outlineVariant border applied to grouped tonal cards in dark theme
 * where drop shadows are invisible. Returns null in light theme.
 */
@Composable
@ReadOnlyComposable
fun darkModeCardBorder(): BorderStroke? {
    return if (LocalIsDarkTheme.current) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    } else {
        null
    }
}
