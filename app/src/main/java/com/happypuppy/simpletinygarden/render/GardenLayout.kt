package com.happypuppy.simpletinygarden.render

import com.happypuppy.simpletinygarden.domain.model.MilestoneCatalog
import com.happypuppy.simpletinygarden.domain.model.PlantCatalog
import com.happypuppy.simpletinygarden.domain.model.UpgradeType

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
 * Effective safe-area insets expressed in virtual world units (`540 x 960` canonical play area).
 */
data class SafeAreaInsets(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 0f,
    val bottom: Float = 0f,
)

/**
 * Safe-area-adjusted HUD, status banner, quick-action row, and bottom seed-bar geometry.
 */
data class GardenChromeLayout(
    val hudBarY: Float,
    val hudBarH: Float,
    val hudCoinRect: HitRect,
    val hudShopRect: HitRect,
    val hudCollectionRect: HitRect,
    val hudMilestonesRect: HitRect,
    val hudSettingsRect: HitRect,
    val statusBannerRect: HitRect,
    val waterAllBtnRect: HitRect,
    val harvestAllBtnRect: HitRect,
    val seedPrevPageRect: HitRect,
    val seedNextPageRect: HitRect,
    val seedCardRects: List<HitRect>,
    val seedBarBounds: HitRect,
) {
    val allInteractiveRects: List<HitRect>
        get() = listOf(
            hudCoinRect,
            hudShopRect,
            hudCollectionRect,
            hudMilestonesRect,
            hudSettingsRect,
            waterAllBtnRect,
            harvestAllBtnRect,
            seedPrevPageRect,
            seedNextPageRect,
        ) + seedCardRects
}

/**
 * Pure-Kotlin layout geometry for portrait virtual world `540 x 960` (Y-up).
 * All interactive touch controls guarantee >= 64 virtual units (>= 48dp on 411dp phones)
 * and zero overlap across default and safe-area-inset configurations.
 */
object GardenLayout {
    const val WORLD_W: Float = 540f
    const val WORLD_H: Float = 960f

    /** 64u maps to 48.8dp on a 411.4dp wide phone (Pixel 10), exceeding the 48dp touch floor. */
    const val MIN_TOUCH_TARGET_WORLD: Float = 64f
    const val PIXEL_10_WIDTH_DP: Float = 411.4f
    const val MIN_TOUCH_TARGET_DP: Float = 48f

    const val MAX_HORIZONTAL_SAFE_INSET: Float = 40f
    const val MAX_TOP_SAFE_INSET: Float = 70f
    const val MAX_BOTTOM_SAFE_INSET: Float = 48f

    const val PLOT_SIZE: Float = 136f
    const val PLOT_GAP: Float = 12f
    const val BED_PAD: Float = 14f

    const val GRID_SPAN: Float = PLOT_SIZE * 3f + PLOT_GAP * 2f // 432
    const val GRID_LEFT: Float = (WORLD_W - GRID_SPAN) * 0.5f   // 54
    const val GRID_BOTTOM: Float = 302f
    const val GRID_TOP: Float = GRID_BOTTOM + GRID_SPAN         // 734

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

    const val SEEDS_PER_PAGE: Int = 4
    const val HUD_BAR_Y: Float = 824f
    const val HUD_BAR_H: Float = 80f
    const val SEED_BAR_Y: Float = 34f
    const val SEED_CARD_H: Float = 122f

    private const val HUD_BTN_H: Float = 64f
    private const val HUD_BTN_PAD_Y: Float = 8f
    private const val HUD_GAP: Float = 8f
    private const val SEED_BAR_PAD_BOTTOM: Float = 10f
    private const val SEED_BAR_TOTAL_H: Float = SEED_CARD_H + 38f
    private const val SEED_PAGER_W: Float = 64f
    private const val SEED_GAP: Float = 8f
    private const val QUICK_ACTION_H: Float = 64f
    private const val QUICK_ACTION_GAP: Float = 12f
    private const val STATUS_BANNER_H: Float = 44f

