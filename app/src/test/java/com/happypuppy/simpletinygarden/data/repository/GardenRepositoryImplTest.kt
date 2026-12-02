package com.happypuppy.simpletinygarden.data.repository

import app.cash.turbine.test
import com.happypuppy.simpletinygarden.data.local.InMemoryGardenStore
import com.happypuppy.simpletinygarden.domain.engine.GardenRules
import com.happypuppy.simpletinygarden.domain.engine.GrowthCalculator
import com.happypuppy.simpletinygarden.domain.model.PlantCatalog
import com.happypuppy.simpletinygarden.domain.model.PlantType
import com.happypuppy.simpletinygarden.domain.model.PlotActionResult
import com.happypuppy.simpletinygarden.domain.model.PlotStage
import com.happypuppy.simpletinygarden.domain.time.TimeProvider
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * Unit tests for [GardenRepositoryImpl] covering initialization, transactional economy guards,
 * free recovery, duplicate-harvest prevention, offline reload, rollback, and reset.
 */
class GardenRepositoryImplTest {

    private var fakeNowMs: Long = 10_000L
    private val timeProvider = TimeProvider { fakeNowMs }
    private val growthCalculator = GrowthCalculator(timeProvider)
    private val gardenRules = GardenRules(growthCalculator)

    private fun createRepository(
        store: InMemoryGardenStore = InMemoryGardenStore(),
    ): Pair<InMemoryGardenStore, GardenRepositoryImpl> {
        val repo = GardenRepositoryImpl(
            gardenStateDao = store.stateDao,
            gardenPlotDao = store.plotDao,
            plantStatDao = store.statDao,
            gardenRules = gardenRules,
            transactionRunner = store,
        )
        return store to repo
    }

    @Test
    fun ensureInitialized_seedsStarterDefaultsAndIsIdempotent() = runTest {
        val (store, repo) = createRepository()

        repo.ensureInitialized()
        repo.selectSeed(PlantType.TOMATO)
        repo.plantSeed(plotIndex = 0, plantType = PlantType.CARROT, nowEpochMs = 1_000L)
        repo.ensureInitialized()

        val state = repo.observeGardenState().first()
        val stats = repo.observePlantStats().first()

        assertEquals(45, state.coins)
        assertEquals(PlantType.TOMATO, state.selectedPlant)
        assertEquals(PlantCatalog.PLOT_COUNT, state.plots.size)
        assertEquals(PlantType.CARROT, state.plots[0].plantType)
        assertEquals(PlantType.entries.size, stats.size)
        assertTrue(stats.all { !it.discovered && it.harvestCount == 0 && it.firstHarvestedAtEpochMs == null })
        assertEquals(45, store.stateDao.getState()?.coins)
    }

    @Test
    fun plantSeed_deductsExactCostAndPersistsTimestampsForEveryPlantType() = runTest {
        val (_, repo) = createRepository()
        repo.ensureInitialized()

        // Starting 50 coins -> plant Carrot (5) -> 45, then Strawberry (10) -> 35,
        // Sunflower (15) -> 20, Tomato (20) -> 0.
        val plants = listOf(
            0 to PlantType.CARROT,
            1 to PlantType.STRAWBERRY,
            2 to PlantType.SUNFLOWER,
            3 to PlantType.TOMATO,
        )
        var expectedCoins = PlantCatalog.STARTING_COINS
        plants.forEachIndexed { offset, (plotIndex, plantType) ->
            val plantedAt = 1_000L + offset * 100L
            val result = repo.plantSeed(plotIndex = plotIndex, plantType = plantType, nowEpochMs = plantedAt)
            val cost = PlantCatalog.configFor(plantType).seedCost
            expectedCoins -= cost
            assertEquals(
                PlotActionResult.Planted(
                    plotIndex = plotIndex,
                    plantType = plantType,
                    costPaid = cost,
                    usedFreeRecovery = false,
                    remainingCoins = expectedCoins,
                ),
                result,
            )
        }

        val state = repo.observeGardenState().first()
        assertEquals(0, state.coins)
        assertEquals(1_000L, state.plots[0].plantedAtEpochMs)
        assertEquals(1_300L, state.plots[3].plantedAtEpochMs)
        assertNull(state.plots[0].wateredAtEpochMs)
    }

