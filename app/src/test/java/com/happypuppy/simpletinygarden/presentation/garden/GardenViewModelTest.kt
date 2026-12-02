package com.happypuppy.simpletinygarden.presentation.garden

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.happypuppy.simpletinygarden.domain.engine.GardenRules
import com.happypuppy.simpletinygarden.domain.engine.GrowthCalculator
import com.happypuppy.simpletinygarden.domain.model.GardenState
import com.happypuppy.simpletinygarden.domain.model.PlantCatalog
import com.happypuppy.simpletinygarden.domain.model.PlantType
import com.happypuppy.simpletinygarden.domain.model.PlotStage
import com.happypuppy.simpletinygarden.domain.time.TimeProvider
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for [GardenViewModel] covering starter state, full 1s-tick gameplay loop,
 * offline growth catch-up, Free Recovery Carrot, double-tap harvest guard, and SavedStateHandle.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class GardenViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private var fakeNowMs: Long = 10_000L
    private val timeProvider = TimeProvider { fakeNowMs }
    private val growthCalculator = GrowthCalculator(timeProvider)
    private val gardenRules = GardenRules(growthCalculator)
    private val activeViewModels = mutableListOf<GardenViewModel>()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeNowMs = 10_000L
    }

    @After
    fun tearDown() {
        activeViewModels.forEach { it.onAction(GardenAction.OnLifecycleStop) }
        activeViewModels.clear()
        Dispatchers.resetMain()
    }

    private fun createViewModel(
        repo: FakeGardenRepository = FakeGardenRepository(gardenRules),
        savedStateHandle: SavedStateHandle = SavedStateHandle(),
    ): GardenViewModel = GardenViewModel(
        savedStateHandle = savedStateHandle,
        gardenRepository = repo,
        timeProvider = timeProvider,
        growthCalculator = growthCalculator,
        gardenRules = gardenRules,
    ).also { activeViewModels.add(it) }

    @Test
    fun newPlayer_startsWith50CoinsCarrotSelectedAnd9EmptyPlots() = runTest(testDispatcher) {
        val repo = FakeGardenRepository(gardenRules)
        val viewModel = createViewModel(repo = repo)
        runCurrent()

        val state = viewModel.uiState.value
        assertTrue(state.isLoaded)
        assertEquals(PlantCatalog.STARTING_COINS, state.coins)
        assertEquals(PlantType.CARROT, state.selectedPlant)
        assertEquals(PlantCatalog.PLOT_COUNT, state.plots.size)
        assertTrue(state.plots.all { it.stage == PlotStage.EMPTY && it.plantType == null })
        assertEquals(PlantType.entries.size, state.seedOptions.size)
        assertFalse(state.isFreeRecoveryActive)
        assertEquals(
            GardenGuidance.PlantFirstSeed(
                selectedPlant = PlantType.CARROT,
                effectiveCost = 5,
                canAffordSelected = true,
            ),
            state.guidance,
        )
        assertEquals(1, repo.ensureInitializedCalls)
    }

    @Test
    fun fullGameplayLoop_withLiveOneSecondTicker_plantsWatersGrowsAndHarvests() = runTest(testDispatcher) {
        val repo = FakeGardenRepository(gardenRules)
        val viewModel = createViewModel(repo = repo)
        runCurrent()

        viewModel.events.test {
            viewModel.onAction(GardenAction.OnLifecycleStart)
            runCurrent()

            // 1. Tap empty plot 0 -> plants Carrot (-5 coins -> 45).
            viewModel.onAction(GardenAction.OnPlotTap(0))
            runCurrent()
            assertEquals(
                GardenEvent.PlotPlanted(
                    plotIndex = 0,
                    plantType = PlantType.CARROT,
                    costPaid = 5,
                    usedFreeRecovery = false,
                ),
                awaitItem(),
            )
            assertEquals(45, viewModel.uiState.value.coins)
            assertEquals(PlotStage.PLANTED_SEED, viewModel.uiState.value.plots[0].stage)
            assertEquals(GardenGuidance.NeedsWater(unwateredCount = 1), viewModel.uiState.value.guidance)

            // 2. Tap planted plot 0 -> waters it.
            viewModel.onAction(GardenAction.OnPlotTap(0))
            runCurrent()
            assertEquals(
                GardenEvent.PlotWatered(plotIndex = 0, plantType = PlantType.CARROT),
                awaitItem(),
            )
            assertEquals(PlotStage.SPROUT, viewModel.uiState.value.plots[0].stage)

            // 3. Advance 10s (33% of 30s) via live 1-second ticker -> GROWING.
            repeat(10) {
                fakeNowMs += 1_000L
                advanceTimeBy(1_000L)
                runCurrent()
            }
            assertEquals(PlotStage.GROWING, viewModel.uiState.value.plots[0].stage)
            assertEquals(20_000L, viewModel.uiState.value.plots[0].remainingMs)

            // Tapping growing plot emits non-blocking PlotStillGrowing feedback.
            viewModel.onAction(GardenAction.OnPlotTap(0))
            runCurrent()
            assertEquals(
                GardenEvent.PlotStillGrowing(
                    plotIndex = 0,
                    plantType = PlantType.CARROT,
                    stage = PlotStage.GROWING,
                    remainingMs = 20_000L,
                ),
                awaitItem(),
            )

            // 4. Advance 11s more (21s total, 70% of 30s) -> MATURE.
            repeat(11) {
                fakeNowMs += 1_000L
                advanceTimeBy(1_000L)
                runCurrent()
            }
            assertEquals(PlotStage.MATURE, viewModel.uiState.value.plots[0].stage)

            // 5. Advance final 9s (30s total) -> READY_TO_HARVEST.
            repeat(9) {
                fakeNowMs += 1_000L
                advanceTimeBy(1_000L)
                runCurrent()
            }
            assertEquals(PlotStage.READY_TO_HARVEST, viewModel.uiState.value.plots[0].stage)
            assertEquals(GardenGuidance.ReadyToHarvest(readyCount = 1), viewModel.uiState.value.guidance)

            // 6. Tap ready plot 0 -> harvests (+10 coins -> 55), clears plot, marks first discovery.
            viewModel.onAction(GardenAction.OnPlotTap(0))
            runCurrent()
            assertEquals(
                GardenEvent.PlotHarvested(
                    plotIndex = 0,
                    plantType = PlantType.CARROT,
                    rewardCoins = 10,
                    newCoinBalance = 55,
                    isFirstDiscovery = true,
                ),
                awaitItem(),
            )
            assertEquals(55, viewModel.uiState.value.coins)
            assertEquals(PlotStage.EMPTY, viewModel.uiState.value.plots[0].stage)

            viewModel.onAction(GardenAction.OnLifecycleStop)
            runCurrent()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun offlineGrowthCatchUp_recomputesReadyStageImmediatelyOnLifecycleStart() = runTest(testDispatcher) {
        val repo = FakeGardenRepository(gardenRules)
        val viewModel = createViewModel(repo = repo)
        runCurrent()

        viewModel.onAction(GardenAction.OnSelectSeed(PlantType.STRAWBERRY))
        runCurrent()
        viewModel.onAction(GardenAction.OnPlotTap(4))
        runCurrent()
        viewModel.onAction(GardenAction.OnPlotTap(4))
        runCurrent()
        assertEquals(PlotStage.SPROUT, viewModel.uiState.value.plots[4].stage)

        // Simulate app going to background while 60s Strawberry finishes growing offline.
        viewModel.onAction(GardenAction.OnLifecycleStop)
        runCurrent()
        fakeNowMs += 65_000L

        // Returning to foreground immediately refreshes timestamps without waiting for a tick.
        viewModel.onAction(GardenAction.OnLifecycleStart)
        runCurrent()
        assertEquals(PlotStage.READY_TO_HARVEST, viewModel.uiState.value.plots[4].stage)
        assertEquals(0L, viewModel.uiState.value.plots[4].remainingMs)

        viewModel.events.test {
            // Drain setup Planted and Watered events before asserting harvest.
            assertTrue(awaitItem() is GardenEvent.PlotPlanted)
            assertTrue(awaitItem() is GardenEvent.PlotWatered)

            viewModel.onAction(GardenAction.OnPlotTap(4))
            runCurrent()
            assertEquals(
                GardenEvent.PlotHarvested(
                    plotIndex = 4,
                    plantType = PlantType.STRAWBERRY,
                    rewardCoins = 20,
                    newCoinBalance = 60,
                    isFirstDiscovery = true,
                ),
                awaitItem(),
            )
            viewModel.onAction(GardenAction.OnLifecycleStop)
            runCurrent()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun freeRecoveryCarrot_activatesWhenCoinsBelowFiveAndAllPlotsEmpty() = runTest(testDispatcher) {
        val repo = FakeGardenRepository(
            gardenRules = gardenRules,
            initialState = GardenState(coins = 3, selectedPlant = PlantType.STRAWBERRY),
        )
        val viewModel = createViewModel(repo = repo)
        runCurrent()

        val initial = viewModel.uiState.value
        assertTrue(initial.isFreeRecoveryActive)
        assertEquals(GardenGuidance.FreeRecoveryReady(isCarrotSelected = false), initial.guidance)
        val carrotOption = initial.seedOptions.first { it.plantType == PlantType.CARROT }
        assertTrue(carrotOption.isFreeRecovery)
        assertTrue(carrotOption.isAffordable)
        assertEquals(0, carrotOption.effectiveCost)

        viewModel.events.test {
            // Attempting to plant paid Strawberry emits InsufficientCoins with recovery flag.
            viewModel.onAction(GardenAction.OnPlotTap(0))
            runCurrent()
            assertEquals(
                GardenEvent.InsufficientCoins(
                    plantType = PlantType.STRAWBERRY,
                    requiredCoins = 10,
                    availableCoins = 3,
                    isFreeRecoveryActive = true,
                ),
                awaitItem(),
            )

            // Switch to Carrot -> banner tells player they can plant free Carrot.
            viewModel.onAction(GardenAction.OnSelectSeed(PlantType.CARROT))
            runCurrent()
            assertEquals(
                GardenGuidance.FreeRecoveryReady(isCarrotSelected = true),
                viewModel.uiState.value.guidance,
            )

            // Tap empty plot -> plants Carrot for 0 coins and preserves 3 coins.
            viewModel.onAction(GardenAction.OnPlotTap(0))
            runCurrent()
            assertEquals(
                GardenEvent.PlotPlanted(
                    plotIndex = 0,
                    plantType = PlantType.CARROT,
                    costPaid = 0,
                    usedFreeRecovery = true,
                ),
                awaitItem(),
            )
            assertEquals(3, viewModel.uiState.value.coins)
            assertFalse(viewModel.uiState.value.isFreeRecoveryActive)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun rapidDoubleTapHarvest_isGuardedAndAwardsCoinsExactlyOnce() = runTest(testDispatcher) {
        val repo = FakeGardenRepository(gardenRules)
        val viewModel = createViewModel(repo = repo)
        runCurrent()

        // Plant and water plot 0, then advance past Carrot growth duration.
        viewModel.onAction(GardenAction.OnPlotTap(0))
        runCurrent()
        viewModel.onAction(GardenAction.OnPlotTap(0))
        runCurrent()
        fakeNowMs += 35_000L
        viewModel.onAction(GardenAction.OnRefresh)
        runCurrent()
        assertEquals(PlotStage.READY_TO_HARVEST, viewModel.uiState.value.plots[0].stage)

        val gate = CompletableDeferred<Unit>()
        repo.harvestGate = gate

        viewModel.events.test {
            // Drain setup Planted and Watered events before testing double-tap harvest.
            assertTrue(awaitItem() is GardenEvent.PlotPlanted)
            assertTrue(awaitItem() is GardenEvent.PlotWatered)

            // Fire two rapid taps before the first harvest transaction completes.
            viewModel.onAction(GardenAction.OnPlotTap(0))
            runCurrent()
            viewModel.onAction(GardenAction.OnPlotTap(0))
            runCurrent()

            gate.complete(Unit)
            runCurrent()

            assertEquals(
                GardenEvent.PlotHarvested(
                    plotIndex = 0,
                    plantType = PlantType.CARROT,
                    rewardCoins = 10,
                    newCoinBalance = 55,
                    isFirstDiscovery = true,
                ),
                awaitItem(),
            )
            expectNoEvents()
            assertEquals(1, repo.harvestCalls)
            assertEquals(1, repo.plantCalls)
            assertEquals(55, viewModel.uiState.value.coins)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun savedStateHandle_persistsSelectedSeedAndLastInspectedPlotAcrossRecreation() = runTest(testDispatcher) {
        val savedStateHandle = SavedStateHandle()
        val repo = FakeGardenRepository(gardenRules)
        val firstViewModel = createViewModel(repo = repo, savedStateHandle = savedStateHandle)
        runCurrent()

        firstViewModel.onAction(GardenAction.OnSelectSeed(PlantType.TOMATO))
        runCurrent()
        firstViewModel.onAction(GardenAction.OnPlotTap(2))
        runCurrent()
        firstViewModel.onAction(GardenAction.OnPlotTap(2))
        runCurrent()
        fakeNowMs += 10_000L
        firstViewModel.onAction(GardenAction.OnPlotTap(2))
        runCurrent()

        assertEquals(PlantType.TOMATO.name, savedStateHandle.get<String>(GardenViewModel.KEY_SELECTED_PLANT))
        assertEquals(2, savedStateHandle.get<Int>(GardenViewModel.KEY_LAST_INSPECTED_PLOT))

        // Recreate ViewModel with the same SavedStateHandle (simulating process/config restoration).
        val restoredViewModel = createViewModel(repo = repo, savedStateHandle = savedStateHandle)
        assertEquals(PlantType.TOMATO, restoredViewModel.uiState.value.selectedPlant)
        assertEquals(2, restoredViewModel.uiState.value.lastInspectedPlotIndex)

        runCurrent()
        assertEquals(PlantType.TOMATO, restoredViewModel.uiState.value.selectedPlant)
        assertEquals(2, restoredViewModel.uiState.value.lastInspectedPlotIndex)

        // Harvesting the inspected plot clears lastInspectedPlotIndex.
        fakeNowMs += 180_000L
        restoredViewModel.onAction(GardenAction.OnPlotTap(2))
        runCurrent()
        assertNull(restoredViewModel.uiState.value.lastInspectedPlotIndex)
        assertFalse(savedStateHandle.contains(GardenViewModel.KEY_LAST_INSPECTED_PLOT))
    }

    @Test
    fun insufficientCoins_emitsFeedbackEventWithoutChangingCoinsOrPlot() = runTest(testDispatcher) {
        val repo = FakeGardenRepository(
            gardenRules = gardenRules,
            initialState = GardenState(coins = 10, selectedPlant = PlantType.TOMATO),
        )
        val viewModel = createViewModel(repo = repo)
        runCurrent()

        viewModel.events.test {
            viewModel.onAction(GardenAction.OnPlotTap(1))
            runCurrent()

            assertEquals(
                GardenEvent.InsufficientCoins(
                    plantType = PlantType.TOMATO,
                    requiredCoins = 20,
                    availableCoins = 10,
                    isFreeRecoveryActive = false,
                ),
                awaitItem(),
            )
            assertEquals(10, viewModel.uiState.value.coins)
            assertEquals(PlotStage.EMPTY, viewModel.uiState.value.plots[1].stage)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun navigationActions_emitMatchingNavigationEvents() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        runCurrent()

        viewModel.events.test {
            viewModel.onAction(GardenAction.OnOpenShopClick)
            assertEquals(GardenEvent.NavigateToShop, awaitItem())

            viewModel.onAction(GardenAction.OnOpenCollectionClick)
            assertEquals(GardenEvent.NavigateToCollection, awaitItem())

            viewModel.onAction(GardenAction.OnOpenSettingsClick)
            assertEquals(GardenEvent.NavigateToSettings, awaitItem())

            cancelAndIgnoreRemainingEvents()
        }
    }
}
