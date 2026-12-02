package com.happypuppy.simpletinygarden.presentation.garden

import com.happypuppy.simpletinygarden.domain.engine.GardenRules
import com.happypuppy.simpletinygarden.domain.model.GardenPlot
import com.happypuppy.simpletinygarden.domain.model.GardenState
import com.happypuppy.simpletinygarden.domain.model.PlantCatalog
import com.happypuppy.simpletinygarden.domain.model.PlantStat
import com.happypuppy.simpletinygarden.domain.model.PlantType
import com.happypuppy.simpletinygarden.domain.model.PlotActionResult
import com.happypuppy.simpletinygarden.domain.repository.GardenRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * In-memory [GardenRepository] fake for deterministic ViewModel unit tests.
 */
class FakeGardenRepository(
    private val gardenRules: GardenRules,
    initialState: GardenState = GardenState(),
) : GardenRepository {

    private val stateFlow = MutableStateFlow(initialState)
    private val statsFlow = MutableStateFlow(
        PlantType.entries.map { plantType -> PlantStat(plantType = plantType) },
    )

    var ensureInitializedCalls: Int = 0
        private set
    var selectSeedCalls: Int = 0
        private set
    var plantCalls: Int = 0
        private set
    var waterCalls: Int = 0
        private set
    var harvestCalls: Int = 0
        private set
    var resetCalls: Int = 0
        private set

    /** Optional gate awaited inside [harvestPlot] to test concurrent double-tap guards. */
    var harvestGate: CompletableDeferred<Unit>? = null

    override fun observeGardenState(): Flow<GardenState> = stateFlow.asStateFlow()

    override fun observePlantStats(): Flow<List<PlantStat>> = statsFlow.asStateFlow()

    override suspend fun ensureInitialized() {
        ensureInitializedCalls += 1
    }

    override suspend fun selectSeed(plantType: PlantType) {
        selectSeedCalls += 1
        stateFlow.update { it.copy(selectedPlant = plantType) }
    }

    override suspend fun plantSeed(
        plotIndex: Int,
        plantType: PlantType,
        nowEpochMs: Long,
    ): PlotActionResult {
        plantCalls += 1
        val current = stateFlow.value
        val result = gardenRules.validatePlant(
            plotIndex = plotIndex,
            plantType = plantType,
            coins = current.coins,
            plots = current.plots,
        )
        if (result is PlotActionResult.Planted) {
            val updatedPlots = current.plots.map { plot ->
                if (plot.plotIndex == plotIndex) {
                    plot.copy(
                        plantType = plantType,
                        plantedAtEpochMs = nowEpochMs,
                        wateredAtEpochMs = null,
                    )
                } else {
                    plot
                }
            }
            stateFlow.value = current.copy(
                coins = result.remainingCoins,
                plots = updatedPlots,
            )
        }
        return result
    }

    override suspend fun waterPlot(
        plotIndex: Int,
        nowEpochMs: Long,
    ): PlotActionResult {
        waterCalls += 1
        val current = stateFlow.value
        val result = gardenRules.validateWater(
            plotIndex = plotIndex,
            plots = current.plots,
            nowEpochMs = nowEpochMs,
        )
        if (result is PlotActionResult.Watered) {
            val updatedPlots = current.plots.map { plot ->
                if (plot.plotIndex == plotIndex) {
                    plot.copy(wateredAtEpochMs = nowEpochMs)
                } else {
                    plot
                }
            }
            stateFlow.value = current.copy(plots = updatedPlots)
        }
        return result
    }

    override suspend fun harvestPlot(
        plotIndex: Int,
        nowEpochMs: Long,
    ): PlotActionResult {
        harvestCalls += 1
        harvestGate?.await()
        val current = stateFlow.value
        val targetPlant = current.plots.firstOrNull { it.plotIndex == plotIndex }?.plantType
        val currentStat = targetPlant?.let { plant ->
            statsFlow.value.firstOrNull { it.plantType == plant }
        }
        val result = gardenRules.validateHarvest(
            plotIndex = plotIndex,
            coins = current.coins,
            plots = current.plots,
            nowEpochMs = nowEpochMs,
            alreadyDiscovered = currentStat?.discovered == true,
        )
        if (result is PlotActionResult.Harvested) {
            val updatedPlots = current.plots.map { plot ->
                if (plot.plotIndex == plotIndex) {
                    GardenPlot(plotIndex = plotIndex)
                } else {
                    plot
                }
            }
            stateFlow.value = current.copy(
                coins = result.newCoinBalance,
                plots = updatedPlots,
            )
            statsFlow.update { stats ->
                stats.map { stat ->
                    if (stat.plantType == result.plantType) {
                        stat.copy(
                            discovered = true,
                            harvestCount = stat.harvestCount + 1,
                            firstHarvestedAtEpochMs = stat.firstHarvestedAtEpochMs ?: nowEpochMs,
                        )
                    } else {
                        stat
                    }
                }
            }
        }
        return result
    }

    override suspend fun resetGarden() {
        resetCalls += 1
        stateFlow.value = GardenState()
        statsFlow.value = PlantType.entries.map { PlantStat(plantType = it) }
    }

    fun setState(coins: Int, selectedPlant: PlantType = stateFlow.value.selectedPlant, plots: List<GardenPlot> = stateFlow.value.plots) {
        stateFlow.value = GardenState(
            coins = coins,
            selectedPlant = selectedPlant,
            plots = plots,
        )
    }

    fun currentState(): GardenState = stateFlow.value
}
