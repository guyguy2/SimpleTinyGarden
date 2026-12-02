package com.happypuppy.simpletinygarden.audio

import java.io.File
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * Pure-JVM unit tests verifying [GardenSoundEngine] lifecycle warm-up, playback gating,
 * auto-pause on mute, and clean release/re-initialization.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class GardenSoundEngineTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun warmUpAndPlay_loadsAll5EffectsAndPlaysWhenEnabled() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val createdBackends = mutableListOf<FakeSoundBackend>()
        val engine = GardenSoundEngine(
            cacheDirProvider = { tempFolder.root },
            synthesizer = PcmSoundSynthesizer(),
            ioDispatcher = dispatcher,
            backendFactory = { onLoaded ->
                FakeSoundBackend(onLoaded).also { createdBackends.add(it) }
            },
        )

        engine.warmUp()
        advanceUntilIdle()

        assertEquals(1, createdBackends.size)
        val backend = createdBackends.single()
        assertEquals(SoundEffect.entries.size, backend.loadedPaths.size)
        backend.loadedPaths.forEach { path ->
            assertTrue("Expected WAV file to exist at $path", File(path).exists())
        }

        engine.play(SoundEffect.HARVEST)
        assertEquals(1, backend.playedIds.size)
    }

    @Test
    fun setEnabledFalse_pausesActiveBackendAndBlocksPlayback() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val createdBackends = mutableListOf<FakeSoundBackend>()
        val engine = GardenSoundEngine(
            cacheDirProvider = { tempFolder.root },
            synthesizer = PcmSoundSynthesizer(),
            ioDispatcher = dispatcher,
            backendFactory = { onLoaded ->
                FakeSoundBackend(onLoaded).also { createdBackends.add(it) }
            },
        )

        engine.warmUp()
        advanceUntilIdle()
        val backend = createdBackends.single()

        engine.setEnabled(false)
        assertEquals(1, backend.autoPauseCount)

        engine.play(SoundEffect.PLANT)
        assertTrue(backend.playedIds.isEmpty())

        engine.setEnabled(true)
        engine.play(SoundEffect.PLANT)
        assertEquals(1, backend.playedIds.size)
    }

    @Test
    fun release_releasesBackendAndAllowsCleanReWarmUp() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val createdBackends = mutableListOf<FakeSoundBackend>()
        val engine = GardenSoundEngine(
            cacheDirProvider = { tempFolder.root },
            synthesizer = PcmSoundSynthesizer(),
            ioDispatcher = dispatcher,
            backendFactory = { onLoaded ->
                FakeSoundBackend(onLoaded).also { createdBackends.add(it) }
            },
        )

        engine.warmUp()
        advanceUntilIdle()
        val firstBackend = createdBackends.first()

        engine.release()
        assertTrue(firstBackend.released)
        engine.play(SoundEffect.WATER)
        assertTrue(firstBackend.playedIds.isEmpty())

        engine.warmUp()
        advanceUntilIdle()
        assertEquals(2, createdBackends.size)
        val secondBackend = createdBackends[1]
        engine.play(SoundEffect.WATER)
        assertEquals(1, secondBackend.playedIds.size)
    }

    private class FakeSoundBackend(
        private val onLoaded: (Int) -> Unit,
    ) : SoundBackend {
        private var nextId = 1
        val loadedPaths = mutableListOf<String>()
        val playedIds = mutableListOf<Int>()
        var autoPauseCount = 0
        var released = false

        override fun load(path: String): Int {
            val id = nextId++
            loadedPaths.add(path)
            onLoaded(id)
            return id
        }

        override fun play(soundId: Int) {
            playedIds.add(soundId)
        }

        override fun autoPause() {
            autoPauseCount++
        }

        override fun release() {
            released = true
        }
    }
}
