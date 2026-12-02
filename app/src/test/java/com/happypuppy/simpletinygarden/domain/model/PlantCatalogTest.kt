package com.happypuppy.simpletinygarden.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

/**
 * Unit tests for [PlantCatalog], [PlantType], [GardenState], [GardenPlot], and [PlantStat].
 */
class PlantCatalogTest {

    @Test
    fun catalog_containsAllEightPlantsWithExpectedBalances() {
        val expectedConfigs = listOf(
            ExpectedPlantBalance(
                type = PlantType.CARROT,
                seedCost = 5,
                growthDurationMs = 30_000L,
                growthDurationSeconds = 30,
                harvestReward = 10,
                netProfit = 5,
            ),
            ExpectedPlantBalance(
                type = PlantType.RADISH,
                seedCost = 8,
                growthDurationMs = 45_000L,
                growthDurationSeconds = 45,
                harvestReward = 16,
                netProfit = 8,
            ),
            ExpectedPlantBalance(
                type = PlantType.STRAWBERRY,
                seedCost = 10,
                growthDurationMs = 60_000L,
                growthDurationSeconds = 60,
                harvestReward = 20,
                netProfit = 10,
            ),
            ExpectedPlantBalance(
                type = PlantType.BLUEBERRY,
                seedCost = 12,
                growthDurationMs = 90_000L,
                growthDurationSeconds = 90,
                harvestReward = 26,
                netProfit = 14,
            ),
            ExpectedPlantBalance(
                type = PlantType.SUNFLOWER,
                seedCost = 15,
                growthDurationMs = 120_000L,
                growthDurationSeconds = 120,
                harvestReward = 30,
                netProfit = 15,
            ),
            ExpectedPlantBalance(
                type = PlantType.TOMATO,
                seedCost = 20,
                growthDurationMs = 180_000L,
                growthDurationSeconds = 180,
                harvestReward = 45,
                netProfit = 25,
            ),
            ExpectedPlantBalance(
                type = PlantType.PUMPKIN,
                seedCost = 30,
                growthDurationMs = 300_000L,
                growthDurationSeconds = 300,
                harvestReward = 70,
                netProfit = 40,
            ),
            ExpectedPlantBalance(
                type = PlantType.WATERMELON,
                seedCost = 50,
                growthDurationMs = 420_000L,
                growthDurationSeconds = 420,
                harvestReward = 125,
                netProfit = 75,
            ),
        )

        assertEquals(8, PlantCatalog.plants.size)
        assertEquals(PlantType.entries.toSet(), PlantCatalog.plants.map { it.type }.toSet())

        expectedConfigs.forEach { expected ->
            val config = PlantCatalog.configFor(expected.type)
            assertEquals(expected.type, config.type)
            assertEquals(expected.seedCost, config.seedCost)
            assertEquals(expected.growthDurationMs, config.growthDurationMs)
            assertEquals(expected.growthDurationSeconds, config.growthDurationSeconds)
            assertEquals(expected.harvestReward, config.harvestReward)
            assertEquals(expected.netProfit, config.netProfit)
        }
    }

    @Test
    fun catalog_economyAndGridConstantsMatchSpec() {
        assertEquals(50, PlantCatalog.STARTING_COINS)
        assertEquals(3, PlantCatalog.GRID_ROWS)
        assertEquals(3, PlantCatalog.GRID_COLUMNS)
        assertEquals(9, PlantCatalog.PLOT_COUNT)
        assertEquals(5, PlantCatalog.cheapestSeedCost)
        assertEquals(PlantType.CARROT, PlantCatalog.DEFAULT_SELECTED_PLANT)
        assertEquals(PlantType.CARROT, PlantCatalog.RECOVERY_PLANT)
    }

    @Test
    fun plantType_fromIdOrNullAndFromIdOrDefaultHandleValidUnknownAndNull() {
        PlantType.entries.forEach { plantType ->
            assertEquals(plantType, PlantType.fromIdOrNull(plantType.name))
            assertEquals(plantType, PlantType.fromIdOrDefault(plantType.name))
        }

        assertNull(PlantType.fromIdOrNull("ROSE"))
        assertNull(PlantType.fromIdOrNull("carrot"))
        assertNull(PlantType.fromIdOrNull(null))

        assertEquals(PlantType.CARROT, PlantType.fromIdOrDefault("ROSE"))
        assertEquals(PlantType.CARROT, PlantType.fromIdOrDefault("carrot"))
        assertEquals(PlantType.CARROT, PlantType.fromIdOrDefault(null))
        assertEquals(PlantType.PUMPKIN, PlantType.fromIdOrDefault("ROSE", default = PlantType.PUMPKIN))
        assertEquals(PlantType.TOMATO, PlantType.fromIdOrDefault(null, default = PlantType.TOMATO))
    }

    @Test
    fun gardenStateAndModels_validateDefaultsAndInvariants() {
        val emptyPlots = GardenState.emptyPlots()
        assertEquals(9, emptyPlots.size)
        assertEquals((0..8).toList(), emptyPlots.map { it.plotIndex })
        emptyPlots.forEach { plot ->
            assertEquals(true, plot.isEmpty)
            assertEquals(false, plot.isWatered)
        }

        val defaultState = GardenState()
        assertEquals(50, defaultState.coins)
        assertEquals(PlantType.CARROT, defaultState.selectedPlant)
        assertEquals(emptyPlots, defaultState.plots)

        assertThrows(IllegalArgumentException::class.java) {
            GardenPlot(plotIndex = -1)
        }
        assertThrows(IllegalArgumentException::class.java) {
            GardenPlot(plotIndex = 9)
        }
        assertThrows(IllegalArgumentException::class.java) {
            PlantStat(plantType = PlantType.CARROT, harvestCount = -1)
        }
    }

    private data class ExpectedPlantBalance(
        val type: PlantType,
        val seedCost: Int,
        val growthDurationMs: Long,
        val growthDurationSeconds: Int,
        val harvestReward: Int,
        val netProfit: Int,
    )
}
