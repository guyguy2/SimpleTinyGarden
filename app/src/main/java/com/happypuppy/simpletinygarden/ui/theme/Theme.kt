package com.happypuppy.simpletinygarden.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.happypuppy.simpletinygarden.audio.LocalSoundEffectPlayer
import com.happypuppy.simpletinygarden.audio.NoOpSoundEffectPlayer
import com.happypuppy.simpletinygarden.audio.SoundEffectPlayer
import com.happypuppy.simpletinygarden.domain.model.ThemeMode

/**
 * Root theme for Simple Tiny Garden, supplying Material 3 colors, bundled Inter typography,
 * M3 Expressive shapes, and composition locals for dark mode, reduced motion, haptics, and audio.
 */
@Composable
fun TinyGardenTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    hapticsEnabled: Boolean = true,
    soundEffectPlayer: SoundEffectPlayer = NoOpSoundEffectPlayer,
    content: @Composable () -> Unit,
) {
    val useDarkTheme = themeMode.isDark(isSystemInDarkTheme())
    val colorScheme = if (useDarkTheme) TinyGardenDarkColorScheme else TinyGardenLightColorScheme
    val gardenColors = if (useDarkTheme) DarkGardenColors else LightGardenColors
    val isReducedMotion = rememberIsReducedMotionEnabled()

    CompositionLocalProvider(
        LocalIsDarkTheme provides useDarkTheme,
        LocalReducedMotion provides isReducedMotion,
        LocalHapticsEnabled provides hapticsEnabled,
        LocalGardenColors provides gardenColors,
        LocalSoundEffectPlayer provides soundEffectPlayer,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
