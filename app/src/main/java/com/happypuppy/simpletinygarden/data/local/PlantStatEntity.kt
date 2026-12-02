package com.happypuppy.simpletinygarden.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity storing discovery and harvest count statistics per plant species.
 */
@Entity(tableName = "plant_stats")
data class PlantStatEntity(
    @PrimaryKey
    val plantId: String,
    val discovered: Boolean = false,
    val harvestCount: Int = 0,
    val firstHarvestedAtEpochMs: Long? = null,
)
