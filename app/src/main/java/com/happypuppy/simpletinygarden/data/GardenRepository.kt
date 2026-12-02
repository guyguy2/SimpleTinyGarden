package com.happypuppy.simpletinygarden.data

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Preferences
import com.happypuppy.simpletinygarden.sim.GardenSaveCodec
import com.happypuppy.simpletinygarden.sim.GardenSaveSnapshot

data class GameSettings(
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val reducedMotion: Boolean = false,
)

/**
 * Corruption-safe persistence wrapper over libGDX [Preferences] for garden state and settings.
 */
class GardenRepository {
    private val prefs: Preferences by lazy {
        Gdx.app.getPreferences(PREFS_NAME)
    }

    fun loadGarden(): GardenSaveSnapshot =
        try {
            val raw = prefs.get().entries.associate { (k, v) -> k to v.toString() }
            GardenSaveCodec.decode(raw)
        } catch (_: Exception) {
            GardenSaveSnapshot()
        }

    fun saveGarden(snapshot: GardenSaveSnapshot) {
        try {
            val encoded = GardenSaveCodec.encode(snapshot)
            for ((k, v) in encoded) {
                prefs.putString(k, v)
            }
            prefs.flush()
        } catch (_: Exception) {
            // Ignore storage errors gracefully.
        }
    }

    fun loadSettings(): GameSettings =
        try {
            GameSettings(
                soundEnabled = prefs.getBoolean(KEY_SOUND, true),
                musicEnabled = prefs.getBoolean(KEY_MUSIC, true),
                hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true),
                reducedMotion = prefs.getBoolean(KEY_REDUCED_MOTION, false),
            )
        } catch (_: Exception) {
            GameSettings()
        }

    fun saveSettings(settings: GameSettings) {
        try {
            prefs.putBoolean(KEY_SOUND, settings.soundEnabled)
            prefs.putBoolean(KEY_MUSIC, settings.musicEnabled)
            prefs.putBoolean(KEY_HAPTICS, settings.hapticsEnabled)
            prefs.putBoolean(KEY_REDUCED_MOTION, settings.reducedMotion)
            prefs.flush()
        } catch (_: Exception) {
            // Ignore storage errors gracefully.
        }
    }

    companion object {
        private const val PREFS_NAME = "simple_tiny_garden_prefs"
        private const val KEY_SOUND = "sound_enabled"
        private const val KEY_MUSIC = "music_enabled"
        private const val KEY_HAPTICS = "haptics_enabled"
        private const val KEY_REDUCED_MOTION = "reduced_motion"
    }
}
