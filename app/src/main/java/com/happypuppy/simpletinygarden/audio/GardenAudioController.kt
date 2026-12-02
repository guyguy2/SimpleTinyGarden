package com.happypuppy.simpletinygarden.audio

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.audio.Music
import com.badlogic.gdx.audio.Sound
import com.badlogic.gdx.utils.TimeUtils
import com.happypuppy.simpletinygarden.sim.GamePhase
import com.happypuppy.simpletinygarden.sim.GardenEvent
import kotlin.random.Random

/**
 * Cooldown-throttled WAV SFX, looping cozy chiptune BGM, haptics, and gentle trauma shake.
 */
class GardenAudioController {
    private val sounds = HashMap<String, Sound>(12)
    private val lastPlayedMs = HashMap<String, Long>(12)
    private var bgm: Music? = null

    var soundEnabled: Boolean = true
    var musicEnabled: Boolean = true
        set(value) {
            field = value
            if (!value) {
                bgm?.pause()
            }
        }
    var hapticsEnabled: Boolean = true
    var reducedMotion: Boolean = false

    private var trauma = 0f
    private val shakeRng = Random(42)

    fun load() {
        val names = listOf(
            "plant",
            "water",
            "harvest",
            "discovery",
            "ready_chime",
            "select_seed",
            "insufficient",
            "ui_click",
            "upgrade",
        )
        for (name in names) {
            val file = Gdx.files.internal("sfx/$name.wav")
            if (file.exists()) {
                sounds[name] = Gdx.audio.newSound(file)
            }
        }
        val musicFile = Gdx.files.internal("music/garden_theme.wav")
        if (musicFile.exists()) {
            bgm = Gdx.audio.newMusic(musicFile).apply {
                isLooping = true
                volume = 0.34f
            }
        }
    }

    fun updateMusicForPhase(phase: GamePhase, modalOpen: Boolean) {
        val music = bgm ?: return
        val shouldPlay = musicEnabled && !modalOpen && phase == GamePhase.PLAYING
        if (shouldPlay) {
            if (!music.isPlaying) {
                music.play()
            }
        } else {
            if (music.isPlaying) {
                music.pause()
            }
        }
    }

    fun handleEvents(events: List<GardenEvent>) {
        for (ev in events) {
            when (ev) {
                is GardenEvent.PlotPlanted -> {
                    play("plant", 0.90f, 45L)
                    vibrate(14)
                }
                is GardenEvent.PlotWatered -> {
                    play("water", 0.92f, 45L)
                    vibrate(16)
                }
                is GardenEvent.PlotHarvested -> {
                    if (ev.isGolden || ev.isFirstDiscovery) {
                        play("discovery", 0.96f, 80L)
                        addTrauma(0.35f)
                        vibrate(36)
                    } else {
                        play("harvest", 0.94f, 45L)
                        addTrauma(0.20f)
                        vibrate(24)
                    }
                }
                is GardenEvent.PlotInspected -> play("ui_click", 0.72f, 50L)
                is GardenEvent.PlotBecameReady -> play("ready_chime", 0.78f, 180L)
                is GardenEvent.SeedSelected -> {
                    play("select_seed", 0.85f, 35L)
                    vibrate(8)
                }
                is GardenEvent.InsufficientCoins -> {
                    play("insufficient", 0.86f, 80L)
                    addTrauma(0.28f)
                    vibrate(28)
                }
                is GardenEvent.UpgradePurchased -> {
                    play("upgrade", 0.96f, 80L)
                    addTrauma(0.25f)
                    vibrate(30)
                }
                is GardenEvent.MilestoneUnlocked -> {
                    play("ready_chime", 0.88f, 120L)
                }
                is GardenEvent.MilestoneClaimed -> {
                    play("upgrade", 0.98f, 80L)
                    addTrauma(0.30f)
                    vibrate(32)
                }
                is GardenEvent.WaterAllTriggered -> {
                    play("water", 0.96f, 60L)
                    vibrate(24)
                }
                is GardenEvent.HarvestAllTriggered -> {
                    play(if (ev.goldenCount > 0) "discovery" else "harvest", 0.98f, 60L)
                    addTrauma(0.32f)
                    vibrate(34)
                }
                is GardenEvent.GardenReset -> {
                    play("ui_click", 0.85f, 60L)
                    vibrate(22)
                }
            }
        }
    }

    fun stopAll() {
        for (sound in sounds.values) {
            sound.stop()
        }
        bgm?.pause()
    }

    fun updateShake(dt: Float, outOffset: FloatArray) {
        if (reducedMotion || trauma <= 0.001f) {
            trauma = 0f
            outOffset[0] = 0f
            outOffset[1] = 0f
            return
        }
        val mag = trauma * trauma * 6f
        outOffset[0] = (shakeRng.nextFloat() * 2f - 1f) * mag
        outOffset[1] = (shakeRng.nextFloat() * 2f - 1f) * mag
        trauma = (trauma - dt * 2.8f).coerceAtLeast(0f)
    }

    fun playUiClick() {
        play("ui_click", 0.78f, 35L)
    }

    private fun play(name: String, volume: Float, cooldownMs: Long) {
        if (!soundEnabled) return
        val sound = sounds[name] ?: return
        val now = TimeUtils.millis()
        val prev = lastPlayedMs[name] ?: 0L
        if (now - prev < cooldownMs) return
        lastPlayedMs[name] = now
        sound.play(volume)
    }

    private fun addTrauma(amount: Float) {
        if (!reducedMotion) {
            trauma = (trauma + amount).coerceAtMost(0.75f)
        }
    }

    private fun vibrate(ms: Int) {
        if (hapticsEnabled) {
            try {
                Gdx.input.vibrate(ms)
            } catch (_: Exception) {
                // Emulator or device without vibrator.
            }
        }
    }

    fun dispose() {
        for (sound in sounds.values) {
            sound.dispose()
        }
        sounds.clear()
        bgm?.dispose()
        bgm = null
    }
}
