package com.happypuppy.simpletinygarden.presentation.collection

import com.happypuppy.simpletinygarden.domain.engine.GardenRules
import com.happypuppy.simpletinygarden.domain.engine.GrowthCalculator
import com.happypuppy.simpletinygarden.domain.model.GardenState
import com.happypuppy.simpletinygarden.domain.model.PlantCatalog
import com.happypuppy.simpletinygarden.domain.model.PlantType
import com.happypuppy.simpletinygarden.domain.time.TimeProvider
import com.happypuppy.simpletinygarden.presentation.garden.FakeGardenRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for [CollectionViewModel] verifying initial zero stats, immediate reactive updates
 * on first and repeat harvests, multi-plant aggregation, and reset handling.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CollectionViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private var fakeNowMs: Long = 10_000L
    private val growthCalculator = GrowthCalculator(TimeProvider { fakeNowMs })
    private val gardenRules = GardenRules(growthCalculator)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeNowMs = 10_000L
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialState_hasZeroDiscoveredAndFiveUndiscoveredEntries() = runTest(testDispatcher) {
        val repo = FakeGardenRepository(gardenRules = gardenRules)
        val viewModel = CollectionViewModel(gardenRepository = repo)
        runCurrent()

        val state = viewModel.uiState.value
        assertTrue(state.isLoaded)
        assertEquals(0, state.discoveredCount)
        assertEquals(PlantCatalog.plants.size, state.totalPlants)
        assertEquals(0, state.totalHarvests)
        assertEquals(0f, state.completionProgress, 0.0001f)
        assertEquals(PlantCatalog.plants.size, state.entries.size)
        assertTrue(state.entries.all { !it.discovered && it.harvestCount == 0 })
        assertEquals(1, repo.ensureInitializedCalls)
    }

    @Test
    fun harvestingNewAndRepeatPlants_updatesDiscoveryAndTotalsImmediately() = runTest(testDispatcher) {
        val repo = FakeGardenRepository(
            gardenRules = gardenRules,
            initialState = GardenState(coins = 100),
        )
        val viewModel = CollectionViewModel(gardenRepository = repo)
        runCurrent()

        // Plant, water, grow, and harvest Carrot (30s).
        repo.plantSeed(plotIndex = 0, plantType = PlantType.CARROT, nowEpochMs = fakeNowMs)
        repo.waterPlot(plotIndex = 0, nowEpochMs = fakeNowMs)
        fakeNowMs += 30_000L
        repo.harvestPlot(plotIndex = 0, nowEpochMs = fakeNowMs)
        runCurrent()

        val afterFirst = viewModel.uiState.value
        assertEquals(1, afterFirst.discoveredCount)
        assertEquals(1, afterFirst.totalHarvests)
        assertEquals(0.2f, afterFirst.completionProgress, 0.0001f)
        val carrotAfterFirst = afterFirst.entries.first { it.plantType == PlantType.CARROT }
        assertTrue(carrotAfterFirst.discovered)
        assertEquals(1, carrotAfterFirst.harvestCount)

        // Repeat harvest Carrot + first harvest Strawberry (60s).
        repo.plantSeed(plotIndex = 0, plantType = PlantType.CARROT, nowEpochMs = fakeNowMs)
        repo.waterPlot(plotIndex = 0, nowEpochMs = fakeNowMs)
        repo.plantSeed(plotIndex = 1, plantType = PlantType.STRAWBERRY, nowEpochMs = fakeNowMs)
        repo.waterPlot(plotIndex = 1, nowEpochMs = fakeNowMs)
        fakeNowMs += 60_000L
        repo.harvestPlot(plotIndex = 0, nowEpochMs = fakeNowMs)
        repo.harvestPlot(plotIndex = 1, nowEpochMs = fakeNowMs)
        runCurrent()

        val afterRepeat = viewModel.uiState.value
        assertEquals(2, afterRepeat.discoveredCount)
        assertEquals(3, afterRepeat.totalHarvests)
        assertEquals(0.4f, afterRepeat.completionProgress, 0.0001f)
        assertEquals(2, afterRepeat.entries.first { it.plantType == PlantType.CARROT }.harvestCount)
        assertEquals(1, afterRepeat.entries.first { it.plantType == PlantType.STRAWBERRY }.harvestCount)
        assertFalse(afterRepeat.entries.first { it.plantType == PlantType.PUMPKIN }.discovered)
    }

    @Test
    fun resetGarden_clearsCollectionProgressImmediately() = runTest(testDispatcher) {
        val repo = FakeGardenRepository(gardenRules = gardenRules)
        val viewModel = CollectionViewModel(gardenRepository = repo)
        runCurrent()

        repo.plantSeed(plotIndex = 0, plantType = PlantType.CARROT, nowEpochMs = fakeNowMs)
        repo.waterPlot(plotIndex = 0, nowEpochMs = fakeNowMs)
        fakeNowMs += 30_000L
        repo.harvestPlot(plotIndex = 0, nowEpochMs = fakeNowMs)
        runCurrent()
        assertEquals(1, viewModel.uiState.value.discoveredCount)

        repo.resetGarden()
        runCurrent()

        val afterReset = viewModel.uiState.value
        assertEquals(0, afterReset.discoveredCount)
        assertEquals(0, afterReset.totalHarvests)
        assertEquals(0f, afterReset.completionProgress, 0.0001f)
        assertTrue(afterReset.entries.all { !it.discovered && it.harvestCount == 0 })
    }
}
