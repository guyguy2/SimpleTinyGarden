package com.happypuppy.simpletinygarden.render

import com.happypuppy.simpletinygarden.domain.model.PlantCatalog

/**
 * Axis-aligned rectangle in Y-up virtual world coordinates (`0..540` x `0..960`).
 */
data class HitRect(
    var x: Float = 0f,
    var y: Float = 0f,
    var w: Float = 0f,
    var h: Float = 0f,
) {
    fun set(nx: Float, ny: Float, nw: Float, nh: Float): HitRect {
        x = nx
        y = ny
        w = nw
        h = nh
        return this
    }

    fun contains(px: Float, py: Float): Boolean =
        px >= x && px <= x + w && py >= y && py <= y + h

    val centerX: Float
        get() = x + w * 0.5f

    val centerY: Float
        get() = y + h * 0.5f
}

/**
 * Pure-Kotlin layout geometry for portrait virtual world `540 x 960` (Y-up).
 * All interactive touch controls guarantee >= 48 virtual units and zero overlap.
 */
object GardenLayout {
    const val WORLD_W: Float = 540f
    const val WORLD_H: Float = 960f

    const val PLOT_SIZE: Float = 144f
    const val PLOT_GAP: Float = 14f
    const val BED_PAD: Float = 18f

    const val GRID_SPAN: Float = PLOT_SIZE * 3f + PLOT_GAP * 2f // 460
    const val GRID_LEFT: Float = (WORLD_W - GRID_SPAN) * 0.5f   // 40
    const val GRID_BOTTOM: Float = 272f
    const val GRID_TOP: Float = GRID_BOTTOM + GRID_SPAN         // 732

    val bedBounds: HitRect = HitRect(
        x = GRID_LEFT - BED_PAD,
        y = GRID_BOTTOM - BED_PAD,
        w = GRID_SPAN + BED_PAD * 2f,
        h = GRID_SPAN + BED_PAD * 2f,
    )

    // 9 plots ordered row-major top-to-bottom (0,1,2 top row; 6,7,8 bottom row)
    val plotRects: List<HitRect> = List(PlantCatalog.PLOT_COUNT) { index ->
        val rowFromTop = index / PlantCatalog.GRID_COLUMNS
        val col = index % PlantCatalog.GRID_COLUMNS
        val x = GRID_LEFT + col * (PLOT_SIZE + PLOT_GAP)
        val y = GRID_TOP - (rowFromTop + 1) * PLOT_SIZE - rowFromTop * PLOT_GAP
        HitRect(x = x, y = y, w = PLOT_SIZE, h = PLOT_SIZE)
    }

    // Status / inspection banner above the raised bed
    val statusBannerRect: HitRect = HitRect(x = 20f, y = 772f, w = WORLD_W - 40f, h = 44f)

    // Top HUD bar (5 non-overlapping >= 48 touch targets)
    const val HUD_BAR_Y: Float = 834f
    const val HUD_BAR_H: Float = 66f
    val hudCoinRect: HitRect = HitRect(x = 14f, y = HUD_BAR_Y + 9f, w = 114f, h = 48f)
    val hudShopRect: HitRect = HitRect(x = 134f, y = HUD_BAR_Y + 9f, w = 88f, h = 48f)
    val hudCollectionRect: HitRect = HitRect(x = 228f, y = HUD_BAR_Y + 9f, w = 102f, h = 48f)
    val hudMilestonesRect: HitRect = HitRect(x = 336f, y = HUD_BAR_Y + 9f, w = 104f, h = 48f)
    val hudSettingsRect: HitRect = HitRect(x = 446f, y = HUD_BAR_Y + 9f, w = 80f, h = 48f)

    // Quick Action Row (unlocked WATER ALL / HARVEST ALL buttons)
    val waterAllBtnRect: HitRect = HitRect(x = 20f, y = 196f, w = 244f, h = 48f)
    val harvestAllBtnRect: HitRect = HitRect(x = 276f, y = 196f, w = 244f, h = 48f)

    // Bottom Paged Quick Seed Bar: 2 pager arrows + 4 cards per page (8 crops across 2 pages)
    const val SEEDS_PER_PAGE: Int = 4
    const val SEED_BAR_Y: Float = 34f
    const val SEED_CARD_H: Float = 122f
    const val SEED_CARD_W: Float = 96f
    const val SEED_CARD_GAP: Float = 8f
    private const val SEED_CARDS_LEFT: Float = 66f

    val seedPrevPageRect: HitRect = HitRect(x = 12f, y = SEED_BAR_Y, w = 48f, h = SEED_CARD_H)
    val seedNextPageRect: HitRect = HitRect(x = 480f, y = SEED_BAR_Y, w = 48f, h = SEED_CARD_H)

    val seedCardRects: List<HitRect> = List(SEEDS_PER_PAGE) { idx ->
        HitRect(
            x = SEED_CARDS_LEFT + idx * (SEED_CARD_W + SEED_CARD_GAP),
            y = SEED_BAR_Y,
            w = SEED_CARD_W,
            h = SEED_CARD_H,
        )
    }

    val seedBarBounds: HitRect = HitRect(
        x = 6f,
        y = SEED_BAR_Y - 10f,
        w = WORLD_W - 12f,
        h = SEED_CARD_H + 38f,
    )
}
