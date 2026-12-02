package com.happypuppy.simpletinygarden.domain.model

/**
 * Permanent coin-sink garden upgrades purchasable in the Shop.
 */
enum class UpgradeType {
    WATER_ALL_CAN,
    HARVEST_BASKET,
    RICH_COMPOST,
    GOLDEN_CLOVER,
}

/**
 * Persistent levels and gameplay multipliers for the player's garden upgrades.
 */
data class GardenUpgrades(
    val waterAllUnlocked: Boolean = false,
    val harvestAllUnlocked: Boolean = false,
    val compostLevel: Int = 0,
    val goldenCharmLevel: Int = 0,
) {
    val clampedCompostLevel: Int
        get() = compostLevel.coerceIn(0, MAX_COMPOST_LEVEL)

    val clampedGoldenCharmLevel: Int
        get() = goldenCharmLevel.coerceIn(0, MAX_GOLDEN_CHARM_LEVEL)

    /** Growth duration multiplier: 1.00 (Lv0), 0.85 (Lv1), 0.70 (Lv2), 0.55 (Lv3). */
    val durationMultiplier: Float
        get() = 1f - clampedCompostLevel * 0.15f

    /** Harvest coin bonus multiplier: +10% once Harvest Basket is unlocked. */
    val harvestBonusMultiplier: Float
        get() = if (harvestAllUnlocked) 1.10f else 1.00f

    /** Chance on watering that a plot blooms as a 2x Golden crop: 10%, 20%, or 30%. */
    val goldenChance: Float
        get() = 0.10f + clampedGoldenCharmLevel * 0.10f

    fun levelOf(type: UpgradeType): Int = when (type) {
        UpgradeType.WATER_ALL_CAN -> if (waterAllUnlocked) 1 else 0
        UpgradeType.HARVEST_BASKET -> if (harvestAllUnlocked) 1 else 0
        UpgradeType.RICH_COMPOST -> clampedCompostLevel
        UpgradeType.GOLDEN_CLOVER -> clampedGoldenCharmLevel
    }

    fun maxLevelOf(type: UpgradeType): Int = when (type) {
        UpgradeType.WATER_ALL_CAN -> 1
        UpgradeType.HARVEST_BASKET -> 1
        UpgradeType.RICH_COMPOST -> MAX_COMPOST_LEVEL
        UpgradeType.GOLDEN_CLOVER -> MAX_GOLDEN_CHARM_LEVEL
    }

    fun isMaxed(type: UpgradeType): Boolean = levelOf(type) >= maxLevelOf(type)

    fun nextCost(type: UpgradeType): Int? {
        val lvl = levelOf(type)
        if (lvl >= maxLevelOf(type)) return null
        return when (type) {
            UpgradeType.WATER_ALL_CAN -> 80
            UpgradeType.HARVEST_BASKET -> 120
            UpgradeType.RICH_COMPOST -> COMPOST_COSTS[lvl]
            UpgradeType.GOLDEN_CLOVER -> GOLDEN_CLOVER_COSTS[lvl]
        }
    }

    fun withPurchased(type: UpgradeType): GardenUpgrades = when (type) {
        UpgradeType.WATER_ALL_CAN -> copy(waterAllUnlocked = true)
        UpgradeType.HARVEST_BASKET -> copy(harvestAllUnlocked = true)
        UpgradeType.RICH_COMPOST -> copy(compostLevel = (clampedCompostLevel + 1).coerceAtMost(MAX_COMPOST_LEVEL))
        UpgradeType.GOLDEN_CLOVER -> copy(goldenCharmLevel = (clampedGoldenCharmLevel + 1).coerceAtMost(MAX_GOLDEN_CHARM_LEVEL))
    }

    companion object {
        const val MAX_COMPOST_LEVEL = 3
        const val MAX_GOLDEN_CHARM_LEVEL = 2
        private val COMPOST_COSTS = intArrayOf(60, 140, 260)
        private val GOLDEN_CLOVER_COSTS = intArrayOf(100, 220)
    }
}