    /**
     * Converts raw pixel insets and the current [ExtendViewport] visible world bounds into
     * canonical safe-area insets relative to the `0..540 x 0..960` interactive play area.
     */
    fun computeSafeAreaInsetsFromPixels(
        screenWidthPx: Int,
        screenHeightPx: Int,
        visibleLeftX: Float,
        visibleBottomY: Float,
        worldW: Float,
        worldH: Float,
        leftPx: Int,
        topPx: Int,
        rightPx: Int,
        bottomPx: Int,
    ): SafeAreaInsets {
        if (screenWidthPx <= 0 || screenHeightPx <= 0) return SafeAreaInsets()
        val pxToWorldX = worldW / screenWidthPx.toFloat()
        val pxToWorldY = worldH / screenHeightPx.toFloat()
        val safeLeftWorld = visibleLeftX + leftPx.coerceAtLeast(0) * pxToWorldX
        val safeRightWorld = visibleLeftX + worldW - rightPx.coerceAtLeast(0) * pxToWorldX
        val safeBottomWorld = visibleBottomY + bottomPx.coerceAtLeast(0) * pxToWorldY
        val safeTopWorld = visibleBottomY + worldH - topPx.coerceAtLeast(0) * pxToWorldY

        return SafeAreaInsets(
            left = safeLeftWorld.coerceIn(0f, MAX_HORIZONTAL_SAFE_INSET),
            top = (WORLD_H - safeTopWorld).coerceIn(0f, MAX_TOP_SAFE_INSET),
            right = (WORLD_W - safeRightWorld).coerceIn(0f, MAX_HORIZONTAL_SAFE_INSET),
            bottom = safeBottomWorld.coerceIn(0f, MAX_BOTTOM_SAFE_INSET),
        )
    }