    @Test
    fun plantSeed_insufficientCoins_neverProducesNegativeBalance() = runTest {
        val (_, repo) = createRepository()
        repo.ensureInitialized()

        // Spend 30 on Pumpkin -> 20 left. Attempt another Pumpkin (30) -> rejected.
        val first = repo.plantSeed(plotIndex = 0, plantType = PlantType.PUMPKIN, nowEpochMs = 1_000L)
        assertTrue(first is PlotActionResult.Planted)

        val second = repo.plantSeed(plotIndex = 1, plantType = PlantType.PUMPKIN, nowEpochMs = 1_100L)
        assertEquals(
            PlotActionResult.InsufficientCoins(
                plantType = PlantType.PUMPKIN,
                requiredCoins = 30,
                availableCoins = 20,
            ),
            second,
        )

        val state = repo.observeGardenState().first()
        assertEquals(20, state.coins)
        assertTrue(state.plots[1].isEmpty)
    }

    @Test
    fun plantSeed_freeRecoveryCarrotWorksWhenCoinsBelowFiveAndAllPlotsEmpty() = runTest {
        val (store, repo) = createRepository()
        repo.ensureInitialized()
        store.stateDao.updateCoins(coins = 3)

        // Paid Strawberry still blocked.
        val strawberryResult = repo.plantSeed(
            plotIndex = 0,
            plantType = PlantType.STRAWBERRY,
            nowEpochMs = 1_000L,
        )
        assertEquals(
            PlotActionResult.InsufficientCoins(
                plantType = PlantType.STRAWBERRY,
                requiredCoins = 10,
                availableCoins = 3,
            ),
            strawberryResult,
        )

        // Free recovery Carrot succeeds with costPaid = 0 and keeps coins = 3.
        val recoveryResult = repo.plantSeed(
            plotIndex = 0,
            plantType = PlantType.CARROT,
            nowEpochMs = 1_100L,
        )
        assertEquals(
            PlotActionResult.Planted(
                plotIndex = 0,
                plantType = PlantType.CARROT,
                costPaid = 0,
                usedFreeRecovery = true,
                remainingCoins = 3,
            ),
            recoveryResult,
        )

        // Second Carrot while plot 0 is occupied is no longer free and must not go negative.
        val secondResult = repo.plantSeed(
            plotIndex = 1,
            plantType = PlantType.CARROT,
            nowEpochMs = 1_200L,
        )
        assertEquals(
            PlotActionResult.InsufficientCoins(
                plantType = PlantType.CARROT,
                requiredCoins = 5,
                availableCoins = 3,
            ),
            secondResult,
        )
        assertEquals(3, repo.observeGardenState().first().coins)
    }

    @Test
    fun plantAndWater_rejectInvalidPlotIndexOccupiedPlotAndDuplicateWatering() = runTest {
        val (_, repo) = createRepository()
        repo.ensureInitialized()

        assertEquals(
            PlotActionResult.InvalidPlotIndex(-1),
            repo.plantSeed(plotIndex = -1, plantType = PlantType.CARROT, nowEpochMs = 100L),
        )
        assertEquals(
            PlotActionResult.PlotEmpty(0),
            repo.waterPlot(plotIndex = 0, nowEpochMs = 100L),
        )

        repo.plantSeed(plotIndex = 0, plantType = PlantType.CARROT, nowEpochMs = 100L)
        assertEquals(
            PlotActionResult.PlotOccupied(plotIndex = 0, existingPlant = PlantType.CARROT),
            repo.plantSeed(plotIndex = 0, plantType = PlantType.STRAWBERRY, nowEpochMs = 200L),
        )

        assertEquals(
            PlotActionResult.Watered(
                plotIndex = 0,
                plantType = PlantType.CARROT,
                wateredAtEpochMs = 300L,
            ),
            repo.waterPlot(plotIndex = 0, nowEpochMs = 300L),
        )
        assertEquals(
            PlotActionResult.AlreadyWatered(plotIndex = 0, plantType = PlantType.CARROT),
            repo.waterPlot(plotIndex = 0, nowEpochMs = 400L),
        )
    }

