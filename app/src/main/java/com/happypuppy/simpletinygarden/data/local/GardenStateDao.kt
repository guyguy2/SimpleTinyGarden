package com.happypuppy.simpletinygarden.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Data access object for the singleton [GardenStateEntity] row.
 */
@Dao
interface GardenStateDao {
    @Query("SELECT * FROM garden_state WHERE id = :id")
    fun observeState(id: Int = GardenStateEntity.SINGLETON_ID): Flow<GardenStateEntity?>

    @Query("SELECT * FROM garden_state WHERE id = :id")
    suspend fun getState(id: Int = GardenStateEntity.SINGLETON_ID): GardenStateEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(state: GardenStateEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(state: GardenStateEntity)

    @Query("UPDATE garden_state SET selectedPlantId = :plantId WHERE id = :id")
    suspend fun updateSelectedPlant(
        plantId: String,
        id: Int = GardenStateEntity.SINGLETON_ID,
    )

    @Query("UPDATE garden_state SET coins = :coins WHERE id = :id")
    suspend fun updateCoins(
        coins: Int,
        id: Int = GardenStateEntity.SINGLETON_ID,
    )

    @Query("UPDATE garden_state SET coins = coins - :cost WHERE id = :id AND coins >= :cost")
    suspend fun deductCoinsIfSufficient(
        cost: Int,
        id: Int = GardenStateEntity.SINGLETON_ID,
    ): Int
}
