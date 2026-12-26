package com.happypuppy.simpletinygarden.domain.engine

import com.happypuppy.simpletinygarden.domain.model.GardenPlot
import com.happypuppy.simpletinygarden.domain.model.PlantCatalog
import com.happypuppy.simpletinygarden.domain.model.PlantType
import com.happypuppy.simpletinygarden.domain.model.PlotStage
import com.happypuppy.simpletinygarden.domain.time.TimeProvider
import kotlin.math.nextDown

/**
 * Evaluated deterministic growth snapshot for a garden plot at a given instant.
 */
data class PlotGrowthState(
    val stage: PlotStage,
    val progress: Float,
    val remainingMs: Long,
    val elapsedMs: Long,
)

/**
 * Pure deterministic calculator that derives plot growth stage, normalized progress, and
 * remaining milliseconds from persisted watering timestamps and an injectable [TimeProvider].
 */
class GrowthCalculator(
    private val timeProvider: TimeProvider,
) {
    /** Computes the current growth state of [plot] at [nowEpochMs]. */
    fun calculate(
        plot: GardenPlot,
        nowEpochMs: Long = timeProvider.nowEpochMs(),
        durationMultiplier: Float = 1.0f,
    ): PlotGrowthState = calculate(
        plantType = plot.plantType,
        wateredAtEpochMs = plot.wateredAtEpochMs,
        nowEpochMs = nowEpochMs,
        durationMultiplier = durationMultiplier,
    )

    /** Computes growth state for a [plantType] watered at [wateredAtEpochMs] as of [nowEpochMs]. */
    fun calculate(
        plantType: PlantType?,
        wateredAtEpochMs: Long?,
        nowEpochMs: Long = timeProvider.nowEpochMs(),
        durationMultiplier: Float = 1.0f,
    ): PlotGrowthState {
        if (plantType == null) {
            return PlotGrowthState(
                stage = PlotStage.EMPTY,
                progress = 0f,
                remainingMs = 0L,
                elapsedMs = 0L,
            )
        }

        val growthDurationMs = effectiveDurationMs(
            baseDurationMs = PlantCatalog.configFor(plantType).growthDurationMs,
            durationMultiplier = durationMultiplier,
        )
        if (wateredAtEpochMs == null) {
            return PlotGrowthState(
                stage = PlotStage.PLANTED_SEED,
                progress = 0f,
                remainingMs = growthDurationMs,
                elapsedMs = 0L,
            )
        }

        // Clamp negative clock skew so device time adjustments never yield negative progress.
        val elapsedMs = (nowEpochMs - wateredAtEpochMs).coerceAtLeast(0L)
        if (elapsedMs >= growthDurationMs) {
            return PlotGrowthState(
                stage = PlotStage.READY_TO_HARVEST,
                progress = READY_THRESHOLD,
                remainingMs = 0L,
                elapsedMs = elapsedMs,
            )
        }

        // Cap below 1.0f while remainingMs > 0 so Float rounding never promotes prematurely.
        val progress = (elapsedMs.toDouble() / growthDurationMs.toDouble())
            .toFloat()
            .coerceIn(0f, READY_THRESHOLD.nextDown())
        val remainingMs = growthDurationMs - elapsedMs
        return PlotGrowthState(
            stage = stageForProgress(progress),
            progress = progress,
            remainingMs = remainingMs,
            elapsedMs = elapsedMs,
        )
    }

    /** Returns true when [plot] has reached [PlotStage.READY_TO_HARVEST] at [nowEpochMs]. */
    fun isReadyToHarvest(
        plot: GardenPlot,
        nowEpochMs: Long = timeProvider.nowEpochMs(),
        durationMultiplier: Float = 1.0f,
    ): Boolean = computeStage(
        plot = plot,
        nowEpochMs = nowEpochMs,
        durationMultiplier = durationMultiplier,
    ) == PlotStage.READY_TO_HARVEST

    /**
     * Zero-allocation stage calculation for hot loops (`tick()`, plot counters).
     */
    fun computeStage(
        plot: GardenPlot,
        nowEpochMs: Long = timeProvider.nowEpochMs(),
        durationMultiplier: Float = 1.0f,
    ): PlotStage {
        val plantType = plot.plantType ?: return PlotStage.EMPTY
        val wateredAtEpochMs = plot.wateredAtEpochMs ?: return PlotStage.PLANTED_SEED
        val growthDurationMs = effectiveDurationMs(
            baseDurationMs = PlantCatalog.configFor(plantType).growthDurationMs,
            durationMultiplier = durationMultiplier,
        )
        val elapsedMs = (nowEpochMs - wateredAtEpochMs).coerceAtLeast(0L)
        if (elapsedMs >= growthDurationMs) return PlotStage.READY_TO_HARVEST
        val progress = (elapsedMs.toDouble() / growthDurationMs.toDouble())
            .toFloat()
            .coerceIn(0f, READY_THRESHOLD.nextDown())
        return stageForProgress(progress)
    }

    /**
     * Zero-allocation calculation that writes stage, progress, and remaining milliseconds
     * directly into pre-allocated parallel arrays at [slotIndex].
     */
    fun calculateInto(
        plot: GardenPlot,
        nowEpochMs: Long,
        durationMultiplier: Float,
        slotIndex: Int,
        outStages: Array<PlotStage>,
        outProgress: FloatArray,
        outRemainingMs: LongArray,
    ) {
        val plantType = plot.plantType
        if (plantType == null) {
            outStages[slotIndex] = PlotStage.EMPTY
            outProgress[slotIndex] = 0f
            outRemainingMs[slotIndex] = 0L
            return
        }
        val growthDurationMs = effectiveDurationMs(
            baseDurationMs = PlantCatalog.configFor(plantType).growthDurationMs,
            durationMultiplier = durationMultiplier,
        )
        val wateredAtEpochMs = plot.wateredAtEpochMs
        if (wateredAtEpochMs == null) {
            outStages[slotIndex] = PlotStage.PLANTED_SEED
            outProgress[slotIndex] = 0f
            outRemainingMs[slotIndex] = growthDurationMs
            return
        }
        val elapsedMs = (nowEpochMs - wateredAtEpochMs).coerceAtLeast(0L)
        if (elapsedMs >= growthDurationMs) {
            outStages[slotIndex] = PlotStage.READY_TO_HARVEST
            outProgress[slotIndex] = READY_THRESHOLD
            outRemainingMs[slotIndex] = 0L
            return
        }
        val progress = (elapsedMs.toDouble() / growthDurationMs.toDouble())
            .toFloat()
            .coerceIn(0f, READY_THRESHOLD.nextDown())
        outStages[slotIndex] = stageForProgress(progress)
        outProgress[slotIndex] = progress
        outRemainingMs[slotIndex] = growthDurationMs - elapsedMs
    }

    companion object {
        const val GROWING_THRESHOLD: Float = 0.33f
        const val MATURE_THRESHOLD: Float = 0.70f
        const val READY_THRESHOLD: Float = 1.00f

        fun effectiveDurationMs(baseDurationMs: Long, durationMultiplier: Float): Long =
            if (durationMultiplier >= 0.9999f) {
                baseDurationMs
            } else {
                (baseDurationMs * durationMultiplier.coerceIn(0.25f, 1.0f))
                    .toLong()
                    .coerceAtLeast(1_000L)
            }

        /** Maps a watered growth [progress] ratio in `0f..1f` to its [PlotStage]. */
        fun stageForProgress(progress: Float): PlotStage = when {
            progress >= READY_THRESHOLD -> PlotStage.READY_TO_HARVEST
            progress >= MATURE_THRESHOLD -> PlotStage.MATURE
            progress >= GROWING_THRESHOLD -> PlotStage.GROWING
            else -> PlotStage.SPROUT
        }
    }
}
