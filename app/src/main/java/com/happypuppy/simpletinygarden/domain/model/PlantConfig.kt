package com.happypuppy.simpletinygarden.domain.model

/**
 * Immutable balancing configuration for a single [PlantType].
 */
data class PlantConfig(
    val type: PlantType,
    val seedCost: Int,
    val growthDurationMs: Long,
    val harvestReward: Int,
) {
    init {
        require(seedCost > 0) { "seedCost must be positive, was $seedCost" }
        require(growthDurationMs > 0L) { "growthDurationMs must be positive, was $growthDurationMs" }
        require(harvestReward > 0) { "harvestReward must be positive, was $harvestReward" }
    }

    /** Net coin profit earned when planting at normal seed cost and harvesting. */
    val netProfit: Int
        get() = harvestReward - seedCost

    /** Whole-second growth duration for display formatting. */
    val growthDurationSeconds: Int
        get() = (growthDurationMs / 1_000L).toInt()
}