    @Test
    fun harvestPlot_guardsAgainstUnwateredAndGrowingPlots() = runTest {
        val (_, repo) = createRepository()
        repo.ensureInitialized()

        assertEquals(
            PlotActionResult.PlotEmpty(0),
            repo.harvestPlot(plotIndex = 0, nowEpochMs = 1_000L),
        )

        repo.plantSeed(plotIndex = 0, plantType = PlantType.CARROT, nowEpochMs = 1_000L)
        val unwateredResult = repo.harvestPlot(plotIndex = 0, nowEpochMs = 2_000L)
        assertEquals(
            PlotActionResult.NotReadyToHarvest(
                plotIndex = 0,
                plantType = PlantType.CARROT,
                currentStage = PlotStage.PLANTED_SEED,
                remainingMs = 30_000L,
            ),
            unwateredResult,
        )

        repo.waterPlot(plotIndex = 0, nowEpochMs = 2_000L)
        // 1ms before 30_000ms duration finishes -> MATURE, 1ms remaining.
        val almostReady = repo.harvestPlot(plotIndex = 0, nowEpochMs = 31_999L)
        assertEquals(
            PlotActionResult.NotReadyToHarvest(
                plotIndex = 0,
                plantType = PlantType.CARROT,
                currentStage = PlotStage.MATURE,
                remainingMs = 1L,
            ),
            almostReady,
        )
        assertEquals(45, repo.observeGardenState().first().coins)
    }

    @Test
    fun harvestPlot_clearsPlotAwardsCoinsUpdatesStatsAndPreventsDoubleHarvest() = runTest {
        val (_, repo) = createRepository()
        repo.ensureInitialized()

        // First harvest of Carrot: +10 coins, discovered = true, harvestCount = 1.
        repo.plantSeed(plotIndex = 2, plantType = PlantType.CARROT, nowEpochMs = 1_000L)
        repo.waterPlot(plotIndex = 2, nowEpochMs = 2_000L)

        val firstHarvest = repo.harvestPlot(plotIndex = 2, nowEpochMs = 32_000L)
        assertEquals(
            PlotActionResult.Harvested(
                plotIndex = 2,
                plantType = PlantType.CARROT,
                rewardCoins = 10,
                newCoinBalance = 55,
                isFirstDiscovery = true,
            ),
            firstHarvest,
        )

        // Sequential duplicate harvest on same plot must fail and award nothing.
        val duplicateHarvest = repo.harvestPlot(plotIndex = 2, nowEpochMs = 32_050L)
        assertEquals(PlotActionResult.PlotEmpty(2), duplicateHarvest)
        assertEquals(55, repo.observeGardenState().first().coins)

        // Second harvest of Carrot preserves firstHarvestedAtEpochMs and sets isFirstDiscovery = false.
        repo.plantSeed(plotIndex = 2, plantType = PlantType.CARROT, nowEpochMs = 40_000L)
        repo.waterPlot(plotIndex = 2, nowEpochMs = 41_000L)
        val secondHarvest = repo.harvestPlot(plotIndex = 2, nowEpochMs = 71_000L)
        assertEquals(
            PlotActionResult.Harvested(
                plotIndex = 2,
                plantType = PlantType.CARROT,
                rewardCoins = 10,
                newCoinBalance = 60,
                isFirstDiscovery = false,
            ),
            secondHarvest,
        )

        val carrotStat = repo.observePlantStats().first().first { it.plantType == PlantType.CARROT }
        assertTrue(carrotStat.discovered)
        assertEquals(2, carrotStat.harvestCount)
        assertEquals(32_000L, carrotStat.firstHarvestedAtEpochMs)
    }

    @Test
    fun harvestPlot_concurrentHarvestAttemptsAwardCoinsExactlyOnce() = runTest {
        val (_, repo) = createRepository()
        repo.ensureInitialized()

        repo.plantSeed(plotIndex = 4, plantType = PlantType.STRAWBERRY, nowEpochMs = 1_000L)
        repo.waterPlot(plotIndex = 4, nowEpochMs = 2_000L)

        val results = coroutineScope {
            List(5) {
                async {
                    repo.harvestPlot(plotIndex = 4, nowEpochMs = 62_000L)
                }
            }.awaitAll()
        }

        val successes = results.filterIsInstance<PlotActionResult.Harvested>()
        val emptyResults = results.filterIsInstance<PlotActionResult.PlotEmpty>()

        assertEquals(1, successes.size)
        assertEquals(4, emptyResults.size)
        assertEquals(60, repo.observeGardenState().first().coins)
        val stat = repo.observePlantStats().first().first { it.plantType == PlantType.STRAWBERRY }
        assertEquals(1, stat.harvestCount)
    }

