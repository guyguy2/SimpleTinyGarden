package com.happypuppy.simpletinygarden.di

import com.happypuppy.simpletinygarden.domain.engine.GardenRules
import com.happypuppy.simpletinygarden.domain.engine.GrowthCalculator
import com.happypuppy.simpletinygarden.domain.time.SystemTimeProvider
import com.happypuppy.simpletinygarden.domain.time.TimeProvider
import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.test.KoinTest
import org.koin.test.get

/**
 * Verifies Koin bindings in [domainModule] and [SystemTimeProvider].
 */
class DomainModuleTest : KoinTest {

    @After
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun domainModule_resolvesTimeProviderGrowthCalculatorAndGardenRules() {
        startKoin {
            modules(domainModule)
        }

        val timeProvider = get<TimeProvider>()
        val growthCalculator = get<GrowthCalculator>()
        val gardenRules = get<GardenRules>()

        assertNotNull(timeProvider)
        assertNotNull(growthCalculator)
        assertNotNull(gardenRules)
        assertTrue(timeProvider is SystemTimeProvider)
        assertTrue(SystemTimeProvider().nowEpochMs() > 0L)
    }
}
