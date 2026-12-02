package com.happypuppy.simpletinygarden.sim

import com.happypuppy.simpletinygarden.domain.model.GardenPlot
import com.happypuppy.simpletinygarden.domain.model.GardenUpgrades
import com.happypuppy.simpletinygarden.domain.model.MilestoneId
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
    fun roundTripPreservesCoinsPlotsStatsUpgradesAndMilestones() {
        val plots = List(PlantCatalog.PLOT_COUNT) { idx ->
            when (idx) {
                2 -> GardenPlot(2, PlantType.SUNFLOWER, 111_000L, 112_000L, isGolden = true)
                7 -> GardenPlot(7, PlantType.WATERMELON, 222_000L, null, isGolden = false)
                else -> GardenPlot(idx)
            }
        }
        val stats = PlantType.entries.associateWith { type ->
            if (type == PlantType.CARROT) {
                PlantStat(
                    plantType = PlantType.CARROT,
                    discovered = true,
                    harvestCount = 4,
                    goldenHarvestCount = 1,
                    firstHarvestedAtEpochMs = 99_000L,
                )
            } else {
                PlantStat(type)
            }
        }
        val original = GardenSaveSnapshot(
            coins = 185,
            selectedPlant = PlantType.BLUEBERRY,
            plots = plots,
            stats = stats,
            upgrades = GardenUpgrades(
                waterAllUnlocked = true,
                harvestAllUnlocked = true,
                compostLevel = 2,
                goldenCharmLevel = 1,
            ),
            unlockedMilestones = setOf(MilestoneId.FIRST_HARVEST, MilestoneId.FIRST_GOLDEN),
            claimedMilestones = setOf(MilestoneId.FIRST_HARVEST),
            maxSimultaneousPlanted = 6,
        )

        val encoded = GardenSaveCodec.encode(original)
        val decoded = GardenSaveCodec.decode(encoded)

        assertEquals(185, decoded.coins)
        assertEquals(PlantType.BLUEBERRY, decoded.selectedPlant)
        assertEquals(PlantType.SUNFLOWER, decoded.plots[2].plantType)
        assertEquals(112_000L, decoded.plots[2].wateredAtEpochMs)
        assertTrue(decoded.plots[2].isGolden)
        assertEquals(PlantType.WATERMELON, decoded.plots[7].plantType)
        assertFalse(decoded.plots[7].isGolden)
        assertTrue(decoded.stats.getValue(PlantType.CARROT).discovered)
        assertEquals(4, decoded.stats.getValue(PlantType.CARROT).harvestCount)
        assertEquals(1, decoded.stats.getValue(PlantType.CARROT).goldenHarvestCount)
        assertEquals(original.upgrades, decoded.upgrades)
        assertTrue(MilestoneId.FIRST_GOLDEN in decoded.unlockedMilestones)
        assertTrue(MilestoneId.FIRST_HARVEST in decoded.claimedMilestones)
        assertEquals(6, decoded.maxSimultaneousPlanted)
    }

    @Test
    fun legacyV1SaveDecodesCleanlyWithDefaultUpgradesAndMilestones() {
        val legacy = mapOf(
            "garden_coins" to "65",
            "garden_selected_plant" to "CARROT",
            "plot_0_plant" to "STRAWBERRY",
            "plot_0_planted_ms" to "1000",
            "plot_0_watered_ms" to "2000",
            "stat_CARROT_discovered" to "true",
            "stat_CARROT_harvests" to "2",
        )
        val decoded = GardenSaveCodec.decode(legacy)
        assertEquals(65, decoded.coins)
        assertEquals(PlantType.STRAWBERRY, decoded.plots[0].plantType)
        assertFalse(decoded.plots[0].isGolden)
        assertEquals(GardenUpgrades(), decoded.upgrades)
        assertTrue(decoded.unlockedMilestones.isEmpty())
        assertEquals(1, decoded.maxSimultaneousPlanted)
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
            "stat_TOMATO_golden" to "99",
            "upg_compost" to "99",
        )
        val decoded = GardenSaveCodec.decode(corrupt)
        assertEquals(0, decoded.coins)
        assertEquals(PlantCatalog.DEFAULT_SELECTED_PLANT, decoded.selectedPlant)
        assertNull(decoded.plots[0].plantType)
        assertEquals(PlantType.CARROT, decoded.plots[1].plantType)
        assertNull(decoded.plots[1].plantedAtEpochMs)
        assertTrue(decoded.stats.getValue(PlantType.TOMATO).discovered)
        assertEquals(3, decoded.stats.getValue(PlantType.TOMATO).harvestCount)
        assertEquals(3, decoded.stats.getValue(PlantType.TOMATO).goldenHarvestCount)
        assertEquals(GardenUpgrades.MAX_COMPOST_LEVEL, decoded.upgrades.compostLevel)
    }
}