    @Test
    fun offlineReload_preservesCoinsSelectionTimestampsAndStatsAcrossRestart() = runTest {
        val (store, firstSessionRepo) = createRepository()
        firstSessionRepo.ensureInitialized()
        firstSessionRepo.selectSeed(PlantType.SUNFLOWER)
        firstSessionRepo.plantSeed(plotIndex = 6, plantType = PlantType.SUNFLOWER, nowEpochMs = 5_000L)
        firstSessionRepo.waterPlot(plotIndex = 6, nowEpochMs = 6_000L)

        // Simulate process restart with a fresh repository instance over the same persisted store.
        val (_, restartedRepo) = createRepository(store)
        restartedRepo.ensureInitialized()

        val stateAfterRestart = restartedRepo.observeGardenState().first()
        assertEquals(35, stateAfterRestart.coins)
        assertEquals(PlantType.SUNFLOWER, stateAfterRestart.selectedPlant)
        assertEquals(PlantType.SUNFLOWER, stateAfterRestart.plots[6].plantType)
        assertEquals(5_000L, stateAfterRestart.plots[6].plantedAtEpochMs)
        assertEquals(6_000L, stateAfterRestart.plots[6].wateredAtEpochMs)

        // Advance time offline past 120s duration and harvest.
        val harvest = restartedRepo.harvestPlot(plotIndex = 6, nowEpochMs = 126_000L)
        assertEquals(
            PlotActionResult.Harvested(
                plotIndex = 6,
                plantType = PlantType.SUNFLOWER,
                rewardCoins = 30,
                newCoinBalance = 65,
                isFirstDiscovery = true,
            ),
            harvest,
        )
    }

    @Test
    fun resetGarden_restoresStarterStatePlotsAndStatsAtomically() = runTest {
        val (_, repo) = createRepository()
        repo.ensureInitialized()
        repo.selectSeed(PlantType.PUMPKIN)
        repo.plantSeed(plotIndex = 0, plantType = PlantType.CARROT, nowEpochMs = 1_000L)
        repo.waterPlot(plotIndex = 0, nowEpochMs = 1_500L)
        repo.harvestPlot(plotIndex = 0, nowEpochMs = 31_500L)
        repo.plantSeed(plotIndex = 1, plantType = PlantType.TOMATO, nowEpochMs = 32_000L)

        repo.resetGarden()

        val state = repo.observeGardenState().first()
        val stats = repo.observePlantStats().first()
        assertEquals(PlantCatalog.STARTING_COINS, state.coins)
        assertEquals(PlantCatalog.DEFAULT_SELECTED_PLANT, state.selectedPlant)
        assertTrue(state.plots.all { it.isEmpty })
        assertTrue(stats.all { !it.discovered && it.harvestCount == 0 && it.firstHarvestedAtEpochMs == null })
    }

    @Test
    fun transactionFailureDuringHarvest_rollsBackPlotClearAndCoins() = runTest {
        val (store, repo) = createRepository()
        repo.ensureInitialized()
        repo.plantSeed(plotIndex = 0, plantType = PlantType.CARROT, nowEpochMs = 1_000L)
        repo.waterPlot(plotIndex = 0, nowEpochMs = 2_000L)

        store.failNextUpdateCoins = true
        try {
            repo.harvestPlot(plotIndex = 0, nowEpochMs = 32_000L)
            fail("Expected simulated failure")
        } catch (expected: IllegalStateException) {
            assertEquals("Simulated updateCoins failure", expected.message)
        }

        // Plot must still hold the watered carrot and coins must stay 45.
        val state = repo.observeGardenState().first()
        assertEquals(45, state.coins)
        assertEquals(PlantType.CARROT, state.plots[0].plantType)
        assertEquals(2_000L, state.plots[0].wateredAtEpochMs)
        assertFalse(repo.observePlantStats().first().first { it.plantType == PlantType.CARROT }.discovered)
    }

    @Test
    fun observeGardenState_emitsUpdatedSnapshotsWithTurbine() = runTest {
        val (_, repo) = createRepository()
        repo.ensureInitialized()

        repo.observeGardenState().test {
            val initial = awaitItem()
            assertEquals(50, initial.coins)
            assertTrue(initial.plots[0].isEmpty)

            repo.plantSeed(plotIndex = 0, plantType = PlantType.CARROT, nowEpochMs = 1_000L)
            var afterPlant = awaitItem()
            if (afterPlant.plots[0].isEmpty) {
                afterPlant = awaitItem()
            }
            assertEquals(45, afterPlant.coins)
            assertEquals(PlantType.CARROT, afterPlant.plots[0].plantType)

            cancelAndIgnoreRemainingEvents()
        }
    }
}
