package com.happypuppy.simpletinygarden.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.happypuppy.simpletinygarden.domain.model.PlantCatalog

/**
 * Room entity storing the singleton player coin balance and selected active seed.
 */
@Entity(tableName = "garden_state")
data class GardenStateEntity(
    @PrimaryKey
    val id: Int = SINGLETON_ID,
    val coins: Int = PlantCatalog.STARTING_COINS,
    val selectedPlantId: String = PlantCatalog.DEFAULT_SELECTED_PLANT.name,
) {
    companion object {
        const val SINGLETON_ID: Int = 1
    }
}
