package com.happypuppy.simpletinygarden.presentation.garden

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import com.happypuppy.simpletinygarden.domain.model.PlantCatalog
import com.happypuppy.simpletinygarden.domain.model.PlantType
import com.happypuppy.simpletinygarden.domain.model.PlotStage

/**
 * UI representation of a single plot in the 3x3 garden grid.
 */
@Immutable
data class PlotTileUi(
    val plotIndex: Int,
    val plantType: PlantType?,
    val stage: PlotStage,
    val progress: Float,
    val remainingMs: Long,
    val isWatered: Boolean,
) {
    /** Ceiling-rounded seconds remaining for tabular countdown displays. */
    val remainingSeconds: Int
        get() = if (remainingMs <= 0L) 0 else ((remainingMs + 999L) / 1000L).toInt()
}

/**
 * UI representation of a selectable seed option in the quick active-seed bar.
 */
@Immutable
data class SeedOptionUi(
    val plantType: PlantType,
    val baseCost: Int,
    val effectiveCost: Int,
    val harvestReward: Int,
    val growthDurationMs: Long,
    val isSelected: Boolean,
    val isAffordable: Boolean,
    val isFreeRecovery: Boolean,
)

/**
 * Contextual guidance state displayed in the Garden instruction banner.
 */
sealed interface GardenGuidance {
    data class FreeRecoveryReady(val isCarrotSelected: Boolean) : GardenGuidance
    data class ReadyToHarvest(val readyCount: Int) : GardenGuidance
    data class NeedsWater(val unwateredCount: Int) : GardenGuidance
    data class Growing(val growingCount: Int, val soonestRemainingMs: Long) : GardenGuidance
    data class PlantFirstSeed(
        val selectedPlant: PlantType,
        val effectiveCost: Int,
        val canAffordSelected: Boolean,
    ) : GardenGuidance
}

/**
 * Immutable UI state for the Garden screen.
 */
@Stable
data class GardenUiState(
    val isLoaded: Boolean = false,
    val coins: Int = PlantCatalog.STARTING_COINS,
    val selectedPlant: PlantType = PlantCatalog.DEFAULT_SELECTED_PLANT,
    val plots: List<PlotTileUi> = defaultEmptyPlotTiles(),
    val seedOptions: List<SeedOptionUi> = emptyList(),
    val isFreeRecoveryActive: Boolean = false,
    val guidance: GardenGuidance = GardenGuidance.PlantFirstSeed(
        selectedPlant = PlantCatalog.DEFAULT_SELECTED_PLANT,
        effectiveCost = PlantCatalog.configFor(PlantCatalog.DEFAULT_SELECTED_PLANT).seedCost,
        canAffordSelected = true,
    ),
    val lastInspectedPlotIndex: Int? = null,
) {
    companion object {
        /** Creates the default 9 empty plot tiles indexed 0..8. */
        fun defaultEmptyPlotTiles(): List<PlotTileUi> = List(PlantCatalog.PLOT_COUNT) { index ->
            PlotTileUi(
                plotIndex = index,
                plantType = null,
                stage = PlotStage.EMPTY,
                progress = 0f,
                remainingMs = 0L,
                isWatered = false,
            )
        }
    }
}
