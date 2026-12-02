package com.happypuppy.simpletinygarden.domain.model

/**
 * Typed outcome of validating or executing an action on a garden plot.
 */
sealed interface PlotActionResult {
    data class Planted(
        val plotIndex: Int,
        val plantType: PlantType,
        val costPaid: Int,
        val usedFreeRecovery: Boolean,
        val remainingCoins: Int,
    ) : PlotActionResult

    data class Watered(
        val plotIndex: Int,
        val plantType: PlantType,
        val wateredAtEpochMs: Long,
    ) : PlotActionResult

    data class Harvested(
        val plotIndex: Int,
        val plantType: PlantType,
        val rewardCoins: Int,
        val newCoinBalance: Int,
        val isFirstDiscovery: Boolean,
        val isGolden: Boolean = false,
    ) : PlotActionResult

    data class StillGrowing(
        val plotIndex: Int,
        val plantType: PlantType,
        val stage: PlotStage,
        val remainingMs: Long,
    ) : PlotActionResult

    data class InsufficientCoins(
        val plantType: PlantType,
        val requiredCoins: Int,
        val availableCoins: Int,
    ) : PlotActionResult

    data class PlotOccupied(
        val plotIndex: Int,
        val existingPlant: PlantType,
    ) : PlotActionResult

    data class PlotEmpty(
        val plotIndex: Int,
    ) : PlotActionResult

    data class AlreadyWatered(
        val plotIndex: Int,
        val plantType: PlantType,
    ) : PlotActionResult

    data class NotReadyToHarvest(
        val plotIndex: Int,
        val plantType: PlantType,
        val currentStage: PlotStage,
        val remainingMs: Long,
    ) : PlotActionResult

    data class InvalidPlotIndex(
        val plotIndex: Int,
    ) : PlotActionResult
}
