package com.happypuppy.simpletinygarden.sim

import com.happypuppy.simpletinygarden.domain.model.MilestoneId
import com.happypuppy.simpletinygarden.domain.model.PlantType
import com.happypuppy.simpletinygarden.domain.model.PlotStage
import com.happypuppy.simpletinygarden.domain.model.UpgradeType

/**
 * One-shot simulation events drained each frame by audio, VFX, and HUD controllers.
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
        val isFirstDiscovery: Boolean,
        val isGolden: Boolean = false,
    ) : GardenEvent

    data class PlotInspected(
        val plotIndex: Int,
        val plantType: PlantType,
        val stage: PlotStage,
        val remainingMs: Long,
    ) : GardenEvent

    data class PlotBecameReady(
        val plotIndex: Int,
        val plantType: PlantType,
    ) : GardenEvent

    data class SeedSelected(
        val plantType: PlantType,
    ) : GardenEvent

    data class InsufficientCoins(
        val plantType: PlantType?,
        val requiredCoins: Int,
        val availableCoins: Int,
    ) : GardenEvent

    data class UpgradePurchased(
        val type: UpgradeType,
        val newLevel: Int,
        val costPaid: Int,
    ) : GardenEvent

    data class MilestoneUnlocked(
        val id: MilestoneId,
    ) : GardenEvent

    data class MilestoneClaimed(
        val id: MilestoneId,
        val rewardCoins: Int,
    ) : GardenEvent

    data class WaterAllTriggered(
        val wateredPlotIndices: List<Int>,
    ) : GardenEvent

    data class HarvestAllTriggered(
        val count: Int,
        val totalCoins: Int,
        val goldenCount: Int,
    ) : GardenEvent

    data object GardenReset : GardenEvent
}
