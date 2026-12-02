package com.happypuppy.simpletinygarden.di

import android.app.Application
import android.content.Context
import com.happypuppy.simpletinygarden.data.local.TinyGardenDatabase
import com.happypuppy.simpletinygarden.domain.engine.GardenRules
import com.happypuppy.simpletinygarden.domain.engine.GrowthCalculator
import com.happypuppy.simpletinygarden.domain.time.TimeProvider
import org.junit.Test
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.dsl.module
import org.koin.test.verify.verify

/**
 * Verifies Koin dependency graph completeness across [dataModule] and [domainModule].
 */
class DataModuleTest {

    @OptIn(KoinExperimentalAPI::class)
    @Test
    fun dataAndDomainModules_verifyWithoutMissingDependencies() {
        val combined = module {
            includes(dataModule, domainModule)
        }
        combined.verify(
            extraTypes = listOf(
                Context::class,
                Application::class,
                TinyGardenDatabase::class,
                GardenRules::class,
                GrowthCalculator::class,
                TimeProvider::class,
            ),
        )
    }
}
