package com.happypuppy.simpletinygarden.domain.model

/**
 * Offline claimable cozy milestones rewarding bonus coins.
 */
enum class MilestoneId {
    FIRST_HARVEST,
    GREEN_THUMB,
    FULL_BED,
    SPECIES_4,
    SPECIES_ALL,
    FIRST_GOLDEN,
}

data class MilestoneDef(
    val id: MilestoneId,
    val title: String,
    val description: String,
    val target: Int,
    val rewardCoins: Int,
)

object MilestoneCatalog {
    val all: List<MilestoneDef> = listOf(
        MilestoneDef(
            id = MilestoneId.FIRST_HARVEST,
            title = "First Harvest",
            description = "Harvest 1 crop",
            target = 1,
            rewardCoins = 15,
        ),
        MilestoneDef(
            id = MilestoneId.GREEN_THUMB,
            title = "Green Thumb",
            description = "Harvest 10 crops total",
            target = 10,
            rewardCoins = 40,
        ),
        MilestoneDef(
            id = MilestoneId.FULL_BED,
            title = "Full Garden Bed",
            description = "Fill all 9 plots at once",
            target = 9,
            rewardCoins = 35,
        ),
        MilestoneDef(
            id = MilestoneId.SPECIES_4,
            title = "Botanist",
            description = "Discover 4 plant species",
            target = 4,
            rewardCoins = 50,
        ),
        MilestoneDef(
            id = MilestoneId.SPECIES_ALL,
            title = "Master Gardener",
            description = "Discover all 8 plants",
            target = 8,
            rewardCoins = 150,
        ),
        MilestoneDef(
            id = MilestoneId.FIRST_GOLDEN,
            title = "Golden Touch",
            description = "Harvest 1 rare Golden crop",
            target = 1,
            rewardCoins = 60,
        ),
    )

    private val byId: Map<MilestoneId, MilestoneDef> = all.associateBy { it.id }

    fun defFor(id: MilestoneId): MilestoneDef = byId.getValue(id)
}
