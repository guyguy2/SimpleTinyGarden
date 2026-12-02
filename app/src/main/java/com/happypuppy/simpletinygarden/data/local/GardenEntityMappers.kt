package com.happypuppy.simpletinygarden.data.local

import com.happypuppy.simpletinygarden.domain.model.GardenPlot
import com.happypuppy.simpletinygarden.domain.model.GardenState
import com.happypuppy.simpletinygarden.domain.model.PlantCatalog
import com.happypuppy.simpletinygarden.domain.model.PlantStat
import com.happypuppy.simpletinygarden.domain.model.PlantType

/**
 * Maps a persisted [GardenPlotEntity] to a domain [GardenPlot].
 * Unknown or null plant IDs normalize to an empty plot with null timestamps.
 */
fun GardenPlotEntity.toDomain(): GardenPlot {
    val plantType = PlantType.fromIdOrNull(plantId)
    return if (plantType == null) {
        GardenPlot(plotIndex = plotIndex)
    } else {
        GardenPlot(
            plotIndex = plotIndex,
            plantType = plantType,
            plantedAtEpochMs = plantedAtEpochMs,
            wateredAtEpochMs = wateredAtEpochMs,
        )
    }
}

/**
 * Maps a persisted [PlantStatEntity] to a domain [PlantStat], or null if [plantId] is unknown.
 */
fun PlantStatEntity.toDomainOrNull(): PlantStat? {
    val plantType = PlantType.fromIdOrNull(plantId) ?: return null
    return PlantStat(
        plantType = plantType,
        discovered = discovered,
        harvestCount = harvestCount.coerceAtLeast(0),
        firstHarvestedAtEpochMs = firstHarvestedAtEpochMs,
    )
}

/**
 * Normalizes Room plot rows into a sorted 9-element list indexed `0..8`.
 */
fun List<GardenPlotEntity>.toNormalizedDomainPlots(): List<GardenPlot> {
    val byIndex = filter { it.plotIndex in 0 until PlantCatalog.PLOT_COUNT }
        .associateBy { it.plotIndex }
    return List(PlantCatalog.PLOT_COUNT) { index ->
        byIndex[index]?.toDomain() ?: GardenPlot(plotIndex = index)
    }
}

/**
 * Normalizes Room stat rows into canonical [PlantType.entries] order.
 */
fun List<PlantStatEntity>.toNormalizedDomainStats(): List<PlantStat> {
    val byType = mapNotNull { it.toDomainOrNull() }.associateBy { it.plantType }
    return PlantType.entries.map { plantType ->
        byType[plantType] ?: PlantStat(plantType = plantType)
    }
}

/**
 * Combines singleton state and plot rows into a domain [GardenState].
 */
fun toGardenState(
    stateEntity: GardenStateEntity?,
    plotEntities: List<GardenPlotEntity>,
): GardenState = GardenState(
    coins = (stateEntity?.coins ?: PlantCatalog.STARTING_COINS).coerceAtLeast(0),
    selectedPlant = PlantType.fromIdOrDefault(stateEntity?.selectedPlantId),
    plots = plotEntities.toNormalizedDomainPlots(),
)

/** Creates the default starter [GardenStateEntity]. */
fun defaultGardenStateEntity(): GardenStateEntity = GardenStateEntity(
    id = GardenStateEntity.SINGLETON_ID,
    coins = PlantCatalog.STARTING_COINS,
    selectedPlantId = PlantCatalog.DEFAULT_SELECTED_PLANT.name,
)

/** Creates the 9 default empty [GardenPlotEntity] rows (`0..8`). */
fun defaultPlotEntities(): List<GardenPlotEntity> =
    List(PlantCatalog.PLOT_COUNT) { index -> GardenPlotEntity(plotIndex = index) }

/** Creates the 5 default [PlantStatEntity] rows in catalog order. */
fun defaultPlantStatEntities(): List<PlantStatEntity> =
    PlantType.entries.map { plantType -> PlantStatEntity(plantId = plantType.name) }
