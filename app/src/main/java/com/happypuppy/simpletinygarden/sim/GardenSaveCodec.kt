package com.happypuppy.simpletinygarden.sim

import com.happypuppy.simpletinygarden.domain.model.GardenPlot
import com.happypuppy.simpletinygarden.domain.model.GardenState
import com.happypuppy.simpletinygarden.domain.model.PlantCatalog
import com.happypuppy.simpletinygarden.domain.model.PlantStat
import com.happypuppy.simpletinygarden.domain.model.PlantType

/**
 * Complete persisted state snapshot for Simple Tiny Garden.
 */
data class GardenSaveSnapshot(
    val coins: Int = PlantCatalog.STARTING_COINS,
    val selectedPlant: PlantType = PlantCatalog.DEFAULT_SELECTED_PLANT,
    val plots: List<GardenPlot> = GardenState.emptyPlots(),
    val stats: Map<PlantType, PlantStat> = defaultStats(),
) {
    companion object {
        fun defaultStats(): Map<PlantType, PlantStat> =
            PlantType.entries.associateWith { PlantStat(plantType = it) }
    }
}

/**
 * Pure-Kotlin corruption-safe flat key-value codec for persisting [GardenSaveSnapshot].
 */
object GardenSaveCodec {
    private const val KEY_COINS = "garden_coins"
    private const val KEY_SELECTED_PLANT = "garden_selected_plant"

    private fun plotPlantKey(index: Int): String = "plot_${index}_plant"
    private fun plotPlantedKey(index: Int): String = "plot_${index}_planted_ms"
    private fun plotWateredKey(index: Int): String = "plot_${index}_watered_ms"

    private fun statDiscoveredKey(type: PlantType): String = "stat_${type.name}_discovered"
    private fun statHarvestsKey(type: PlantType): String = "stat_${type.name}_harvests"
    private fun statFirstMsKey(type: PlantType): String = "stat_${type.name}_first_ms"

    fun encode(snapshot: GardenSaveSnapshot): Map<String, String> {
        val out = LinkedHashMap<String, String>(48)
        out[KEY_COINS] = snapshot.coins.coerceAtLeast(0).toString()
        out[KEY_SELECTED_PLANT] = snapshot.selectedPlant.name

        for (index in 0 until PlantCatalog.PLOT_COUNT) {
            val plot = snapshot.plots.firstOrNull { it.plotIndex == index } ?: GardenPlot(index)
            val plant = plot.plantType
            if (plant == null) {
                out[plotPlantKey(index)] = ""
                out[plotPlantedKey(index)] = ""
                out[plotWateredKey(index)] = ""
            } else {
                out[plotPlantKey(index)] = plant.name
                out[plotPlantedKey(index)] = plot.plantedAtEpochMs?.toString().orEmpty()
                out[plotWateredKey(index)] = plot.wateredAtEpochMs?.toString().orEmpty()
            }
        }

        for (type in PlantType.entries) {
            val stat = snapshot.stats[type] ?: PlantStat(plantType = type)
            out[statDiscoveredKey(type)] = stat.discovered.toString()
            out[statHarvestsKey(type)] = stat.harvestCount.coerceAtLeast(0).toString()
            out[statFirstMsKey(type)] = stat.firstHarvestedAtEpochMs?.toString().orEmpty()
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
                GardenPlot(
                    plotIndex = index,
                    plantType = plant,
                    plantedAtEpochMs = plantedAt,
                    wateredAtEpochMs = wateredAt,
                )
            }
        }

        val stats = PlantType.entries.associateWith { type ->
            val count = raw[statHarvestsKey(type)]?.toIntOrNull()?.coerceAtLeast(0) ?: 0
            val discoveredFlag = raw[statDiscoveredKey(type)]?.toBooleanStrictOrNull() ?: false
            val discovered = discoveredFlag || count > 0
            val firstMs = raw[statFirstMsKey(type)]?.toLongOrNull()?.coerceAtLeast(0L)
            PlantStat(
                plantType = type,
                discovered = discovered,
                harvestCount = if (discovered) count else 0,
                firstHarvestedAtEpochMs = if (discovered) firstMs else null,
            )
        }

        return GardenSaveSnapshot(
            coins = coins,
            selectedPlant = selected,
            plots = plots,
            stats = stats,
        )
    }
}