    /**
     * Computes safe-area-adjusted HUD, status banner, quick actions, and bottom seed bar
     * rectangles while guaranteeing >= 64u touch targets, >= 8u sibling gaps, and zero overlap
     * with the raised garden bed.
     */
    fun computeSafeChrome(insets: SafeAreaInsets = SafeAreaInsets()): GardenChromeLayout {
        val clampedLeft = insets.left.coerceIn(0f, MAX_HORIZONTAL_SAFE_INSET)
        val clampedRight = insets.right.coerceIn(0f, MAX_HORIZONTAL_SAFE_INSET)
        val clampedTop = insets.top.coerceIn(0f, MAX_TOP_SAFE_INSET)
        val clampedBottom = insets.bottom.coerceIn(0f, MAX_BOTTOM_SAFE_INSET)

        val hudLeft = maxOf(8f, clampedLeft)
        val hudRight = WORLD_W - maxOf(8f, clampedRight)
        val hudUsableW = hudRight - hudLeft
        val hudBarY = minOf(HUD_BAR_Y, WORLD_H - clampedTop - HUD_BAR_H)
        val hudBtnY = hudBarY + HUD_BTN_PAD_Y

        val settingsW = MIN_TOUCH_TARGET_WORLD
        val remW = hudUsableW - settingsW - HUD_GAP * 4f
        val baseCoin = 92f
        val baseShop = 80f
        val baseCollection = 74f
        val baseMilestones = 102f
        val extraW = (remW - (baseCoin + baseShop + baseCollection + baseMilestones)).coerceAtLeast(0f)

        val coinW = baseCoin + extraW * 0.22f
        val shopW = baseShop + extraW * 0.20f
        val collectionW = baseCollection + extraW * 0.18f
        val milestonesW = remW - coinW - shopW - collectionW

        var cursorX = hudLeft
        val coinRect = HitRect(cursorX, hudBtnY, coinW, HUD_BTN_H)
        cursorX += coinW + HUD_GAP
        val shopRect = HitRect(cursorX, hudBtnY, shopW, HUD_BTN_H)
        cursorX += shopW + HUD_GAP
        val collectionRect = HitRect(cursorX, hudBtnY, collectionW, HUD_BTN_H)
        cursorX += collectionW + HUD_GAP
        val milestonesRect = HitRect(cursorX, hudBtnY, milestonesW, HUD_BTN_H)
        cursorX += milestonesW + HUD_GAP
        val settingsRect = HitRect(cursorX, hudBtnY, settingsW, HUD_BTN_H)

        val bannerLeft = maxOf(20f, clampedLeft)
        val bannerRight = WORLD_W - maxOf(20f, clampedRight)
        val bannerY = minOf(764f, hudBarY - 12f - STATUS_BANNER_H)
        val statusRect = HitRect(bannerLeft, bannerY, bannerRight - bannerLeft, STATUS_BANNER_H)

        val seedBarBottomY = maxOf(24f, clampedBottom)
        val seedBarLeft = maxOf(6f, clampedLeft)
        val seedBarRight = WORLD_W - maxOf(6f, clampedRight)
        val seedInnerLeft = seedBarLeft + 4f
        val seedInnerRight = seedBarRight - 4f
        val seedUsableW = seedInnerRight - seedInnerLeft
        val seedCardY = seedBarBottomY + SEED_BAR_PAD_BOTTOM
        val seedCardW = (seedUsableW - SEED_PAGER_W * 2f - SEED_GAP * 5f) / SEEDS_PER_PAGE.toFloat()

        val prevRect = HitRect(seedInnerLeft, seedCardY, SEED_PAGER_W, SEED_CARD_H)
        val cardsStart = seedInnerLeft + SEED_PAGER_W + SEED_GAP
        val cardRects = List(SEEDS_PER_PAGE) { idx ->
            HitRect(
                x = cardsStart + idx * (seedCardW + SEED_GAP),
                y = seedCardY,
                w = seedCardW,
                h = SEED_CARD_H,
            )
        }
        val nextRect = HitRect(seedInnerRight - SEED_PAGER_W, seedCardY, SEED_PAGER_W, SEED_CARD_H)
        val barBounds = HitRect(seedBarLeft, seedBarBottomY, seedBarRight - seedBarLeft, SEED_BAR_TOTAL_H)

        val qaLeft = maxOf(20f, clampedLeft)
        val qaRight = WORLD_W - maxOf(20f, clampedRight)
        val qaW = (qaRight - qaLeft - QUICK_ACTION_GAP) * 0.5f
        val qaY = maxOf(200f, seedBarBottomY + SEED_BAR_TOTAL_H + 8f)
        val waterRect = HitRect(qaLeft, qaY, qaW, QUICK_ACTION_H)
        val harvestRect = HitRect(qaLeft + qaW + QUICK_ACTION_GAP, qaY, qaW, QUICK_ACTION_H)

        return GardenChromeLayout(
            hudBarY = hudBarY,
            hudBarH = HUD_BAR_H,
            hudCoinRect = coinRect,
            hudShopRect = shopRect,
            hudCollectionRect = collectionRect,
            hudMilestonesRect = milestonesRect,
            hudSettingsRect = settingsRect,
            statusBannerRect = statusRect,
            waterAllBtnRect = waterRect,
            harvestAllBtnRect = harvestRect,
            seedPrevPageRect = prevRect,
            seedNextPageRect = nextRect,
            seedCardRects = cardRects,
            seedBarBounds = barBounds,
        )
    }

    val defaultChrome: GardenChromeLayout = computeSafeChrome(SafeAreaInsets())

