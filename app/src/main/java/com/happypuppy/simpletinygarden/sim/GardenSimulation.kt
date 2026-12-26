package com.happypuppy.simpletinygarden.sim

import com.happypuppy.simpletinygarden.domain.engine.GardenRules
import com.happypuppy.simpletinygarden.domain.engine.GrowthCalculator
import com.happypuppy.simpletinygarden.domain.engine.PlotGrowthState
import com.happypuppy.simpletinygarden.domain.engine.PlotTapAction
import com.happypuppy.simpletinygarden.domain.model.GardenPlot
import com.happypuppy.simpletinygarden.domain.model.GardenState
import com.happypuppy.simpletinygarden.domain.model.GardenUpgrades
import com.happypuppy.simpletinygarden.domain.model.MilestoneCatalog
import com.happypuppy.simpletinygarden.domain.model.MilestoneId
import com.happypuppy.simpletinygarden.domain.model.PlantCatalog
import com.happypuppy.simpletinygarden.domain.model.PlantStat
import com.happypuppy.simpletinygarden.domain.model.PlantType
import com.happypuppy.simpletinygarden.domain.model.PlotActionResult
import com.happypuppy.simpletinygarden.domain.model.PlotStage
import com.happypuppy.simpletinygarden.domain.model.UpgradeType
import com.happypuppy.simpletinygarden.domain.time.SystemTimeProvider
import com.happypuppy.simpletinygarden.domain.time.TimeProvider
import kotlin.random.Random

/**
 * Pure-Kotlin game simulation wrapping [GardenRules], [GrowthCalculator], [TimeProvider],
 * permanent upgrades, Golden Harvest rolls, offline milestones, and one-shot [GardenEvent] emission.
 */
