package com.happypuppy.simpletinygarden.domain.engine

import com.happypuppy.simpletinygarden.domain.model.GardenPlot
import com.happypuppy.simpletinygarden.domain.model.PlantCatalog
import com.happypuppy.simpletinygarden.domain.model.PlantType
import com.happypuppy.simpletinygarden.domain.model.PlotStage
import com.happypuppy.simpletinygarden.domain.time.TimeProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for deterministic growth stage and progress calculation in [GrowthCalculator].
 */
class GrowthCalculatorTest {

    private class FakeTimeProvider(var currentEpochMs: Long) : TimeProvider {
        override fun nowEpochMs(): Long = currentEpochMs
    }

    private val fakeTime = FakeTimeProvider(currentEpochMs = 1_000_000L)
    private val calculator = GrowthCalculator(timeProvider = fakeTime)

    @Test
    fun emptyPlot_returnsEmptyStageWithZeroProgressAndRemaining() {
        val plot = GardenPlot(plotIndex = 0)

        val state = calculator.calculate(plot = plot, nowEpochMs = 1_000_000L)

        assertEquals(PlotStage.EMPTY, state.stage)
        assertEquals(0f, state.progress, 0f)
        assertEquals(0L, state.remainingMs)
        assertEquals(0L, state.elapsedMs)
        assertFalse(calculator.isReadyToHarvest(plot = plot, nowEpochMs = 1_000_000L))
    }

    @Test
    fun unwateredPlantedSeed_returnsPlantedSeedStageForAllPlants() {
        PlantType.entries.forEach { plantType ->
            val duration = PlantCatalog.configFor(plantType).growthDurationMs
            val plot = GardenPlot(
                plotIndex = 0,
                plantType = plantType,
                plantedAtEpochMs = 500_000L,
                wateredAtEpochMs = null,
            )

            val state = calculator.calculate(plot = plot, nowEpochMs = 900_000L)

            assertEquals(PlotStage.PLANTED_SEED, state.stage)
            assertEquals(0f, state.progress, 0f)
            assertEquals(duration, state.remainingMs)
            assertEquals(0L, state.elapsedMs)
        }
    }

    @Test
    fun stageTransitionBoundaries_matchExactThresholdsAcrossAllPlants() {
        val wateredAt = 1_000_000L

        PlantType.entries.forEach { plantType ->
            val duration = PlantCatalog.configFor(plantType).growthDurationMs
            val growingStartMs = (duration * 33L) / 100L
            val matureStartMs = (duration * 70L) / 100L
            val plot = GardenPlot(
                plotIndex = 0,
                plantType = plantType,
                plantedAtEpochMs = wateredAt - 1_000L,
                wateredAtEpochMs = wateredAt,
            )

            val atStart = calculator.calculate(plot = plot, nowEpochMs = wateredAt)
            assertEquals(PlotStage.SPROUT, atStart.stage)
            assertEquals(0f, atStart.progress, 0f)
            assertEquals(duration, atStart.remainingMs)
            assertEquals(0L, atStart.elapsedMs)

            val justBelowGrowing = calculator.calculate(
                plot = plot,
                nowEpochMs = wateredAt + growingStartMs - 1L,
            )
            assertEquals(PlotStage.SPROUT, justBelowGrowing.stage)
            assertTrue(justBelowGrowing.progress < GrowthCalculator.GROWING_THRESHOLD)
            assertEquals(duration - (growingStartMs - 1L), justBelowGrowing.remainingMs)

            val atGrowing = calculator.calculate(
                plot = plot,
                nowEpochMs = wateredAt + growingStartMs,
            )
            assertEquals(PlotStage.GROWING, atGrowing.stage)
            assertEquals(GrowthCalculator.GROWING_THRESHOLD, atGrowing.progress, 0.0001f)
            assertEquals(duration - growingStartMs, atGrowing.remainingMs)

            val justBelowMature = calculator.calculate(
                plot = plot,
                nowEpochMs = wateredAt + matureStartMs - 1L,
            )
            assertEquals(PlotStage.GROWING, justBelowMature.stage)
            assertTrue(justBelowMature.progress < GrowthCalculator.MATURE_THRESHOLD)
            assertEquals(duration - (matureStartMs - 1L), justBelowMature.remainingMs)

            val atMature = calculator.calculate(
                plot = plot,
                nowEpochMs = wateredAt + matureStartMs,
            )
            assertEquals(PlotStage.MATURE, atMature.stage)
            assertEquals(GrowthCalculator.MATURE_THRESHOLD, atMature.progress, 0.0001f)
            assertEquals(duration - matureStartMs, atMature.remainingMs)

            val oneMsBeforeReady = calculator.calculate(
                plot = plot,
                nowEpochMs = wateredAt + duration - 1L,
            )
            assertEquals(PlotStage.MATURE, oneMsBeforeReady.stage)
            assertTrue(oneMsBeforeReady.progress < 1f)
            assertEquals(1L, oneMsBeforeReady.remainingMs)

            val atReady = calculator.calculate(
                plot = plot,
                nowEpochMs = wateredAt + duration,
            )
            assertEquals(PlotStage.READY_TO_HARVEST, atReady.stage)
            assertEquals(1f, atReady.progress, 0f)
            assertEquals(0L, atReady.remainingMs)
            assertEquals(duration, atReady.elapsedMs)
        }
    }

