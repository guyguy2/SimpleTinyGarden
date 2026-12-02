package com.happypuppy.simpletinygarden.domain.model

/**
 * Discovery and harvest statistics for a single [PlantType].
 */
data class PlantStat(
    val plantType: PlantType,
    val discovered: Boolean = false,
    val harvestCount: Int = 0,
    val goldenHarvestCount: Int = 0,
    val firstHarvestedAtEpochMs: Long? = null,
) {
    init {
        require(harvestCount >= 0) { "harvestCount must be non-negative, was $harvestCount" }
        require(goldenHarvestCount >= 0) {
            "goldenHarvestCount must be non-negative, was $goldenHarvestCount"
        }
    }
}
