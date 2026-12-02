package com.happypuppy.simpletinygarden.sim

import com.happypuppy.simpletinygarden.domain.model.GardenPlot
import com.happypuppy.simpletinygarden.domain.model.GardenState
import com.happypuppy.simpletinygarden.domain.model.GardenUpgrades
import com.happypuppy.simpletinygarden.domain.model.MilestoneId
import com.happypuppy.simpletinygarden.domain.model.PlantCatalog
import com.happypuppy.simpletinygarden.domain.model.PlantStat
import com.happypuppy.simpletinygarden.domain.model.PlantType

/**
 * Complete persisted state snapshot for Simple Tiny Garden (v1.0 + v1.1).
 */
data class GardenSaveSnapshot(
    val coins: Int = PlantCatalog.STARTING_COINS,
    val selectedPlant: PlantType = PlantCatalog.DEFAULT_SELECTED_PLANT,
    val plots: List<GardenPlot> = GardenState.emptyPlots(),
    val stats: Map<PlantType, PlantStat> = defaultStats(),
    val upgrades: GardenUpgrades = GardenUpgrades(),
    val unlockedMilestones: Set<MilestoneId> = emptySet(),
    val claimedMilestones: Set<MilestoneId> = emptySet(),
    val maxSimultaneousPlanted: Int = 0,
) {
    companion object {
        fun defaultStats(): Map<PlantType, PlantStat> =
            PlantType.entries.associateWith { PlantStat(plantType = it) }
    }
}

/**
 * Pure-Kotlin corruption-safe flat key-value codec for persisting [GardenSaveSnapshot].
 * Backward-compatible with v1.0 saved entries.
 */
object GardenSaveCodec {
    private const val KEY_COINS = "garden_coins"
    private const val KEY_SELECTED_PLANT = "garden_selected_plant"
    private const val KEY_UPG_WATER_ALL = "upg_water_all"
    private const val KEY_UPG_HARVEST_ALL = "upg_harvest_all"
    private const val KEY_UPG_COMPOST = "upg_compost"
    private const val KEY_UPG_GOLDEN_CHARM = "upg_golden_charm"
    private const val KEY_MAX_SIMULTANEOUS = "max_simultaneous_planted"

    private fun plotPlantKey(index: Int): String = "plot_${index}_plant"
    private fun plotPlantedKey(index: Int): String = "plot_${index}_planted_ms"
    private fun plotWateredKey(index: Int): String = "plot_${index}_watered_ms"
    private fun plotGoldenKey(index: Int): String = "plot_${index}_golden"

    private fun statDiscoveredKey(type: PlantType): String = "stat_${type.name}_discovered"
    private fun statHarvestsKey(type: PlantType): String = "stat_${type.name}_harvests"
    private fun statGoldenKey(type: PlantType): String = "stat_${type.name}_golden"
    private fun statFirstMsKey(type: PlantType): String = "stat_${type.name}_first_ms"

    private fun msUnlockedKey(id: MilestoneId): String = "ms_${id.name}_unlocked"
    private fun msClaimedKey(id: MilestoneId): String = "ms_${id.name}_claimed"

    fun encode(snapshot: GardenSaveSnapshot): Map<String, String> {
        val out = LinkedHashMap<String, String>(96)
        out[KEY_COINS] = snapshot.coins.coerceAtLeast(0).toString()
        out[KEY_SELECTED_PLANT] = snapshot.selectedPlant.name
        out[KEY_UPG_WATER_ALL] = snapshot.upgrades.waterAllUnlocked.toString()
        out[KEY_UPG_HARVEST_ALL] = snapshot.upgrades.harvestAllUnlocked.toString()
        out[KEY_UPG_COMPOST] = snapshot.upgrades.clampedCompostLevel.toString()
        out[KEY_UPG_GOLDEN_CHARM] = snapshot.upgrades.clampedGoldenCharmLevel.toString()
        out[KEY_MAX_SIMULTANEOUS] = snapshot.maxSimultaneousPlanted.coerceIn(0, PlantCatalog.PLOT_COUNT).toString()

        for (index in 0 until PlantCatalog.PLOT_COUNT) {
            val plot = snapshot.plots.firstOrNull { it.plotIndex == index } ?: GardenPlot(index)
            val plant = plot.plantType
            if (plant == null) {
                out[plotPlantKey(index)] = ""
                out[plotPlantedKey(index)] = ""
                out[plotWateredKey(index)] = ""
                out[plotGoldenKey(index)] = "false"
            } else {
                out[plotPlantKey(index)] = plant.name
                out[plotPlantedKey(index)] = plot.plantedAtEpochMs?.toString().orEmpty()
                out[plotWateredKey(index)] = plot.wateredAtEpochMs?.toString().orEmpty()
                out[plotGoldenKey(index)] = plot.isGolden.toString()
            }
        }

        for (type in PlantType.entries) {
            val stat = snapshot.stats[type] ?: PlantStat(plantType = type)
            out[statDiscoveredKey(type)] = stat.discovered.toString()
            out[statHarvestsKey(type)] = stat.harvestCount.coerceAtLeast(0).toString()
            out[statGoldenKey(type)] = stat.goldenHarvestCount.coerceAtLeast(0).toString()
            out[statFirstMsKey(type)] = stat.firstHarvestedAtEpochMs?.toString().orEmpty()
        }

        for (id in MilestoneId.entries) {
            val claimed = id in snapshot.claimedMilestones
            val unlocked = claimed || id in snapshot.unlockedMilestones
            out[msUnlockedKey(id)] = unlocked.toString()
            out[msClaimedKey(id)] = claimed.toString()
        }
        return out
    }