class GardenSimulation(
    private val timeProvider: TimeProvider = SystemTimeProvider(),
    initialSnapshot: GardenSaveSnapshot = GardenSaveSnapshot(),
    private val goldenRollProvider: () -> Float = { Random.nextFloat() },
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

    var upgrades: GardenUpgrades = initialSnapshot.upgrades
        private set

    var maxSimultaneousPlanted: Int = initialSnapshot.maxSimultaneousPlanted
        private set

    private val statsMap: LinkedHashMap<PlantType, PlantStat> =
        LinkedHashMap<PlantType, PlantStat>(PlantType.entries.size).apply {
            for (type in PlantType.entries) {
                put(type, initialSnapshot.stats[type] ?: PlantStat(plantType = type))
            }
        }

    private val unlockedMilestonesSet = LinkedHashSet<MilestoneId>().apply {
        addAll(initialSnapshot.unlockedMilestones)
        addAll(initialSnapshot.claimedMilestones)
    }
    private val claimedMilestonesSet = LinkedHashSet<MilestoneId>().apply {
        addAll(initialSnapshot.claimedMilestones)
    }

    private val readyAnnounced = BooleanArray(PlantCatalog.PLOT_COUNT)
    private val pendingEvents = ArrayList<GardenEvent>(16)

    private var cachedDiscoveredCount: Int = 0
    private var cachedTotalHarvests: Int = 0
    private var cachedTotalGoldenHarvests: Int = 0
    private var cachedUnclaimedMilestonesCount: Int = 0

    var feedbackBannerText: String = ""
        private set
    var feedbackBannerTimer: Float = 0f
        private set

    init {
        recomputeCachedCounters()
        syncReadyFlags(timeProvider.nowEpochMs())
        evaluateMilestones(emitEvents = false)
    }

    val stats: Map<PlantType, PlantStat>
        get() = statsMap

    val unlockedMilestones: Set<MilestoneId>
        get() = unlockedMilestonesSet

    val claimedMilestones: Set<MilestoneId>
        get() = claimedMilestonesSet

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
        upgrades = snapshot.upgrades
        maxSimultaneousPlanted = snapshot.maxSimultaneousPlanted
        for (type in PlantType.entries) {
            statsMap[type] = snapshot.stats[type] ?: PlantStat(plantType = type)
        }
        unlockedMilestonesSet.clear()
        unlockedMilestonesSet.addAll(snapshot.unlockedMilestones)
        unlockedMilestonesSet.addAll(snapshot.claimedMilestones)
        claimedMilestonesSet.clear()
        claimedMilestonesSet.addAll(snapshot.claimedMilestones)
        recomputeCachedCounters()
        syncReadyFlags(nowEpochMs)
        evaluateMilestones(emitEvents = false)
    }

    fun exportSnapshot(): GardenSaveSnapshot = GardenSaveSnapshot(
        coins = state.coins,
        selectedPlant = state.selectedPlant,
        plots = state.plots,
        stats = statsMap.toMap(),
        upgrades = upgrades,
        unlockedMilestones = unlockedMilestonesSet.toSet(),
        claimedMilestones = claimedMilestonesSet.toSet(),
        maxSimultaneousPlanted = maxSimultaneousPlanted,
    )

    fun tick(dt: Float, nowEpochMs: Long = timeProvider.nowEpochMs()) {
        if (feedbackBannerTimer > 0f) {
            feedbackBannerTimer = (feedbackBannerTimer - dt).coerceAtLeast(0f)
            if (feedbackBannerTimer == 0f) {
                feedbackBannerText = ""
            }
        }

        if (phase != GamePhase.PLAYING) return

        val durMult = upgrades.durationMultiplier
        val plots = state.plots
        for (index in 0 until plots.size) {
            val plot = plots[index]
            val plant = plot.plantType ?: continue
            val isReady = growthCalculator.computeStage(
                plot = plot,
                nowEpochMs = nowEpochMs,
                durationMultiplier = durMult,
            ) == PlotStage.READY_TO_HARVEST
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
        return when (
            rules.determineTapAction(
                plot = plot,
                nowEpochMs = nowEpochMs,
                durationMultiplier = upgrades.durationMultiplier,
            )
        ) {
            PlotTapAction.PLANT -> plantPlot(plotIndex = plotIndex, nowEpochMs = nowEpochMs)
            PlotTapAction.WATER -> waterPlot(plotIndex = plotIndex, nowEpochMs = nowEpochMs)
            PlotTapAction.INSPECT -> inspectPlot(plot = plot, nowEpochMs = nowEpochMs)
            PlotTapAction.HARVEST -> harvestPlot(plotIndex = plotIndex, nowEpochMs = nowEpochMs)
        }
    }

    fun waterAll(nowEpochMs: Long = timeProvider.nowEpochMs()): Int {
        if (!upgrades.waterAllUnlocked) return 0
        val wateredIndices = ArrayList<Int>(PlantCatalog.PLOT_COUNT)
        val updatedPlots = state.plots.toMutableList()
        var goldenCount = 0

        for (index in updatedPlots.indices) {
            val plot = updatedPlots[index]
            val plantType = plot.plantType ?: continue
            if (plot.wateredAtEpochMs != null) continue
            val isGolden = goldenRollProvider() < upgrades.goldenChance
            if (isGolden) goldenCount++
            updatedPlots[index] = plot.copy(
                wateredAtEpochMs = nowEpochMs,
                isGolden = isGolden,
            )
            readyAnnounced[index] = false
            wateredIndices.add(index)
            pendingEvents.add(GardenEvent.PlotWatered(plotIndex = index, plantType = plantType))
        }

        if (wateredIndices.isNotEmpty()) {
            state = state.copy(plots = updatedPlots)
            pendingEvents.add(GardenEvent.WaterAllTriggered(wateredIndices))
            val goldenNote = if (goldenCount > 0) " ($goldenCount Golden!)" else ""
            setBanner("Watered ${wateredIndices.size} plots!$goldenNote", 2.6f)
        }
        return wateredIndices.size
    }

    fun harvestAll(nowEpochMs: Long = timeProvider.nowEpochMs()): Int {
        if (!upgrades.harvestAllUnlocked) return 0
        val durMult = upgrades.durationMultiplier
        val bonusMult = upgrades.harvestBonusMultiplier
        val updatedPlots = state.plots.toMutableList()
        var coinsBalance = state.coins
        var count = 0
        var totalEarned = 0
        var goldenCount = 0

        for (index in updatedPlots.indices) {
            val plot = updatedPlots[index]
            val plantType = plot.plantType ?: continue
            val existingStat = statsMap[plantType] ?: PlantStat(plantType = plantType)
            val validation = rules.validateHarvest(
                plotIndex = index,
                coins = coinsBalance,
                plots = updatedPlots,
                nowEpochMs = nowEpochMs,
                alreadyDiscovered = existingStat.discovered,
                durationMultiplier = durMult,
                harvestBonusMultiplier = bonusMult,
            )
            if (validation is PlotActionResult.Harvested) {
                updatedPlots[index] = GardenPlot(plotIndex = index)
                readyAnnounced[index] = false
                coinsBalance = validation.newCoinBalance
                count++
                totalEarned += validation.rewardCoins
                if (validation.isGolden) goldenCount++
                statsMap[plantType] = existingStat.copy(
                    discovered = true,
                    harvestCount = existingStat.harvestCount + 1,
                    goldenHarvestCount = existingStat.goldenHarvestCount + if (validation.isGolden) 1 else 0,
                    firstHarvestedAtEpochMs = existingStat.firstHarvestedAtEpochMs ?: nowEpochMs,
                )
                pendingEvents.add(
                    GardenEvent.PlotHarvested(
                        plotIndex = index,
                        plantType = plantType,
                        rewardCoins = validation.rewardCoins,
                        isFirstDiscovery = validation.isFirstDiscovery,
                        isGolden = validation.isGolden,
                    ),
                )
            }
        }

        if (count > 0) {
            state = state.copy(coins = coinsBalance, plots = updatedPlots)
            recomputeCachedCounters()
            pendingEvents.add(
                GardenEvent.HarvestAllTriggered(
                    count = count,
                    totalCoins = totalEarned,
                    goldenCount = goldenCount,
                ),
            )
            evaluateMilestones(emitEvents = true)
            val goldSuffix = if (goldenCount > 0) " ($goldenCount Golden!)" else ""
            setBanner("Harvested $count crops for +$totalEarned coins!$goldSuffix", 2.8f)
        }
        return count
    }

    fun purchaseUpgrade(type: UpgradeType): Boolean {
        val cost = upgrades.nextCost(type) ?: return false
        if (state.coins < cost) {
            pendingEvents.add(
                GardenEvent.InsufficientCoins(
                    plantType = null,
                    requiredCoins = cost,
                    availableCoins = state.coins,
                ),
            )
            setBanner("Need $cost coins for ${upgradeName(type)}", 2.6f)
            return false
        }
        val nextUpgrades = upgrades.withPurchased(type)
        val newLevel = nextUpgrades.levelOf(type)
        upgrades = nextUpgrades
        state = state.copy(coins = state.coins - cost)
        pendingEvents.add(
            GardenEvent.UpgradePurchased(
                type = type,
                newLevel = newLevel,
                costPaid = cost,
            ),
        )
        setBanner("Upgraded ${upgradeName(type)}!", 2.8f)
        return true
    }

    fun claimMilestone(id: MilestoneId): Boolean {
        if (id !in unlockedMilestonesSet || id in claimedMilestonesSet) return false
        val def = MilestoneCatalog.defFor(id)
        claimedMilestonesSet.add(id)
        recomputeMilestoneCounters()
        state = state.copy(coins = state.coins + def.rewardCoins)
        pendingEvents.add(GardenEvent.MilestoneClaimed(id = id, rewardCoins = def.rewardCoins))
        setBanner("Goal '${def.title}' claimed: +${def.rewardCoins} coins!", 3.0f)
        return true
    }

    fun milestoneProgress(id: MilestoneId): Int = when (id) {
        MilestoneId.FIRST_HARVEST -> totalHarvests().coerceAtMost(1)
        MilestoneId.GREEN_THUMB -> totalHarvests().coerceAtMost(10)
        MilestoneId.FULL_BED -> maxSimultaneousPlanted.coerceAtMost(9)
        MilestoneId.SPECIES_4 -> discoveredCount().coerceAtMost(4)
        MilestoneId.SPECIES_ALL -> discoveredCount().coerceAtMost(PlantType.entries.size)
        MilestoneId.FIRST_GOLDEN -> totalGoldenHarvests().coerceAtMost(1)
    }

    fun isMilestoneUnlocked(id: MilestoneId): Boolean = id in unlockedMilestonesSet

    fun isMilestoneClaimed(id: MilestoneId): Boolean = id in claimedMilestonesSet

    fun unclaimedMilestoneCount(): Int = cachedUnclaimedMilestonesCount

    fun resetGarden() {
        state = GardenState(
            coins = PlantCatalog.STARTING_COINS,
            selectedPlant = PlantCatalog.DEFAULT_SELECTED_PLANT,
            plots = GardenState.emptyPlots(),
        )
        upgrades = GardenUpgrades()
        maxSimultaneousPlanted = 0
        for (type in PlantType.entries) {
            statsMap[type] = PlantStat(plantType = type)
        }
        unlockedMilestonesSet.clear()
        claimedMilestonesSet.clear()
        recomputeCachedCounters()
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
        durationMultiplier = upgrades.durationMultiplier,
    )

    fun effectiveDurationMs(plantType: PlantType): Long = GrowthCalculator.effectiveDurationMs(
        baseDurationMs = PlantCatalog.configFor(plantType).growthDurationMs,
        durationMultiplier = upgrades.durationMultiplier,
    )

    fun effectiveReward(plantType: PlantType): Int = GardenRules.computeHarvestReward(
        plantType = plantType,
        harvestBonusMultiplier = upgrades.harvestBonusMultiplier,
        isGolden = false,
    )

    fun isFreeRecoveryActive(): Boolean =
        rules.isFreeRecoveryActive(coins = state.coins, plots = state.plots)

    fun effectiveCost(plantType: PlantType): Int =
        rules.effectivePlantCost(plantType = plantType, coins = state.coins, plots = state.plots)

    fun canAfford(plantType: PlantType): Boolean =
        rules.canAfford(plantType = plantType, coins = state.coins, plots = state.plots)

    fun discoveredCount(): Int = cachedDiscoveredCount

    fun totalHarvests(): Int = cachedTotalHarvests

    fun totalGoldenHarvests(): Int = cachedTotalGoldenHarvests

    /**
     * Populates [out] once per render frame using indexed loops and primitive arrays
     * with zero `PlotGrowthState` or `Iterator` allocations.
     */
    fun refreshFrameSnapshot(
        nowEpochMs: Long = timeProvider.nowEpochMs(),
        out: GardenFrameSnapshot,
    ) {
        val plots = state.plots
        val durMult = upgrades.durationMultiplier
        var waterNeed = 0
        var ready = 0
        var hasNext = false
        var minRemaining = Long.MAX_VALUE
        var allEmpty = true

        for (i in 0 until PlantCatalog.PLOT_COUNT) {
            val plot = plots[i]
            if (!plot.isEmpty) allEmpty = false
            growthCalculator.calculateInto(
                plot = plot,
                nowEpochMs = nowEpochMs,
                durationMultiplier = durMult,
                slotIndex = i,
                outStages = out.plotStages,
                outProgress = out.plotProgress,
                outRemainingMs = out.plotRemainingMs,
            )
            when (out.plotStages[i]) {
                PlotStage.PLANTED_SEED -> waterNeed++
                PlotStage.READY_TO_HARVEST -> ready++
                PlotStage.SPROUT, PlotStage.GROWING, PlotStage.MATURE -> {
                    val rem = out.plotRemainingMs[i]
                    if (rem > 0L && rem < minRemaining) {
                        minRemaining = rem
                        hasNext = true
                    }
                }
                PlotStage.EMPTY -> Unit
            }
        }

        out.coins = state.coins
        out.waterNeedCount = waterNeed
        out.readyCount = ready
        out.hasNextReady = hasNext
        out.nextReadyRemainingMs = if (hasNext) minRemaining else 0L
        out.allPlotsEmpty = allEmpty
        out.freeRecoveryActive = allEmpty && state.coins < PlantCatalog.cheapestSeedCost
        out.discoveredCount = cachedDiscoveredCount
        out.claimedMilestonesCount = claimedMilestonesSet.size
        out.unclaimedMilestonesCount = cachedUnclaimedMilestonesCount
    }

    fun nextReadyRemainingMs(nowEpochMs: Long = timeProvider.nowEpochMs()): Long? {
        var minMs: Long = Long.MAX_VALUE
        var found = false
        val durMult = upgrades.durationMultiplier
        val plots = state.plots
        for (i in 0 until plots.size) {
            val plot = plots[i]
            val plantType = plot.plantType ?: continue
            val wateredAt = plot.wateredAtEpochMs ?: continue
            val growthDurationMs = GrowthCalculator.effectiveDurationMs(
                baseDurationMs = PlantCatalog.configFor(plantType).growthDurationMs,
                durationMultiplier = durMult,
            )
            val elapsedMs = (nowEpochMs - wateredAt).coerceAtLeast(0L)
            if (elapsedMs < growthDurationMs) {
                val rem = growthDurationMs - elapsedMs
                if (rem > 0L && rem < minMs) {
                    minMs = rem
                    found = true
                }
            }
        }
        return if (found) minMs else null
    }

    fun countWaterNeedPlots(nowEpochMs: Long = timeProvider.nowEpochMs()): Int {
        var count = 0
        val durMult = upgrades.durationMultiplier
        val plots = state.plots
        for (i in 0 until plots.size) {
            if (growthCalculator.computeStage(plots[i], nowEpochMs, durMult) == PlotStage.PLANTED_SEED) {
                count++
            }
        }
        return count
    }

    fun countReadyPlots(nowEpochMs: Long = timeProvider.nowEpochMs()): Int {
        var count = 0
        val durMult = upgrades.durationMultiplier
        val plots = state.plots
        for (i in 0 until plots.size) {
            if (growthCalculator.computeStage(plots[i], nowEpochMs, durMult) == PlotStage.READY_TO_HARVEST) {
                count++
            }
        }
        return count
    }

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
                isGolden = false,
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
            evaluateMilestones(emitEvents = true)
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
            val isGolden = goldenRollProvider() < upgrades.goldenChance
            val updatedPlots = state.plots.toMutableList()
            updatedPlots[plotIndex] = existing.copy(
                wateredAtEpochMs = validation.wateredAtEpochMs,
                isGolden = isGolden,
            )
            state = state.copy(plots = updatedPlots)
            readyAnnounced[plotIndex] = false
            pendingEvents.add(
                GardenEvent.PlotWatered(
                    plotIndex = plotIndex,
                    plantType = validation.plantType,
                ),
            )
            val duration = formatDurationShort(effectiveDurationMs(validation.plantType))
            val goldenNote = if (isGolden) " Golden glow!" else ""
            setBanner("Watered ${displayName(validation.plantType)} ($duration).$goldenNote", 2.4f)
        }
        return validation
    }

    private fun inspectPlot(plot: GardenPlot, nowEpochMs: Long): PlotActionResult {
        val plantType = plot.plantType ?: return PlotActionResult.PlotEmpty(plot.plotIndex)
        val growth = growthCalculator.calculate(
            plot = plot,
            nowEpochMs = nowEpochMs,
            durationMultiplier = upgrades.durationMultiplier,
        )
        pendingEvents.add(
            GardenEvent.PlotInspected(
                plotIndex = plot.plotIndex,
                plantType = plantType,
                stage = growth.stage,
                remainingMs = growth.remainingMs,
            ),
        )
        val goldPrefix = if (plot.isGolden) "Golden " else ""
        setBanner(
            "$goldPrefix${displayName(plantType)} (${stageLabel(growth.stage)}) - ${formatRemaining(growth.remainingMs)} left",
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
            durationMultiplier = upgrades.durationMultiplier,
            harvestBonusMultiplier = upgrades.harvestBonusMultiplier,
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
                goldenHarvestCount = existingStat.goldenHarvestCount + if (validation.isGolden) 1 else 0,
                firstHarvestedAtEpochMs = existingStat.firstHarvestedAtEpochMs ?: nowEpochMs,
            )
            recomputeCachedCounters()
            pendingEvents.add(
                GardenEvent.PlotHarvested(
                    plotIndex = plotIndex,
                    plantType = plantType,
                    rewardCoins = validation.rewardCoins,
                    isFirstDiscovery = validation.isFirstDiscovery,
                    isGolden = validation.isGolden,
                ),
            )
            evaluateMilestones(emitEvents = true)
            val prefix = when {
                validation.isGolden -> "GOLDEN HARVEST! "
                validation.isFirstDiscovery -> "New discovery! "
                else -> "Harvested "
            }
            setBanner("$prefix${displayName(plantType)} (+${validation.rewardCoins} coins)", 2.8f)
        }
        return validation
    }

    private fun evaluateMilestones(emitEvents: Boolean) {
        var occupied = 0
        val plots = state.plots
        for (i in 0 until plots.size) {
            if (!plots[i].isEmpty) occupied++
        }
        if (occupied > maxSimultaneousPlanted) {
            maxSimultaneousPlanted = occupied
        }
        val catalog = MilestoneCatalog.all
        var changed = false
        for (i in 0 until catalog.size) {
            val def = catalog[i]
            if (def.id in unlockedMilestonesSet) continue
            if (milestoneProgress(def.id) >= def.target) {
                unlockedMilestonesSet.add(def.id)
                changed = true
                if (emitEvents) {
                    pendingEvents.add(GardenEvent.MilestoneUnlocked(def.id))
                }
            }
        }
        if (changed) {
            recomputeMilestoneCounters()
        }
    }

    private fun recomputeCachedCounters() {
        var discovered = 0
        var harvests = 0
        var golden = 0
        val types = PlantType.entries
        for (i in 0 until types.size) {
            val stat = statsMap[types[i]] ?: continue
            if (stat.discovered) discovered++
            harvests += stat.harvestCount
            golden += stat.goldenHarvestCount
        }
        cachedDiscoveredCount = discovered
        cachedTotalHarvests = harvests
        cachedTotalGoldenHarvests = golden
        recomputeMilestoneCounters()
    }

    private fun recomputeMilestoneCounters() {
        var unclaimed = 0
        val catalog = MilestoneCatalog.all
        for (i in 0 until catalog.size) {
            val id = catalog[i].id
            if (id in unlockedMilestonesSet && id !in claimedMilestonesSet) {
                unclaimed++
            }
        }
        cachedUnclaimedMilestonesCount = unclaimed
    }

    private fun syncReadyFlags(nowEpochMs: Long) {
        val durMult = upgrades.durationMultiplier
        val plots = state.plots
        for (index in 0 until plots.size) {
            readyAnnounced[index] = growthCalculator.computeStage(plots[index], nowEpochMs, durMult) ==
                PlotStage.READY_TO_HARVEST
        }
    }

    private fun setBanner(message: String, durationSeconds: Float) {
        feedbackBannerText = message
        feedbackBannerTimer = durationSeconds
    }

    companion object {
        fun displayName(type: PlantType): String = when (type) {
            PlantType.CARROT -> "Carrot"
            PlantType.RADISH -> "Radish"
            PlantType.STRAWBERRY -> "Strawberry"
            PlantType.BLUEBERRY -> "Blueberry"
            PlantType.SUNFLOWER -> "Sunflower"
            PlantType.TOMATO -> "Tomato"
            PlantType.PUMPKIN -> "Pumpkin"
            PlantType.WATERMELON -> "Watermelon"
        }

        fun displayNameUpper(type: PlantType): String = when (type) {
            PlantType.CARROT -> "CARROT"
            PlantType.RADISH -> "RADISH"
            PlantType.STRAWBERRY -> "STRAWBERRY"
            PlantType.BLUEBERRY -> "BLUEBERRY"
            PlantType.SUNFLOWER -> "SUNFLOWER"
            PlantType.TOMATO -> "TOMATO"
            PlantType.PUMPKIN -> "PUMPKIN"
            PlantType.WATERMELON -> "WATERMELON"
        }

        fun shortName(type: PlantType): String = when (type) {
            PlantType.CARROT -> "Carrot"
            PlantType.RADISH -> "Radish"
            PlantType.STRAWBERRY -> "Berry"
            PlantType.BLUEBERRY -> "Blubrry"
            PlantType.SUNFLOWER -> "Sunflwr"
            PlantType.TOMATO -> "Tomato"
            PlantType.PUMPKIN -> "Pumpkin"
            PlantType.WATERMELON -> "Melon"
        }

        fun upgradeName(type: UpgradeType): String = when (type) {
            UpgradeType.WATER_ALL_CAN -> "Copper Water Can"
            UpgradeType.HARVEST_BASKET -> "Harvest Basket"
            UpgradeType.RICH_COMPOST -> "Rich Compost"
            UpgradeType.GOLDEN_CLOVER -> "Golden Clover"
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
