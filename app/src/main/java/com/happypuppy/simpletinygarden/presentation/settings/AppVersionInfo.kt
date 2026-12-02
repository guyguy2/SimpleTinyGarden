package com.happypuppy.simpletinygarden.presentation.settings

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat

/**
 * Dynamic version formatter reading the installed PackageInfo on API 26+ and API 33+.
 * Produces "X.Y.Z (code)" so Settings and About stay in sync without hardcoded versions.
 */
object AppVersionInfo {
    fun getFullVersionInfo(context: Context): String {
        return try {
            val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0L),
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            val versionName = packageInfo.versionName
            val versionCode = PackageInfoCompat.getLongVersionCode(packageInfo)
            formatVersion(versionName = versionName, versionCode = versionCode)
        } catch (_: Exception) {
            formatVersion(versionName = null, versionCode = 1L)
        }
    }

    /** Formats [versionName] and [versionCode] into `"versionName (versionCode)"`. */
    fun formatVersion(versionName: String?, versionCode: Long): String {
        val safeName = versionName?.takeIf { it.isNotBlank() } ?: DEFAULT_VERSION_NAME
        return "$safeName ($versionCode)"
    }

    private const val DEFAULT_VERSION_NAME = "1.0.0"
}
