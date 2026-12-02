package com.happypuppy.simpletinygarden.sim

import com.happypuppy.simpletinygarden.domain.engine.GardenRules
import com.happypuppy.simpletinygarden.domain.engine.GrowthCalculator
import com.happypuppy.simpletinygarden.domain.engine.PlotGrowthState
import com.happypuppy.simpletinygarden.domain.engine.PlotTapAction
import com.happypuppy.simpletinygarden.domain.model.GardenPlot
import com.happypuppy.simpletinygarden.domain.model.GardenState
import com.happypuppy.simpletinygarden.domain.model.PlantCatalog
import com.happypuppy.simpletinygarden.domain.model.PlantStat
import com.happypuppy.simpletinygarden.domain.model.PlantType
import com.happypuppy.simpletinygarden.domain.model.PlotActionResult
import com.happypuppy.simpletinygarden.domain.model.PlotStage
import com.happypuppy.simpletinygarden.domain.time.SystemTimeProvider
import com.happypuppy.simpletinygarden.domain.time.TimeProvider

/**
 * Pure-Kotlin game simulation wrapping [GardenRules], [GrowthCalculator], [TimeProvider],
 * lifecycle phases, discovery statistics, and one-shot [GardenEvent] emission.
 */
class GardenSimulation(
    private val timeProvider: TimeProvider = SystemTimeProvider(),
    initialSnapshot: GardenSaveSnapshot = GardenSaveSnapshot(),
) {
    val growthCalculator: GrowthCalculator = GrowthCalculator(timeProvider)
    val rules: GardenRules = GardenRules(growthCalculator)

    var phase: GamePhase = GamePhase.READY
        private set

    var state: GardenState = GardenState(
        coins = initialSnapshot.coins,
        selectedPlant = initialSnapshot.selectedPlant,
        plots = initialSnapshot.plots,
    )
        private set

    private val statsMap: LinkedHashMap<PlantType, PlantStat> = LinkedHashMap<PlantType, PlantStat>(5).apply {
        for (type in PlantType.entries) {
            put(type, initialSnapshot.stats[type] ?: PlantStat(plantType = type))
        }
    }

    private val readyAnnounced = BooleanArray(PlantCatalog.PLOT_COUNT)
    private val pendingEvents = ArrayList<GardenEvent>(8)

    var feedbackBannerText: String = ""
        private set
    var feedbackBannerTimer: Float = 0f
        private set

    init {
        syncReadyFlags(timeProvider.nowEpochMs())
    }

    val stats: Map<PlantType, PlantStat>
        get() = statsMap

    fun startGame() {
        phase = GamePhase.PLAYING
    }

    fun pauseGame() {
        if (phase == GamePhase.PLAYING) {
            phase = GamePhase.PAUSED
        }
    }

    fun resumeGame() {
        if (phase == GamePhase.PAUSED) {
            phase = GamePhase.PLAYING
        }
    }

    fun returnToTitle() {
        phase = GamePhase.READY
    }

    fun loadSnapshot(
        snapshot: GardenSaveSnapshot,
        nowEpochMs: Long = timeProvider.nowEpochMs(),
    ) {
        state = GardenState(
            coins = snapshot.coins,
            selectedPlant = snapshot.selectedPlant,
            plots = snapshot.plots,
        )
        for (type in PlantType.entries) {
            statsMap[type] = snapshot.stats[type] ?: PlantStat(plantType = type)
        }
        syncReadyFlags(nowEpochMs)
    }

    fun exportSnapshot(): GardenSaveSnapshot = GardenSaveSnapshot(
        coins = state.coins,
        selectedPlant = state.selectedPlant,
        plots = state.plots,
        stats = statsMap.toMap(),
    )

    fun tick(dt: Float, nowEpochMs: Long = timeProvider.nowEpochMs()) {
        if (feedbackBannerTimer > 0f) {
            feedbackBannerTimer = (feedbackBannerTimer - dt).coerceAtLeast(0f)
            if (feedbackBannerTimer == 0f) {
                feedbackBannerText = ""
            }
        }

        if (phase != GamePhase.PLAYING) return

        for (index in state.plots.indices) {
            val plot = state.plots[index]
            val plant = plot.plantType ?: continue
            val growth = growthCalculator.calculate(plot = plot, nowEpochMs = nowEpochMs)
            val isReady = growth.stage == PlotStage.READY_TO_HARVEST
            if (isReady && !readyAnnounced[index]) {
                readyAnnounced[index] = true
                pendingEvents.add(GardenEvent.PlotBecameReady(plotIndex = index, plantType = plant))
            }
        }
    }

    fun selectSeed(plantType: PlantType) {
        if (state.selectedPlant != plantType) {
            state = state.copy(selectedPlant = plantType)
        }
        pendingEvents.add(GardenEvent.SeedSelected(plantType))
        val cost = effectiveCost(plantType)
        val costLabel = if (cost == 0) "FREE" else "$cost coins"
        setBanner("${displayName(plantType)} selected ($costLabel)", 2.4f)
    }

    fun tapPlot(
        plotIndex: Int,
        nowEpochMs: Long = timeProvider.nowEpochMs(),
    ): PlotActionResult {
        if (!rules.isValidPlotIndex(plotIndex)) {
            return PlotActionResult.InvalidPlotIndex(plotIndex)
        }
        val plot = state.plots[plotIndex]
        return when (rules.determineTapAction(plot = plot, nowEpochMs = nowEpochMs)) {
            PlotTapAction.PLANT -> plantPlot(plotIndex = plotIndex, nowEpochMs = nowEpochMs)
            PlotTapAction.WATER -> waterPlot(plotIndex = plotIndex, nowEpochMs = nowEpochMs)
            PlotTapAction.INSPECT -> inspectPlot(plot = plot, nowEpochMs = nowEpochMs)
            PlotTapAction.HARVEST -> harvestPlot(plotIndex = plotIndex, nowEpochMs = nowEpochMs)
        }
    }

    fun resetGarden() {
        state = GardenState(
            coins = PlantCatalog.STARTING_COINS,
            selectedPlant = PlantCatalog.DEFAULT_SELECTED_PLANT,
            plots = GardenState.emptyPlots(),
        )
        for (type in PlantType.entries) {
            statsMap[type] = PlantStat(plantType = type)
        }
        readyAnnounced.fill(false)
        setBanner("Garden reset to starter defaults", 3.0f)
        pendingEvents.add(GardenEvent.GardenReset)
    }

    fun plotGrowth(
        plotIndex: Int,
        nowEpochMs: Long = timeProvider.nowEpochMs(),
    ): PlotGrowthState = growthCalculator.calculate(
        plot = state.plots[plotIndex],
        nowEpochMs = nowEpochMs,
    )

    fun isFreeRecoveryActive(): Boolean =
        rules.isFreeRecoveryActive(coins = state.coins, plots = state.plots)

    fun effectiveCost(plantType: PlantType): Int =
        rules.effectivePlantCost(plantType = plantType, coins = state.coins, plots = state.plots)

    fun canAfford(plantType: PlantType): Boolean =
        rules.canAfford(plantType = plantType, coins = state.coins, plots = state.plots)

    fun discoveredCount(): Int = statsMap.values.count { it.discovered }

    fun totalHarvests(): Int = statsMap.values.sumOf { it.harvestCount }

    fun nextReadyRemainingMs(nowEpochMs: Long = timeProvider.nowEpochMs()): Long? {
        var minMs: Long? = null
        for (plot in state.plots) {
            if (!plot.isWatered) continue
            val growth = growthCalculator.calculate(plot = plot, nowEpochMs = nowEpochMs)
            if (growth.stage != PlotStage.READY_TO_HARVEST && growth.remainingMs > 0L) {
                minMs = if (minMs == null) growth.remainingMs else minOf(minMs, growth.remainingMs)
            }
        }
        return minMs
    }

    fun countWaterNeedPlots(nowEpochMs: Long = timeProvider.nowEpochMs()): Int =
        state.plots.count { growthCalculator.calculate(it, nowEpochMs).stage == PlotStage.PLANTED_SEED }

    fun countReadyPlots(nowEpochMs: Long = timeProvider.nowEpochMs()): Int =
        state.plots.count { growthCalculator.calculate(it, nowEpochMs).stage == PlotStage.READY_TO_HARVEST }

    fun drainEvents(out: MutableList<GardenEvent>) {
        if (pendingEvents.isEmpty()) return
        out.addAll(pendingEvents)
        pendingEvents.clear()
    }

    private fun plantPlot(plotIndex: Int, nowEpochMs: Long): PlotActionResult {
        val plantType = state.selectedPlant
        val validation = rules.validatePlant(
            plotIndex = plotIndex,
            plantType = plantType,
            coins = state.coins,
            plots = state.plots,
        )
        if (validation is PlotActionResult.Planted) {
            val updatedPlots = state.plots.toMutableList()
            updatedPlots[plotIndex] = GardenPlot(
                plotIndex = plotIndex,
                plantType = plantType,
                plantedAtEpochMs = nowEpochMs,
                wateredAtEpochMs = null,
            )
            state = state.copy(
                coins = validation.remainingCoins,
                plots = updatedPlots,
            )
            readyAnnounced[plotIndex] = false
            pendingEvents.add(
                GardenEvent.PlotPlanted(
                    plotIndex = plotIndex,
                    plantType = plantType,
                    costPaid = validation.costPaid,
                    usedFreeRecovery = validation.usedFreeRecovery,
                ),
            )
            setBanner("Planted ${displayName(plantType)}! Tap again to water", 2.4f)
        } else if (validation is PlotActionResult.InsufficientCoins) {
            pendingEvents.add(
                GardenEvent.InsufficientCoins(
                    plantType = plantType,
                    requiredCoins = validation.requiredCoins,
                    availableCoins = validation.availableCoins,
                ),
            )
            val recoveryHint = if (isFreeRecoveryActive()) " Select Carrot for FREE!" else ""
            setBanner("Need ${validation.requiredCoins} coins for ${displayName(plantType)}.$recoveryHint", 3.0f)
        }
        return validation
    }

    private fun waterPlot(plotIndex: Int, nowEpochMs: Long): PlotActionResult {
        val validation = rules.validateWater(
            plotIndex = plotIndex,
            plots = state.plots,
            nowEpochMs = nowEpochMs,
        )
        if (validation is PlotActionResult.Watered) {
            val existing = state.plots[plotIndex]
            val updatedPlots = state.plots.toMutableList()
            updatedPlots[plotIndex] = existing.copy(wateredAtEpochMs = validation.wateredAtEpochMs)
            state = state.copy(plots = updatedPlots)
            readyAnnounced[plotIndex] = false
            pendingEvents.add(
                GardenEvent.PlotWatered(
                    plotIndex = plotIndex,
                    plantType = validation.plantType,
                ),
            )
            val duration = formatDurationShort(PlantCatalog.configFor(validation.plantType).growthDurationMs)
            setBanner("Watered ${displayName(validation.plantType)} ($duration to grow)", 2.4f)
        }
        return validation
    }

    private fun inspectPlot(plot: GardenPlot, nowEpochMs: Long): PlotActionResult {
        val plantType = plot.plantType ?: return PlotActionResult.PlotEmpty(plot.plotIndex)
        val growth = growthCalculator.calculate(plot = plot, nowEpochMs = nowEpochMs)
        pendingEvents.add(
            GardenEvent.PlotInspected(
                plotIndex = plot.plotIndex,
                plantType = plantType,
                stage = growth.stage,
                remainingMs = growth.remainingMs,
            ),
        )
        setBanner(
            "${displayName(plantType)} (${stageLabel(growth.stage)}) - ${formatRemaining(growth.remainingMs)} left",
            2.6f,
        )
        return PlotActionResult.StillGrowing(
            plotIndex = plot.plotIndex,
            plantType = plantType,
            stage = growth.stage,
            remainingMs = growth.remainingMs,
        )
    }

    private fun harvestPlot(plotIndex: Int, nowEpochMs: Long): PlotActionResult {
        val plantType = state.plots[plotIndex].plantType
            ?: return PlotActionResult.PlotEmpty(plotIndex)
        val existingStat = statsMap[plantType] ?: PlantStat(plantType = plantType)
        val validation = rules.validateHarvest(
            plotIndex = plotIndex,
            coins = state.coins,
            plots = state.plots,
            nowEpochMs = nowEpochMs,
            alreadyDiscovered = existingStat.discovered,
        )
        if (validation is PlotActionResult.Harvested) {
            val updatedPlots = state.plots.toMutableList()
            updatedPlots[plotIndex] = GardenPlot(plotIndex = plotIndex)
            state = state.copy(
                coins = validation.newCoinBalance,
                plots = updatedPlots,
            )
            readyAnnounced[plotIndex] = false
            statsMap[plantType] = existingStat.copy(
                discovered = true,
                harvestCount = existingStat.harvestCount + 1,
                firstHarvestedAtEpochMs = existingStat.firstHarvestedAtEpochMs ?: nowEpochMs,
            )
            pendingEvents.add(
                GardenEvent.PlotHarvested(
                    plotIndex = plotIndex,
                    plantType = plantType,
                    rewardCoins = validation.rewardCoins,
                    isFirstDiscovery = validation.isFirstDiscovery,
                ),
            )
            val prefix = if (validation.isFirstDiscovery) "New discovery! " else "Harvested "
            setBanner("$prefix${displayName(plantType)} (+${validation.rewardCoins} coins)", 2.8f)
        }
        return validation
    }

    private fun syncReadyFlags(nowEpochMs: Long) {
        for (index in state.plots.indices) {
            val growth = growthCalculator.calculate(state.plots[index], nowEpochMs)
            readyAnnounced[index] = growth.stage == PlotStage.READY_TO_HARVEST
        }
    }

    private fun setBanner(message: String, durationSeconds: Float) {
        feedbackBannerText = message
        feedbackBannerTimer = durationSeconds
    }

    companion object {
        fun displayName(type: PlantType): String = when (type) {
            PlantType.CARROT -> "Carrot"
            PlantType.STRAWBERRY -> "Strawberry"
            PlantType.SUNFLOWER -> "Sunflower"
            PlantType.TOMATO -> "Tomato"
            PlantType.PUMPKIN -> "Pumpkin"
        }

        fun shortName(type: PlantType): String = when (type) {
            PlantType.CARROT -> "Carrot"
            PlantType.STRAWBERRY -> "Berry"
            PlantType.SUNFLOWER -> "Sunflwr"
            PlantType.TOMATO -> "Tomato"
            PlantType.PUMPKIN -> "Pumpkin"
        }

        fun stageLabel(stage: PlotStage): String = when (stage) {
            PlotStage.EMPTY -> "Empty"
            PlotStage.PLANTED_SEED -> "Needs Water"
            PlotStage.SPROUT -> "Sprout"
            PlotStage.GROWING -> "Growing"
            PlotStage.MATURE -> "Mature"
            PlotStage.READY_TO_HARVEST -> "Ready!"
        }

        fun formatRemaining(remainingMs: Long): String {
            val totalSeconds = ((remainingMs + 999L) / 1_000L).coerceAtLeast(0L)
            val minutes = totalSeconds / 60L
            val seconds = totalSeconds % 60L
            return if (minutes > 0L) {
                "$minutes:${seconds.toString().padStart(2, '0')}"
            } else {
                "${seconds}s"
            }
        }

        fun formatDurationShort(durationMs: Long): String {
            val sec = durationMs / 1_000L
            return if (sec >= 60L && sec % 60L == 0L) {
                "${sec / 60L}m"
            } else if (sec >= 60L) {
                "${sec / 60L}m ${sec % 60L}s"
            } else {
                "${sec}s"
            }
        }
    }
}
