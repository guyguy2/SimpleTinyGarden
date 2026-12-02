package com.happypuppy.simpletinygarden.domain.model

/**
 * Available plant species in Simple Tiny Garden.
 */
enum class PlantType {
    CARROT,
    RADISH,
    STRAWBERRY,
    BLUEBERRY,
    SUNFLOWER,
    TOMATO,
    PUMPKIN,
    WATERMELON;

    companion object {
        /** Returns the matching [PlantType] for an exact persisted enum name, or null if unknown. */
        fun fromIdOrNull(id: String?): PlantType? {
            if (id == null) return null
            return entries.firstOrNull { it.name == id }
        }

        /** Returns the matching [PlantType] for [id], falling back to [default] if null or unknown. */
        fun fromIdOrDefault(
            id: String?,
            default: PlantType = PlantCatalog.DEFAULT_SELECTED_PLANT,
        ): PlantType = fromIdOrNull(id) ?: default
    }
}