    val statusBannerRect: HitRect = defaultChrome.statusBannerRect
    val hudCoinRect: HitRect = defaultChrome.hudCoinRect
    val hudShopRect: HitRect = defaultChrome.hudShopRect
    val hudCollectionRect: HitRect = defaultChrome.hudCollectionRect
    val hudMilestonesRect: HitRect = defaultChrome.hudMilestonesRect
    val hudSettingsRect: HitRect = defaultChrome.hudSettingsRect
    val waterAllBtnRect: HitRect = defaultChrome.waterAllBtnRect
    val harvestAllBtnRect: HitRect = defaultChrome.harvestAllBtnRect
    val seedPrevPageRect: HitRect = defaultChrome.seedPrevPageRect
    val seedNextPageRect: HitRect = defaultChrome.seedNextPageRect
    val seedCardRects: List<HitRect> = defaultChrome.seedCardRects
    val seedBarBounds: HitRect = defaultChrome.seedBarBounds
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

/** Ready modal geometry shared between renderer, input dispatch, and layout tests. */
object ReadyModalLayout {
    private const val CARD_W: Float = 436f
    private const val CARD_H: Float = 408f
    val card: HitRect = HitRect(
        x = (GardenLayout.WORLD_W - CARD_W) * 0.5f,
        y = (GardenLayout.WORLD_H - CARD_H) * 0.5f,
        w = CARD_W,
        h = CARD_H,
    )
    val infoPanel: HitRect = HitRect(card.x + 28f, card.y + 180f, CARD_W - 56f, 76f)
    val tendButton: HitRect = HitRect(card.x + 28f, card.y + 100f, CARD_W - 56f, 64f)
    val settingsButton: HitRect = HitRect(card.x + 28f, card.y + 24f, CARD_W - 56f, 64f)
    val interactiveRects: List<HitRect> = listOf(tendButton, settingsButton)
}

/** Paused modal geometry shared between renderer, input dispatch, and layout tests. */
object PausedModalLayout {
    private const val CARD_W: Float = 400f
    private const val CARD_H: Float = 352f
    val card: HitRect = HitRect(
        x = (GardenLayout.WORLD_W - CARD_W) * 0.5f,
        y = (GardenLayout.WORLD_H - CARD_H) * 0.5f,
        w = CARD_W,
        h = CARD_H,
    )
    val resumeButton: HitRect = HitRect(card.x + 28f, card.y + 172f, CARD_W - 56f, 64f)
    val settingsButton: HitRect = HitRect(card.x + 28f, card.y + 98f, CARD_W - 56f, 64f)
    val aboutButton: HitRect = HitRect(card.x + 28f, card.y + 24f, CARD_W - 56f, 64f)
    val interactiveRects: List<HitRect> = listOf(resumeButton, settingsButton, aboutButton)
}

/** Settings modal geometry (Y-up world units), sized for [ModalTypography] and >= 64u targets. */
object SettingsModalLayout {
    const val ROW_ICON_OFFSET: Float = 26f
    const val ROW_TEXT_INSET: Float = 48f
    const val ROW_VALUE_INSET: Float = 16f
    private const val CARD_W: Float = 496f
    private const val CARD_H: Float = 670f
    private const val ROW_H: Float = 64f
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

    val closeButton: HitRect = HitRect(card.x + card.w - PAD - 64f, top - 76f, 64f, 64f)
    val titleCenterY: Float = closeButton.centerY
    val audioHeaderCenterY: Float = top - 96f
    val accessibilityHeaderCenterY: Float = top - 344f
    val headerX: Float = rowX + 4f

    val soundRow: HitRect = HitRect(rowX, top - 178f, rowW, ROW_H)
    val musicRow: HitRect = HitRect(rowX, top - 250f, rowW, ROW_H)
    val hapticsRow: HitRect = HitRect(rowX, top - 322f, rowW, ROW_H)
    val reducedMotionRow: HitRect = HitRect(rowX, top - 426f, rowW, ROW_H)
    val resetGardenRow: HitRect = HitRect(rowX, top - 498f, rowW, ROW_H)
    val aboutRow: HitRect = HitRect(rowX, top - 570f, rowW, ROW_H)
    val doneButton: HitRect = HitRect(rowX, card.y + 20f, rowW, 64f)

    val interactiveRects: List<HitRect> =
        listOf(closeButton, soundRow, musicRow, hapticsRow, reducedMotionRow, resetGardenRow, aboutRow, doneButton)
}

/**
 * Confirm Reset modal geometry, positioned vertically clear of [SettingsModalLayout.resetGardenRow]
 * so a rapid double-tap on Reset Garden can never trigger confirmation.
 */
object ConfirmResetModalLayout {
    private const val CARD_W: Float = 436f
    private const val CARD_H: Float = 280f
    private const val BTN_H: Float = 64f
    private val halfW: Float = (CARD_W - 60f) * 0.5f

