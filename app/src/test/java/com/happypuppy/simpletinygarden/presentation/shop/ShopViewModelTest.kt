package com.happypuppy.simpletinygarden.presentation.shop

import app.cash.turbine.test
import com.happypuppy.simpletinygarden.domain.engine.GardenRules
import com.happypuppy.simpletinygarden.domain.engine.GrowthCalculator
import com.happypuppy.simpletinygarden.domain.model.GardenPlot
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
 * Unit tests for [ShopViewModel] covering catalog metadata, affordability calculations,
 * active seed selection syncing, Free Recovery Carrot support, and navigation events.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ShopViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val growthCalculator = GrowthCalculator(TimeProvider { 10_000L })
    private val gardenRules = GardenRules(growthCalculator)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialState_exposesAll5PlantsWithExpectedMetadataAndAffordability() = runTest(testDispatcher) {
        val repo = FakeGardenRepository(
            gardenRules = gardenRules,
            initialState = GardenState(coins = 18, selectedPlant = PlantType.CARROT),
        )
        val viewModel = ShopViewModel(gardenRepository = repo, gardenRules = gardenRules)
        runCurrent()

        val state = viewModel.uiState.value
        assertTrue(state.isLoaded)
        assertEquals(18, state.coins)
        assertEquals(PlantType.CARROT, state.selectedPlant)
        assertFalse(state.isFreeRecoveryActive)
        assertEquals(PlantCatalog.plants.size, state.items.size)
        assertEquals(1, repo.ensureInitializedCalls)

        val carrot = state.items.first { it.plantType == PlantType.CARROT }
        assertTrue(carrot.isSelected)
        assertTrue(carrot.isAffordable)
        assertEquals(5, carrot.effectiveCost)
        assertEquals(30_000L, carrot.growthDurationMs)
        assertEquals(10, carrot.harvestReward)
        assertEquals(5, carrot.netProfit)
        assertEquals(0, carrot.coinsShort)

        val sunflower = state.items.first { it.plantType == PlantType.SUNFLOWER }
        assertTrue(sunflower.isAffordable)
        assertEquals(15, sunflower.effectiveCost)

        val tomato = state.items.first { it.plantType == PlantType.TOMATO }
        assertFalse(tomato.isAffordable)
        assertEquals(20, tomato.effectiveCost)
        assertEquals(2, tomato.coinsShort)

        val pumpkin = state.items.first { it.plantType == PlantType.PUMPKIN }
        assertFalse(pumpkin.isAffordable)
        assertEquals(12, pumpkin.coinsShort)
    }

    @Test
    fun selectingAffordableSeed_updatesRepositoryAndEmitsSeedSelectedEvent() = runTest(testDispatcher) {
        val repo = FakeGardenRepository(
            gardenRules = gardenRules,
            initialState = GardenState(coins = 50, selectedPlant = PlantType.CARROT),
        )
        val viewModel = ShopViewModel(gardenRepository = repo, gardenRules = gardenRules)
        runCurrent()

        viewModel.events.test {
            viewModel.onAction(ShopAction.OnSelectSeed(PlantType.TOMATO))
            runCurrent()

            assertEquals(ShopEvent.SeedSelected(PlantType.TOMATO), awaitItem())
            assertEquals(PlantType.TOMATO, viewModel.uiState.value.selectedPlant)
            assertEquals(PlantType.TOMATO, repo.currentState().selectedPlant)
            assertEquals(1, repo.selectSeedCalls)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun selectingUnaffordableSeed_keepsPreviousSeedAndEmitsUnaffordableEvent() = runTest(testDispatcher) {
        val repo = FakeGardenRepository(
            gardenRules = gardenRules,
            initialState = GardenState(coins = 12, selectedPlant = PlantType.CARROT),
        )
        val viewModel = ShopViewModel(gardenRepository = repo, gardenRules = gardenRules)
        runCurrent()

        viewModel.events.test {
            viewModel.onAction(ShopAction.OnSelectSeed(PlantType.PUMPKIN))
            runCurrent()

            assertEquals(
                ShopEvent.SeedUnaffordable(
                    plantType = PlantType.PUMPKIN,
                    requiredCoins = 30,
                    availableCoins = 12,
                    coinsShort = 18,
                ),
                awaitItem(),
            )
            assertEquals(PlantType.CARROT, viewModel.uiState.value.selectedPlant)
            assertEquals(PlantType.CARROT, repo.currentState().selectedPlant)
            assertEquals(0, repo.selectSeedCalls)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun freeRecoveryActive_allowsSelectingCarrotAtZeroCost() = runTest(testDispatcher) {
        val repo = FakeGardenRepository(
            gardenRules = gardenRules,
            initialState = GardenState(coins = 2, selectedPlant = PlantType.STRAWBERRY),
        )
        val viewModel = ShopViewModel(gardenRepository = repo, gardenRules = gardenRules)
        runCurrent()

        val state = viewModel.uiState.value
        assertTrue(state.isFreeRecoveryActive)
        val carrot = state.items.first { it.plantType == PlantType.CARROT }
        assertTrue(carrot.isFreeRecovery)
        assertTrue(carrot.isAffordable)
        assertEquals(0, carrot.effectiveCost)
        assertEquals(0, carrot.coinsShort)

        viewModel.events.test {
            viewModel.onAction(ShopAction.OnSelectSeed(PlantType.CARROT))
            runCurrent()

            assertEquals(ShopEvent.SeedSelected(PlantType.CARROT), awaitItem())
            assertEquals(PlantType.CARROT, repo.currentState().selectedPlant)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun lowCoinsWithOccupiedPlot_doesNotActivateFreeRecovery() = runTest(testDispatcher) {
        val plots = GardenState().plots.map { plot ->
            if (plot.plotIndex == 0) {
                GardenPlot(plotIndex = 0, plantType = PlantType.CARROT, plantedAtEpochMs = 1_000L)
            } else {
                plot
            }
        }
        val repo = FakeGardenRepository(
            gardenRules = gardenRules,
            initialState = GardenState(coins = 2, selectedPlant = PlantType.CARROT, plots = plots),
        )
        val viewModel = ShopViewModel(gardenRepository = repo, gardenRules = gardenRules)
        runCurrent()

        val state = viewModel.uiState.value
        assertFalse(state.isFreeRecoveryActive)
        val carrot = state.items.first { it.plantType == PlantType.CARROT }
        assertFalse(carrot.isFreeRecovery)
        assertFalse(carrot.isAffordable)
        assertEquals(3, carrot.coinsShort)
    }

    @Test
    fun goToGardenClick_emitsNavigateToGardenEvent() = runTest(testDispatcher) {
        val repo = FakeGardenRepository(gardenRules = gardenRules)
        val viewModel = ShopViewModel(gardenRepository = repo, gardenRules = gardenRules)
        runCurrent()

        viewModel.events.test {
            viewModel.onAction(ShopAction.OnGoToGardenClick)
            assertEquals(ShopEvent.NavigateToGarden, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }
}
