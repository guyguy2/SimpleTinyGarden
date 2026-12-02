package com.happypuppy.simpletinygarden.data.repository

import com.happypuppy.simpletinygarden.data.local.DatabaseTransactionRunner
import com.happypuppy.simpletinygarden.data.local.GardenPlotDao
import com.happypuppy.simpletinygarden.data.local.GardenStateDao
import com.happypuppy.simpletinygarden.data.local.PlantStatDao
import com.happypuppy.simpletinygarden.data.local.PlantStatEntity
import com.happypuppy.simpletinygarden.data.local.RoomTransactionRunner
import com.happypuppy.simpletinygarden.data.local.TinyGardenDatabase
import com.happypuppy.simpletinygarden.data.local.defaultGardenStateEntity
import com.happypuppy.simpletinygarden.data.local.defaultPlantStatEntities
import com.happypuppy.simpletinygarden.data.local.defaultPlotEntities
import com.happypuppy.simpletinygarden.data.local.toGardenState
import com.happypuppy.simpletinygarden.data.local.toNormalizedDomainPlots
import com.happypuppy.simpletinygarden.data.local.toNormalizedDomainStats
import com.happypuppy.simpletinygarden.domain.engine.GardenRules
import com.happypuppy.simpletinygarden.domain.model.GardenState
import com.happypuppy.simpletinygarden.domain.model.PlantStat
import com.happypuppy.simpletinygarden.domain.model.PlantType
import com.happypuppy.simpletinygarden.domain.model.PlotActionResult
import com.happypuppy.simpletinygarden.domain.repository.GardenRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * Room-backed implementation of [GardenRepository] executing all economy and plot mutations
 * inside atomic database transactions.
 */
