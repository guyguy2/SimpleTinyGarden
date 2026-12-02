package com.happypuppy.simpletinygarden.audio

import kotlin.math.abs
import kotlin.math.sqrt
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-JVM unit tests verifying [PcmSoundSynthesizer] buffer bounds, boundary fade,
 * waveform uniqueness, determinism, and canonical RIFF/WAVE header encoding.
 */
class PcmSoundSynthesizerTest {

    private val synthesizer = PcmSoundSynthesizer()

    @Test
    fun synthesize_allEffects_haveValidDurationAmplitudeAndFadeInvariants() {
        val minSamples = (PcmSoundSynthesizer.SAMPLE_RATE_HZ * 40) / 1_000
        val maxSamples = (PcmSoundSynthesizer.SAMPLE_RATE_HZ * 600) / 1_000

        SoundEffect.entries.forEach { effect ->
            val samples = synthesizer.synthesize(effect)

            assertTrue(
                "$effect buffer size (${samples.size}) must be within $minSamples..$maxSamples",
                samples.size in minSamples..maxSamples,
            )

            var maxAbs = 0
            var sumSquares = 0.0
            for (sample in samples) {
                val value = sample.toInt()
                assertTrue(
                    "$effect sample $value exceeds [-${PcmSoundSynthesizer.MAX_AMPLITUDE}, ${PcmSoundSynthesizer.MAX_AMPLITUDE}]",
                    value in -PcmSoundSynthesizer.MAX_AMPLITUDE..PcmSoundSynthesizer.MAX_AMPLITUDE,
                )
                val absVal = abs(value)
                if (absVal > maxAbs) maxAbs = absVal
                sumSquares += value.toDouble() * value.toDouble()
            }

            val rms = sqrt(sumSquares / samples.size)
            assertTrue("$effect peak ($maxAbs) must be audible (> 1500)", maxAbs > 1_500)
            assertTrue("$effect RMS ($rms) must be strictly positive", rms > 100.0)

            assertTrue(
                "$effect start sample (${samples.first()}) must fade cleanly from zero",
                abs(samples.first().toInt()) <= 16,
            )
            assertTrue(
                "$effect end sample (${samples.last()}) must fade cleanly to zero",
                abs(samples.last().toInt()) <= 16,
            )
        }
    }

    @Test
    fun synthesize_isDeterministicAndDistinctPerSoundEffect() {
        val waveforms = SoundEffect.entries.associateWith { effect ->
            val first = synthesizer.synthesize(effect)
            val second = synthesizer.synthesize(effect)
            assertArrayEquals("$effect synthesis must be deterministic", first, second)
            first
        }

        val effects = SoundEffect.entries
        for (i in effects.indices) {
            for (j in i + 1 until effects.size) {
                val a = waveforms.getValue(effects[i])
                val b = waveforms.getValue(effects[j])
                assertFalse(
                    "${effects[i]} and ${effects[j]} must produce distinct waveforms",
                    a.contentEquals(b),
                )
            }
        }
    }

    @Test
    fun encodeWav_writesCanonical44BytePcmHeaderAndLittleEndianSamples() {
        val samples = synthesizer.synthesize(SoundEffect.SELECT)
        val wav = synthesizer.encodeWav(samples)

        val expectedDataBytes = samples.size * 2
        assertEquals(44 + expectedDataBytes, wav.size)

        assertEquals("RIFF", wav.sliceArray(0..3).decodeToString())
        assertEquals(36 + expectedDataBytes, readIntLe(wav, 4))
        assertEquals("WAVE", wav.sliceArray(8..11).decodeToString())
        assertEquals("fmt ", wav.sliceArray(12..15).decodeToString())
        assertEquals(16, readIntLe(wav, 16))
        assertEquals(1, readShortLe(wav, 20)) // PCM format
        assertEquals(1, readShortLe(wav, 22)) // Mono
        assertEquals(PcmSoundSynthesizer.SAMPLE_RATE_HZ, readIntLe(wav, 24))
        assertEquals(PcmSoundSynthesizer.SAMPLE_RATE_HZ * 2, readIntLe(wav, 28))
        assertEquals(2, readShortLe(wav, 32)) // Block align
        assertEquals(16, readShortLe(wav, 34)) // Bits per sample
        assertEquals("data", wav.sliceArray(36..39).decodeToString())
        assertEquals(expectedDataBytes, readIntLe(wav, 40))

        // Verify sample bytes match little-endian 16-bit encoding
        for (i in samples.indices) {
            val encoded = readSignedShortLe(wav, 44 + i * 2)
            assertEquals("Mismatch at sample $i", samples[i].toInt(), encoded)
        }
    }

    private fun readIntLe(bytes: ByteArray, offset: Int): Int =
        (bytes[offset].toInt() and 0xFF) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 3].toInt() and 0xFF) shl 24)

    private fun readShortLe(bytes: ByteArray, offset: Int): Int =
        (bytes[offset].toInt() and 0xFF) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 8)

    private fun readSignedShortLe(bytes: ByteArray, offset: Int): Int =
        readShortLe(bytes, offset).toShort().toInt()
}
