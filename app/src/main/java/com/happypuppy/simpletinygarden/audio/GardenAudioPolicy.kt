package com.happypuppy.simpletinygarden.audio

import com.happypuppy.simpletinygarden.sim.GamePhase
import com.happypuppy.simpletinygarden.sim.GardenEvent

/**
 * Pure-Kotlin abstraction over looping BGM playback so transition caching is JVM-testable.
 */
interface MusicPlaybackTarget {
    val isPlaying: Boolean
    fun play()
    fun pause()
}

/**
 * Caches desired BGM playback state so unchanged frames never call `MediaPlayer.isPlaying()`
 * Binder IPC on the GL render thread.
 */
class MusicPlaybackCoordinator {
    private var desiredPlaying: Boolean? = null

    fun sync(
        phase: GamePhase,
        modalOpen: Boolean,
        musicEnabled: Boolean,
        target: MusicPlaybackTarget,
    ) {
        val shouldPlay = musicEnabled && !modalOpen && phase == GamePhase.PLAYING
        if (desiredPlaying == shouldPlay) return
        desiredPlaying = shouldPlay
        if (shouldPlay) {
            if (!target.isPlaying) {
                target.play()
            }
        } else {
            if (target.isPlaying) {
                target.pause()
            }
        }
    }

    fun invalidate() {
        desiredPlaying = null
    }
}

/**
 * Reusable zero-allocation per-frame accumulator that coalesces haptics and camera-shake trauma
 * across batch events such as `WATER ALL` and `HARVEST ALL`.
 */
class EventFeedbackBatch {
    var maxVibrateMs: Int = 0
        private set
    var maxTrauma: Float = 0f
        private set

    fun accumulate(events: List<GardenEvent>) {
        var vibrateMs = 0
        var trauma = 0f
        for (i in 0 until events.size) {
            when (val ev = events[i]) {
                is GardenEvent.PlotPlanted -> {
                    if (14 > vibrateMs) vibrateMs = 14
                }
                is GardenEvent.PlotWatered -> {
                    if (16 > vibrateMs) vibrateMs = 16
                }
                is GardenEvent.PlotHarvested -> {
                    if (ev.isGolden || ev.isFirstDiscovery) {
                        if (0.35f > trauma) trauma = 0.35f
                        if (36 > vibrateMs) vibrateMs = 36
                    } else {
                        if (0.20f > trauma) trauma = 0.20f
                        if (24 > vibrateMs) vibrateMs = 24
                    }
                }
                is GardenEvent.SeedSelected -> {
                    if (8 > vibrateMs) vibrateMs = 8
                }
                is GardenEvent.InsufficientCoins -> {
                    if (0.28f > trauma) trauma = 0.28f
                    if (28 > vibrateMs) vibrateMs = 28
                }
                is GardenEvent.UpgradePurchased -> {
                    if (0.25f > trauma) trauma = 0.25f
                    if (30 > vibrateMs) vibrateMs = 30
                }
                is GardenEvent.MilestoneClaimed -> {
                    if (0.30f > trauma) trauma = 0.30f
                    if (32 > vibrateMs) vibrateMs = 32
                }
                is GardenEvent.WaterAllTriggered -> {
                    if (24 > vibrateMs) vibrateMs = 24
                }
                is GardenEvent.HarvestAllTriggered -> {
                    if (0.32f > trauma) trauma = 0.32f
                    if (34 > vibrateMs) vibrateMs = 34
                }
                is GardenEvent.GardenReset -> {
                    if (22 > vibrateMs) vibrateMs = 22
                }
                is GardenEvent.PlotInspected,
                is GardenEvent.PlotBecameReady,
                is GardenEvent.MilestoneUnlocked,
                -> Unit
            }
        }
        maxVibrateMs = vibrateMs
        maxTrauma = trauma
    }
}

/**
 * Cooldown gate preventing rapid synchronous `vibrate()` IPC bursts across back-to-back frames.
 */
class VibrateCooldownGate(
    private val cooldownMs: Long = DEFAULT_COOLDOWN_MS,
) {
    private var lastVibrateMs: Long = Long.MIN_VALUE

    fun tryAcquire(durationMs: Int, nowMs: Long): Boolean {
        if (durationMs <= 0) return false
        if (lastVibrateMs != Long.MIN_VALUE && nowMs - lastVibrateMs < cooldownMs) {
            return false
        }
        lastVibrateMs = nowMs
        return true
    }

    fun reset() {
        lastVibrateMs = Long.MIN_VALUE
    }

    companion object {
        const val DEFAULT_COOLDOWN_MS: Long = 50L
    }
}
