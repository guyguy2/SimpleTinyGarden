package com.happypuppy.simpletinygarden.audio

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Pure-Kotlin procedural 16-bit mono PCM synthesizer and WAV encoder for cozy garden SFX.
 * Zero binary audio assets and zero Android framework dependencies.
 */
class PcmSoundSynthesizer(
    val sampleRateHz: Int = SAMPLE_RATE_HZ,
) {
    /**
     * Generates a deterministic, click-free 16-bit PCM buffer for [effect].
     * All samples are strictly bounded within [-MAX_AMPLITUDE, MAX_AMPLITUDE].
     */
    fun synthesize(effect: SoundEffect): ShortArray {
        val raw = when (effect) {
            SoundEffect.PLANT -> synthesizePlant()
            SoundEffect.WATER -> synthesizeWater()
            SoundEffect.HARVEST -> synthesizeHarvest()
            SoundEffect.SELECT -> synthesizeSelect()
            SoundEffect.BUMP -> synthesizeBump()
        }
        return finalizeSamples(raw)
    }

    /**
     * Encodes [samples] as a canonical 44-byte RIFF/WAVE header + 16-bit little-endian mono PCM.
     */
    fun encodeWav(samples: ShortArray, sampleRateHz: Int = this.sampleRateHz): ByteArray {
        val dataSize = samples.size * 2
        val totalSize = WAV_HEADER_BYTES + dataSize
        val riffChunkSize = 36 + dataSize
        val byteRate = sampleRateHz * 2
        val buffer = ByteArray(totalSize)

        writeAscii(buffer, 0, "RIFF")
        writeIntLe(buffer, 4, riffChunkSize)
        writeAscii(buffer, 8, "WAVE")
        writeAscii(buffer, 12, "fmt ")
        writeIntLe(buffer, 16, 16) // Subchunk1Size for PCM
        writeShortLe(buffer, 20, 1) // AudioFormat = 1 (PCM)
        writeShortLe(buffer, 22, 1) // NumChannels = 1 (Mono)
        writeIntLe(buffer, 24, sampleRateHz)
        writeIntLe(buffer, 28, byteRate)
        writeShortLe(buffer, 32, 2) // BlockAlign = NumChannels * BitsPerSample / 8
        writeShortLe(buffer, 34, 16) // BitsPerSample
        writeAscii(buffer, 36, "data")
        writeIntLe(buffer, 40, dataSize)

        var offset = WAV_HEADER_BYTES
        for (sample in samples) {
            val value = sample.toInt()
            buffer[offset] = (value and 0xFF).toByte()
            buffer[offset + 1] = ((value ushr 8) and 0xFF).toByte()
            offset += 2
        }
        return buffer
    }

    private fun synthesizePlant(): DoubleArray {
        val durationMs = 140
        val count = sampleCountForMs(durationMs)
        val out = DoubleArray(count)
        var phase1 = 0.0
        var phase2 = 0.0
        var lcg = 0x5A17_2026L
        var smoothedNoise = 0.0

        for (i in 0 until count) {
            val t = i.toDouble() / sampleRateHz
            val norm = i.toDouble() / count
            // Soft organic soil pop: rises gently then settles downward.
            val freq = if (norm < 0.35) {
                155.0 + (275.0 - 155.0) * (norm / 0.35)
            } else {
                275.0 - (275.0 - 115.0) * ((norm - 0.35) / 0.65)
            }
            phase1 += TWO_PI * freq / sampleRateHz
            phase2 += TWO_PI * (freq * 2.0) / sampleRateHz

            lcg = nextLcg(lcg)
            val white = ((lcg ushr 16) and 0x7FFF) / 16383.5 - 1.0
            smoothedNoise = smoothedNoise * 0.82 + white * 0.18
            val patEnv = exp(-t * 42.0)
            val toneEnv = exp(-t * 22.0)

            val tone = sin(phase1) * 0.72 + sin(phase2) * 0.16
            out[i] = tone * toneEnv * 0.78 + smoothedNoise * patEnv * 0.24
        }
        return out
    }

    private fun synthesizeWater(): DoubleArray {
        val durationMs = 210
        val count = sampleCountForMs(durationMs)
        val out = DoubleArray(count)
        var phaseA = 0.0
        var phaseB = 0.0
        val secondDropStartSample = sampleCountForMs(65)
        var lcg = 0x7A7E_9911L
        var filteredNoise = 0.0

        for (i in 0 until count) {
            val tA = i.toDouble() / sampleRateHz
            val normA = (tA / 0.12).coerceIn(0.0, 1.0)
            val freqA = 420.0 + (780.0 - 420.0) * normA
            phaseA += TWO_PI * freqA / sampleRateHz
            val dropA = sin(phaseA) * exp(-tA * 26.0) * 0.60

            val dropB = if (i >= secondDropStartSample) {
                val tB = (i - secondDropStartSample).toDouble() / sampleRateHz
                val normB = (tB / 0.12).coerceIn(0.0, 1.0)
                val freqB = 560.0 + (1040.0 - 560.0) * normB
                phaseB += TWO_PI * freqB / sampleRateHz
                sin(phaseB) * exp(-tB * 24.0) * 0.56
            } else {
                0.0
            }

            lcg = nextLcg(lcg)
            val white = ((lcg ushr 16) and 0x7FFF) / 16383.5 - 1.0
            filteredNoise = filteredNoise * 0.72 + white * 0.28
            val shimmerEnv = exp(-tA * 18.0)

            out[i] = dropA + dropB + filteredNoise * shimmerEnv * 0.16
        }
        return out
    }

    private fun synthesizeHarvest(): DoubleArray {
        val durationMs = 380
        val count = sampleCountForMs(durationMs)
        val out = DoubleArray(count)
        // Warm ascending C-major marimba/bell triad chime: C5, E5, G5, C6
        val notesHz = doubleArrayOf(523.25, 659.25, 783.99, 1046.50)
        val staggerMs = 55
        val phases1 = DoubleArray(notesHz.size)
        val phases2 = DoubleArray(notesHz.size)

        for (n in notesHz.indices) {
            val startSample = sampleCountForMs(n * staggerMs)
            val freq = notesHz[n]
            val noteAmp = if (n == notesHz.lastIndex) 0.42 else 0.34
            for (i in startSample until count) {
                val t = (i - startSample).toDouble() / sampleRateHz
                phases1[n] += TWO_PI * freq / sampleRateHz
                phases2[n] += TWO_PI * (freq * 2.0) / sampleRateHz
                val attack = ((i - startSample).toDouble() / sampleCountForMs(6).coerceAtLeast(1)).coerceIn(0.0, 1.0)
                val env = attack * exp(-t * 11.5)
                val harmonic = sin(phases1[n]) * 0.80 + sin(phases2[n]) * 0.20
                out[i] += harmonic * env * noteAmp
            }
        }
        return out
    }

    private fun synthesizeSelect(): DoubleArray {
        val durationMs = 75
        val count = sampleCountForMs(durationMs)
        val out = DoubleArray(count)
        var phase1 = 0.0
        var phase2 = 0.0
        val baseHz = 660.0

        for (i in 0 until count) {
            val t = i.toDouble() / sampleRateHz
            phase1 += TWO_PI * baseHz / sampleRateHz
            phase2 += TWO_PI * (baseHz * 2.0) / sampleRateHz
            val env = exp(-t * 58.0)
            out[i] = (sin(phase1) * 0.78 + sin(phase2) * 0.22) * env * 0.65
        }
        return out
    }

    private fun synthesizeBump(): DoubleArray {
        val durationMs = 150
        val count = sampleCountForMs(durationMs)
        val out = DoubleArray(count)
        val secondThudStart = sampleCountForMs(68)
        var phaseA = 0.0
        var phaseB = 0.0

        for (i in 0 until count) {
            val tA = i.toDouble() / sampleRateHz
            val normA = (tA / 0.065).coerceIn(0.0, 1.0)
            val freqA = 175.0 - (175.0 - 130.0) * normA
            phaseA += TWO_PI * freqA / sampleRateHz
            val thudA = sin(phaseA) * exp(-tA * 38.0) * 0.58

            val thudB = if (i >= secondThudStart) {
                val tB = (i - secondThudStart).toDouble() / sampleRateHz
                val normB = (tB / 0.08).coerceIn(0.0, 1.0)
                val freqB = 140.0 - (140.0 - 105.0) * normB
                phaseB += TWO_PI * freqB / sampleRateHz
                sin(phaseB) * exp(-tB * 32.0) * 0.52
            } else {
                0.0
            }

            out[i] = thudA + thudB
        }
        return out
    }

    private fun finalizeSamples(raw: DoubleArray): ShortArray {
        if (raw.isEmpty()) return ShortArray(0)
        val fadeSamples = sampleCountForMs(FADE_MS).coerceAtLeast(1).coerceAtMost(raw.size / 3)
        val out = ShortArray(raw.size)

        var peak = 0.0
        for (value in raw) {
            val absVal = kotlin.math.abs(value)
            if (absVal > peak) peak = absVal
        }
        val gain = if (peak > 1.0) 0.92 / peak else 1.0

        for (i in raw.indices) {
            val fadeIn = if (i < fadeSamples) i.toDouble() / fadeSamples else 1.0
            val distFromEnd = raw.size - 1 - i
            val fadeOut = if (distFromEnd < fadeSamples) distFromEnd.toDouble() / fadeSamples else 1.0
            val envelope = fadeIn * fadeOut
            val scaled = (raw[i] * gain * envelope * MAX_AMPLITUDE).roundToInt()
            out[i] = scaled.coerceIn(-MAX_AMPLITUDE, MAX_AMPLITUDE).toShort()
        }
        return out
    }

    private fun sampleCountForMs(durationMs: Int): Int =
        ((sampleRateHz.toLong() * durationMs) / 1_000L).toInt()

    private fun nextLcg(state: Long): Long = (state * 6364136223846793005L + 1442695040888963407L)

    private fun writeAscii(target: ByteArray, offset: Int, text: String) {
        for (i in text.indices) {
            target[offset + i] = text[i].code.toByte()
        }
    }

    private fun writeIntLe(target: ByteArray, offset: Int, value: Int) {
        target[offset] = (value and 0xFF).toByte()
        target[offset + 1] = ((value ushr 8) and 0xFF).toByte()
        target[offset + 2] = ((value ushr 16) and 0xFF).toByte()
        target[offset + 3] = ((value ushr 24) and 0xFF).toByte()
    }

    private fun writeShortLe(target: ByteArray, offset: Int, value: Int) {
        target[offset] = (value and 0xFF).toByte()
        target[offset + 1] = ((value ushr 8) and 0xFF).toByte()
    }

    companion object {
        const val SAMPLE_RATE_HZ: Int = 22_050
        const val MAX_AMPLITUDE: Int = 28_000
        private const val FADE_MS: Int = 5
        private const val WAV_HEADER_BYTES: Int = 44
        private const val TWO_PI: Double = 2.0 * PI
    }
}
