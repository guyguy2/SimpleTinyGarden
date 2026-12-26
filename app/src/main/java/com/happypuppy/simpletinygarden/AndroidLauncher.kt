package com.happypuppy.simpletinygarden

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.badlogic.gdx.backends.android.AndroidApplication
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration
import com.happypuppy.simpletinygarden.ui.AppBuildInfo

class AndroidLauncher : AndroidApplication() {
    @Volatile
    private var firstFrameRendered: Boolean = false
    private lateinit var game: SimpleTinyGardenGdxGame

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        val splashStartMs = SystemClock.uptimeMillis()
        splashScreen.setKeepOnScreenCondition {
            !firstFrameRendered && (SystemClock.uptimeMillis() - splashStartMs) < SPLASH_MAX_HOLD_MS
        }
        super.onCreate(savedInstanceState)
        configureEdgeToEdgeDarkSystemBars()
        val config = AndroidApplicationConfiguration().apply {
            useAccelerometer = false
            useCompass = false
            useImmersiveMode = true
        }
        game = SimpleTinyGardenGdxGame(
            buildInfo = readBuildInfo(),
            onRateApp = { openPlayStore() },
            onOpenPrivacyPolicy = { openExternalUrl(SimpleTinyGardenGdxGame.PRIVACY_POLICY_URL) },
            onFirstFrameRendered = { firstFrameRendered = true },
        )
        initialize(game, config)
        installSafeAreaInsetsListener()
    }

    private fun installSafeAreaInsetsListener() {
        val decorView = window.decorView
        decorView.setOnApplyWindowInsetsListener { view, insets ->
            forwardSafeAreaInsets(insets)
            view.onApplyWindowInsets(insets)
        }
        decorView.rootWindowInsets?.let { forwardSafeAreaInsets(it) }
        decorView.requestApplyInsets()
    }

    private fun forwardSafeAreaInsets(insets: WindowInsets) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val cutout = insets.getInsets(WindowInsets.Type.displayCutout())
            val gestures = insets.getInsets(WindowInsets.Type.systemGestures())
            val nav = insets.getInsetsIgnoringVisibility(WindowInsets.Type.navigationBars())
            val status = insets.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars())
            game.updateSafeAreaInsetsPx(
                leftPx = maxOf(cutout.left, gestures.left, nav.left),
                topPx = maxOf(cutout.top, gestures.top, status.top),
                rightPx = maxOf(cutout.right, gestures.right, nav.right),
                bottomPx = maxOf(cutout.bottom, gestures.bottom, nav.bottom),
            )
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val cutout = insets.displayCutout
            val gestureLeft = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                @Suppress("DEPRECATION")
                insets.systemGestureInsets.left
            } else {
                0
            }
            val gestureRight = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                @Suppress("DEPRECATION")
                insets.systemGestureInsets.right
            } else {
                0
            }
            val gestureBottom = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                @Suppress("DEPRECATION")
                insets.systemGestureInsets.bottom
            } else {
                0
            }
            @Suppress("DEPRECATION")
            game.updateSafeAreaInsetsPx(
                leftPx = maxOf(cutout?.safeInsetLeft ?: 0, gestureLeft, insets.systemWindowInsetLeft),
                topPx = maxOf(cutout?.safeInsetTop ?: 0, insets.systemWindowInsetTop),
                rightPx = maxOf(cutout?.safeInsetRight ?: 0, gestureRight, insets.systemWindowInsetRight),
                bottomPx = maxOf(cutout?.safeInsetBottom ?: 0, gestureBottom, insets.systemWindowInsetBottom),
            )
        } else {
            @Suppress("DEPRECATION")
            game.updateSafeAreaInsetsPx(
                leftPx = insets.systemWindowInsetLeft,
                topPx = insets.systemWindowInsetTop,
                rightPx = insets.systemWindowInsetRight,
                bottomPx = insets.systemWindowInsetBottom,
            )
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            configureEdgeToEdgeDarkSystemBars()
        }
    }

    private fun configureEdgeToEdgeDarkSystemBars() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
            window.insetsController?.apply {
                setSystemBarsAppearance(
                    0,
                    WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                        WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS,
                )
                systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                )
        }
    }

    private fun openPlayStore() {
        runOnUiThread {
            val marketIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse(SimpleTinyGardenGdxGame.playStoreMarketUri(packageName)),
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                startActivity(marketIntent)
            } catch (_: ActivityNotFoundException) {
                openExternalUrl(SimpleTinyGardenGdxGame.playStoreWebUrl(packageName))
            }
        }
    }

    private fun openExternalUrl(url: String) {
        runOnUiThread {
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                startActivity(webIntent)
            } catch (_: ActivityNotFoundException) {
                // No browser installed; ignore safely.
            }
        }
    }

    private fun readBuildInfo(): AppBuildInfo {
        val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(packageName, 0)
        }
        val vName = pkgInfo.versionName ?: "1.0.0"
        val vCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pkgInfo.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            pkgInfo.versionCode.toLong()
        }
        return AppBuildInfo(
            versionName = vName,
            versionCode = vCode,
            systemReducedMotion = readSystemReducedMotion(),
            systemReducedMotionProvider = ::readSystemReducedMotion,
        )
    }

    private fun readSystemReducedMotion(): Boolean {
        val animScale = try {
            Settings.Global.getFloat(
                contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1.0f,
            )
        } catch (_: Exception) {
            1.0f
        }
        return animScale == 0f
    }

    companion object {
        private const val SPLASH_MAX_HOLD_MS = 1_200L
    }
}
