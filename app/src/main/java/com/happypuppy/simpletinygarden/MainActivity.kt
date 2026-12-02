package com.happypuppy.simpletinygarden

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happypuppy.simpletinygarden.audio.SoundEffectPlayer
import com.happypuppy.simpletinygarden.domain.model.UserPreferences
import com.happypuppy.simpletinygarden.domain.repository.PreferencesRepository
import com.happypuppy.simpletinygarden.presentation.navigation.TinyGardenNavHost
import com.happypuppy.simpletinygarden.ui.theme.TinyGardenTheme
import org.koin.android.ext.android.inject

/** Single-activity host for Simple Tiny Garden with edge-to-edge rendering and SplashScreen. */
class MainActivity : ComponentActivity() {

    private val preferencesRepository: PreferencesRepository by inject()
    private val soundEffectPlayer: SoundEffectPlayer by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val userPreferences by preferencesRepository.userPreferences.collectAsStateWithLifecycle(
                initialValue = UserPreferences(),
            )
            val themeMode = userPreferences.themeMode
            val useDarkTheme = themeMode.isDark(isSystemInDarkTheme())

            LaunchedEffect(userPreferences.soundEnabled) {
                soundEffectPlayer.setEnabled(userPreferences.soundEnabled)
            }

            LifecycleStartEffect(soundEffectPlayer) {
                soundEffectPlayer.warmUp()
                onStopOrDispose {
                    soundEffectPlayer.release()
                }
            }

            DisposableEffect(useDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        Color.TRANSPARENT,
                        Color.TRANSPARENT,
                    ) { useDarkTheme },
                    navigationBarStyle = SystemBarStyle.auto(
                        LIGHT_SCRIM,
                        DARK_SCRIM,
                    ) { useDarkTheme },
                )
                onDispose {}
            }

            TinyGardenTheme(
                themeMode = themeMode,
                hapticsEnabled = userPreferences.hapticsEnabled,
                soundEffectPlayer = soundEffectPlayer,
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    TinyGardenNavHost()
                }
            }
        }
    }

    companion object {
        // Default scrims recommended by AndroidX Activity for edge-to-edge 3-button nav bars.
        private val LIGHT_SCRIM = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
        private val DARK_SCRIM = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
    }
}
