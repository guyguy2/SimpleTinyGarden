package com.happypuppy.simpletinygarden.domain.model

/**
 * Domain snapshot of the player's coin balance, active seed selection, and all garden plots.
 */
data class GardenState(
    val coins: Int = PlantCatalog.STARTING_COINS,
    val selectedPlant: PlantType = PlantCatalog.DEFAULT_SELECTED_PLANT,
    val plots: List<GardenPlot> = emptyPlots(),
) {
    companion object {
        /** Creates the default list of 9 empty garden plots indexed 0..8. */
        fun emptyPlots(): List<GardenPlot> =
            List(PlantCatalog.PLOT_COUNT) { index -> GardenPlot(plotIndex = index) }
    }
}
