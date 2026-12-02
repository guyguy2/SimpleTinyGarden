package com.happypuppy.simpletinygarden.domain.repository

import com.happypuppy.simpletinygarden.domain.model.GardenState
import com.happypuppy.simpletinygarden.domain.model.PlantStat
import com.happypuppy.simpletinygarden.domain.model.PlantType
import com.happypuppy.simpletinygarden.domain.model.PlotActionResult
import kotlinx.coroutines.flow.Flow

/**
 * Offline persistence contract for the garden economy, 3x3 plots, and plant harvest statistics.
 */
interface GardenRepository {
    /** Observes the current coin balance, selected seed, and normalized 9-plot grid. */
    fun observeGardenState(): Flow<GardenState>

    /** Observes discovery and harvest statistics for every cataloged [PlantType]. */
    fun observePlantStats(): Flow<List<PlantStat>>

    /** Idempotently seeds default garden state, plots, and plant stats if missing. */
    suspend fun ensureInitialized()

    /** Persists the active [plantType] selected for 1-tap planting. */
    suspend fun selectSeed(plantType: PlantType)

    /** Atomically validates affordability, deducts coins, and plants [plantType] in [plotIndex]. */
    suspend fun plantSeed(
        plotIndex: Int,
        plantType: PlantType,
        nowEpochMs: Long,
    ): PlotActionResult

    /** Atomically marks an unwatered planted seed at [plotIndex] as watered at [nowEpochMs]. */
    suspend fun waterPlot(
        plotIndex: Int,
        nowEpochMs: Long,
    ): PlotActionResult

    /** Atomically verifies harvest readiness, clears [plotIndex], awards coins, and updates stats. */
    suspend fun harvestPlot(
        plotIndex: Int,
        nowEpochMs: Long,
    ): PlotActionResult

    /** Atomically resets coins, selected seed, plots, and plant stats back to starter defaults. */
    suspend fun resetGarden()
}
