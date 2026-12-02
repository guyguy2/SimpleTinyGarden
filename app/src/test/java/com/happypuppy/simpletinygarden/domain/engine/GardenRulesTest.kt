package com.happypuppy.simpletinygarden.domain.engine

import com.happypuppy.simpletinygarden.domain.model.GardenPlot
import com.happypuppy.simpletinygarden.domain.model.GardenState
import com.happypuppy.simpletinygarden.domain.model.PlantCatalog
import com.happypuppy.simpletinygarden.domain.model.PlantType
import com.happypuppy.simpletinygarden.domain.model.PlotActionResult
import com.happypuppy.simpletinygarden.domain.model.PlotStage
import com.happypuppy.simpletinygarden.domain.time.TimeProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for economy rules, free recovery, tap routing, and action validation in [GardenRules].
 */
class GardenRulesTest {

    private val timeProvider = TimeProvider { 1_000_000L }
    private val growthCalculator = GrowthCalculator(timeProvider = timeProvider)
    private val rules = GardenRules(growthCalculator = growthCalculator)

    @Test
    fun affordabilityAndEffectiveCost_acrossAllPlantsAndCoinLevelsWithEmptyPlots() {
        val emptyPlots = GardenState.emptyPlots()
        val coinLevels = listOf(50, 20, 10, 5, 4, 0)

        coinLevels.forEach { coins ->
            PlantType.entries.forEach { plantType ->
                val baseCost = PlantCatalog.configFor(plantType).seedCost
                val expectFreeRecoveryCarrot = coins < PlantCatalog.cheapestSeedCost && plantType == PlantType.CARROT
                val expectedCost = if (expectFreeRecoveryCarrot) 0 else baseCost
                val expectedAffordable = coins >= expectedCost

                assertEquals(
                    expectedCost,
                    rules.effectivePlantCost(plantType = plantType, coins = coins, plots = emptyPlots),
                )
                assertEquals(
                    expectedAffordable,
                    rules.canAfford(plantType = plantType, coins = coins, plots = emptyPlots),
                )
            }
        }
    }

    @Test
    fun freeRecovery_activatesOnlyForCarrotWhenCoinsZeroToFourAndAllPlotsEmpty() {
        val emptyPlots = GardenState.emptyPlots()

        (0..4).forEach { coins ->
            assertTrue(rules.isFreeRecoveryActive(coins = coins, plots = emptyPlots))
            assertEquals(0, rules.effectivePlantCost(PlantType.CARROT, coins, emptyPlots))
            assertTrue(rules.canAfford(PlantType.CARROT, coins, emptyPlots))

            val carrotResult = rules.validatePlant(
                plotIndex = 0,
                plantType = PlantType.CARROT,
                coins = coins,
                plots = emptyPlots,
            )
            assertEquals(
                PlotActionResult.Planted(
                    plotIndex = 0,
                    plantType = PlantType.CARROT,
                    costPaid = 0,
                    usedFreeRecovery = true,
                    remainingCoins = coins,
                ),
                carrotResult,
            )

            PlantType.entries
                .filter { it != PlantType.CARROT }
                .forEach { otherPlant ->
                    val expectedCost = PlantCatalog.configFor(otherPlant).seedCost
                    assertEquals(expectedCost, rules.effectivePlantCost(otherPlant, coins, emptyPlots))
                    assertFalse(rules.canAfford(otherPlant, coins, emptyPlots))

                    val result = rules.validatePlant(
                        plotIndex = 0,
                        plantType = otherPlant,
                        coins = coins,
                        plots = emptyPlots,
                    )
                    assertEquals(
                        PlotActionResult.InsufficientCoins(
                            plantType = otherPlant,
                            requiredCoins = expectedCost,
                            availableCoins = coins,
                        ),
                        result,
                    )
                }
        }
    }

    @Test
    fun freeRecovery_deactivatesWhenCoinsAtLeastFive() {
        val emptyPlots = GardenState.emptyPlots()

        listOf(5, 50).forEach { coins ->
            assertFalse(rules.isFreeRecoveryActive(coins = coins, plots = emptyPlots))
            assertEquals(5, rules.effectivePlantCost(PlantType.CARROT, coins, emptyPlots))

            val result = rules.validatePlant(
                plotIndex = 3,
                plantType = PlantType.CARROT,
                coins = coins,
                plots = emptyPlots,
            )
            assertEquals(
                PlotActionResult.Planted(
                    plotIndex = 3,
                    plantType = PlantType.CARROT,
                    costPaid = 5,
                    usedFreeRecovery = false,
                    remainingCoins = coins - 5,
                ),
                result,
            )
        }
    }

