package com.happypuppy.simpletinygarden.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Data access object for [PlantStatEntity] discovery and harvest counts.
 */
@Dao
interface PlantStatDao {
    @Query("SELECT * FROM plant_stats")
    fun observeAllStats(): Flow<List<PlantStatEntity>>

    @Query("SELECT * FROM plant_stats")
    suspend fun getAllStats(): List<PlantStatEntity>

    @Query("SELECT * FROM plant_stats WHERE plantId = :plantId")
    suspend fun getStat(plantId: String): PlantStatEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIfAbsent(stats: List<PlantStatEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(stats: List<PlantStatEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(stat: PlantStatEntity)
}
