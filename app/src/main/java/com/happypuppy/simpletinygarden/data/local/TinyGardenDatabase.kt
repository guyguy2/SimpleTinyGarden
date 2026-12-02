package com.happypuppy.simpletinygarden.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * Local offline Room database storing garden economy state, plot states, and harvest stats.
 */
@Database(
    entities = [
        GardenStateEntity::class,
        GardenPlotEntity::class,
        PlantStatEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class TinyGardenDatabase : RoomDatabase() {
    abstract fun gardenStateDao(): GardenStateDao

    abstract fun gardenPlotDao(): GardenPlotDao

    abstract fun plantStatDao(): PlantStatDao

    companion object {
        const val DATABASE_NAME: String = "tiny_garden.db"
    }
}
