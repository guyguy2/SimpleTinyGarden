package com.happypuppy.simpletinygarden.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import java.io.File
import java.util.EnumMap
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Abstraction over Android [SoundPool] for deterministic unit testing and safe hardware fallback.
 */
internal interface SoundBackend {
    fun load(path: String): Int
    fun play(soundId: Int)
    fun autoPause()
    fun release()
}

internal class AndroidSoundPoolBackend(
    private val onLoaded: (Int) -> Unit,
) : SoundBackend {

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(MAX_STREAMS)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()
        .apply {
            setOnLoadCompleteListener { _, sampleId, status ->
                if (status == 0) {
                    onLoaded(sampleId)
                }
            }
        }

    override fun load(path: String): Int = soundPool.load(path, 1)

    override fun play(soundId: Int) {
        soundPool.play(soundId, LEFT_VOLUME, RIGHT_VOLUME, PRIORITY, NO_LOOP, NORMAL_RATE)
    }

    override fun autoPause() {
        soundPool.autoPause()
    }

    override fun release() {
        soundPool.release()
    }

    private companion object {
        const val MAX_STREAMS = 6
        const val LEFT_VOLUME = 0.72f
        const val RIGHT_VOLUME = 0.72f
        const val PRIORITY = 1
        const val NO_LOOP = 0
        const val NORMAL_RATE = 1.0f
    }
}

/**
 * Synthesizes and caches cozy PCM WAV effects in the app cache directory and plays them
 * via [SoundPool], honoring [setEnabled] and releasing cleanly on lifecycle stop/clear.
 */
class GardenSoundEngine internal constructor(
    private val cacheDirProvider: () -> File,
    private val synthesizer: PcmSoundSynthesizer,
    private val ioDispatcher: CoroutineDispatcher,
    private val backendFactory: (onLoaded: (Int) -> Unit) -> SoundBackend?,
) : SoundEffectPlayer {

    constructor(
        context: Context,
        synthesizer: PcmSoundSynthesizer = PcmSoundSynthesizer(),
        ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    ) : this(
        cacheDirProvider = { context.cacheDir },
        synthesizer = synthesizer,
        ioDispatcher = ioDispatcher,
        backendFactory = { onLoaded ->
            runCatching { AndroidSoundPoolBackend(onLoaded) }.getOrNull()
        },
    )

    private val lock = Any()
    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)

    private var enabled: Boolean = true
    private var started: Boolean = false
    private var backend: SoundBackend? = null
    private var warmUpJob: Job? = null
    private val soundIds = EnumMap<SoundEffect, Int>(SoundEffect::class.java)
    private val loadedIds = mutableSetOf<Int>()

    override fun warmUp() {
        val targetBackend: SoundBackend
        synchronized(lock) {
            started = true
            if (!enabled || backend != null) return
            targetBackend = backendFactory { sampleId ->
                synchronized(lock) {
                    loadedIds.add(sampleId)
                }
            } ?: return
            backend = targetBackend
            warmUpJob?.cancel()
            warmUpJob = scope.launch {
                prepareAndLoadEffects(targetBackend)
            }
        }
    }

    override fun setEnabled(enabled: Boolean) {
        val backendToPause: SoundBackend?
        val shouldWarmUp: Boolean
        synchronized(lock) {
            this.enabled = enabled
            if (!enabled) {
                backendToPause = backend
                shouldWarmUp = false
            } else {
                backendToPause = null
                shouldWarmUp = started && backend == null
            }
        }
        if (backendToPause != null) {
            runCatching { backendToPause.autoPause() }
        }
        if (shouldWarmUp) {
            warmUp()
        }
    }

    override fun play(effect: SoundEffect) {
        val activeBackend: SoundBackend
        val soundId: Int
        synchronized(lock) {
            if (!enabled) return
            activeBackend = backend ?: return
            soundId = soundIds[effect] ?: return
            if (soundId !in loadedIds) return
        }
        runCatching { activeBackend.play(soundId) }
    }

    override fun release() {
        val oldBackend: SoundBackend?
        val jobToCancel: Job?
        synchronized(lock) {
            started = false
            jobToCancel = warmUpJob
            warmUpJob = null
            soundIds.clear()
            loadedIds.clear()
            oldBackend = backend
            backend = null
        }
        jobToCancel?.cancel()
        if (oldBackend != null) {
            runCatching { oldBackend.release() }
        }
    }

    private fun prepareAndLoadEffects(targetBackend: SoundBackend) {
        val sfxDir = File(cacheDirProvider(), CACHE_SUBDIR).apply {
            if (!exists()) {
                mkdirs()
            }
        }
        for (effect in SoundEffect.entries) {
            val active = synchronized(lock) { backend === targetBackend && enabled }
            if (!active) return

            val file = File(sfxDir, "${effect.name.lowercase()}.wav")
            val wavBytes = runCatching {
                val samples = synthesizer.synthesize(effect)
                synthesizer.encodeWav(samples)
            }.getOrNull() ?: continue

            val writeSucceeded = runCatching {
                if (!file.exists() || file.length() != wavBytes.size.toLong()) {
                    file.writeBytes(wavBytes)
                }
                true
            }.getOrDefault(false)
            if (!writeSucceeded) continue

            synchronized(lock) {
                if (backend !== targetBackend || !enabled) return
                val id = runCatching { targetBackend.load(file.absolutePath) }.getOrNull()
                if (id != null && id > 0) {
                    soundIds[effect] = id
                }
            }
        }
    }

    private companion object {
        const val CACHE_SUBDIR = "tiny_garden_sfx_v1"
    }
}
