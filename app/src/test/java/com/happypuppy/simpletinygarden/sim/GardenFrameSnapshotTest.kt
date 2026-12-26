package com.happypuppy.simpletinygarden.sim

import com.happypuppy.simpletinygarden.domain.model.GardenUpgrades
import com.happypuppy.simpletinygarden.domain.model.MilestoneId
import com.happypuppy.simpletinygarden.domain.model.PlantCatalog
import com.happypuppy.simpletinygarden.domain.model.PlantType
import com.happypuppy.simpletinygarden.domain.time.TimeProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

private class SnapshotClock(var nowMs: Long = 10_000L) : TimeProvider {
    override fun nowEpochMs(): Long = nowMs
}

class GardenFrameSnapshotTest {

    @Test
    fun frameSnapshotMatchesDirectSimulationCalculationsAcrossAllStates() {
        val clock = SnapshotClock(100_000L)
        val sim = GardenSimulation(
            timeProvider = clock,
            initialSnapshot = GardenSaveSnapshot(
                coins = 200,
                upgrades = GardenUpgrades(waterAllUnlocked = true, harvestAllUnlocked = true, compostLevel = 1),
            ),
            goldenRollProvider = { 0.99f },
        )
        sim.startGame()
        val snap = GardenFrameSnapshot()

        // Plant plot 0 (unwatered), plot 1 (watered, growing), plot 2 (watered, ready)
        sim.selectSeed(PlantType.CARROT) // 30s * 0.85 = 25.5s
        sim.tapPlot(0, clock.nowMs)
        sim.tapPlot(1, clock.nowMs)
        sim.tapPlot(2, clock.nowMs)
        sim.tapPlot(2, clock.nowMs) // water plot 2 at t=100s
        clock.nowMs += 20_000L
        sim.tapPlot(1, clock.nowMs) // water plot 1 at t=120s
        clock.nowMs += 6_000L // t=126s -> plot 2 elapsed 26s (ready!), plot 1 elapsed 6s (growing, 19.5s left), plot 0 unwatered

        sim.refreshFrameSnapshot(clock.nowMs, snap)

        assertEquals(sim.state.coins, snap.coins)
        assertEquals(sim.countWaterNeedPlots(clock.nowMs), snap.waterNeedCount)
        assertEquals(sim.countReadyPlots(clock.nowMs), snap.readyCount)
        assertEquals(sim.isFreeRecoveryActive(), snap.freeRecoveryActive)
        assertEquals(sim.discoveredCount(), snap.discoveredCount)
        assertEquals(sim.claimedMilestones.size, snap.claimedMilestonesCount)
        assertEquals(sim.unclaimedMilestoneCount(), snap.unclaimedMilestonesCount)

        val directNext = sim.nextReadyRemainingMs(clock.nowMs)
        assertEquals(directNext != null, snap.hasNextReady)
        assertEquals(directNext ?: 0L, snap.nextReadyRemainingMs)

        for (i in 0 until PlantCatalog.PLOT_COUNT) {
            val direct = sim.plotGrowth(i, clock.nowMs)
            assertEquals("Plot $i stage", direct.stage, snap.plotStages[i])
            assertEquals("Plot $i progress", direct.progress, snap.plotProgress[i], 0.0001f)
            assertEquals("Plot $i remainingMs", direct.remainingMs, snap.plotRemainingMs[i])
        }

        for (type in PlantType.entries) {
            assertEquals(sim.effectiveCost(type), snap.effectiveCost(type))
            assertEquals(sim.canAfford(type), snap.canAfford(type))
        }

        // Harvest plot 2 -> unlocks FIRST_HARVEST milestone
        sim.tapPlot(2, clock.nowMs)
        sim.refreshFrameSnapshot(clock.nowMs, snap)
        assertEquals(1, snap.discoveredCount)
        assertEquals(1, snap.unclaimedMilestonesCount)
        assertEquals(0, snap.claimedMilestonesCount)

        // Claim milestone -> updates claimed & unclaimed counters
        sim.claimMilestone(MilestoneId.FIRST_HARVEST)
        sim.refreshFrameSnapshot(clock.nowMs, snap)
        assertEquals(0, snap.unclaimedMilestonesCount)
        assertEquals(1, snap.claimedMilestonesCount)
    }

    @Test
    fun frameSnapshotDetectsFreeRecoveryAndMatchesEffectiveCost() {
        val clock = SnapshotClock(10_000L)
        val sim = GardenSimulation(
            timeProvider = clock,
            initialSnapshot = GardenSaveSnapshot(coins = 0),
        )
        val snap = GardenFrameSnapshot()
        sim.refreshFrameSnapshot(clock.nowMs, snap)

        assertEquals(true, snap.allPlotsEmpty)
        assertEquals(true, snap.freeRecoveryActive)
        assertEquals(0, snap.effectiveCost(PlantType.CARROT))
        assertEquals(true, snap.canAfford(PlantType.CARROT))
        assertEquals(false, snap.canAfford(PlantType.RADISH))
    }

    @Test
    fun remainingTimeStringCacheReusesInstanceWithinSameSecondAndUpdatesAcrossBoundaries() {
        val cache = RemainingTimeStringCache(slotCount = 2)
        val a = cache.labelFor(0, 61_400L) // ceil -> 62s -> "1:02"
        val b = cache.labelFor(0, 61_001L) // ceil -> 62s -> same cached String instance
        assertEquals("1:02", a)
        assertSame("Expected cached string reuse within same second", a, b)

        val c = cache.labelFor(0, 61_000L) // ceil -> 61s -> "1:01"
        assertEquals("1:01", c)
        assertEquals(GardenSimulation.formatRemaining(61_000L), c)

        val d = cache.labelFor(1, 5_001L) // ceil -> 6s -> "6s"
        assertEquals("6s", d)
        assertEquals(GardenSimulation.formatRemaining(5_001L), d)
    }
}
