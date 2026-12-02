package com.happypuppy.simpletinygarden.domain.engine

import com.happypuppy.simpletinygarden.domain.model.GardenPlot
import com.happypuppy.simpletinygarden.domain.model.PlantCatalog
import com.happypuppy.simpletinygarden.domain.model.PlantType
import com.happypuppy.simpletinygarden.domain.model.PlotActionResult
import com.happypuppy.simpletinygarden.domain.model.PlotStage

/**
 * Primary gameplay action corresponding to tapping a plot in its current stage.
 */
enum class PlotTapAction {
    PLANT,
    WATER,
    INSPECT,
    HARVEST,
}

/**
 * Pure domain rules for seed affordability, free Carrot recovery, tap routing, and plot state transitions.
 */
class GardenRules(
    private val growthCalculator: GrowthCalculator,
) {
    /** Returns true if [plotIndex] is within the 3x3 grid bounds `0..8`. */
    fun isValidPlotIndex(plotIndex: Int): Boolean = plotIndex in 0 until PlantCatalog.PLOT_COUNT

    /**
     * Free recovery activates only when the player cannot afford the cheapest seed and all 9 plots
     * are empty, preventing any permanent coin soft-lock.
     */
    fun isFreeRecoveryActive(coins: Int, plots: List<GardenPlot>): Boolean =
        coins < PlantCatalog.cheapestSeedCost && plots.all { it.isEmpty }

    /**
     * Effective planting cost for [plantType], returning `0` for [PlantCatalog.RECOVERY_PLANT]
     * while free recovery is active and normal [PlantCatalog] seed cost otherwise.
     */
    fun effectivePlantCost(
        plantType: PlantType,
        coins: Int,
        plots: List<GardenPlot>,
    ): Int {
        val recovery = isFreeRecoveryActive(coins = coins, plots = plots)
        return if (recovery && plantType == PlantCatalog.RECOVERY_PLANT) {
            0
        } else {
            PlantCatalog.configFor(plantType).seedCost
        }
    }

    /** Returns true when [coins] covers [effectivePlantCost] for [plantType] given [plots]. */
    fun canAfford(
        plantType: PlantType,
        coins: Int,
        plots: List<GardenPlot>,
    ): Boolean = coins >= effectivePlantCost(plantType = plantType, coins = coins, plots = plots)

    /** Determines which gameplay action tapping [plot] triggers at [nowEpochMs]. */
    fun determineTapAction(plot: GardenPlot, nowEpochMs: Long): PlotTapAction =
        when (growthCalculator.calculate(plot = plot, nowEpochMs = nowEpochMs).stage) {
            PlotStage.EMPTY -> PlotTapAction.PLANT
            PlotStage.PLANTED_SEED -> PlotTapAction.WATER
            PlotStage.SPROUT, PlotStage.GROWING, PlotStage.MATURE -> PlotTapAction.INSPECT
            PlotStage.READY_TO_HARVEST -> PlotTapAction.HARVEST
        }

    /** Validates planting [plantType] into [plotIndex] given current [coins] and [plots]. */
    fun validatePlant(
        plotIndex: Int,
        plantType: PlantType,
        coins: Int,
        plots: List<GardenPlot>,
    ): PlotActionResult {
        if (!isValidPlotIndex(plotIndex)) {
            return PlotActionResult.InvalidPlotIndex(plotIndex)
        }
        val plot = plots.firstOrNull { it.plotIndex == plotIndex }
            ?: return PlotActionResult.InvalidPlotIndex(plotIndex)

        val existingPlant = plot.plantType
        if (existingPlant != null) {
            return PlotActionResult.PlotOccupied(plotIndex = plotIndex, existingPlant = existingPlant)
        }

        val recovery = isFreeRecoveryActive(coins = coins, plots = plots)
        val cost = effectivePlantCost(plantType = plantType, coins = coins, plots = plots)
        if (coins < cost) {
            return PlotActionResult.InsufficientCoins(
                plantType = plantType,
                requiredCoins = cost,
                availableCoins = coins,
            )
        }

        return PlotActionResult.Planted(
            plotIndex = plotIndex,
            plantType = plantType,
            costPaid = cost,
            usedFreeRecovery = recovery && plantType == PlantCatalog.RECOVERY_PLANT,
            remainingCoins = coins - cost,
        )
    }

    /** Validates watering [plotIndex] at [nowEpochMs]. */
    fun validateWater(
        plotIndex: Int,
        plots: List<GardenPlot>,
        nowEpochMs: Long,
    ): PlotActionResult {
        if (!isValidPlotIndex(plotIndex)) {
            return PlotActionResult.InvalidPlotIndex(plotIndex)
        }
        val plot = plots.firstOrNull { it.plotIndex == plotIndex }
            ?: return PlotActionResult.InvalidPlotIndex(plotIndex)

        val plantType = plot.plantType ?: return PlotActionResult.PlotEmpty(plotIndex)
        if (plot.wateredAtEpochMs != null) {
            return PlotActionResult.AlreadyWatered(plotIndex = plotIndex, plantType = plantType)
        }

        return PlotActionResult.Watered(
            plotIndex = plotIndex,
            plantType = plantType,
            wateredAtEpochMs = nowEpochMs,
        )
    }

    /** Validates harvesting [plotIndex] at [nowEpochMs] with current [coins] and discovery flag. */
    fun validateHarvest(
        plotIndex: Int,
        coins: Int,
        plots: List<GardenPlot>,
        nowEpochMs: Long,
        alreadyDiscovered: Boolean = false,
    ): PlotActionResult {
        if (!isValidPlotIndex(plotIndex)) {
            return PlotActionResult.InvalidPlotIndex(plotIndex)
        }
        val plot = plots.firstOrNull { it.plotIndex == plotIndex }
            ?: return PlotActionResult.InvalidPlotIndex(plotIndex)

        val plantType = plot.plantType ?: return PlotActionResult.PlotEmpty(plotIndex)
        val growth = growthCalculator.calculate(plot = plot, nowEpochMs = nowEpochMs)
        if (growth.stage != PlotStage.READY_TO_HARVEST) {
            return PlotActionResult.NotReadyToHarvest(
                plotIndex = plotIndex,
                plantType = plantType,
                currentStage = growth.stage,
                remainingMs = growth.remainingMs,
            )
        }

        val reward = PlantCatalog.configFor(plantType).harvestReward
        return PlotActionResult.Harvested(
            plotIndex = plotIndex,
            plantType = plantType,
            rewardCoins = reward,
            newCoinBalance = coins + reward,
            isFirstDiscovery = !alreadyDiscovered,
        )
    }
}