class GardenRepositoryImpl internal constructor(
    private val gardenStateDao: GardenStateDao,
    private val gardenPlotDao: GardenPlotDao,
    private val plantStatDao: PlantStatDao,
    private val gardenRules: GardenRules,
    private val transactionRunner: DatabaseTransactionRunner,
) : GardenRepository {

    constructor(
        database: TinyGardenDatabase,
        gardenRules: GardenRules,
    ) : this(
        gardenStateDao = database.gardenStateDao(),
        gardenPlotDao = database.gardenPlotDao(),
        plantStatDao = database.plantStatDao(),
        gardenRules = gardenRules,
        transactionRunner = RoomTransactionRunner(database),
    )

    override fun observeGardenState(): Flow<GardenState> = combine(
        gardenStateDao.observeState(),
        gardenPlotDao.observeAllPlots(),
    ) { state, plots ->
        toGardenState(stateEntity = state, plotEntities = plots)
    }.distinctUntilChanged()

    override fun observePlantStats(): Flow<List<PlantStat>> = plantStatDao.observeAllStats()
        .map { stats -> stats.toNormalizedDomainStats() }
        .distinctUntilChanged()

    override suspend fun ensureInitialized() {
        transactionRunner.runInTransaction {
            ensureInitializedInTransaction()
        }
    }

    override suspend fun selectSeed(plantType: PlantType) {
        transactionRunner.runInTransaction {
            ensureInitializedInTransaction()
            gardenStateDao.updateSelectedPlant(plantType.name)
        }
    }

    override suspend fun plantSeed(
        plotIndex: Int,
        plantType: PlantType,
        nowEpochMs: Long,
    ): PlotActionResult = transactionRunner.runInTransaction {
        ensureInitializedInTransaction()
        val stateEntity = gardenStateDao.getState() ?: defaultGardenStateEntity()
        val coins = stateEntity.coins.coerceAtLeast(0)
        val plots = gardenPlotDao.getAllPlots().toNormalizedDomainPlots()

        val validation = gardenRules.validatePlant(
            plotIndex = plotIndex,
            plantType = plantType,
            coins = coins,
            plots = plots,
        )
        if (validation !is PlotActionResult.Planted) {
            return@runInTransaction validation
        }

        if (validation.costPaid > 0) {
            val deductedRows = gardenStateDao.deductCoinsIfSufficient(validation.costPaid)
            if (deductedRows != 1) {
                return@runInTransaction PlotActionResult.InsufficientCoins(
                    plantType = plantType,
                    requiredCoins = validation.costPaid,
                    availableCoins = coins,
                )
            }
        }

        val plantedRows = gardenPlotDao.plantIfEmpty(
            plotIndex = plotIndex,
            plantId = plantType.name,
            plantedAtEpochMs = nowEpochMs,
        )
        check(plantedRows == 1) {
            "Expected empty plot $plotIndex during atomic plant transaction"
        }

        validation
    }

    override suspend fun waterPlot(
        plotIndex: Int,
        nowEpochMs: Long,
    ): PlotActionResult = transactionRunner.runInTransaction {
        ensureInitializedInTransaction()
        val plots = gardenPlotDao.getAllPlots().toNormalizedDomainPlots()

        val validation = gardenRules.validateWater(
            plotIndex = plotIndex,
            plots = plots,
            nowEpochMs = nowEpochMs,
        )
        if (validation !is PlotActionResult.Watered) {
            return@runInTransaction validation
        }

        val wateredRows = gardenPlotDao.waterIfUnwatered(
            plotIndex = plotIndex,
            wateredAtEpochMs = nowEpochMs,
        )
        if (wateredRows != 1) {
            return@runInTransaction PlotActionResult.AlreadyWatered(
                plotIndex = plotIndex,
                plantType = validation.plantType,
            )
        }

        validation
    }

    override suspend fun harvestPlot(
        plotIndex: Int,
        nowEpochMs: Long,
    ): PlotActionResult = transactionRunner.runInTransaction {
        ensureInitializedInTransaction()
        val stateEntity = gardenStateDao.getState() ?: defaultGardenStateEntity()
        val coins = stateEntity.coins.coerceAtLeast(0)
        val plots = gardenPlotDao.getAllPlots().toNormalizedDomainPlots()
        val targetPlantType = plots.firstOrNull { it.plotIndex == plotIndex }?.plantType
        val currentStat = targetPlantType?.let { plantStatDao.getStat(it.name) }

        val validation = gardenRules.validateHarvest(
            plotIndex = plotIndex,
            coins = coins,
            plots = plots,
            nowEpochMs = nowEpochMs,
            alreadyDiscovered = currentStat?.discovered == true,
        )
        if (validation !is PlotActionResult.Harvested) {
            return@runInTransaction validation
        }

        // Clear the plot before awarding coins so duplicate harvests cannot pass the guard.
        val clearedRows = gardenPlotDao.clearPlotIfOccupied(plotIndex)
        if (clearedRows != 1) {
            return@runInTransaction PlotActionResult.PlotEmpty(plotIndex)
        }

        gardenStateDao.updateCoins(validation.newCoinBalance)
        val previousCount = (currentStat?.harvestCount ?: 0).coerceAtLeast(0)
        plantStatDao.upsert(
            PlantStatEntity(
                plantId = validation.plantType.name,
                discovered = true,
                harvestCount = previousCount + 1,
                firstHarvestedAtEpochMs = currentStat?.firstHarvestedAtEpochMs ?: nowEpochMs,
            ),
        )

        validation
    }

    override suspend fun resetGarden() {
        transactionRunner.runInTransaction {
            gardenStateDao.upsert(defaultGardenStateEntity())
            gardenPlotDao.upsertAll(defaultPlotEntities())
            plantStatDao.upsertAll(defaultPlantStatEntities())
        }
    }

    private suspend fun ensureInitializedInTransaction() {
        gardenStateDao.insertIfAbsent(defaultGardenStateEntity())
        gardenPlotDao.insertAllIfAbsent(defaultPlotEntities())
        plantStatDao.insertAllIfAbsent(defaultPlantStatEntities())
    }
}
