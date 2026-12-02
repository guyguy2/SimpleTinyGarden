package com.happypuppy.simpletinygarden.audio

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Lifecycle-aware cozy sound effect player gated by Settings `soundEnabled`.
 */
interface SoundEffectPlayer {
    fun play(effect: SoundEffect)
    fun setEnabled(enabled: Boolean)
    fun warmUp()
    fun release()
}

/**
 * Silent fallback [SoundEffectPlayer] used in Compose previews and isolated UI tests.
 */
object NoOpSoundEffectPlayer : SoundEffectPlayer {
    override fun play(effect: SoundEffect) = Unit
    override fun setEnabled(enabled: Boolean) = Unit
    override fun warmUp() = Unit
    override fun release() = Unit
}

/** Provides the active [SoundEffectPlayer] to Garden and Shop composables. */
val LocalSoundEffectPlayer = staticCompositionLocalOf<SoundEffectPlayer> { NoOpSoundEffectPlayer }
