package com.happypuppy.simpletinygarden.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity storing the persisted state of a single garden plot (`0..8`).
 */
@Entity(tableName = "garden_plots")
data class GardenPlotEntity(
    @PrimaryKey
    val plotIndex: Int,
    val plantId: String? = null,
    val plantedAtEpochMs: Long? = null,
    val wateredAtEpochMs: Long? = null,
)
