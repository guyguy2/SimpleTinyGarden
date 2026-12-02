package com.happypuppy.simpletinygarden.presentation.collection

import androidx.compose.runtime.Immutable
import com.happypuppy.simpletinygarden.domain.model.PlantCatalog
import com.happypuppy.simpletinygarden.domain.model.PlantType

/**
 * Immutable UI representation of a single plant's discovery and harvest progress.
 */
@Immutable
data class CollectionPlantItemUi(
    val plantType: PlantType,
    val discovered: Boolean,
    val harvestCount: Int,
    val growthDurationMs: Long,
    val harvestReward: Int,
)

/**
 * Immutable UI state rendered by [CollectionScreen].
 */
@Immutable
data class CollectionUiState(
    val isLoaded: Boolean = false,
    val discoveredCount: Int = 0,
    val totalPlants: Int = PlantCatalog.plants.size,
    val totalHarvests: Int = 0,
    val completionProgress: Float = 0f,
    val entries: List<CollectionPlantItemUi> = defaultEntries(),
) {
    companion object {
        fun defaultEntries(): List<CollectionPlantItemUi> = PlantCatalog.plants.map { config ->
            CollectionPlantItemUi(
                plantType = config.type,
                discovered = false,
                harvestCount = 0,
                growthDurationMs = config.growthDurationMs,
                harvestReward = config.harvestReward,
            )
        }
    }
}
