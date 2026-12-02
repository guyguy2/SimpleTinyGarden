package com.happypuppy.simpletinygarden.presentation.shop

import androidx.compose.runtime.Immutable
import com.happypuppy.simpletinygarden.domain.model.PlantCatalog
import com.happypuppy.simpletinygarden.domain.model.PlantType

/**
 * Immutable UI representation of a single plant entry in the Seed Shop.
 */
@Immutable
data class ShopSeedItemUi(
    val plantType: PlantType,
    val baseCost: Int,
    val effectiveCost: Int,
    val growthDurationMs: Long,
    val harvestReward: Int,
    val netProfit: Int,
    val isSelected: Boolean,
    val isAffordable: Boolean,
    val coinsShort: Int,
    val isFreeRecovery: Boolean,
)

/**
 * Immutable UI state rendered by [ShopScreen].
 */
@Immutable
data class ShopUiState(
    val isLoaded: Boolean = false,
    val coins: Int = PlantCatalog.STARTING_COINS,
    val selectedPlant: PlantType = PlantCatalog.DEFAULT_SELECTED_PLANT,
    val isFreeRecoveryActive: Boolean = false,
    val items: List<ShopSeedItemUi> = defaultItems(),
) {
    companion object {
        fun defaultItems(
            coins: Int = PlantCatalog.STARTING_COINS,
            selectedPlant: PlantType = PlantCatalog.DEFAULT_SELECTED_PLANT,
            freeRecoveryActive: Boolean = false,
        ): List<ShopSeedItemUi> = PlantCatalog.plants.map { config ->
            val isFree = freeRecoveryActive && config.type == PlantCatalog.RECOVERY_PLANT
            val effectiveCost = if (isFree) 0 else config.seedCost
            ShopSeedItemUi(
                plantType = config.type,
                baseCost = config.seedCost,
                effectiveCost = effectiveCost,
                growthDurationMs = config.growthDurationMs,
                harvestReward = config.harvestReward,
                netProfit = config.harvestReward - effectiveCost,
                isSelected = config.type == selectedPlant,
                isAffordable = coins >= effectiveCost,
                coinsShort = (effectiveCost - coins).coerceAtLeast(0),
                isFreeRecovery = isFree,
            )
        }
    }
}
