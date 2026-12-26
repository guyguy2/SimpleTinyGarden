package com.happypuppy.simpletinygarden.audio

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.audio.Music
import com.badlogic.gdx.audio.Sound
import com.badlogic.gdx.utils.TimeUtils
import com.happypuppy.simpletinygarden.sim.GamePhase
import com.happypuppy.simpletinygarden.sim.GardenEvent
import kotlin.random.Random

/**
 * Cooldown-throttled WAV SFX, looping cozy chiptune BGM, coalesced haptics, and gentle trauma shake.
 */
class GardenAudioController {
    private val sounds = HashMap<String, Sound>(12)
    private val lastPlayedMs = HashMap<String, Long>(12)
    private var bgm: Music? = null
    private var bgmTarget: MusicPlaybackTarget? = null
    private val musicCoordinator = MusicPlaybackCoordinator()
    private val feedbackBatch = EventFeedbackBatch()
    private val vibrateGate = VibrateCooldownGate()

    var soundEnabled: Boolean = true
    var musicEnabled: Boolean = true
        set(value) {
            if (field == value) return
            field = value
            musicCoordinator.invalidate()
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
            val music = Gdx.audio.newMusic(musicFile).apply {
                isLooping = true
                volume = 0.34f
            }
            bgm = music
            bgmTarget = object : MusicPlaybackTarget {
                override val isPlaying: Boolean
                    get() = music.isPlaying

                override fun play() {
                    music.play()
                }

                override fun pause() {
                    music.pause()
                }
            }
            musicCoordinator.invalidate()
        }
    }

    fun updateMusicForPhase(phase: GamePhase, modalOpen: Boolean) {
        val target = bgmTarget ?: return
        musicCoordinator.sync(
            phase = phase,
            modalOpen = modalOpen,
            musicEnabled = musicEnabled,
            target = target,
        )
    }

    fun onResume() {
        musicCoordinator.invalidate()
    }

    fun handleEvents(events: List<GardenEvent>) {
        if (events.isEmpty()) return
        for (i in 0 until events.size) {
            when (val ev = events[i]) {
                is GardenEvent.PlotPlanted -> play("plant", 0.90f, 45L)
                is GardenEvent.PlotWatered -> play("water", 0.92f, 45L)
                is GardenEvent.PlotHarvested -> {
                    if (ev.isGolden || ev.isFirstDiscovery) {
                        play("discovery", 0.96f, 80L)
                    } else {
                        play("harvest", 0.94f, 45L)
                    }
                }
                is GardenEvent.PlotInspected -> play("ui_click", 0.72f, 50L)
                is GardenEvent.PlotBecameReady -> play("ready_chime", 0.78f, 180L)
                is GardenEvent.SeedSelected -> play("select_seed", 0.85f, 35L)
                is GardenEvent.InsufficientCoins -> play("insufficient", 0.86f, 80L)
                is GardenEvent.UpgradePurchased -> play("upgrade", 0.96f, 80L)
                is GardenEvent.MilestoneUnlocked -> play("ready_chime", 0.88f, 120L)
                is GardenEvent.MilestoneClaimed -> play("upgrade", 0.98f, 80L)
                is GardenEvent.WaterAllTriggered -> play("water", 0.96f, 60L)
                is GardenEvent.HarvestAllTriggered -> {
                    play(if (ev.goldenCount > 0) "discovery" else "harvest", 0.98f, 60L)
                }
                is GardenEvent.GardenReset -> play("ui_click", 0.85f, 60L)
            }
        }
        feedbackBatch.accumulate(events)
        if (feedbackBatch.maxTrauma > 0f) {
            addTrauma(feedbackBatch.maxTrauma)
        }
        if (feedbackBatch.maxVibrateMs > 0) {
            vibrate(feedbackBatch.maxVibrateMs)
        }
    }

    fun stopAll() {
        for (sound in sounds.values) {
            sound.stop()
        }
        bgm?.pause()
        musicCoordinator.invalidate()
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
        if (!hapticsEnabled) return
        if (!vibrateGate.tryAcquire(ms, TimeUtils.millis())) return
        try {
            Gdx.input.vibrate(ms)
        } catch (_: Exception) {
            // Emulator or device without vibrator.
        }
    }

    fun dispose() {
        for (sound in sounds.values) {
            sound.dispose()
        }
        sounds.clear()
        bgm?.dispose()
        bgm = null
        bgmTarget = null
        musicCoordinator.invalidate()
        vibrateGate.reset()
    }
}
