package com.happypuppy.simpletinygarden.presentation.garden

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.happypuppy.simpletinygarden.domain.engine.GardenRules
import com.happypuppy.simpletinygarden.domain.engine.GrowthCalculator
import com.happypuppy.simpletinygarden.domain.engine.PlotTapAction
import com.happypuppy.simpletinygarden.domain.model.GardenState
import com.happypuppy.simpletinygarden.domain.model.PlantCatalog
import com.happypuppy.simpletinygarden.domain.model.PlantType
import com.happypuppy.simpletinygarden.domain.model.PlotActionResult
import com.happypuppy.simpletinygarden.domain.model.PlotStage
import com.happypuppy.simpletinygarden.domain.repository.GardenRepository
import com.happypuppy.simpletinygarden.domain.time.TimeProvider
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * MVI ViewModel coordinating the 3x3 garden grid, lifecycle-aware 1-second growth ticker,
 * direct-pay plot interactions, Free Recovery Carrot guidance, and [SavedStateHandle] restoration.
 */
class GardenViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val gardenRepository: GardenRepository,
    private val timeProvider: TimeProvider,
    private val growthCalculator: GrowthCalculator,
    private val gardenRules: GardenRules,
    private val tickIntervalMs: Long = DEFAULT_TICK_INTERVAL_MS,
) : ViewModel() {

    private val initialSelectedPlant: PlantType =
        PlantType.fromIdOrDefault(savedStateHandle.get<String>(KEY_SELECTED_PLANT))
    private val initialInspectedPlot: Int? = savedStateHandle.get<Int>(KEY_LAST_INSPECTED_PLOT)

    private val persistedGardenState = MutableStateFlow<GardenState?>(null)
    private val tickNowMs = MutableStateFlow(timeProvider.nowEpochMs())
    private val lastInspectedPlot = MutableStateFlow(initialInspectedPlot)
    private val inFlightPlotIndices = mutableSetOf<Int>()
    private var tickerJob: Job? = null

    private val _events = Channel<GardenEvent>(Channel.BUFFERED)
    val events: Flow<GardenEvent> = _events.receiveAsFlow()

    val uiState: StateFlow<GardenUiState> = combine(
        persistedGardenState,
        tickNowMs,
        lastInspectedPlot,
    ) { gardenState, nowEpochMs, inspectedPlotIndex ->
        if (gardenState == null) {
            buildUiState(
                gardenState = GardenState(selectedPlant = initialSelectedPlant),
                nowEpochMs = nowEpochMs,
                isLoaded = false,
                lastInspectedPlotIndex = inspectedPlotIndex,
            )
        } else {
            buildUiState(
                gardenState = gardenState,
                nowEpochMs = nowEpochMs,
                isLoaded = true,
                lastInspectedPlotIndex = inspectedPlotIndex,
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = buildUiState(
            gardenState = GardenState(selectedPlant = initialSelectedPlant),
            nowEpochMs = tickNowMs.value,
            isLoaded = false,
            lastInspectedPlotIndex = initialInspectedPlot,
        ),
    )

    init {
        viewModelScope.launch {
            gardenRepository.ensureInitialized()
            gardenRepository.observeGardenState().collect { gardenState ->
                persistedGardenState.value = gardenState
                savedStateHandle[KEY_SELECTED_PLANT] = gardenState.selectedPlant.name
            }
        }
    }

    /** Processes user interactions and lifecycle transitions for the Garden screen. */
    fun onAction(action: GardenAction) {
        when (action) {
            is GardenAction.OnPlotTap -> handlePlotTap(action.plotIndex)
            is GardenAction.OnSelectSeed -> handleSelectSeed(action.plantType)
            GardenAction.OnOpenShopClick -> sendNavigationEvent(GardenEvent.NavigateToShop)
            GardenAction.OnOpenCollectionClick -> sendNavigationEvent(GardenEvent.NavigateToCollection)
            GardenAction.OnOpenSettingsClick -> sendNavigationEvent(GardenEvent.NavigateToSettings)
            GardenAction.OnLifecycleStart -> startTickerAndRefresh()
            GardenAction.OnLifecycleStop -> stopTicker()
            GardenAction.OnRefresh -> {
                tickNowMs.value = timeProvider.nowEpochMs()
            }
        }
    }

    private fun startTickerAndRefresh() {
        tickNowMs.value = timeProvider.nowEpochMs()
        if (tickerJob?.isActive == true) return
        tickerJob = viewModelScope.launch {
            while (true) {
                delay(tickIntervalMs)
                tickNowMs.value = timeProvider.nowEpochMs()
            }
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    private fun handleSelectSeed(plantType: PlantType) {
        savedStateHandle[KEY_SELECTED_PLANT] = plantType.name
        viewModelScope.launch {
            gardenRepository.selectSeed(plantType)
        }
    }

    private fun handlePlotTap(plotIndex: Int) {
        if (!gardenRules.isValidPlotIndex(plotIndex)) return
        // Reject concurrent taps on the same plot while a transaction is in flight.
        if (!inFlightPlotIndices.add(plotIndex)) return

        viewModelScope.launch {
            try {
                val gardenState = persistedGardenState.value ?: run {
                    gardenRepository.ensureInitialized()
                    gardenRepository.observeGardenState().first()
                }
                val now = timeProvider.nowEpochMs()
                tickNowMs.value = now
                val plot = gardenState.plots.firstOrNull { it.plotIndex == plotIndex } ?: return@launch

                when (gardenRules.determineTapAction(plot = plot, nowEpochMs = now)) {
                    PlotTapAction.PLANT -> handlePlantAction(
                        plotIndex = plotIndex,
                        gardenState = gardenState,
                        nowEpochMs = now,
                    )
                    PlotTapAction.WATER -> handleWaterAction(
                        plotIndex = plotIndex,
                        nowEpochMs = now,
                    )
                    PlotTapAction.INSPECT -> {
                        val plantType = plot.plantType ?: return@launch
                        val growth = growthCalculator.calculate(plot = plot, nowEpochMs = now)
                        savedStateHandle[KEY_LAST_INSPECTED_PLOT] = plotIndex
                        lastInspectedPlot.value = plotIndex
                        _events.send(
                            GardenEvent.PlotStillGrowing(
                                plotIndex = plotIndex,
                                plantType = plantType,
                                stage = growth.stage,
                                remainingMs = growth.remainingMs,
                            ),
                        )
                    }
                    PlotTapAction.HARVEST -> handleHarvestAction(
                        plotIndex = plotIndex,
                        nowEpochMs = now,
                    )
                }
            } finally {
                inFlightPlotIndices.remove(plotIndex)
            }
        }
    }

    private suspend fun handlePlantAction(
        plotIndex: Int,
        gardenState: GardenState,
        nowEpochMs: Long,
    ) {
        when (val result = gardenRepository.plantSeed(plotIndex, gardenState.selectedPlant, nowEpochMs)) {
            is PlotActionResult.Planted -> {
                _events.send(
                    GardenEvent.PlotPlanted(
                        plotIndex = result.plotIndex,
                        plantType = result.plantType,
                        costPaid = result.costPaid,
                        usedFreeRecovery = result.usedFreeRecovery,
                    ),
                )
            }
            is PlotActionResult.InsufficientCoins -> {
                _events.send(
                    GardenEvent.InsufficientCoins(
                        plantType = result.plantType,
                        requiredCoins = result.requiredCoins,
                        availableCoins = result.availableCoins,
                        isFreeRecoveryActive = gardenRules.isFreeRecoveryActive(
                            coins = gardenState.coins,
                            plots = gardenState.plots,
                        ),
                    ),
                )
            }
            else -> Unit
        }
    }

    private suspend fun handleWaterAction(
        plotIndex: Int,
        nowEpochMs: Long,
    ) {
        val result = gardenRepository.waterPlot(plotIndex = plotIndex, nowEpochMs = nowEpochMs)
        if (result is PlotActionResult.Watered) {
            _events.send(
                GardenEvent.PlotWatered(
                    plotIndex = result.plotIndex,
                    plantType = result.plantType,
                ),
            )
        }
    }

    private suspend fun handleHarvestAction(
        plotIndex: Int,
        nowEpochMs: Long,
    ) {
        when (val result = gardenRepository.harvestPlot(plotIndex = plotIndex, nowEpochMs = nowEpochMs)) {
            is PlotActionResult.Harvested -> {
                if (lastInspectedPlot.value == plotIndex) {
                    lastInspectedPlot.value = null
                    savedStateHandle.remove<Int>(KEY_LAST_INSPECTED_PLOT)
                }
                _events.send(
                    GardenEvent.PlotHarvested(
                        plotIndex = result.plotIndex,
                        plantType = result.plantType,
                        rewardCoins = result.rewardCoins,
                        newCoinBalance = result.newCoinBalance,
                        isFirstDiscovery = result.isFirstDiscovery,
                    ),
                )
            }
            is PlotActionResult.NotReadyToHarvest -> {
                _events.send(
                    GardenEvent.PlotStillGrowing(
                        plotIndex = result.plotIndex,
                        plantType = result.plantType,
                        stage = result.currentStage,
                        remainingMs = result.remainingMs,
                    ),
                )
            }
            else -> Unit
        }
    }

    private fun sendNavigationEvent(event: GardenEvent) {
        viewModelScope.launch {
            _events.send(event)
        }
    }

    private fun buildUiState(
        gardenState: GardenState,
        nowEpochMs: Long,
        isLoaded: Boolean,
        lastInspectedPlotIndex: Int?,
    ): GardenUiState {
        val freeRecoveryActive = gardenRules.isFreeRecoveryActive(
            coins = gardenState.coins,
            plots = gardenState.plots,
        )
        val plotTiles = gardenState.plots.map { plot ->
            val growth = growthCalculator.calculate(plot = plot, nowEpochMs = nowEpochMs)
            PlotTileUi(
                plotIndex = plot.plotIndex,
                plantType = plot.plantType,
                stage = growth.stage,
                progress = growth.progress,
                remainingMs = growth.remainingMs,
                isWatered = plot.isWatered,
            )
        }
        val seedOptions = PlantCatalog.plants.map { config ->
            val effectiveCost = gardenRules.effectivePlantCost(
                plantType = config.type,
                coins = gardenState.coins,
                plots = gardenState.plots,
            )
            SeedOptionUi(
                plantType = config.type,
                baseCost = config.seedCost,
                effectiveCost = effectiveCost,
                harvestReward = config.harvestReward,
                growthDurationMs = config.growthDurationMs,
                isSelected = gardenState.selectedPlant == config.type,
                isAffordable = gardenState.coins >= effectiveCost,
                isFreeRecovery = freeRecoveryActive && config.type == PlantCatalog.RECOVERY_PLANT,
            )
        }
        val selectedOption = seedOptions.first { it.plantType == gardenState.selectedPlant }
        val guidance = resolveGuidance(
            plotTiles = plotTiles,
            selectedPlant = gardenState.selectedPlant,
            selectedOption = selectedOption,
            freeRecoveryActive = freeRecoveryActive,
        )

        return GardenUiState(
            isLoaded = isLoaded,
            coins = gardenState.coins,
            selectedPlant = gardenState.selectedPlant,
            plots = plotTiles,
            seedOptions = seedOptions,
            isFreeRecoveryActive = freeRecoveryActive,
            guidance = guidance,
            lastInspectedPlotIndex = lastInspectedPlotIndex,
        )
    }

    private fun resolveGuidance(
        plotTiles: List<PlotTileUi>,
        selectedPlant: PlantType,
        selectedOption: SeedOptionUi,
        freeRecoveryActive: Boolean,
    ): GardenGuidance {
        if (freeRecoveryActive) {
            return GardenGuidance.FreeRecoveryReady(
                isCarrotSelected = selectedPlant == PlantCatalog.RECOVERY_PLANT,
            )
        }
        val readyCount = plotTiles.count { it.stage == PlotStage.READY_TO_HARVEST }
        if (readyCount > 0) {
            return GardenGuidance.ReadyToHarvest(readyCount = readyCount)
        }
        val unwateredCount = plotTiles.count { it.stage == PlotStage.PLANTED_SEED }
        if (unwateredCount > 0) {
            return GardenGuidance.NeedsWater(unwateredCount = unwateredCount)
        }
        val growingPlots = plotTiles.filter {
            it.stage == PlotStage.SPROUT || it.stage == PlotStage.GROWING || it.stage == PlotStage.MATURE
        }
        if (growingPlots.isNotEmpty()) {
            return GardenGuidance.Growing(
                growingCount = growingPlots.size,
                soonestRemainingMs = growingPlots.minOf { it.remainingMs },
            )
        }
        return GardenGuidance.PlantFirstSeed(
            selectedPlant = selectedPlant,
            effectiveCost = selectedOption.effectiveCost,
            canAffordSelected = selectedOption.isAffordable,
        )
    }

    override fun onCleared() {
        stopTicker()
    }

    companion object {
        const val DEFAULT_TICK_INTERVAL_MS: Long = 1_000L
        const val KEY_SELECTED_PLANT: String = "selected_plant"
        const val KEY_LAST_INSPECTED_PLOT: String = "last_inspected_plot"
    }
}