    @Test
    fun offlineProgression_neverWithersAfterDays() {
        val wateredAt = 1_000_000L
        val twentyFourHoursMs = 24L * 60L * 60L * 1_000L
        val sevenDaysMs = 7L * twentyFourHoursMs

        PlantType.entries.forEach { plantType ->
            val plot = GardenPlot(
                plotIndex = 2,
                plantType = plantType,
                plantedAtEpochMs = wateredAt,
                wateredAtEpochMs = wateredAt,
            )

            listOf(twentyFourHoursMs, sevenDaysMs).forEach { offlineElapsedMs ->
                val state = calculator.calculate(
                    plot = plot,
                    nowEpochMs = wateredAt + offlineElapsedMs,
                )
                assertEquals(PlotStage.READY_TO_HARVEST, state.stage)
                assertEquals(1f, state.progress, 0f)
                assertEquals(0L, state.remainingMs)
                assertEquals(offlineElapsedMs, state.elapsedMs)
            }
        }
    }

    @Test
    fun negativeClockSkew_clampsElapsedToZeroInSproutStage() {
        val wateredAt = 1_000_000L

        PlantType.entries.forEach { plantType ->
            val duration = PlantCatalog.configFor(plantType).growthDurationMs
            val plot = GardenPlot(
                plotIndex = 4,
                plantType = plantType,
                plantedAtEpochMs = wateredAt,
                wateredAtEpochMs = wateredAt,
            )

            listOf(-5_000L, -60_000L).forEach { skewOffsetMs ->
                val state = calculator.calculate(
                    plot = plot,
                    nowEpochMs = wateredAt + skewOffsetMs,
                )
                assertEquals(PlotStage.SPROUT, state.stage)
                assertEquals(0L, state.elapsedMs)
                assertEquals(0f, state.progress, 0f)
                assertEquals(duration, state.remainingMs)
            }
        }
    }

    @Test
    fun timeProviderDefault_drivesProgressionThroughAllStages() {
        val wateredAt = 2_000_000L
        val duration = PlantCatalog.configFor(PlantType.CARROT).growthDurationMs
        val plot = GardenPlot(
            plotIndex = 1,
            plantType = PlantType.CARROT,
            plantedAtEpochMs = wateredAt,
            wateredAtEpochMs = wateredAt,
        )

        fakeTime.currentEpochMs = wateredAt
        assertEquals(PlotStage.SPROUT, calculator.calculate(plot).stage)
        assertFalse(calculator.isReadyToHarvest(plot))

        fakeTime.currentEpochMs = wateredAt + (duration * 33L) / 100L
        assertEquals(PlotStage.GROWING, calculator.calculate(plot).stage)
        assertFalse(calculator.isReadyToHarvest(plot))

        fakeTime.currentEpochMs = wateredAt + (duration * 70L) / 100L
        assertEquals(PlotStage.MATURE, calculator.calculate(plot).stage)
        assertFalse(calculator.isReadyToHarvest(plot))

        fakeTime.currentEpochMs = wateredAt + duration
        assertEquals(PlotStage.READY_TO_HARVEST, calculator.calculate(plot).stage)
        assertTrue(calculator.isReadyToHarvest(plot))
    }

    @Test
    fun durationMultiplier_acceleratesGrowthDeterministically() {
        val wateredAt = 1_000_000L
        val plot = GardenPlot(
            plotIndex = 0,
            plantType = PlantType.STRAWBERRY, // 60s base
            plantedAtEpochMs = wateredAt,
            wateredAtEpochMs = wateredAt,
        )
        // Lv2 Compost = 0.70f -> 42_000ms
        val at42s = calculator.calculate(
            plot = plot,
            nowEpochMs = wateredAt + 42_000L,
            durationMultiplier = 0.70f,
        )
        assertEquals(PlotStage.READY_TO_HARVEST, at42s.stage)
        assertEquals(0L, at42s.remainingMs)
    }
}
