package com.happypuppy.simpletinygarden.data.local

import com.happypuppy.simpletinygarden.domain.model.GardenPlot
import com.happypuppy.simpletinygarden.domain.model.PlantCatalog
import com.happypuppy.simpletinygarden.domain.model.PlantType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for entity-to-domain mapping and normalization helpers.
 */
class GardenEntityMappersTest {

    @Test
    fun plotEntity_unknownPlantId_normalizesToEmptyPlot() {
        val domain = GardenPlotEntity(
            plotIndex = 2,
            plantId = "UNKNOWN_CROP",
            plantedAtEpochMs = 1_000L,
            wateredAtEpochMs = 2_000L,
        ).toDomain()

        assertEquals(GardenPlot(plotIndex = 2), domain)
        assertTrue(domain.isEmpty)
        assertNull(domain.plantedAtEpochMs)
        assertNull(domain.wateredAtEpochMs)
    }

    @Test
    fun plotEntities_fillMissingIndicesAndSortZeroToEight() {
        val sparse = listOf(
            GardenPlotEntity(plotIndex = 5, plantId = PlantType.TOMATO.name, plantedAtEpochMs = 50L),
            GardenPlotEntity(plotIndex = 99, plantId = PlantType.CARROT.name),
            GardenPlotEntity(plotIndex = 1, plantId = PlantType.CARROT.name, plantedAtEpochMs = 10L),
        )

        val normalized = sparse.toNormalizedDomainPlots()

        assertEquals(PlantCatalog.PLOT_COUNT, normalized.size)
        assertEquals((0 until PlantCatalog.PLOT_COUNT).toList(), normalized.map { it.plotIndex })
        assertEquals(PlantType.CARROT, normalized[1].plantType)
        assertEquals(PlantType.TOMATO, normalized[5].plantType)
        assertTrue(normalized[0].isEmpty)
        assertTrue(normalized[8].isEmpty)
    }

    @Test
    fun statEntities_clampNegativeCountsIgnoreUnknownAndPreserveCatalogOrder() {
        val raw = listOf(
            PlantStatEntity(plantId = "LEGACY_PLANT", discovered = true, harvestCount = 4),
            PlantStatEntity(
                plantId = PlantType.PUMPKIN.name,
                discovered = true,
                harvestCount = 3,
                firstHarvestedAtEpochMs = 999L,
            ),
            PlantStatEntity(
                plantId = PlantType.CARROT.name,
                discovered = false,
                harvestCount = -2,
            ),
        )

        val normalized = raw.toNormalizedDomainStats()

        assertEquals(PlantType.entries, normalized.map { it.plantType })
        assertEquals(0, normalized.first { it.plantType == PlantType.CARROT }.harvestCount)
        assertFalse(normalized.first { it.plantType == PlantType.STRAWBERRY }.discovered)
        val pumpkin = normalized.first { it.plantType == PlantType.PUMPKIN }
        assertTrue(pumpkin.discovered)
        assertEquals(3, pumpkin.harvestCount)
        assertEquals(999L, pumpkin.firstHarvestedAtEpochMs)
    }

    @Test
    fun toGardenState_clampsNegativeCoinsAndFallsBackOnUnknownSelectedSeed() {
        val state = toGardenState(
            stateEntity = GardenStateEntity(id = 1, coins = -15, selectedPlantId = "BAD_SEED"),
            plotEntities = emptyList(),
        )

        assertEquals(0, state.coins)
        assertEquals(PlantCatalog.DEFAULT_SELECTED_PLANT, state.selectedPlant)
        assertEquals(PlantCatalog.PLOT_COUNT, state.plots.size)
    }
}
