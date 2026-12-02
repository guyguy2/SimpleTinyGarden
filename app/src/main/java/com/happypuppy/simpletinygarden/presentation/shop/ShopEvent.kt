package com.happypuppy.simpletinygarden.presentation.shop

import com.happypuppy.simpletinygarden.domain.model.PlantType

/**
 * One-shot UI feedback and navigation events emitted by [ShopViewModel].
 */
sealed interface ShopEvent {
    data class SeedSelected(val plantType: PlantType) : ShopEvent
    data class SeedUnaffordable(
        val plantType: PlantType,
        val requiredCoins: Int,
        val availableCoins: Int,
        val coinsShort: Int,
    ) : ShopEvent
    data object NavigateToGarden : ShopEvent
}
