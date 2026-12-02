package com.happypuppy.simpletinygarden.di

import com.happypuppy.simpletinygarden.domain.engine.GardenRules
import com.happypuppy.simpletinygarden.domain.engine.GrowthCalculator
import com.happypuppy.simpletinygarden.domain.time.SystemTimeProvider
import com.happypuppy.simpletinygarden.domain.time.TimeProvider
import org.koin.dsl.module

/** Persistence and preference bindings (populated in Ticket #36). */
val dataModule = module { }

/** Domain time, growth, and garden rule bindings. */
val domainModule = module {
    single<TimeProvider> { SystemTimeProvider() }
    single { GrowthCalculator(timeProvider = get()) }
    single { GardenRules(growthCalculator = get()) }
}

/** ViewModel bindings (populated in Tickets #37-#38). */
val presentationModule = module { }

/** Ordered list of all Koin modules loaded by [com.happypuppy.simpletinygarden.TinyGardenApplication]. */
val appModules = listOf(
    dataModule,
    domainModule,
    presentationModule,
)
