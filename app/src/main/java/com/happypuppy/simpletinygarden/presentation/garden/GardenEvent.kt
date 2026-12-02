package com.happypuppy.simpletinygarden.presentation.garden

import com.happypuppy.simpletinygarden.domain.model.PlantType
import com.happypuppy.simpletinygarden.domain.model.PlotStage

/**
 * One-time feedback and navigation events emitted by [GardenViewModel].
 */
sealed interface GardenEvent {
    data class PlotPlanted(
        val plotIndex: Int,
        val plantType: PlantType,
        val costPaid: Int,
        val usedFreeRecovery: Boolean,
    ) : GardenEvent

    data class PlotWatered(
        val plotIndex: Int,
        val plantType: PlantType,
    ) : GardenEvent

    data class PlotHarvested(
        val plotIndex: Int,
        val plantType: PlantType,
        val rewardCoins: Int,
        val newCoinBalance: Int,
        val isFirstDiscovery: Boolean,
    ) : GardenEvent

    data class PlotStillGrowing(
        val plotIndex: Int,
        val plantType: PlantType,
        val stage: PlotStage,
        val remainingMs: Long,
    ) : GardenEvent

    data class InsufficientCoins(
        val plantType: PlantType,
        val requiredCoins: Int,
        val availableCoins: Int,
        val isFreeRecoveryActive: Boolean,
    ) : GardenEvent

    data object NavigateToShop : GardenEvent
    data object NavigateToCollection : GardenEvent
    data object NavigateToSettings : GardenEvent
}
