package com.happypuppy.simpletinygarden.domain.model

/**
 * Six discrete visual and gameplay states for a garden plot.
 */
enum class PlotStage {
    EMPTY,
    PLANTED_SEED,
    SPROUT,
    GROWING,
    MATURE,
    READY_TO_HARVEST,
}
