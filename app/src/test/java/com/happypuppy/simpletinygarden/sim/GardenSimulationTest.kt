package com.happypuppy.simpletinygarden.sim

import com.happypuppy.simpletinygarden.domain.model.GardenPlot
import com.happypuppy.simpletinygarden.domain.model.PlantCatalog
import com.happypuppy.simpletinygarden.domain.model.PlantType
import com.happypuppy.simpletinygarden.domain.model.PlotActionResult
import com.happypuppy.simpletinygarden.domain.model.PlotStage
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
        val sim = GardenSimulation(timeProvider = clock)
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

        // Advance past carrot growth duration (30s)
        clock.nowMs += 30_000L
        sim.tick(0.016f, clock.nowMs)
        sim.drainEvents(events)
        assertEquals(1, events.count { it is GardenEvent.PlotBecameReady })

        // Second tick must not re-emit PlotBecameReady
        events.clear()
        sim.tick(0.016f, clock.nowMs + 1_000L)
        sim.drainEvents(events)
        assertEquals(0, events.count { it is GardenEvent.PlotBecameReady })

        val harvested = sim.tapPlot(0, clock.nowMs)
        assertTrue(harvested is PlotActionResult.Harvested)
        val res = harvested as PlotActionResult.Harvested
        assertTrue(res.isFirstDiscovery)
        assertEquals(55, sim.state.coins)
        assertEquals(1, sim.discoveredCount())
        assertEquals(1, sim.totalHarvests())
        assertTrue(sim.state.plots[0].isEmpty)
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
    fun resetGardenRestoresStarterCoinsEmptyPlotsAndZeroStats() {
        val clock = FakeTimeProvider(1_000_000L)
        val sim = GardenSimulation(
            timeProvider = clock,
            initialSnapshot = GardenSaveSnapshot(
                coins = 120,
                selectedPlant = PlantType.TOMATO,
                plots = List(PlantCatalog.PLOT_COUNT) { idx ->
                    if (idx == 0) GardenPlot(0, PlantType.TOMATO, 100L, 200L) else GardenPlot(idx)
                },
            ),
        )
        sim.resetGarden()
        assertEquals(PlantCatalog.STARTING_COINS, sim.state.coins)
        assertEquals(PlantCatalog.DEFAULT_SELECTED_PLANT, sim.state.selectedPlant)
        assertTrue(sim.state.plots.all { it.isEmpty })
        assertEquals(0, sim.discoveredCount())
        assertEquals(0, sim.totalHarvests())
    }
}