    @Test
    fun freeRecovery_deactivatesWhenAnyPlotIsOccupied() {
        listOf(0, 4).forEach { coins ->
            listOf(0, 4, 8).forEach { occupiedIndex ->
                val plots = GardenState.emptyPlots().map { plot ->
                    if (plot.plotIndex == occupiedIndex) {
                        plot.copy(plantType = PlantType.CARROT, plantedAtEpochMs = 900_000L)
                    } else {
                        plot
                    }
                }
                val emptyTargetIndex = if (occupiedIndex == 0) 1 else 0

                assertFalse(rules.isFreeRecoveryActive(coins = coins, plots = plots))
                assertEquals(5, rules.effectivePlantCost(PlantType.CARROT, coins, plots))
                assertFalse(rules.canAfford(PlantType.CARROT, coins, plots))

                val result = rules.validatePlant(
                    plotIndex = emptyTargetIndex,
                    plantType = PlantType.CARROT,
                    coins = coins,
                    plots = plots,
                )
                assertEquals(
                    PlotActionResult.InsufficientCoins(
                        plantType = PlantType.CARROT,
                        requiredCoins = 5,
                        availableCoins = coins,
                    ),
                    result,
                )
            }
        }
    }

    @Test
    fun invalidPlotActions_returnTypedErrors() {
        val emptyPlots = GardenState.emptyPlots()

        listOf(-1, 9).forEach { badIndex ->
            assertFalse(rules.isValidPlotIndex(badIndex))
            assertEquals(
                PlotActionResult.InvalidPlotIndex(badIndex),
                rules.validatePlant(badIndex, PlantType.CARROT, 50, emptyPlots),
            )
            assertEquals(
                PlotActionResult.InvalidPlotIndex(badIndex),
                rules.validateWater(badIndex, emptyPlots, 1_000_000L),
            )
            assertEquals(
                PlotActionResult.InvalidPlotIndex(badIndex),
                rules.validateHarvest(badIndex, 50, emptyPlots, 1_000_000L),
            )
        }

        val plantedPlot = GardenPlot(
            plotIndex = 0,
            plantType = PlantType.STRAWBERRY,
            plantedAtEpochMs = 900_000L,
            wateredAtEpochMs = null,
        )
        val plotsWithUnwatered = plotsWithSingleOverride(plantedPlot)

        assertEquals(
            PlotActionResult.PlotOccupied(plotIndex = 0, existingPlant = PlantType.STRAWBERRY),
            rules.validatePlant(0, PlantType.CARROT, 50, plotsWithUnwatered),
        )
        assertEquals(
            PlotActionResult.PlotEmpty(plotIndex = 1),
            rules.validateWater(1, plotsWithUnwatered, 1_000_000L),
        )
        assertEquals(
            PlotActionResult.PlotEmpty(plotIndex = 1),
            rules.validateHarvest(1, 50, plotsWithUnwatered, 1_000_000L),
        )

        val wateredAt = 1_000_000L
        val strawberryDuration = PlantCatalog.configFor(PlantType.STRAWBERRY).growthDurationMs
        val wateredPlot = GardenPlot(
            plotIndex = 0,
            plantType = PlantType.STRAWBERRY,
            plantedAtEpochMs = 900_000L,
            wateredAtEpochMs = wateredAt,
        )
        val plotsWithWatered = plotsWithSingleOverride(wateredPlot)

        assertEquals(
            PlotActionResult.AlreadyWatered(plotIndex = 0, plantType = PlantType.STRAWBERRY),
            rules.validateWater(0, plotsWithWatered, wateredAt + 5_000L),
        )

        val unwateredHarvest = rules.validateHarvest(0, 50, plotsWithUnwatered, wateredAt)
        assertEquals(
            PlotActionResult.NotReadyToHarvest(
                plotIndex = 0,
                plantType = PlantType.STRAWBERRY,
                currentStage = PlotStage.PLANTED_SEED,
                remainingMs = strawberryDuration,
            ),
            unwateredHarvest,
        )

        val stageTimestamps = listOf(
            PlotStage.SPROUT to wateredAt,
            PlotStage.GROWING to wateredAt + (strawberryDuration * 33L) / 100L,
            PlotStage.MATURE to wateredAt + (strawberryDuration * 70L) / 100L,
        )
        stageTimestamps.forEach { (expectedStage, nowMs) ->
            val harvestResult = rules.validateHarvest(0, 50, plotsWithWatered, nowMs)
            assertTrue(harvestResult is PlotActionResult.NotReadyToHarvest)
            val notReady = harvestResult as PlotActionResult.NotReadyToHarvest
            assertEquals(expectedStage, notReady.currentStage)
            assertTrue(notReady.remainingMs > 0L)
        }
    }

