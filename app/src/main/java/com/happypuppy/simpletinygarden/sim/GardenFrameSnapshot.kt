package com.happypuppy.simpletinygarden.sim

import com.happypuppy.simpletinygarden.domain.model.PlantCatalog
import com.happypuppy.simpletinygarden.domain.model.PlantType
import com.happypuppy.simpletinygarden.domain.model.PlotStage

/**
 * Reusable per-frame scratch snapshot populated once per `render()` in a single indexed pass,
 * eliminating per-frame `PlotGrowthState`, `Iterator`, and redundant scan allocations.
 */
class GardenFrameSnapshot {
    val plotStages: Array<PlotStage> = Array(PlantCatalog.PLOT_COUNT) { PlotStage.EMPTY }
    val plotProgress: FloatArray = FloatArray(PlantCatalog.PLOT_COUNT)
    val plotRemainingMs: LongArray = LongArray(PlantCatalog.PLOT_COUNT)

    var coins: Int = 0
    var waterNeedCount: Int = 0
    var readyCount: Int = 0
    var hasNextReady: Boolean = false
    var nextReadyRemainingMs: Long = 0L
    var allPlotsEmpty: Boolean = true
    var freeRecoveryActive: Boolean = false
    var discoveredCount: Int = 0
    var claimedMilestonesCount: Int = 0
    var unclaimedMilestonesCount: Int = 0

    fun effectiveCost(plantType: PlantType): Int =
        if (freeRecoveryActive && plantType == PlantCatalog.RECOVERY_PLANT) {
            0
        } else {
            PlantCatalog.configFor(plantType).seedCost
        }

    fun canAfford(plantType: PlantType): Boolean = coins >= effectiveCost(plantType)
}

/**
 * Reusable string cache for countdown timers (`formatRemaining`) that only allocates when
 * the rounded-up integer second changes for a given slot.
 */
class RemainingTimeStringCache(slotCount: Int) {
    private val lastSeconds = LongArray(slotCount) { -1L }
    private val labels = Array(slotCount) { "" }

    fun labelFor(slot: Int, remainingMs: Long): String {
        val totalSeconds = ((remainingMs + 999L) / 1_000L).coerceAtLeast(0L)
        if (lastSeconds[slot] != totalSeconds) {
            lastSeconds[slot] = totalSeconds
            labels[slot] = GardenSimulation.formatRemaining(remainingMs)
        }
        return labels[slot]
    }
}
