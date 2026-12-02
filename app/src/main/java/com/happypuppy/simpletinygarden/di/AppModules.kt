package com.happypuppy.simpletinygarden.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import com.happypuppy.simpletinygarden.audio.GardenSoundEngine
import com.happypuppy.simpletinygarden.audio.PcmSoundSynthesizer
import com.happypuppy.simpletinygarden.audio.SoundEffectPlayer
import com.happypuppy.simpletinygarden.data.local.TinyGardenDatabase
import com.happypuppy.simpletinygarden.data.local.UserPreferencesDataStore
import com.happypuppy.simpletinygarden.data.local.userPreferencesDataStore
import com.happypuppy.simpletinygarden.data.repository.GardenRepositoryImpl
import com.happypuppy.simpletinygarden.data.repository.PreferencesRepositoryImpl
import com.happypuppy.simpletinygarden.domain.engine.GardenRules
import com.happypuppy.simpletinygarden.domain.engine.GrowthCalculator
import com.happypuppy.simpletinygarden.domain.repository.GardenRepository
import com.happypuppy.simpletinygarden.domain.repository.PreferencesRepository
import com.happypuppy.simpletinygarden.domain.time.SystemTimeProvider
import com.happypuppy.simpletinygarden.domain.time.TimeProvider
import com.happypuppy.simpletinygarden.presentation.collection.CollectionViewModel
import com.happypuppy.simpletinygarden.presentation.garden.GardenViewModel
import com.happypuppy.simpletinygarden.presentation.settings.SettingsViewModel
import com.happypuppy.simpletinygarden.presentation.shop.ShopViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** Persistence and preference bindings. */
val dataModule = module {
    single {
        Room.databaseBuilder(
            androidContext(),
            TinyGardenDatabase::class.java,
            TinyGardenDatabase.DATABASE_NAME,
        ).build()
    }
    single { get<TinyGardenDatabase>().gardenStateDao() }
    single { get<TinyGardenDatabase>().gardenPlotDao() }
    single { get<TinyGardenDatabase>().plantStatDao() }
    single<DataStore<Preferences>> { androidContext().userPreferencesDataStore }
    single { UserPreferencesDataStore(dataStore = get()) }
    single<GardenRepository> { GardenRepositoryImpl(database = get(), gardenRules = get()) }
    single<PreferencesRepository> { PreferencesRepositoryImpl(preferencesDataStore = get()) }
}

/** Domain time, growth, and garden rule bindings. */
val domainModule = module {
    single<TimeProvider> { SystemTimeProvider() }
    single { GrowthCalculator(timeProvider = get()) }
    single { GardenRules(growthCalculator = get()) }
}

/** Synthesized cozy audio bindings. */
val audioModule = module {
    single { PcmSoundSynthesizer() }
    single<SoundEffectPlayer> {
        GardenSoundEngine(
            context = androidContext(),
            synthesizer = get(),
        )
    }
}

/** ViewModel bindings. */
val presentationModule = module {
    viewModel {
        GardenViewModel(
            savedStateHandle = get(),
            gardenRepository = get(),
            timeProvider = get(),
            growthCalculator = get(),
            gardenRules = get(),
        )
    }
    viewModel {
        ShopViewModel(
            gardenRepository = get(),
            gardenRules = get(),
        )
    }
    viewModel {
        CollectionViewModel(
            gardenRepository = get(),
        )
    }
    viewModel {
        SettingsViewModel(
            preferencesRepository = get(),
            gardenRepository = get(),
        )
    }
}

/** Ordered list of all Koin modules loaded by [com.happypuppy.simpletinygarden.TinyGardenApplication]. */
val appModules = listOf(
    dataModule,
    domainModule,
    audioModule,
    presentationModule,
)
