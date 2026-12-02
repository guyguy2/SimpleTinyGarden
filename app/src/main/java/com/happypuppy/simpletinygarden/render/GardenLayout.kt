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
 * All touch controls guarantee >= 48 virtual units height and zero overlap.
 */
object GardenLayout {
    const val WORLD_W: Float = 540f
    const val WORLD_H: Float = 960f

    const val PLOT_SIZE: Float = 144f
    const val PLOT_GAP: Float = 14f
    const val BED_PAD: Float = 18f

    const val GRID_SPAN: Float = PLOT_SIZE * 3f + PLOT_GAP * 2f // 460
    const val GRID_LEFT: Float = (WORLD_W - GRID_SPAN) * 0.5f   // 40
    const val GRID_BOTTOM: Float = 258f
    const val GRID_TOP: Float = GRID_BOTTOM + GRID_SPAN         // 718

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
    val statusBannerRect: HitRect = HitRect(x = 24f, y = 766f, w = WORLD_W - 48f, h = 44f)

    // Top HUD bar (below top status bar safe inset)
    const val HUD_BAR_Y: Float = 834f
    const val HUD_BAR_H: Float = 66f
    val hudCoinRect: HitRect = HitRect(x = 20f, y = HUD_BAR_Y + 9f, w = 132f, h = 48f)
    val hudShopRect: HitRect = HitRect(x = 164f, y = HUD_BAR_Y + 9f, w = 104f, h = 48f)
    val hudCollectionRect: HitRect = HitRect(x = 278f, y = HUD_BAR_Y + 9f, w = 122f, h = 48f)
    val hudSettingsRect: HitRect = HitRect(x = 410f, y = HUD_BAR_Y + 9f, w = 110f, h = 48f)

    // Bottom Quick Seed Bar: 5 equal cards across 540px width
    const val SEED_BAR_Y: Float = 36f
    const val SEED_CARD_H: Float = 128f
    const val SEED_CARD_W: Float = 94f
    const val SEED_CARD_GAP: Float = 8f
    private const val SEED_BAR_TOTAL_W: Float = SEED_CARD_W * 5f + SEED_CARD_GAP * 4f // 502
    private const val SEED_BAR_LEFT: Float = (WORLD_W - SEED_BAR_TOTAL_W) * 0.5f     // 19

    val seedCardRects: List<HitRect> = List(5) { idx ->
        HitRect(
            x = SEED_BAR_LEFT + idx * (SEED_CARD_W + SEED_CARD_GAP),
            y = SEED_BAR_Y,
            w = SEED_CARD_W,
            h = SEED_CARD_H,
        )
    }

    val seedBarBounds: HitRect = HitRect(
        x = 12f,
        y = SEED_BAR_Y - 10f,
        w = WORLD_W - 24f,
        h = SEED_CARD_H + 40f,
    )
}
