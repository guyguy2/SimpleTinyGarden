package com.happypuppy.simpletinygarden.domain.model

/**
 * Centralized immutable catalog of all plant configurations and garden economy constants.
 */
object PlantCatalog {
    const val STARTING_COINS: Int = 50
    const val GRID_ROWS: Int = 3
    const val GRID_COLUMNS: Int = 3
    const val PLOT_COUNT: Int = GRID_ROWS * GRID_COLUMNS

    val DEFAULT_SELECTED_PLANT: PlantType = PlantType.CARROT
    val RECOVERY_PLANT: PlantType = PlantType.CARROT

    val plants: List<PlantConfig> = listOf(
        PlantConfig(
            type = PlantType.CARROT,
            seedCost = 5,
            growthDurationMs = 30_000L,
            harvestReward = 10,
        ),
        PlantConfig(
            type = PlantType.RADISH,
            seedCost = 8,
            growthDurationMs = 45_000L,
            harvestReward = 16,
        ),
        PlantConfig(
            type = PlantType.STRAWBERRY,
            seedCost = 10,
            growthDurationMs = 60_000L,
            harvestReward = 20,
        ),
        PlantConfig(
            type = PlantType.BLUEBERRY,
            seedCost = 12,
            growthDurationMs = 90_000L,
            harvestReward = 26,
        ),
        PlantConfig(
            type = PlantType.SUNFLOWER,
            seedCost = 15,
            growthDurationMs = 120_000L,
            harvestReward = 30,
        ),
        PlantConfig(
            type = PlantType.TOMATO,
            seedCost = 20,
            growthDurationMs = 180_000L,
            harvestReward = 45,
        ),
        PlantConfig(
            type = PlantType.PUMPKIN,
            seedCost = 30,
            growthDurationMs = 300_000L,
            harvestReward = 70,
        ),
        PlantConfig(
            type = PlantType.WATERMELON,
            seedCost = 50,
            growthDurationMs = 420_000L,
            harvestReward = 125,
        ),
    )

    private val byType: Map<PlantType, PlantConfig> = plants.associateBy { it.type }

    /** Lowest seed cost across all cataloged plants. */
    val cheapestSeedCost: Int = plants.minOf { it.seedCost }

    /** Returns the [PlantConfig] for [type]. */
    fun configFor(type: PlantType): PlantConfig = byType.getValue(type)
}
