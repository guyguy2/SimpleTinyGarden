package com.happypuppy.simpletinygarden.sim

import com.happypuppy.simpletinygarden.domain.model.GardenPlot
import com.happypuppy.simpletinygarden.domain.model.GardenUpgrades
import com.happypuppy.simpletinygarden.domain.model.MilestoneId
import com.happypuppy.simpletinygarden.domain.model.PlantCatalog
import com.happypuppy.simpletinygarden.domain.model.PlantType
import com.happypuppy.simpletinygarden.domain.model.PlotActionResult
import com.happypuppy.simpletinygarden.domain.model.PlotStage
import com.happypuppy.simpletinygarden.domain.model.UpgradeType
import com.happypuppy.simpletinygarden.domain.time.TimeProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeTimeProvider(var nowMs: Long = 1_000_000L) : TimeProvider {
    override fun nowEpochMs(): Long = nowMs
}

class GardenSimulationTest {
    @Test
    fun plantWaterGrowAndHarvestUpdatesCoinsAndDiscovery() {
        val clock = FakeTimeProvider(1_000_000L)
        val sim = GardenSimulation(
            timeProvider = clock,
            goldenRollProvider = { 0.99f }, // deterministic non-golden
        )
        sim.startGame()
        assertEquals(GamePhase.PLAYING, sim.phase)
        assertEquals(50, sim.state.coins)

        val planted = sim.tapPlot(0, clock.nowMs)
        assertTrue(planted is PlotActionResult.Planted)
        assertEquals(45, sim.state.coins)
        assertEquals(PlotStage.PLANTED_SEED, sim.plotGrowth(0, clock.nowMs).stage)

        val watered = sim.tapPlot(0, clock.nowMs)
        assertTrue(watered is PlotActionResult.Watered)

        val events = mutableListOf<GardenEvent>()
        sim.drainEvents(events)
        assertTrue(events.any { it is GardenEvent.PlotPlanted })
        assertTrue(events.any { it is GardenEvent.PlotWatered })
        events.clear()

        clock.nowMs += 30_000L
        sim.tick(0.016f, clock.nowMs)
        sim.drainEvents(events)
        assertEquals(1, events.count { it is GardenEvent.PlotBecameReady })

        events.clear()
        sim.tick(0.016f, clock.nowMs + 1_000L)
        sim.drainEvents(events)
        assertEquals(0, events.count { it is GardenEvent.PlotBecameReady })

        val harvested = sim.tapPlot(0, clock.nowMs)
        assertTrue(harvested is PlotActionResult.Harvested)
        val res = harvested as PlotActionResult.Harvested
        assertTrue(res.isFirstDiscovery)
        assertFalse(res.isGolden)
        assertEquals(55, sim.state.coins)
        assertEquals(1, sim.discoveredCount())
        assertEquals(1, sim.totalHarvests())
        assertTrue(sim.state.plots[0].isEmpty)
        assertTrue(sim.isMilestoneUnlocked(MilestoneId.FIRST_HARVEST))
    }

    @Test
    fun goldenCropDoublesRewardAndUnlocksGoldenMilestone() {
        val clock = FakeTimeProvider(1_000_000L)
        val sim = GardenSimulation(
            timeProvider = clock,
            goldenRollProvider = { 0.01f }, // always golden
        )
        sim.startGame()
        sim.tapPlot(0, clock.nowMs)
        sim.tapPlot(0, clock.nowMs)
        assertTrue(sim.state.plots[0].isGolden)

        clock.nowMs += 30_000L
        val res = sim.tapPlot(0, clock.nowMs) as PlotActionResult.Harvested
        assertTrue(res.isGolden)
        assertEquals(20, res.rewardCoins)
        assertEquals(65, sim.state.coins)
        assertEquals(1, sim.totalGoldenHarvests())
        assertTrue(sim.isMilestoneUnlocked(MilestoneId.FIRST_GOLDEN))
        assertTrue(sim.claimMilestone(MilestoneId.FIRST_GOLDEN))
        assertEquals(125, sim.state.coins)
        assertFalse(sim.claimMilestone(MilestoneId.FIRST_GOLDEN)) // prevents double claim
    }

