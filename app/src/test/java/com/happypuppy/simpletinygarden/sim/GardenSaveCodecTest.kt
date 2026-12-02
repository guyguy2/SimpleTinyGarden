package com.happypuppy.simpletinygarden.sim

import com.happypuppy.simpletinygarden.domain.model.GardenPlot
import com.happypuppy.simpletinygarden.domain.model.PlantCatalog
import com.happypuppy.simpletinygarden.domain.model.PlantStat
import com.happypuppy.simpletinygarden.domain.model.PlantType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GardenSaveCodecTest {
    @Test
    fun roundTripPreservesCoinsSelectedPlotsAndStats() {
        val plots = List(PlantCatalog.PLOT_COUNT) { idx ->
            when (idx) {
                2 -> GardenPlot(2, PlantType.SUNFLOWER, 111_000L, 112_000L)
                7 -> GardenPlot(7, PlantType.PUMPKIN, 222_000L, null)
                else -> GardenPlot(idx)
            }
        }
        val stats = PlantType.entries.associateWith { type ->
            if (type == PlantType.CARROT) {
                PlantStat(PlantType.CARROT, discovered = true, harvestCount = 4, firstHarvestedAtEpochMs = 99_000L)
            } else {
                PlantStat(type)
            }
        }
        val original = GardenSaveSnapshot(
            coins = 85,
            selectedPlant = PlantType.STRAWBERRY,
            plots = plots,
            stats = stats,
        )

        val encoded = GardenSaveCodec.encode(original)
        val decoded = GardenSaveCodec.decode(encoded)

        assertEquals(85, decoded.coins)
        assertEquals(PlantType.STRAWBERRY, decoded.selectedPlant)
        assertEquals(PlantType.SUNFLOWER, decoded.plots[2].plantType)
        assertEquals(112_000L, decoded.plots[2].wateredAtEpochMs)
        assertEquals(PlantType.PUMPKIN, decoded.plots[7].plantType)
        assertNull(decoded.plots[7].wateredAtEpochMs)
        assertTrue(decoded.stats.getValue(PlantType.CARROT).discovered)
        assertEquals(4, decoded.stats.getValue(PlantType.CARROT).harvestCount)
        assertFalse(decoded.stats.getValue(PlantType.TOMATO).discovered)
    }

    @Test
    fun corruptValuesRecoverCleanlyWithoutThrowing() {
        val corrupt = mapOf(
            "garden_coins" to "-999",
            "garden_selected_plant" to "UNKNOWN_PLANT",
            "plot_0_plant" to "BAD_SPECIES",
            "plot_1_plant" to "CARROT",
            "plot_1_planted_ms" to "not_a_number",
            "stat_TOMATO_harvests" to "3",
        )
        val decoded = GardenSaveCodec.decode(corrupt)
        assertEquals(0, decoded.coins)
        assertEquals(PlantCatalog.DEFAULT_SELECTED_PLANT, decoded.selectedPlant)
        assertNull(decoded.plots[0].plantType)
        assertEquals(PlantType.CARROT, decoded.plots[1].plantType)
        assertNull(decoded.plots[1].plantedAtEpochMs)
        assertTrue(decoded.stats.getValue(PlantType.TOMATO).discovered)
        assertEquals(3, decoded.stats.getValue(PlantType.TOMATO).harvestCount)
    }
}