    @Test
    fun validTransitions_plantWaterAndHarvestAllFivePlants() {
        val emptyPlots = GardenState.emptyPlots()
        val plantNormal = rules.validatePlant(
            plotIndex = 2,
            plantType = PlantType.TOMATO,
            coins = 50,
            plots = emptyPlots,
        )
        assertEquals(
            PlotActionResult.Planted(
                plotIndex = 2,
                plantType = PlantType.TOMATO,
                costPaid = 20,
                usedFreeRecovery = false,
                remainingCoins = 30,
            ),
            plantNormal,
        )

        val unwatered = GardenPlot(
            plotIndex = 2,
            plantType = PlantType.TOMATO,
            plantedAtEpochMs = 1_000_000L,
            wateredAtEpochMs = null,
        )
        val waterResult = rules.validateWater(
            plotIndex = 2,
            plots = plotsWithSingleOverride(unwatered),
            nowEpochMs = 1_005_000L,
        )
        assertEquals(
            PlotActionResult.Watered(
                plotIndex = 2,
                plantType = PlantType.TOMATO,
                wateredAtEpochMs = 1_005_000L,
            ),
            waterResult,
        )

        val wateredAt = 1_000_000L
        val startingCoins = 42
        PlantType.entries.forEach { plantType ->
            val config = PlantCatalog.configFor(plantType)
            val readyPlot = GardenPlot(
                plotIndex = 5,
                plantType = plantType,
                plantedAtEpochMs = wateredAt,
                wateredAtEpochMs = wateredAt,
            )
            val plots = plotsWithSingleOverride(readyPlot)
            val readyAt = wateredAt + config.growthDurationMs

            val firstDiscovery = rules.validateHarvest(
                plotIndex = 5,
                coins = startingCoins,
                plots = plots,
                nowEpochMs = readyAt,
                alreadyDiscovered = false,
            )
            assertEquals(
                PlotActionResult.Harvested(
                    plotIndex = 5,
                    plantType = plantType,
                    rewardCoins = config.harvestReward,
                    newCoinBalance = startingCoins + config.harvestReward,
                    isFirstDiscovery = true,
                ),
                firstDiscovery,
            )

            val repeatHarvest = rules.validateHarvest(
                plotIndex = 5,
                coins = startingCoins,
                plots = plots,
                nowEpochMs = readyAt,
                alreadyDiscovered = true,
            )
            assertEquals(
                PlotActionResult.Harvested(
                    plotIndex = 5,
                    plantType = plantType,
                    rewardCoins = config.harvestReward,
                    newCoinBalance = startingCoins + config.harvestReward,
                    isFirstDiscovery = false,
                ),
                repeatHarvest,
            )
        }
    }

    @Test
    fun determineTapAction_mapsAllSixPlotStages() {
        val wateredAt = 1_000_000L
        val duration = PlantCatalog.configFor(PlantType.CARROT).growthDurationMs

        val emptyPlot = GardenPlot(plotIndex = 0)
        assertEquals(PlotTapAction.PLANT, rules.determineTapAction(emptyPlot, wateredAt))

        val plantedSeed = GardenPlot(
            plotIndex = 0,
            plantType = PlantType.CARROT,
            plantedAtEpochMs = wateredAt,
            wateredAtEpochMs = null,
        )
        assertEquals(PlotTapAction.WATER, rules.determineTapAction(plantedSeed, wateredAt))

        val wateredPlot = plantedSeed.copy(wateredAtEpochMs = wateredAt)
        assertEquals(PlotTapAction.INSPECT, rules.determineTapAction(wateredPlot, wateredAt))
        assertEquals(
            PlotTapAction.INSPECT,
            rules.determineTapAction(wateredPlot, wateredAt + (duration * 33L) / 100L),
        )
        assertEquals(
            PlotTapAction.INSPECT,
            rules.determineTapAction(wateredPlot, wateredAt + (duration * 70L) / 100L),
        )
        assertEquals(
            PlotTapAction.HARVEST,
            rules.determineTapAction(wateredPlot, wateredAt + duration),
        )
    }

    @Test
    fun harvestReward_appliesBasketBonusAndGoldenDoubler() {
        assertEquals(10, GardenRules.computeHarvestReward(PlantType.CARROT, 1.0f, false))
        assertEquals(11, GardenRules.computeHarvestReward(PlantType.CARROT, 1.10f, false))
        assertEquals(20, GardenRules.computeHarvestReward(PlantType.CARROT, 1.0f, true))
        assertEquals(22, GardenRules.computeHarvestReward(PlantType.CARROT, 1.10f, true))
        assertEquals(276, GardenRules.computeHarvestReward(PlantType.WATERMELON, 1.10f, true))
    }

    private fun plotsWithSingleOverride(overridePlot: GardenPlot): List<GardenPlot> =
        GardenState.emptyPlots().map { plot ->
            if (plot.plotIndex == overridePlot.plotIndex) overridePlot else plot
        }
}
