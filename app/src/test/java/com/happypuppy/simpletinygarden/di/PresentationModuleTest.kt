package com.happypuppy.simpletinygarden.di

import android.app.Application
import android.content.Context
import androidx.lifecycle.SavedStateHandle
import com.happypuppy.simpletinygarden.audio.PcmSoundSynthesizer
import com.happypuppy.simpletinygarden.audio.SoundEffectPlayer
import com.happypuppy.simpletinygarden.data.local.TinyGardenDatabase
import com.happypuppy.simpletinygarden.domain.engine.GardenRules
import com.happypuppy.simpletinygarden.domain.engine.GrowthCalculator
import com.happypuppy.simpletinygarden.domain.repository.GardenRepository
import com.happypuppy.simpletinygarden.domain.repository.PreferencesRepository
import com.happypuppy.simpletinygarden.domain.time.TimeProvider
import org.junit.Test
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.dsl.module
import org.koin.test.verify.verify

/**
 * Verifies Koin dependency graph completeness across [dataModule], [domainModule],
 * [audioModule], and [presentationModule].
 */
class PresentationModuleTest {

    @OptIn(KoinExperimentalAPI::class)
    @Test
    fun presentationModule_verifiesWithDataDomainAndAudioModules() {
        val combined = module {
            includes(dataModule, domainModule, audioModule, presentationModule)
        }
        combined.verify(
            extraTypes = listOf(
                Context::class,
                Application::class,
                SavedStateHandle::class,
                TinyGardenDatabase::class,
                GardenRepository::class,
                PreferencesRepository::class,
                GardenRules::class,
                GrowthCalculator::class,
                TimeProvider::class,
                PcmSoundSynthesizer::class,
                SoundEffectPlayer::class,
            ),
        )
    }
}
