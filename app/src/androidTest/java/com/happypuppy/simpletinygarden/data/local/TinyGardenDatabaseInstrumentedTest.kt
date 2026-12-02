package com.happypuppy.simpletinygarden.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.happypuppy.simpletinygarden.data.repository.GardenRepositoryImpl
import com.happypuppy.simpletinygarden.domain.engine.GardenRules
import com.happypuppy.simpletinygarden.domain.engine.GrowthCalculator
import com.happypuppy.simpletinygarden.domain.model.PlantCatalog
import com.happypuppy.simpletinygarden.domain.model.PlantType
import com.happypuppy.simpletinygarden.domain.model.PlotActionResult
import com.happypuppy.simpletinygarden.domain.time.TimeProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Room integration tests verifying SQLite DDL/DML, atomic [withTransaction] economy guards,
 * duplicate-harvest prevention, offline reload across DB reopen, and garden reset.
 */
@RunWith(AndroidJUnit4::class)
class TinyGardenDatabaseInstrumentedTest {

    private lateinit var context: Context
    private lateinit var memoryDb: TinyGardenDatabase
    private lateinit var rules: GardenRules

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        memoryDb = Room.inMemoryDatabaseBuilder(context, TinyGardenDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        rules = GardenRules(GrowthCalculator(TimeProvider { 0L }))
    }

    @After
    fun tearDown() {
        memoryDb.close()
    }

    @Test
    fun roomInMemory_enforcesEconomyGuardsAndPreventsDoubleHarvest() = runBlocking {
        val repo = GardenRepositoryImpl(database = memoryDb, gardenRules = rules)
        repo.ensureInitialized()

        // Plant Pumpkin (30 coins) -> 20 remaining. Second Pumpkin fails without negative coins.
        assertTrue(
            repo.plantSeed(plotIndex = 0, plantType = PlantType.PUMPKIN, nowEpochMs = 1_000L)
                is PlotActionResult.Planted,
        )
        assertTrue(
            repo.plantSeed(plotIndex = 1, plantType = PlantType.PUMPKIN, nowEpochMs = 1_000L)
                is PlotActionResult.InsufficientCoins,
        )
        assertEquals(20, repo.observeGardenState().first().coins)

        // Water and harvest after 300_000ms.
        assertTrue(repo.waterPlot(plotIndex = 0, nowEpochMs = 2_000L) is PlotActionResult.Watered)
        val firstHarvest = repo.harvestPlot(plotIndex = 0, nowEpochMs = 302_000L)
        assertEquals(
            PlotActionResult.Harvested(
                plotIndex = 0,
                plantType = PlantType.PUMPKIN,
                rewardCoins = 70,
                newCoinBalance = 90,
                isFirstDiscovery = true,
            ),
            firstHarvest,
        )

        // Second harvest attempt must see an empty plot and award zero coins.
        assertEquals(PlotActionResult.PlotEmpty(0), repo.harvestPlot(plotIndex = 0, nowEpochMs = 302_100L))
        assertEquals(90, repo.observeGardenState().first().coins)
    }

    @Test
    fun roomFileDatabase_persistsAcrossCloseAndReopenAndResetsCleanly() = runBlocking {
        val dbName = "tiny_garden_instrumented_test.db"
        context.deleteDatabase(dbName)

        try {
            val db1 = Room.databaseBuilder(context, TinyGardenDatabase::class.java, dbName).build()
            val repo1 = GardenRepositoryImpl(database = db1, gardenRules = rules)
            repo1.ensureInitialized()
            repo1.selectSeed(PlantType.STRAWBERRY)
            repo1.plantSeed(plotIndex = 3, plantType = PlantType.STRAWBERRY, nowEpochMs = 10_000L)
            repo1.waterPlot(plotIndex = 3, nowEpochMs = 11_000L)
            db1.close()

            val db2 = Room.databaseBuilder(context, TinyGardenDatabase::class.java, dbName).build()
            val repo2 = GardenRepositoryImpl(database = db2, gardenRules = rules)
            repo2.ensureInitialized()

            val state = repo2.observeGardenState().first()
            assertEquals(40, state.coins)
            assertEquals(PlantType.STRAWBERRY, state.selectedPlant)
            assertEquals(PlantType.STRAWBERRY, state.plots[3].plantType)
            assertEquals(11_000L, state.plots[3].wateredAtEpochMs)

            repo2.resetGarden()
            val resetState = repo2.observeGardenState().first()
            assertEquals(PlantCatalog.STARTING_COINS, resetState.coins)
            assertEquals(PlantCatalog.DEFAULT_SELECTED_PLANT, resetState.selectedPlant)
            assertTrue(resetState.plots.all { it.isEmpty })
            db2.close()
        } finally {
            context.deleteDatabase(dbName)
        }
    }
}