    @Test
    fun upgradesApplyWaterAllHarvestAllCompostAndCostCaps() {
        val clock = FakeTimeProvider(2_000_000L)
        val sim = GardenSimulation(
            timeProvider = clock,
            initialSnapshot = GardenSaveSnapshot(coins = 500),
            goldenRollProvider = { 0.99f },
        )
        sim.startGame()

        assertTrue(sim.purchaseUpgrade(UpgradeType.WATER_ALL_CAN)) // -80 -> 420
        assertTrue(sim.purchaseUpgrade(UpgradeType.HARVEST_BASKET)) // -120 -> 300
        assertTrue(sim.purchaseUpgrade(UpgradeType.RICH_COMPOST)) // -60 -> 240 (0.85x duration)
        assertFalse(sim.purchaseUpgrade(UpgradeType.WATER_ALL_CAN)) // already maxed
        assertEquals(240, sim.state.coins)

        // Plant 3 plots and waterAll
        sim.tapPlot(0, clock.nowMs)
        sim.tapPlot(1, clock.nowMs)
        sim.tapPlot(2, clock.nowMs)
        assertEquals(3, sim.waterAll(clock.nowMs))
        assertEquals(0, sim.waterAll(clock.nowMs))

        // Carrot with Lv1 compost = 30_000 * 0.85 = 25_500ms
        clock.nowMs += 25_500L
        val harvestedCount = sim.harvestAll(clock.nowMs)
        assertEquals(3, harvestedCount)
        // 240 - 15 (3 carrots) + 3 * 11 (Basket +10%) = 258
        assertEquals(258, sim.state.coins)
    }

    @Test
    fun freeRecoveryCarrotTriggersWhenBrokeAndAllPlotsEmpty() {
        val clock = FakeTimeProvider(5_000_000L)
        val sim = GardenSimulation(
            timeProvider = clock,
            initialSnapshot = GardenSaveSnapshot(
                coins = 2,
                selectedPlant = PlantType.CARROT,
            ),
        )
        sim.startGame()
        assertTrue(sim.isFreeRecoveryActive())
        assertEquals(0, sim.effectiveCost(PlantType.CARROT))

        val planted = sim.tapPlot(4, clock.nowMs) as PlotActionResult.Planted
        assertTrue(planted.usedFreeRecovery)
        assertEquals(0, planted.costPaid)
        assertEquals(2, sim.state.coins)
        assertFalse(sim.isFreeRecoveryActive())
    }

    @Test
    fun insufficientCoinsEmitsEventWithoutDeducting() {
        val clock = FakeTimeProvider(2_000_000L)
        val sim = GardenSimulation(
            timeProvider = clock,
            initialSnapshot = GardenSaveSnapshot(
                coins = 10,
                selectedPlant = PlantType.PUMPKIN,
            ),
        )
        sim.startGame()
        val result = sim.tapPlot(0, clock.nowMs)
        assertTrue(result is PlotActionResult.InsufficientCoins)
        assertEquals(10, sim.state.coins)
        val events = mutableListOf<GardenEvent>()
        sim.drainEvents(events)
        assertTrue(events.any { it is GardenEvent.InsufficientCoins })
    }

    @Test
    fun resetGardenRestoresStarterCoinsEmptyPlotsUpgradesAndMilestones() {
        val clock = FakeTimeProvider(1_000_000L)
        val sim = GardenSimulation(
            timeProvider = clock,
            initialSnapshot = GardenSaveSnapshot(
                coins = 120,
                selectedPlant = PlantType.TOMATO,
                plots = List(PlantCatalog.PLOT_COUNT) { idx ->
                    if (idx == 0) GardenPlot(0, PlantType.TOMATO, 100L, 200L, isGolden = true) else GardenPlot(idx)
                },
                upgrades = GardenUpgrades(waterAllUnlocked = true, compostLevel = 2),
                unlockedMilestones = setOf(MilestoneId.FIRST_HARVEST),
                claimedMilestones = setOf(MilestoneId.FIRST_HARVEST),
                maxSimultaneousPlanted = 9,
            ),
        )
        sim.resetGarden()
        assertEquals(PlantCatalog.STARTING_COINS, sim.state.coins)
        assertEquals(PlantCatalog.DEFAULT_SELECTED_PLANT, sim.state.selectedPlant)
        assertTrue(sim.state.plots.all { it.isEmpty })
        assertEquals(0, sim.discoveredCount())
        assertEquals(0, sim.totalHarvests())
        assertEquals(GardenUpgrades(), sim.upgrades)
        assertTrue(sim.unlockedMilestones.isEmpty())
        assertTrue(sim.claimedMilestones.isEmpty())
    }
}
