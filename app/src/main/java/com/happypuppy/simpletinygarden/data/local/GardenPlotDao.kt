package com.happypuppy.simpletinygarden.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Data access object for the 9 [GardenPlotEntity] rows in the 3x3 garden grid.
 */
@Dao
interface GardenPlotDao {
    @Query("SELECT * FROM garden_plots ORDER BY plotIndex ASC")
    fun observeAllPlots(): Flow<List<GardenPlotEntity>>

    @Query("SELECT * FROM garden_plots ORDER BY plotIndex ASC")
    suspend fun getAllPlots(): List<GardenPlotEntity>

    @Query("SELECT * FROM garden_plots WHERE plotIndex = :plotIndex")
    suspend fun getPlot(plotIndex: Int): GardenPlotEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIfAbsent(plots: List<GardenPlotEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(plots: List<GardenPlotEntity>)

    @Query(
        "UPDATE garden_plots SET plantId = :plantId, plantedAtEpochMs = :plantedAtEpochMs, " +
            "wateredAtEpochMs = NULL WHERE plotIndex = :plotIndex AND plantId IS NULL",
    )
    suspend fun plantIfEmpty(
        plotIndex: Int,
        plantId: String,
        plantedAtEpochMs: Long,
    ): Int

    @Query(
        "UPDATE garden_plots SET wateredAtEpochMs = :wateredAtEpochMs " +
            "WHERE plotIndex = :plotIndex AND plantId IS NOT NULL AND wateredAtEpochMs IS NULL",
    )
    suspend fun waterIfUnwatered(
        plotIndex: Int,
        wateredAtEpochMs: Long,
    ): Int

    @Query(
        "UPDATE garden_plots SET plantId = NULL, plantedAtEpochMs = NULL, wateredAtEpochMs = NULL " +
            "WHERE plotIndex = :plotIndex AND plantId IS NOT NULL",
    )
    suspend fun clearPlotIfOccupied(plotIndex: Int): Int
}
