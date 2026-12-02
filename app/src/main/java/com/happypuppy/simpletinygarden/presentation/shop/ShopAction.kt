package com.happypuppy.simpletinygarden.presentation.shop

import com.happypuppy.simpletinygarden.domain.model.PlantType

/**
 * User actions processed by [ShopViewModel].
 */
sealed interface ShopAction {
    data class OnSelectSeed(val plantType: PlantType) : ShopAction
    data object OnGoToGardenClick : ShopAction
}
