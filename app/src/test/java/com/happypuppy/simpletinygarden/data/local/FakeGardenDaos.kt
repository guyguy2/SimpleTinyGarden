package com.happypuppy.simpletinygarden.data.local

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * In-memory transactional store backing [FakeGardenStateDao], [FakeGardenPlotDao], and
 * [FakePlantStatDao] for JVM unit tests with snapshot rollback, commit-time flow emission,
 * and serialized transactions.
 */
class InMemoryGardenStore(
    private val throwOnUpdateCoins: (() -> Throwable?)? = null,
) : DatabaseTransactionRunner {

    private val mutex = Mutex()

    private val committedStateFlow = MutableStateFlow<GardenStateEntity?>(null)
    private val committedPlotsFlow = MutableStateFlow<Map<Int, GardenPlotEntity>>(emptyMap())
    private val committedStatsFlow = MutableStateFlow<Map<String, PlantStatEntity>>(emptyMap())

    private var inTransaction: Boolean = false
    private var workingState: GardenStateEntity? = null
    private var workingPlots: Map<Int, GardenPlotEntity> = emptyMap()
    private var workingStats: Map<String, PlantStatEntity> = emptyMap()

    var failNextUpdateCoins: Boolean = false

    val stateDao: GardenStateDao = FakeGardenStateDao()
    val plotDao: GardenPlotDao = FakeGardenPlotDao()
    val statDao: PlantStatDao = FakePlantStatDao()

    override suspend fun <R> runInTransaction(block: suspend () -> R): R = mutex.withLock {
        val stateSnapshot = committedStateFlow.value
        val plotsSnapshot = committedPlotsFlow.value
        val statsSnapshot = committedStatsFlow.value
        workingState = stateSnapshot
        workingPlots = plotsSnapshot
        workingStats = statsSnapshot
        inTransaction = true
        try {
            val result = block()
            committedStateFlow.value = workingState
            committedPlotsFlow.value = workingPlots
            committedStatsFlow.value = workingStats
            result
        } catch (error: Throwable) {
            workingState = stateSnapshot
            workingPlots = plotsSnapshot
            workingStats = statsSnapshot
            throw error
        } finally {
            inTransaction = false
        }
    }

    private fun currentState(): GardenStateEntity? =
        if (inTransaction) workingState else committedStateFlow.value

    private fun writeState(newState: GardenStateEntity?) {
        workingState = newState
        if (!inTransaction) {
            committedStateFlow.value = newState
        }
    }

    private fun currentPlots(): Map<Int, GardenPlotEntity> =
        if (inTransaction) workingPlots else committedPlotsFlow.value

    private fun writePlots(newPlots: Map<Int, GardenPlotEntity>) {
        workingPlots = newPlots
        if (!inTransaction) {
            committedPlotsFlow.value = newPlots
        }
    }

    private fun currentStats(): Map<String, PlantStatEntity> =
        if (inTransaction) workingStats else committedStatsFlow.value

    private fun writeStats(newStats: Map<String, PlantStatEntity>) {
        workingStats = newStats
        if (!inTransaction) {
            committedStatsFlow.value = newStats
        }
    }

    private inner class FakeGardenStateDao : GardenStateDao {
        override fun observeState(id: Int): Flow<GardenStateEntity?> =
            committedStateFlow.map { current -> current?.takeIf { it.id == id } }

        override suspend fun getState(id: Int): GardenStateEntity? =
            currentState()?.takeIf { it.id == id }

        override suspend fun insertIfAbsent(state: GardenStateEntity): Long {
            val current = currentState()
            return if (current == null || current.id != state.id) {
                writeState(state)
                state.id.toLong()
            } else {
                -1L
            }
        }

        override suspend fun upsert(state: GardenStateEntity) {
            writeState(state)
        }

        override suspend fun updateSelectedPlant(plantId: String, id: Int) {
            val current = currentState()
            if (current != null && current.id == id) {
                writeState(current.copy(selectedPlantId = plantId))
            }
        }

        override suspend fun updateCoins(coins: Int, id: Int) {
            if (failNextUpdateCoins) {
                failNextUpdateCoins = false
                throw IllegalStateException("Simulated updateCoins failure")
            }
            throwOnUpdateCoins?.invoke()?.let { throw it }
            val current = currentState()
            if (current != null && current.id == id) {
                writeState(current.copy(coins = coins))
            }
        }

        override suspend fun deductCoinsIfSufficient(cost: Int, id: Int): Int {
            val current = currentState() ?: return 0
            if (current.id != id || current.coins < cost) return 0
            writeState(current.copy(coins = current.coins - cost))
            return 1
        }
    }

    private inner class FakeGardenPlotDao : GardenPlotDao {
        override fun observeAllPlots(): Flow<List<GardenPlotEntity>> =
            committedPlotsFlow.map { map -> map.values.sortedBy { it.plotIndex } }

        override suspend fun getAllPlots(): List<GardenPlotEntity> =
            currentPlots().values.sortedBy { it.plotIndex }

        override suspend fun getPlot(plotIndex: Int): GardenPlotEntity? =
            currentPlots()[plotIndex]

        override suspend fun insertAllIfAbsent(plots: List<GardenPlotEntity>) {
            val updated = currentPlots().toMutableMap()
            for (plot in plots) {
                updated.putIfAbsent(plot.plotIndex, plot)
            }
            writePlots(updated)
        }

        override suspend fun upsertAll(plots: List<GardenPlotEntity>) {
            val updated = currentPlots().toMutableMap()
            for (plot in plots) {
                updated[plot.plotIndex] = plot
            }
            writePlots(updated)
        }

        override suspend fun plantIfEmpty(
            plotIndex: Int,
            plantId: String,
            plantedAtEpochMs: Long,
        ): Int {
            val plots = currentPlots()
            val existing = plots[plotIndex] ?: return 0
            if (existing.plantId != null) return 0
            val updated = plots.toMutableMap()
            updated[plotIndex] = existing.copy(
                plantId = plantId,
                plantedAtEpochMs = plantedAtEpochMs,
                wateredAtEpochMs = null,
            )
            writePlots(updated)
            return 1
        }

        override suspend fun waterIfUnwatered(plotIndex: Int, wateredAtEpochMs: Long): Int {
            val plots = currentPlots()
            val existing = plots[plotIndex] ?: return 0
            if (existing.plantId == null || existing.wateredAtEpochMs != null) return 0
            val updated = plots.toMutableMap()
            updated[plotIndex] = existing.copy(wateredAtEpochMs = wateredAtEpochMs)
            writePlots(updated)
            return 1
        }

        override suspend fun clearPlotIfOccupied(plotIndex: Int): Int {
            val plots = currentPlots()
            val existing = plots[plotIndex] ?: return 0
            if (existing.plantId == null) return 0
            val updated = plots.toMutableMap()
            updated[plotIndex] = existing.copy(
                plantId = null,
                plantedAtEpochMs = null,
                wateredAtEpochMs = null,
            )
            writePlots(updated)
            return 1
        }
    }

    private inner class FakePlantStatDao : PlantStatDao {
        override fun observeAllStats(): Flow<List<PlantStatEntity>> =
            committedStatsFlow.map { it.values.toList() }

        override suspend fun getAllStats(): List<PlantStatEntity> =
            currentStats().values.toList()

        override suspend fun getStat(plantId: String): PlantStatEntity? =
            currentStats()[plantId]

        override suspend fun insertAllIfAbsent(stats: List<PlantStatEntity>) {
            val updated = currentStats().toMutableMap()
            for (stat in stats) {
                updated.putIfAbsent(stat.plantId, stat)
            }
            writeStats(updated)
        }

        override suspend fun upsertAll(stats: List<PlantStatEntity>) {
            val updated = currentStats().toMutableMap()
            for (stat in stats) {
                updated[stat.plantId] = stat
            }
            writeStats(updated)
        }

        override suspend fun upsert(stat: PlantStatEntity) {
            val updated = currentStats().toMutableMap()
            updated[stat.plantId] = stat
            writeStats(updated)
        }
    }
}
