package com.happypuppy.simpletinygarden.domain.model

/**
 * Persisted domain snapshot of a single plot in the 3x3 garden grid.
 */
data class GardenPlot(
    val plotIndex: Int,
    val plantType: PlantType? = null,
    val plantedAtEpochMs: Long? = null,
    val wateredAtEpochMs: Long? = null,
    val isGolden: Boolean = false,
) {
    init {
        require(plotIndex in 0 until PlantCatalog.PLOT_COUNT) {
            "plotIndex must be in 0 until ${PlantCatalog.PLOT_COUNT}, was $plotIndex"
        }
    }

    /** True when no plant is currently occupying this plot. */
    val isEmpty: Boolean
        get() = plantType == null

    /** True when a plant is present and has been watered to begin growth. */
    val isWatered: Boolean
        get() = plantType != null && wateredAtEpochMs != null
}