    val card: HitRect = HitRect(
        x = (GardenLayout.WORLD_W - CARD_W) * 0.5f,
        y = 404f,
        w = CARD_W,
        h = CARD_H,
    )
    val cancelButton: HitRect = HitRect(card.x + 24f, card.y + 24f, halfW, BTN_H)
    val confirmButton: HitRect = HitRect(card.x + 36f + halfW, card.y + 24f, halfW, BTN_H)
    val interactiveRects: List<HitRect> = listOf(cancelButton, confirmButton)
}

/** About modal geometry (Y-up world units), sized for [ModalTypography] and >= 64u targets. */
object AboutModalLayout {
    private const val CARD_W: Float = 484f
    private const val CARD_H: Float = 524f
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
    val closeButton: HitRect = HitRect(card.x + card.w - PAD - 64f, top - 76f, 64f, 64f)
    val logoBottomY: Float = top - 102f
    val appNameCenterY: Float = top - 130f
    val versionCenterY: Float = top - 166f
    val taglineCenterY: Float = top - 198f

    val trustPill: HitRect = HitRect(btnX, top - 266f, btnW, 40f)
    const val TRUST_TEXT_INSET: Float = 12f

    val privacyButton: HitRect = HitRect(btnX, top - 344f, btnW, 64f)
    val rateButton: HitRect = HitRect(btnX, top - 418f, btnW, 64f)
    val backButton: HitRect = HitRect(btnX, card.y + 24f, btnW, 64f)

    val interactiveRects: List<HitRect> = listOf(closeButton, privacyButton, rateButton, backButton)
}

/** Shop modal geometry shared between renderer, input dispatch, and layout tests. */
object ShopModalLayout {
    private const val CARD_W: Float = 480f
    private const val CARD_H: Float = 678f
    private const val BTN_H: Float = 64f
    private const val PAD: Float = 20f
    private const val TAB_GAP: Float = 12f
    private const val PAGER_SIZE: Float = 64f

    val card: HitRect = HitRect(
        x = (GardenLayout.WORLD_W - CARD_W) * 0.5f,
        y = (GardenLayout.WORLD_H - CARD_H) * 0.5f,
        w = CARD_W,
        h = CARD_H,
    )
    private val top: Float = card.y + card.h
    private val rowX: Float = card.x + PAD
    private val rowW: Float = CARD_W - PAD * 2f
    private val tabW: Float = (rowW - TAB_GAP) * 0.5f
    private val tabY: Float = top - 184f
    private val firstRowTop: Float = tabY - 12f

    val closeButton: HitRect = HitRect(card.x + CARD_W - PAD - BTN_H, top - 16f - BTN_H, BTN_H, BTN_H)
    val titleCenterY: Float = closeButton.centerY
    val subtitleCenterY: Float = top - 100f
    val tabSeeds: HitRect = HitRect(rowX, tabY, tabW, BTN_H)
    val tabUpgrades: HitRect = HitRect(rowX + tabW + TAB_GAP, tabY, tabW, BTN_H)

    const val SEED_ROW_H: Float = 88f
    const val SEED_ROW_GAP: Float = 10f
    val seedRowRects: List<HitRect> = List(GardenLayout.SEEDS_PER_PAGE) { slot ->
        val rowY = firstRowTop - (slot + 1) * SEED_ROW_H - slot * SEED_ROW_GAP
        HitRect(rowX, rowY, rowW, SEED_ROW_H)
    }
    val seedActionButtons: List<HitRect> = seedRowRects.map { row ->
        val btnW = 116f
        HitRect(row.x + row.w - btnW - 12f, row.y + (row.h - BTN_H) * 0.5f, btnW, BTN_H)
    }
    val prevPageButton: HitRect = HitRect(rowX, card.y + PAD, PAGER_SIZE, BTN_H)
    val nextPageButton: HitRect = HitRect(rowX + rowW - PAGER_SIZE, card.y + PAD, PAGER_SIZE, BTN_H)