    fun decode(raw: Map<String, String>): GardenSaveSnapshot {
        if (raw.isEmpty()) return GardenSaveSnapshot()

        val coins = raw[KEY_COINS]?.toIntOrNull()?.coerceAtLeast(0) ?: PlantCatalog.STARTING_COINS
        val selected = PlantType.fromIdOrDefault(raw[KEY_SELECTED_PLANT])

        val plots = List(PlantCatalog.PLOT_COUNT) { index ->
            val plant = PlantType.fromIdOrNull(raw[plotPlantKey(index)]?.takeIf { it.isNotBlank() })
            if (plant == null) {
                GardenPlot(plotIndex = index)
            } else {
                val plantedAt = raw[plotPlantedKey(index)]?.toLongOrNull()?.coerceAtLeast(0L)
                val wateredAt = raw[plotWateredKey(index)]?.toLongOrNull()?.coerceAtLeast(0L)
                val isGolden = raw[plotGoldenKey(index)]?.toBooleanStrictOrNull() ?: false
                GardenPlot(
                    plotIndex = index,
                    plantType = plant,
                    plantedAtEpochMs = plantedAt,
                    wateredAtEpochMs = wateredAt,
                    isGolden = isGolden && wateredAt != null,
                )
            }
        }

        val stats = PlantType.entries.associateWith { type ->
            val count = raw[statHarvestsKey(type)]?.toIntOrNull()?.coerceAtLeast(0) ?: 0
            val goldenCount = (raw[statGoldenKey(type)]?.toIntOrNull()?.coerceAtLeast(0) ?: 0)
                .coerceAtMost(count)
            val discoveredFlag = raw[statDiscoveredKey(type)]?.toBooleanStrictOrNull() ?: false
            val discovered = discoveredFlag || count > 0
            val firstMs = raw[statFirstMsKey(type)]?.toLongOrNull()?.coerceAtLeast(0L)
            PlantStat(
                plantType = type,
                discovered = discovered,
                harvestCount = if (discovered) count else 0,
                goldenHarvestCount = if (discovered) goldenCount else 0,
                firstHarvestedAtEpochMs = if (discovered) firstMs else null,
            )
        }

        val upgrades = GardenUpgrades(
            waterAllUnlocked = raw[KEY_UPG_WATER_ALL]?.toBooleanStrictOrNull() ?: false,
            harvestAllUnlocked = raw[KEY_UPG_HARVEST_ALL]?.toBooleanStrictOrNull() ?: false,
            compostLevel = (raw[KEY_UPG_COMPOST]?.toIntOrNull() ?: 0)
                .coerceIn(0, GardenUpgrades.MAX_COMPOST_LEVEL),
            goldenCharmLevel = (raw[KEY_UPG_GOLDEN_CHARM]?.toIntOrNull() ?: 0)
                .coerceIn(0, GardenUpgrades.MAX_GOLDEN_CHARM_LEVEL),
        )

        val unlocked = LinkedHashSet<MilestoneId>()
        val claimed = LinkedHashSet<MilestoneId>()
        for (id in MilestoneId.entries) {
            val isClaimed = raw[msClaimedKey(id)]?.toBooleanStrictOrNull() ?: false
            val isUnlocked = isClaimed || (raw[msUnlockedKey(id)]?.toBooleanStrictOrNull() ?: false)
            if (isUnlocked) unlocked.add(id)
            if (isClaimed) claimed.add(id)
        }

        val occupiedNow = plots.count { !it.isEmpty }
        val maxSimultaneous = (raw[KEY_MAX_SIMULTANEOUS]?.toIntOrNull() ?: occupiedNow)
            .coerceIn(occupiedNow, PlantCatalog.PLOT_COUNT)

        return GardenSaveSnapshot(
            coins = coins,
            selectedPlant = selected,
            plots = plots,
            stats = stats,
            upgrades = upgrades,
            unlockedMilestones = unlocked,
            claimedMilestones = claimed,
            maxSimultaneousPlanted = maxSimultaneous,
        )
    }
}
