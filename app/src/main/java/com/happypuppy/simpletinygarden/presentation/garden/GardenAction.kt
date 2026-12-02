package com.happypuppy.simpletinygarden.presentation.garden

import com.happypuppy.simpletinygarden.domain.model.PlantType

/**
 * User and lifecycle actions processed by [GardenViewModel].
 */
sealed interface GardenAction {
    data class OnPlotTap(val plotIndex: Int) : GardenAction
    data class OnSelectSeed(val plantType: PlantType) : GardenAction
    data object OnOpenShopClick : GardenAction
    data object OnOpenCollectionClick : GardenAction
    data object OnOpenSettingsClick : GardenAction
    data object OnLifecycleStart : GardenAction
    data object OnLifecycleStop : GardenAction
    data object OnRefresh : GardenAction
}
