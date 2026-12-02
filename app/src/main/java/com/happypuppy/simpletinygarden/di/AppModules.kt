package com.happypuppy.simpletinygarden.di

import org.koin.dsl.module

/** Persistence and preference bindings (populated in Ticket #36). */
val dataModule = module { }

/** Domain time, growth, and garden rule bindings (populated in Ticket #35). */
val domainModule = module { }

/** ViewModel bindings (populated in Tickets #37-#38). */
val presentationModule = module { }

/** Ordered list of all Koin modules loaded by [com.happypuppy.simpletinygarden.TinyGardenApplication]. */
val appModules = listOf(
    dataModule,
    domainModule,
    presentationModule,
)