    const val UPGRADE_ROW_H: Float = 104f
    const val UPGRADE_ROW_GAP: Float = 12f
    val upgradeRowRects: List<HitRect> = List(UpgradeType.entries.size) { i ->
        val rowY = firstRowTop - (i + 1) * UPGRADE_ROW_H - i * UPGRADE_ROW_GAP
        HitRect(rowX, rowY, rowW, UPGRADE_ROW_H)
    }
    val upgradeActionButtons: List<HitRect> = upgradeRowRects.map { row ->
        val btnW = 118f
        HitRect(row.x + row.w - btnW - 12f, row.y + (row.h - BTN_H) * 0.5f, btnW, BTN_H)
    }

    val seedTabInteractiveRects: List<HitRect> =
        listOf(closeButton, tabSeeds, tabUpgrades, prevPageButton, nextPageButton) + seedActionButtons

    val upgradeTabInteractiveRects: List<HitRect> =
        listOf(closeButton, tabSeeds, tabUpgrades) + upgradeActionButtons
}

/** Collection modal geometry shared between renderer, input dispatch, and layout tests. */
object CollectionModalLayout {
    private const val CARD_W: Float = 486f
    private const val CARD_H: Float = 590f
    private const val PAD: Float = 20f
    private const val BTN_H: Float = 64f
    private const val COL_W: Float = 216f
    private const val COL_GAP: Float = 14f
    private const val CELL_H: Float = 104f
    private const val ROW_GAP: Float = 10f

    val card: HitRect = HitRect(
        x = (GardenLayout.WORLD_W - CARD_W) * 0.5f,
        y = (GardenLayout.WORLD_H - CARD_H) * 0.5f,
        w = CARD_W,
        h = CARD_H,
    )
    private val top: Float = card.y + CARD_H
    private val gridLeft: Float = card.x + (CARD_W - (COL_W * 2f + COL_GAP)) * 0.5f
    private val gridTop: Float = top - 122f

    val closeButton: HitRect = HitRect(card.x + CARD_W - PAD - BTN_H, top - 16f - BTN_H, BTN_H, BTN_H)
    val titleCenterY: Float = closeButton.centerY
    val subtitleCenterY: Float = top - 100f

    val cellRects: List<HitRect> = List(PlantCatalog.plants.size) { i ->
        val row = i / 2
        val col = i % 2
        HitRect(
            x = gridLeft + col * (COL_W + COL_GAP),
            y = gridTop - (row + 1) * CELL_H - row * ROW_GAP,
            w = COL_W,
            h = CELL_H,
        )
    }
    val interactiveRects: List<HitRect> = listOf(closeButton)
}

/** Milestones / Garden Goals modal geometry shared between renderer, input dispatch, and layout tests. */
object MilestonesModalLayout {
    private const val CARD_W: Float = 480f
    private const val CARD_H: Float = 638f
    private const val PAD: Float = 20f
    private const val ROW_H: Float = 74f
    private const val ROW_GAP: Float = 10f
    private const val BTN_H: Float = 64f

    val card: HitRect = HitRect(
        x = (GardenLayout.WORLD_W - CARD_W) * 0.5f,
        y = (GardenLayout.WORLD_H - CARD_H) * 0.5f,
        w = CARD_W,
        h = CARD_H,
    )
    private val top: Float = card.y + CARD_H
    private val rowX: Float = card.x + PAD
    private val rowW: Float = CARD_W - PAD * 2f
    private val firstRowTop: Float = top - 122f

    val closeButton: HitRect = HitRect(card.x + CARD_W - PAD - BTN_H, top - 16f - BTN_H, BTN_H, BTN_H)
    val titleCenterY: Float = closeButton.centerY
    val subtitleCenterY: Float = top - 100f

    val rowRects: List<HitRect> = List(MilestoneCatalog.all.size) { i ->
        val rowY = firstRowTop - (i + 1) * ROW_H - i * ROW_GAP
        HitRect(rowX, rowY, rowW, ROW_H)
    }
    val actionButtons: List<HitRect> = rowRects.map { row ->
        val btnW = 124f
        HitRect(row.x + row.w - btnW - 10f, row.y + (row.h - BTN_H) * 0.5f, btnW, BTN_H)
    }
    val interactiveRects: List<HitRect> = listOf(closeButton) + actionButtons
}
