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

    fun set(other: HitRect): HitRect = set(other.x, other.y, other.w, other.h)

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

    // Top HUD bar (5 non-overlapping >= 48 touch targets with >= 8u gaps)
    const val HUD_BAR_Y: Float = 834f
    const val HUD_BAR_H: Float = 66f
    val hudCoinRect: HitRect = HitRect(x = 10f, y = HUD_BAR_Y + 9f, w = 110f, h = 48f)
    val hudShopRect: HitRect = HitRect(x = 128f, y = HUD_BAR_Y + 9f, w = 96f, h = 48f)
    val hudCollectionRect: HitRect = HitRect(x = 232f, y = HUD_BAR_Y + 9f, w = 90f, h = 48f)
    val hudMilestonesRect: HitRect = HitRect(x = 330f, y = HUD_BAR_Y + 9f, w = 136f, h = 48f)
    val hudSettingsRect: HitRect = HitRect(x = 474f, y = HUD_BAR_Y + 9f, w = 56f, h = 48f)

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

/**
 * Text scales (multiples of the 36px `arcade_ui.fnt` BMFont) for the Settings and About modals.
 * On Pixel 10 (2 px per world unit, 420 dpi) a scale of `0.58` renders at roughly 16 sp.
 */
object ModalTypography {
    const val SETTINGS_TITLE: Float = 0.86f
    const val SECTION_HEADER: Float = 0.46f
    const val ROW_LABEL: Float = 0.58f
    const val ROW_VALUE: Float = 0.56f
    const val ROW_TRAILING: Float = 0.52f
    const val PRIMARY_BUTTON: Float = 0.64f

    const val ABOUT_APP_NAME: Float = 0.70f
    const val ABOUT_VERSION: Float = 0.48f
    const val ABOUT_TAGLINE: Float = 0.52f
    const val ABOUT_TRUST: Float = 0.48f
    const val ABOUT_LINK_BUTTON: Float = 0.58f

    /**
     * `GameUiPrimitives.draw*Text` centers the 48px glyph cell, which leaves cap glyphs sitting about
     * `10 * scale` world units below the requested center (measured on Pixel 10). Shifting the cell
     * up by that amount optically centers the label in its row or button.
     */
    const val BUTTON_ICON_W: Float = 20f
    const val BUTTON_ICON_GAP: Float = 9f

    const val CAP_OPTICAL_OFFSET: Float = 10f

    fun opticalCenterY(centerY: Float, scale: Float): Float = centerY + CAP_OPTICAL_OFFSET * scale
}

/** Ready modal geometry shared between renderer and icon control registry. */
object ReadyModalLayout {
    private const val CARD_W: Float = 436f
    private const val CARD_H: Float = 384f
    val card: HitRect = HitRect(
        x = (GardenLayout.WORLD_W - CARD_W) * 0.5f,
        y = (GardenLayout.WORLD_H - CARD_H) * 0.5f,
        w = CARD_W,
        h = CARD_H,
    )
    val tendButton: HitRect = HitRect(card.x + 28f, card.y + 96f, CARD_W - 56f, 56f)
    val settingsButton: HitRect = HitRect(card.x + 28f, card.y + 26f, CARD_W - 56f, 52f)
}

/** Paused modal geometry shared between renderer and icon control registry. */
object PausedModalLayout {
    private const val CARD_W: Float = 400f
    private const val CARD_H: Float = 310f
    val card: HitRect = HitRect(
        x = (GardenLayout.WORLD_W - CARD_W) * 0.5f,
        y = (GardenLayout.WORLD_H - CARD_H) * 0.5f,
        w = CARD_W,
        h = CARD_H,
    )
    val resumeButton: HitRect = HitRect(card.x + 28f, card.y + 166f, CARD_W - 56f, 54f)
    val settingsButton: HitRect = HitRect(card.x + 28f, card.y + 96f, CARD_W - 56f, 52f)
    val aboutButton: HitRect = HitRect(card.x + 28f, card.y + 26f, CARD_W - 56f, 52f)
}

/** Settings modal geometry (Y-up world units), sized for [ModalTypography]. */
object SettingsModalLayout {
    const val ROW_ICON_OFFSET: Float = 26f
    const val ROW_TEXT_INSET: Float = 48f
    const val ROW_VALUE_INSET: Float = 16f
    private const val CARD_W: Float = 496f
    private const val CARD_H: Float = 612f
    private const val ROW_H: Float = 52f
    private const val PAD: Float = 20f

    val card: HitRect = HitRect(
        x = (GardenLayout.WORLD_W - CARD_W) * 0.5f,
        y = (GardenLayout.WORLD_H - CARD_H) * 0.5f,
        w = CARD_W,
        h = CARD_H,
    )
    private val top: Float = card.y + card.h
    private val rowX: Float = card.x + PAD
    private val rowW: Float = card.w - PAD * 2f

    val closeButton: HitRect = HitRect(card.x + card.w - 60f, top - 60f, 48f, 48f)
    val titleCenterY: Float = closeButton.centerY
    val audioHeaderCenterY: Float = top - 90f
    val accessibilityHeaderCenterY: Float = top - 306f
    val headerX: Float = rowX + 4f

    val soundRow: HitRect = HitRect(rowX, top - 162f, rowW, ROW_H)
    val musicRow: HitRect = HitRect(rowX, top - 222f, rowW, ROW_H)
    val hapticsRow: HitRect = HitRect(rowX, top - 282f, rowW, ROW_H)
    val reducedMotionRow: HitRect = HitRect(rowX, top - 378f, rowW, ROW_H)
    val resetGardenRow: HitRect = HitRect(rowX, top - 444f, rowW, ROW_H)
    val aboutRow: HitRect = HitRect(rowX, top - 504f, rowW, ROW_H)
    val doneButton: HitRect = HitRect(rowX, card.y + 20f, rowW, 56f)

    val interactiveRects: List<HitRect> =
        listOf(closeButton, soundRow, musicRow, hapticsRow, reducedMotionRow, resetGardenRow, aboutRow, doneButton)
}

/** About modal geometry (Y-up world units), sized for [ModalTypography]. */
object AboutModalLayout {
    private const val CARD_W: Float = 484f
    private const val CARD_H: Float = 508f
    private const val PAD: Float = 24f

    val card: HitRect = HitRect(
        x = (GardenLayout.WORLD_W - CARD_W) * 0.5f,
        y = (GardenLayout.WORLD_H - CARD_H) * 0.5f,
        w = CARD_W,
        h = CARD_H,
    )
    private val top: Float = card.y + card.h
    private val btnX: Float = card.x + PAD
    private val btnW: Float = card.w - PAD * 2f

    const val LOGO_H: Float = 74f
    val closeButton: HitRect = HitRect(card.x + card.w - 60f, top - 60f, 48f, 48f)
    val logoBottomY: Float = top - 102f
    val appNameCenterY: Float = top - 130f
    val versionCenterY: Float = top - 166f
    val taglineCenterY: Float = top - 198f

    val trustPill: HitRect = HitRect(btnX, top - 266f, btnW, 40f)
    const val TRUST_TEXT_INSET: Float = 12f

    val privacyButton: HitRect = HitRect(btnX, top - 336f, btnW, 52f)
    val rateButton: HitRect = HitRect(btnX, top - 396f, btnW, 52f)
    val backButton: HitRect = HitRect(btnX, card.y + 24f, btnW, 56f)

    val interactiveRects: List<HitRect> = listOf(closeButton, privacyButton, rateButton, backButton)
}
