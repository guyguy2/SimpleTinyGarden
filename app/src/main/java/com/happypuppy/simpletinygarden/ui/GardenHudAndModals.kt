package com.happypuppy.simpletinygarden.ui

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.happypuppy.simpletinygarden.data.GameSettings
import com.happypuppy.simpletinygarden.domain.model.MilestoneCatalog
import com.happypuppy.simpletinygarden.domain.model.MilestoneId
import com.happypuppy.simpletinygarden.domain.model.PlantCatalog
import com.happypuppy.simpletinygarden.domain.model.PlantType
import com.happypuppy.simpletinygarden.domain.model.UpgradeType
import com.happypuppy.simpletinygarden.render.AboutModalLayout
import com.happypuppy.simpletinygarden.render.GardenLayout
import com.happypuppy.simpletinygarden.render.GardenSprites
import com.happypuppy.simpletinygarden.render.HitRect
import com.happypuppy.simpletinygarden.render.ModalTypography
import com.happypuppy.simpletinygarden.render.PausedModalLayout
import com.happypuppy.simpletinygarden.render.ReadyModalLayout
import com.happypuppy.simpletinygarden.render.SettingsModalLayout
import com.happypuppy.simpletinygarden.sim.GamePhase
import com.happypuppy.simpletinygarden.sim.GardenSimulation

data class AppBuildInfo(
    val versionName: String,
    val versionCode: Long,
    val systemReducedMotion: Boolean = false,
    val systemReducedMotionProvider: () -> Boolean = { systemReducedMotion },
)

enum class ActiveSheet {
    NONE,
    SHOP,
    COLLECTION,
    MILESTONES,
    SETTINGS,
    CONFIRM_RESET,
    ABOUT,
}

enum class ShopTab {
    SEEDS,
    UPGRADES,
}

/**
 * HappyPuppyApps Option A dark-first HUD, Quick Actions, Paged Quick Seed Bar, and modals.
 */
class GardenHudAndModals(
    private val buildInfo: AppBuildInfo,
    private val sprites: GardenSprites,
    private val onStartGame: () -> Unit,
    private val onResumeGame: () -> Unit,
    private val onSelectSeed: (PlantType) -> Unit,
    private val onPurchaseUpgrade: (UpgradeType) -> Unit,
    private val onClaimMilestone: (MilestoneId) -> Unit,
    private val onWaterAll: () -> Unit,
    private val onHarvestAll: () -> Unit,
    private val onUpdateSettings: (GameSettings) -> Unit,
    private val onResetGarden: () -> Unit,
    private val onRateApp: () -> Unit,
    private val onOpenPrivacyPolicy: () -> Unit,
    private val onUiClick: () -> Unit,
) {
    var activeSheet: ActiveSheet = ActiveSheet.NONE
        private set

    var shopTab: ShopTab = ShopTab.SEEDS
        private set

    var seedPage: Int = 0
        private set

    var shopSeedPage: Int = 0
        private set

    var settings: GameSettings = GameSettings()

    private var leftX = 0f
    private var bottomY = 0f
    private var fullW = GardenLayout.WORLD_W
    private var fullH = GardenLayout.WORLD_H

    private val modalCard = HitRect()
    private val primaryBtn = HitRect()
    private val secondaryBtn = HitRect()
    private val tertiaryBtn = HitRect()
    private val closeSheetBtnRect = HitRect()
    private val topCloseBtnRect = HitRect()

    private val shopTabSeedsRect = HitRect()
    private val shopTabUpgradesRect = HitRect()
    private val shopPrevPageRect = HitRect()
    private val shopNextPageRect = HitRect()
    private val shopSeedActionRects = Array(4) { HitRect() }
    private val shopUpgradeActionRects = Array(UpgradeType.entries.size) { HitRect() }
    private val milestoneActionRects = Array(MilestoneCatalog.all.size) { HitRect() }

    private val soundRowRect = HitRect()
    private val musicRowRect = HitRect()
    private val hapticsRowRect = HitRect()
    private val reducedMotionRowRect = HitRect()
    private val resetGardenRowRect = HitRect()
    private val aboutRowRect = HitRect()

    private val privacyBtnRect = HitRect()
    private val rateBtnRect = HitRect()

    private val scratchColor = Color()
    private val scratchAccent = Color()
    private val scratchGold = Color()
    private val scratchTextPrimary = Color()
    private val scratchTextSecondary = Color()
    private val mutedGreen = Color(0.08f, 0.24f, 0.19f, 1f)
    private val mutedGold = Color(0.28f, 0.20f, 0.06f, 1f)
    private val waterBtnBg = Color(0.09f, 0.30f, 0.48f, 0.96f)
    private val harvestBtnBg = Color(0.08f, 0.34f, 0.22f, 0.96f)
    private val dimWhite = Color(1f, 1f, 1f, 0.28f)

    val hasModalOpen: Boolean
        get() = activeSheet != ActiveSheet.NONE

    fun updateViewportBounds(visibleLeftX: Float, visibleBottomY: Float, worldW: Float, worldH: Float) {
        leftX = visibleLeftX
        bottomY = visibleBottomY
        fullW = worldW
        fullH = worldH
    }

    fun closeSheet() {
        activeSheet = ActiveSheet.NONE
    }

    fun openShop(tab: ShopTab = ShopTab.SEEDS) {
        shopTab = tab
        activeSheet = ActiveSheet.SHOP
    }

    fun openCollection() {
        activeSheet = ActiveSheet.COLLECTION
    }

    fun openMilestones() {
        activeSheet = ActiveSheet.MILESTONES
    }

    fun openSettings() {
        activeSheet = ActiveSheet.SETTINGS
    }

    fun syncSeedPageFor(plantType: PlantType) {
        val index = PlantCatalog.plants.indexOfFirst { it.type == plantType }
        if (index >= 0) {
            seedPage = index / GardenLayout.SEEDS_PER_PAGE
        }
    }

    fun renderStartupSplash(
        shapes: ShapeRenderer,
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        backdropAlpha: Float,
        contentAlpha: Float,
        contentScale: Float,
        progress: Float,
    ) {
        val bgAlpha = backdropAlpha.coerceIn(0f, 1f)
        val fgAlpha = contentAlpha.coerceIn(0f, 1f)
        if (bgAlpha <= 0.001f && fgAlpha <= 0.001f) return

        val cx = GardenLayout.WORLD_W * 0.5f
        val cy = GardenLayout.WORLD_H * 0.5f
        val scale = contentScale.coerceIn(0.85f, 1.05f)

        val mascotY = cy + 165f
        val studioTitleY = cy + 54f
        val presentsY = cy + 20f
        val dividerY = cy - 16f
        val emblemY = cy - 78f
        val gameTitleY = cy - 144f
        val taglineY = cy - 180f
        val barW = 200f
        val barH = 5f
        val barY = 92f
        val skipHintY = 60f

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)

        if (bgAlpha > 0.001f) {
            scratchColor.set(GameUiPalette.BG_CANVAS).apply { a = bgAlpha }
            shapes.color = scratchColor
            shapes.rect(leftX, bottomY, fullW, fullH)
        }

        if (fgAlpha > 0.001f) {
            // Cozy emerald and warm-gold ambient halos behind the studio mascot
            scratchGold.set(GameUiPalette.ACCENT_WARN).apply { a = 0.055f * fgAlpha }
            shapes.color = scratchGold
            shapes.circle(cx, mascotY, 132f * scale, 36)
            scratchAccent.set(GameUiPalette.ACCENT_PRIMARY).apply { a = 0.105f * fgAlpha }
            shapes.color = scratchAccent
            shapes.circle(cx, mascotY, 90f * scale, 32)

            // Emerald divider pill with warm-gold accent center
            scratchAccent.set(GameUiPalette.ACCENT_PRIMARY).apply { a = 0.78f * fgAlpha }
            GameUiPrimitives.drawRoundedRectFilled(
                shapes = shapes,
                x = cx - 30f,
                y = dividerY - 1.5f,
                w = 60f,
                h = 3f,
                radius = 1.5f,
                color = scratchAccent,
            )
            scratchGold.set(GameUiPalette.ACCENT_WARN).apply { a = 0.90f * fgAlpha }
            GameUiPrimitives.drawRoundedRectFilled(
                shapes = shapes,
                x = cx - 7f,
                y = dividerY - 1.5f,
                w = 14f,
                h = 3f,
                radius = 1.5f,
                color = scratchGold,
            )

            // Sprout garden emblem badge
            val emblemSize = 58f * scale
            val half = emblemSize * 0.5f
            val ex = cx - half
            val ey = emblemY - half
            scratchAccent.set(GameUiPalette.ACCENT_PRIMARY).apply { a = fgAlpha }
            GameUiPrimitives.drawRoundedRectFilled(shapes, ex, ey, emblemSize, emblemSize, 15f, scratchAccent)
            scratchColor.set(GameUiPalette.SURFACE_ELEVATED).apply { a = fgAlpha }
            GameUiPrimitives.drawRoundedRectFilled(
                shapes, ex + 2.5f, ey + 2.5f, emblemSize - 5f, emblemSize - 5f, 13f, scratchColor,
            )
            scratchGold.set(GameUiPalette.ACCENT_WARN).apply { a = 0.22f * fgAlpha }
            shapes.color = scratchGold
            shapes.circle(cx, emblemY, emblemSize * 0.34f, 24)

            // Bottom progress track and emerald fill
            scratchColor.set(GameUiPalette.SURFACE_ELEVATED).apply { a = fgAlpha }
            GameUiPrimitives.drawRoundedRectFilled(
                shapes = shapes,
                x = cx - barW * 0.5f,
                y = barY,
                w = barW,
                h = barH,
                radius = barH * 0.5f,
                color = scratchColor,
            )
            val fillW = (barW * progress.coerceIn(0f, 1f)).coerceAtLeast(if (progress > 0f) barH else 0f)
            if (fillW > 0f) {
                scratchAccent.set(GameUiPalette.ACCENT_PRIMARY).apply { a = fgAlpha }
                GameUiPrimitives.drawRoundedRectFilled(
                    shapes = shapes,
                    x = cx - barW * 0.5f,
                    y = barY,
                    w = fillW,
                    h = barH,
                    radius = barH * 0.5f,
                    color = scratchAccent,
                )
            }
        }
        shapes.end()

        if (fgAlpha <= 0.001f) return

        scratchTextPrimary.set(GameUiPalette.TEXT_PRIMARY).apply { a = fgAlpha }
        scratchTextSecondary.set(GameUiPalette.TEXT_SECONDARY).apply { a = fgAlpha }

        batch.begin()
        val logoTex = sprites.happyPuppyLogo
        val logoAspect = logoTex.width.toFloat() / logoTex.height.coerceAtLeast(1).toFloat()
        val drawW = 216f * scale
        val drawH = drawW / logoAspect
        batch.setColor(1f, 1f, 1f, fgAlpha)
        batch.draw(logoTex, cx - drawW * 0.5f, mascotY - drawH * 0.5f, drawW, drawH)

        val sproutTex = sprites.sprout
        val sproutAspect = sproutTex.width.toFloat() / sproutTex.height.coerceAtLeast(1).toFloat()
        val sproutH = 38f * scale
        val sproutW = sproutH * sproutAspect
        batch.draw(sproutTex, cx - sproutW * 0.5f, emblemY - sproutH * 0.5f, sproutW, sproutH)
        batch.setColor(1f, 1f, 1f, 1f)

        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "HAPPY PUPPY APPS", cx, studioTitleY, 0.62f, scratchTextPrimary,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "PRESENTS", cx, presentsY, 0.36f, scratchTextSecondary,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "SIMPLE TINY GARDEN", cx, gameTitleY, 0.66f, scratchTextPrimary,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "Cozy 16-bit pocket gardening", cx, taglineY, 0.38f, scratchTextSecondary,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "TAP TO SKIP", cx, skipHintY, 0.36f, scratchTextSecondary,
        )
        batch.end()

        font.data.setScale(1f)
        font.color = Color.WHITE
    }

    fun render(
        shapes: ShapeRenderer,
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        sim: GardenSimulation,
        nowEpochMs: Long,
    ) {
        renderTopHud(shapes, batch, font, layout, sim)
        renderStatusBanner(shapes, batch, font, layout, sim, nowEpochMs)
        renderQuickActions(shapes, batch, font, layout, sim, nowEpochMs)
        renderQuickSeedBar(shapes, batch, font, layout, sim)

        if (activeSheet != ActiveSheet.NONE) {
            when (activeSheet) {
                ActiveSheet.SHOP -> renderShopModal(shapes, batch, font, layout, sim)
                ActiveSheet.COLLECTION -> renderCollectionModal(shapes, batch, font, layout, sim)
                ActiveSheet.MILESTONES -> renderMilestonesModal(shapes, batch, font, layout, sim)
                ActiveSheet.SETTINGS -> renderSettingsModal(shapes, batch, font, layout)
                ActiveSheet.CONFIRM_RESET -> renderConfirmResetModal(shapes, batch, font, layout)
                ActiveSheet.ABOUT -> renderAboutModal(shapes, batch, font, layout)
                ActiveSheet.NONE -> Unit
            }
            return
        }

        when (sim.phase) {
            GamePhase.READY -> renderReadyModal(shapes, batch, font, layout, sim)
            GamePhase.PAUSED -> renderPausedModal(shapes, batch, font, layout)
            GamePhase.PLAYING -> Unit
        }
    }

    fun handleTouch(wx: Float, wy: Float, sim: GardenSimulation): Boolean {
        if (activeSheet != ActiveSheet.NONE) {
            handleModalTouch(wx, wy, sim)
            return true
        }
        when (sim.phase) {
            GamePhase.READY -> {
                if (primaryBtn.contains(wx, wy)) {
                    onUiClick()
                    onStartGame()
                } else if (secondaryBtn.contains(wx, wy)) {
                    onUiClick()
                    activeSheet = ActiveSheet.SETTINGS
                }
                return true
            }
            GamePhase.PAUSED -> {
                if (primaryBtn.contains(wx, wy)) {
                    onUiClick()
                    onResumeGame()
                } else if (secondaryBtn.contains(wx, wy)) {
                    onUiClick()
                    activeSheet = ActiveSheet.SETTINGS
                } else if (tertiaryBtn.contains(wx, wy)) {
                    onUiClick()
                    activeSheet = ActiveSheet.ABOUT
                }
                return true
            }
            GamePhase.PLAYING -> {
                if (GardenLayout.hudShopRect.contains(wx, wy)) {
                    onUiClick()
                    activeSheet = ActiveSheet.SHOP
                    return true
                }
                if (GardenLayout.hudCollectionRect.contains(wx, wy)) {
                    onUiClick()
                    activeSheet = ActiveSheet.COLLECTION
                    return true
                }
                if (GardenLayout.hudMilestonesRect.contains(wx, wy)) {
                    onUiClick()
                    activeSheet = ActiveSheet.MILESTONES
                    return true
                }
                if (GardenLayout.hudSettingsRect.contains(wx, wy)) {
                    onUiClick()
                    activeSheet = ActiveSheet.SETTINGS
                    return true
                }
                if (sim.upgrades.waterAllUnlocked &&
                    sim.countWaterNeedPlots() > 0 &&
                    GardenLayout.waterAllBtnRect.contains(wx, wy)
                ) {
                    onWaterAll()
                    return true
                }
                if (sim.upgrades.harvestAllUnlocked &&
                    sim.countReadyPlots() > 0 &&
                    GardenLayout.harvestAllBtnRect.contains(wx, wy)
                ) {
                    onHarvestAll()
                    return true
                }
                if (GardenLayout.seedPrevPageRect.contains(wx, wy)) {
                    onUiClick()
                    seedPage = if (seedPage == 0) 1 else 0
                    return true
                }
                if (GardenLayout.seedNextPageRect.contains(wx, wy)) {
                    onUiClick()
                    seedPage = if (seedPage == 1) 0 else 1
                    return true
                }
                val startIdx = seedPage * GardenLayout.SEEDS_PER_PAGE
                for (slot in 0 until GardenLayout.SEEDS_PER_PAGE) {
                    val plantIdx = startIdx + slot
                    if (plantIdx in PlantCatalog.plants.indices &&
                        GardenLayout.seedCardRects[slot].contains(wx, wy)
                    ) {
                        onSelectSeed(PlantCatalog.plants[plantIdx].type)
                        return true
                    }
                }
                return false
            }
        }
    }

    private fun handleModalTouch(wx: Float, wy: Float, sim: GardenSimulation) {
        when (activeSheet) {
            ActiveSheet.SHOP -> {
                if (closeSheetBtnRect.contains(wx, wy)) {
                    onUiClick()
                    activeSheet = ActiveSheet.NONE
                    return
                }
                if (shopTabSeedsRect.contains(wx, wy)) {
                    onUiClick()
                    shopTab = ShopTab.SEEDS
                    return
                }
                if (shopTabUpgradesRect.contains(wx, wy)) {
                    onUiClick()
                    shopTab = ShopTab.UPGRADES
                    return
                }
                if (shopTab == ShopTab.SEEDS) {
                    if (shopPrevPageRect.contains(wx, wy)) {
                        onUiClick()
                        shopSeedPage = if (shopSeedPage == 0) 1 else 0
                        return
                    }
                    if (shopNextPageRect.contains(wx, wy)) {
                        onUiClick()
                        shopSeedPage = if (shopSeedPage == 1) 0 else 1
                        return
                    }
                    val startIdx = shopSeedPage * 4
                    for (slot in 0 until 4) {
                        val plantIdx = startIdx + slot
                        if (plantIdx in PlantCatalog.plants.indices &&
                            shopSeedActionRects[slot].contains(wx, wy)
                        ) {
                            val chosen = PlantCatalog.plants[plantIdx].type
                            onSelectSeed(chosen)
                            syncSeedPageFor(chosen)
                            activeSheet = ActiveSheet.NONE
                            return
                        }
                    }
                } else {
                    val upgradesList = UpgradeType.entries
                    for (i in upgradesList.indices) {
                        if (shopUpgradeActionRects[i].contains(wx, wy)) {
                            onPurchaseUpgrade(upgradesList[i])
                            return
                        }
                    }
                }
            }
            ActiveSheet.COLLECTION -> {
                if (closeSheetBtnRect.contains(wx, wy)) {
                    onUiClick()
                    activeSheet = ActiveSheet.NONE
                }
            }
            ActiveSheet.MILESTONES -> {
                if (closeSheetBtnRect.contains(wx, wy)) {
                    onUiClick()
                    activeSheet = ActiveSheet.NONE
                    return
                }
                val list = MilestoneCatalog.all
                for (i in list.indices) {
                    if (milestoneActionRects[i].contains(wx, wy)) {
                        onClaimMilestone(list[i].id)
                        return
                    }
                }
            }
            ActiveSheet.SETTINGS -> {
                if (soundRowRect.contains(wx, wy)) {
                    onUiClick()
                    settings = settings.copy(soundEnabled = !settings.soundEnabled)
                    onUpdateSettings(settings)
                } else if (musicRowRect.contains(wx, wy)) {
                    onUiClick()
                    settings = settings.copy(musicEnabled = !settings.musicEnabled)
                    onUpdateSettings(settings)
                } else if (hapticsRowRect.contains(wx, wy)) {
                    onUiClick()
                    settings = settings.copy(hapticsEnabled = !settings.hapticsEnabled)
                    onUpdateSettings(settings)
                } else if (reducedMotionRowRect.contains(wx, wy)) {
                    onUiClick()
                    settings = settings.copy(reducedMotion = !settings.reducedMotion)
                    onUpdateSettings(settings)
                } else if (resetGardenRowRect.contains(wx, wy)) {
                    onUiClick()
                    activeSheet = ActiveSheet.CONFIRM_RESET
                } else if (aboutRowRect.contains(wx, wy)) {
                    onUiClick()
                    activeSheet = ActiveSheet.ABOUT
                } else if (closeSheetBtnRect.contains(wx, wy) || topCloseBtnRect.contains(wx, wy)) {
                    onUiClick()
                    activeSheet = ActiveSheet.NONE
                }
            }
            ActiveSheet.CONFIRM_RESET -> {
                if (primaryBtn.contains(wx, wy)) {
                    onUiClick()
                    activeSheet = ActiveSheet.SETTINGS
                } else if (secondaryBtn.contains(wx, wy)) {
                    onResetGarden()
                    seedPage = 0
                    shopSeedPage = 0
                    activeSheet = ActiveSheet.NONE
                }
            }
            ActiveSheet.ABOUT -> {
                if (privacyBtnRect.contains(wx, wy)) {
                    onUiClick()
                    onOpenPrivacyPolicy()
                } else if (rateBtnRect.contains(wx, wy)) {
                    onUiClick()
                    onRateApp()
                } else if (closeSheetBtnRect.contains(wx, wy) || topCloseBtnRect.contains(wx, wy)) {
                    onUiClick()
                    activeSheet = ActiveSheet.SETTINGS
                }
            }
            ActiveSheet.NONE -> Unit
        }
    }

    private fun measureButtonWithIconStartX(
        rect: HitRect,
        font: BitmapFont,
        layout: GlyphLayout,
        label: String,
        scale: Float,
        iconW: Float = ModalTypography.BUTTON_ICON_W,
        iconGap: Float = ModalTypography.BUTTON_ICON_GAP,
    ): Float {
        font.data.setScale(scale)
        layout.setText(font, label)
        val totalW = iconW + iconGap + layout.width
        return rect.centerX - totalW * 0.5f
    }

    private fun renderTopHud(
        shapes: ShapeRenderer,
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        sim: GardenSimulation,
    ) {
        val barY = GardenLayout.HUD_BAR_Y
        val barH = GardenLayout.HUD_BAR_H
        val unclaimed = sim.unclaimedMilestoneCount()
        val hudIconW = 16f
        val hudIconGap = 5f
        val shopStartX = measureButtonWithIconStartX(GardenLayout.hudShopRect, font, layout, "SHOP", 0.37f, hudIconW, hudIconGap)
        val bookLabel = "${sim.discoveredCount()}/8"
        val bookStartX = measureButtonWithIconStartX(GardenLayout.hudCollectionRect, font, layout, bookLabel, 0.38f, hudIconW, hudIconGap)
        val goalText = if (unclaimed > 0) "CLAIM $unclaimed" else "${sim.claimedMilestones.size}/6"
        val goalScale = if (unclaimed > 0) 0.34f else 0.38f
        val goalStartX = measureButtonWithIconStartX(GardenLayout.hudMilestonesRect, font, layout, goalText, goalScale, hudIconW, hudIconGap)

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.color = GameUiPalette.SURFACE_HUD
        shapes.rect(leftX, barY, fullW, barH)
        shapes.color = GameUiPalette.BORDER_SUBTLE
        shapes.rect(leftX, barY, fullW, 2f)

        GameUiPrimitives.drawButtonFilled(shapes, GardenLayout.hudCoinRect, GameUiPalette.SURFACE_ELEVATED, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, GardenLayout.hudShopRect, GameUiPalette.SURFACE_ELEVATED, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, GardenLayout.hudCollectionRect, GameUiPalette.SURFACE_ELEVATED, 12f)
        val goalBg = if (unclaimed > 0) mutedGold else GameUiPalette.SURFACE_ELEVATED
        if (unclaimed > 0) {
            val gRect = GardenLayout.hudMilestonesRect
            GameUiPrimitives.drawRoundedRectFilled(
                shapes, gRect.x - 1.5f, gRect.y - 1.5f, gRect.w + 3f, gRect.h + 3f, 13f, GameUiPalette.ACCENT_WARN,
            )
            GameUiPrimitives.drawButtonFilled(shapes, gRect, mutedGold, 12f)
        } else {
            GameUiPrimitives.drawButtonFilled(shapes, GardenLayout.hudMilestonesRect, GameUiPalette.SURFACE_ELEVATED, 12f)
        }
        GameUiPrimitives.drawButtonFilled(shapes, GardenLayout.hudSettingsRect, GameUiPalette.SURFACE_ELEVATED, 12f)

        // HUD icons (Shop bag, Collection book, Milestones trophy, Tier 1 icon-only Settings gear)
        GardenUiIcons.drawShopBagIcon(
            shapes, shopStartX + hudIconW * 0.5f, GardenLayout.hudShopRect.centerY,
            GameUiPalette.ACCENT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, scale = 0.84f,
        )
        GardenUiIcons.drawBookIcon(
            shapes, bookStartX + hudIconW * 0.5f, GardenLayout.hudCollectionRect.centerY,
            GameUiPalette.TEXT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, scale = 0.84f,
        )
        GardenUiIcons.drawTrophyIcon(
            shapes, goalStartX + hudIconW * 0.5f, GardenLayout.hudMilestonesRect.centerY,
            if (unclaimed > 0) GameUiPalette.ACCENT_WARN else GameUiPalette.TEXT_PRIMARY,
            goalBg, scale = 0.86f,
        )
        GardenUiIcons.drawSettingsGearIcon(
            shapes, GardenLayout.hudSettingsRect.centerX, GardenLayout.hudSettingsRect.centerY,
            GameUiPalette.TEXT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, scale = 1.0f,
        )
        shapes.end()

        batch.begin()
        val coinRect = GardenLayout.hudCoinRect
        val coinTex = sprites.coin
        val coinSize = 26f
        batch.draw(coinTex, coinRect.x + 10f, coinRect.centerY - coinSize * 0.5f, coinSize, coinSize)
        GameUiPrimitives.drawRightText(
            batch, font, layout,
            "${sim.state.coins}",
            coinRect.x + coinRect.w - 10f,
            coinRect.centerY,
            0.46f,
            GameUiPalette.ACCENT_WARN,
        )

        GameUiPrimitives.drawLeftText(
            batch, font, layout, "SHOP",
            shopStartX + hudIconW + hudIconGap, GardenLayout.hudShopRect.centerY,
            0.37f, GameUiPalette.ACCENT_PRIMARY,
        )
        GameUiPrimitives.drawLeftText(
            batch, font, layout, bookLabel,
            bookStartX + hudIconW + hudIconGap, GardenLayout.hudCollectionRect.centerY,
            0.38f, GameUiPalette.TEXT_PRIMARY,
        )
        GameUiPrimitives.drawLeftText(
            batch, font, layout, goalText,
            goalStartX + hudIconW + hudIconGap, GardenLayout.hudMilestonesRect.centerY,
            goalScale, if (unclaimed > 0) GameUiPalette.ACCENT_WARN else GameUiPalette.TEXT_PRIMARY,
        )
        batch.end()
    }

    private fun renderStatusBanner(
        shapes: ShapeRenderer,
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        sim: GardenSimulation,
        nowEpochMs: Long,
    ) {
        val r = GardenLayout.statusBannerRect
        val message = computeBannerMessage(sim, nowEpochMs)
        val accent = when {
            sim.isFreeRecoveryActive() -> GameUiPalette.ACCENT_PRIMARY
            sim.countReadyPlots(nowEpochMs) > 0 -> GameUiPalette.ACCENT_WARN
            sim.countWaterNeedPlots(nowEpochMs) > 0 -> GameUiPalette.ACCENT_SKY
            else -> GameUiPalette.BORDER_SUBTLE
        }

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawRoundedRectFilled(shapes, r.x - 1.5f, r.y - 1.5f, r.w + 3f, r.h + 3f, 13f, accent)
        GameUiPrimitives.drawRoundedRectFilled(shapes, r.x, r.y, r.w, r.h, 12f, GameUiPalette.SURFACE_HUD)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, message,
            r.centerX, r.centerY, 0.37f, GameUiPalette.TEXT_PRIMARY,
        )
        batch.end()
    }

    private fun computeBannerMessage(sim: GardenSimulation, nowEpochMs: Long): String {
        if (sim.feedbackBannerTimer > 0f && sim.feedbackBannerText.isNotBlank()) {
            return sim.feedbackBannerText
        }
        val readyCount = sim.countReadyPlots(nowEpochMs)
        if (readyCount == 1) return "1 plant ready! Tap or drag to harvest"
        if (readyCount > 1) return "$readyCount plants ready! Tap or drag to harvest"

        val waterCount = sim.countWaterNeedPlots(nowEpochMs)
        if (waterCount == 1) return "Tap or drag over planted seed to water"
        if (waterCount > 1) return "$waterCount seeds need water - tap or drag across"

        if (sim.isFreeRecoveryActive()) {
            return if (sim.state.selectedPlant == PlantCatalog.RECOVERY_PLANT) {
                "Free recovery active: tap any plot for a FREE Carrot!"
            } else {
                "Low coins! Select Carrot below for a FREE seed"
            }
        }

        val nextMs = sim.nextReadyRemainingMs(nowEpochMs)
        if (nextMs != null) {
            return "Growing calmly! Next harvest in ${GardenSimulation.formatRemaining(nextMs)}"
        }

        val selected = sim.state.selectedPlant
        val cost = sim.effectiveCost(selected)
        return if (sim.canAfford(selected)) {
            "Tap or drag across plots to sow ${GardenSimulation.displayName(selected)} ($cost)"
        } else {
            "Need $cost coins for ${GardenSimulation.displayName(selected)} - pick a cheaper seed"
        }
    }

    private fun renderQuickActions(
        shapes: ShapeRenderer,
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        sim: GardenSimulation,
        nowEpochMs: Long,
    ) {
        val waterCount = sim.countWaterNeedPlots(nowEpochMs)
        val readyCount = sim.countReadyPlots(nowEpochMs)
        val showWaterAll = sim.upgrades.waterAllUnlocked && waterCount > 0
        val showHarvestAll = sim.upgrades.harvestAllUnlocked && readyCount > 0
        if (!showWaterAll && !showHarvestAll) return

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        if (showWaterAll) {
            val r = GardenLayout.waterAllBtnRect
            GameUiPrimitives.drawRoundedRectFilled(
                shapes, r.x - 1.5f, r.y - 1.5f, r.w + 3f, r.h + 3f, 13f, GameUiPalette.ACCENT_SKY,
            )
            GameUiPrimitives.drawButtonFilled(shapes, r, waterBtnBg, 12f)
        }
        if (showHarvestAll) {
            val r = GardenLayout.harvestAllBtnRect
            GameUiPrimitives.drawRoundedRectFilled(
                shapes, r.x - 1.5f, r.y - 1.5f, r.w + 3f, r.h + 3f, 13f, GameUiPalette.ACCENT_PRIMARY,
            )
            GameUiPrimitives.drawButtonFilled(shapes, r, harvestBtnBg, 12f)
        }
        shapes.end()

        batch.begin()
        if (showWaterAll) {
            val r = GardenLayout.waterAllBtnRect
            val iconTex = sprites.goldCan
            val ih = 28f
            val iw = ih * (iconTex.width.toFloat() / iconTex.height.toFloat())
            batch.draw(iconTex, r.x + 14f, r.centerY - ih * 0.5f, iw, ih)
            GameUiPrimitives.drawCenteredText(
                batch, font, layout, "WATER ALL ($waterCount)",
                r.centerX + 12f, r.centerY, 0.39f, GameUiPalette.TEXT_PRIMARY,
            )
        }
        if (showHarvestAll) {
            val r = GardenLayout.harvestAllBtnRect
            val iconTex = sprites.coin
            val ih = 26f
            batch.draw(iconTex, r.x + 14f, r.centerY - ih * 0.5f, ih, ih)
            GameUiPrimitives.drawCenteredText(
                batch, font, layout, "HARVEST ALL ($readyCount)",
                r.centerX + 12f, r.centerY, 0.38f, GameUiPalette.ACCENT_WARN,
            )
        }
        batch.end()
    }

    private fun renderQuickSeedBar(
        shapes: ShapeRenderer,
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        sim: GardenSimulation,
    ) {
        val bar = GardenLayout.seedBarBounds
        val plants = PlantCatalog.plants
        val startIdx = seedPage * GardenLayout.SEEDS_PER_PAGE

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, bar.x - 1.5f, bar.y - 1.5f, bar.w + 3f, bar.h + 3f, 18f, GameUiPalette.BORDER_SUBTLE,
        )
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, bar.x, bar.y, bar.w, bar.h, 16f, GameUiPalette.SURFACE_HUD,
        )

        GameUiPrimitives.drawButtonFilled(shapes, GardenLayout.seedPrevPageRect, GameUiPalette.SURFACE_ELEVATED, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, GardenLayout.seedNextPageRect, GameUiPalette.SURFACE_ELEVATED, 12f)
        GardenUiIcons.drawChevronIcon(
            shapes, GardenLayout.seedPrevPageRect.centerX, GardenLayout.seedPrevPageRect.centerY,
            pointingRight = false, color = GameUiPalette.TEXT_PRIMARY, scale = 1.1f,
        )
        GardenUiIcons.drawChevronIcon(
            shapes, GardenLayout.seedNextPageRect.centerX, GardenLayout.seedNextPageRect.centerY,
            pointingRight = true, color = GameUiPalette.TEXT_PRIMARY, scale = 1.1f,
        )

        for (slot in 0 until GardenLayout.SEEDS_PER_PAGE) {
            val plantIdx = startIdx + slot
            if (plantIdx !in plants.indices) continue
            val cfg = plants[plantIdx]
            val r = GardenLayout.seedCardRects[slot]
            val selected = sim.state.selectedPlant == cfg.type
            val affordable = sim.canAfford(cfg.type)

            val borderColor = when {
                selected -> GameUiPalette.ACCENT_PRIMARY
                affordable -> GameUiPalette.BORDER_SUBTLE
                else -> scratchColor.set(0.16f, 0.20f, 0.30f, 0.8f)
            }
            val bgColor = when {
                selected -> mutedGreen
                affordable -> GameUiPalette.SURFACE_ELEVATED
                else -> scratchColor.set(0.08f, 0.11f, 0.20f, 0.85f)
            }
            GameUiPrimitives.drawRoundedRectFilled(shapes, r.x - 1.5f, r.y - 1.5f, r.w + 3f, r.h + 3f, 13f, borderColor)
            GameUiPrimitives.drawRoundedRectFilled(shapes, r.x, r.y, r.w, r.h, 12f, bgColor)
        }
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(
            batch, font, layout,
            "SEEDS (${seedPage + 1}/2)  -  ${GardenSimulation.displayName(sim.state.selectedPlant).uppercase()}",
            GardenLayout.WORLD_W * 0.5f,
            bar.y + bar.h - 14f,
            0.34f,
            GameUiPalette.TEXT_SECONDARY,
        )

        for (slot in 0 until GardenLayout.SEEDS_PER_PAGE) {
            val plantIdx = startIdx + slot
            if (plantIdx !in plants.indices) continue
            val cfg = plants[plantIdx]
            val r = GardenLayout.seedCardRects[slot]
            val affordable = sim.canAfford(cfg.type)
            val cost = sim.effectiveCost(cfg.type)

            val iconTex = sprites.readyIcon(cfg.type)
            val iconH = 48f
            val iconW = iconH * (iconTex.width.toFloat() / iconTex.height.toFloat())
            batch.setColor(if (affordable) Color.WHITE else scratchColor.set(0.65f, 0.65f, 0.70f, 0.7f))
            batch.draw(
                iconTex,
                r.centerX - iconW * 0.5f,
                r.y + 50f,
                iconW,
                iconH,
            )
            batch.setColor(Color.WHITE)

            GameUiPrimitives.drawCenteredText(
                batch, font, layout,
                GardenSimulation.shortName(cfg.type),
                r.centerX,
                r.y + 36f,
                0.34f,
                if (affordable) GameUiPalette.TEXT_PRIMARY else GameUiPalette.TEXT_SECONDARY,
            )

            val costText = if (cost == 0) "FREE" else "$cost"
            val costColor = when {
                cost == 0 -> GameUiPalette.ACCENT_SUCCESS
                affordable -> GameUiPalette.ACCENT_WARN
                else -> GameUiPalette.ACCENT_DANGER
            }
            GameUiPrimitives.drawCenteredText(
                batch, font, layout,
                costText,
                r.centerX,
                r.y + 16f,
                0.37f,
                costColor,
            )
        }
        batch.end()
    }

    private fun renderReadyModal(
        shapes: ShapeRenderer,
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        sim: GardenSimulation,
    ) {
        modalCard.set(ReadyModalLayout.card)
        primaryBtn.set(ReadyModalLayout.tendButton)
        secondaryBtn.set(ReadyModalLayout.settingsButton)
        val cardX = modalCard.x
        val cardY = modalCard.y
        val cardW = modalCard.w
        val cardH = modalCard.h
        val settingsStartX = measureButtonWithIconStartX(secondaryBtn, font, layout, "SETTINGS", 0.50f)

        GameUiPrimitives.drawModalBackdropAndCard(
            shapes, leftX, bottomY, fullW, fullH, modalCard, GameUiPalette.ACCENT_PRIMARY,
        )

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, cardX + 28f, cardY + 174f, cardW - 56f, 76f, 12f, GameUiPalette.SURFACE_ELEVATED,
        )
        GameUiPrimitives.drawButtonFilled(shapes, primaryBtn, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawButtonFilled(shapes, secondaryBtn, GameUiPalette.SURFACE_ELEVATED)
        GardenUiIcons.drawSettingsGearIcon(
            shapes,
            settingsStartX + ModalTypography.BUTTON_ICON_W * 0.5f,
            secondaryBtn.centerY,
            GameUiPalette.TEXT_PRIMARY,
            GameUiPalette.SURFACE_ELEVATED,
            scale = 0.92f,
        )
        shapes.end()

        batch.begin()
        val sunTex = sprites.readyIcon(PlantType.SUNFLOWER)
        val iconH = 54f
        val iconW = iconH * (sunTex.width.toFloat() / sunTex.height.toFloat())
        batch.draw(sunTex, modalCard.centerX - iconW * 0.5f, cardY + cardH - 72f, iconW, iconH)

        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "SIMPLE TINY GARDEN",
            modalCard.centerX, cardY + cardH - 94f, 0.72f, GameUiPalette.ACCENT_PRIMARY,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "Cozy 16-bit pocket gardening",
            modalCard.centerX, cardY + cardH - 126f, 0.42f, GameUiPalette.TEXT_SECONDARY,
        )

        GameUiPrimitives.drawLeftText(
            batch, font, layout, "COINS: ${sim.state.coins}",
            cardX + 44f, cardY + 224f, 0.43f, GameUiPalette.ACCENT_WARN,
        )
        GameUiPrimitives.drawRightText(
            batch, font, layout, "PLANTS: ${sim.discoveredCount()}/8  |  GOALS: ${sim.claimedMilestones.size}/6",
            cardX + cardW - 44f, cardY + 224f, 0.37f, GameUiPalette.ACCENT_PRIMARY,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "Sow, water, upgrade & discover Golden crops",
            modalCard.centerX, cardY + 194f, 0.35f, GameUiPalette.TEXT_SECONDARY,
        )

        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "TEND GARDEN",
            primaryBtn.centerX, primaryBtn.centerY, 0.58f, GameUiPalette.BG_CANVAS,
        )
        GameUiPrimitives.drawLeftText(
            batch, font, layout, "SETTINGS",
            settingsStartX + ModalTypography.BUTTON_ICON_W + ModalTypography.BUTTON_ICON_GAP,
            secondaryBtn.centerY, 0.50f, GameUiPalette.TEXT_PRIMARY,
        )
        batch.end()
    }

    private fun renderPausedModal(
        shapes: ShapeRenderer,
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
    ) {
        modalCard.set(PausedModalLayout.card)
        primaryBtn.set(PausedModalLayout.resumeButton)
        secondaryBtn.set(PausedModalLayout.settingsButton)
        tertiaryBtn.set(PausedModalLayout.aboutButton)
        val cardY = modalCard.y
        val cardH = modalCard.h
        val settingsStartX = measureButtonWithIconStartX(secondaryBtn, font, layout, "SETTINGS", 0.48f)
        val aboutStartX = measureButtonWithIconStartX(tertiaryBtn, font, layout, "ABOUT", 0.48f)

        GameUiPrimitives.drawModalBackdropAndCard(
            shapes, leftX, bottomY, fullW, fullH, modalCard, GameUiPalette.ACCENT_WARN,
        )

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, primaryBtn, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawButtonFilled(shapes, secondaryBtn, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, tertiaryBtn, GameUiPalette.SURFACE_ELEVATED)
        GardenUiIcons.drawSettingsGearIcon(
            shapes,
            settingsStartX + ModalTypography.BUTTON_ICON_W * 0.5f,
            secondaryBtn.centerY,
            GameUiPalette.TEXT_PRIMARY,
            GameUiPalette.SURFACE_ELEVATED,
            scale = 0.90f,
        )
        GardenUiIcons.drawInfoIcon(
            shapes,
            aboutStartX + ModalTypography.BUTTON_ICON_W * 0.5f,
            tertiaryBtn.centerY,
            GameUiPalette.TEXT_SECONDARY,
            GameUiPalette.SURFACE_ELEVATED,
            scale = 0.90f,
        )
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "PAUSED",
            modalCard.centerX, cardY + cardH - 44f, 0.76f, GameUiPalette.ACCENT_WARN,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "Plants keep growing in real time",
            modalCard.centerX, cardY + cardH - 76f, 0.39f, GameUiPalette.TEXT_SECONDARY,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "RESUME",
            primaryBtn.centerX, primaryBtn.centerY, 0.54f, GameUiPalette.BG_CANVAS,
        )
        GameUiPrimitives.drawLeftText(
            batch, font, layout, "SETTINGS",
            settingsStartX + ModalTypography.BUTTON_ICON_W + ModalTypography.BUTTON_ICON_GAP,
            secondaryBtn.centerY, 0.48f, GameUiPalette.TEXT_PRIMARY,
        )
        GameUiPrimitives.drawLeftText(
            batch, font, layout, "ABOUT",
            aboutStartX + ModalTypography.BUTTON_ICON_W + ModalTypography.BUTTON_ICON_GAP,
            tertiaryBtn.centerY, 0.48f, GameUiPalette.TEXT_SECONDARY,
        )
        batch.end()
    }

    private fun renderShopModal(
        shapes: ShapeRenderer,
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        sim: GardenSimulation,
    ) {
        val cardW = 480f
        val cardH = 640f
        val cardX = (GardenLayout.WORLD_W - cardW) * 0.5f
        val cardY = (GardenLayout.WORLD_H - cardH) * 0.5f
        modalCard.set(cardX, cardY, cardW, cardH)
        closeSheetBtnRect.set(cardX + 24f, cardY + 20f, cardW - 48f, 52f)

        val tabW = (cardW - 60f) * 0.5f
        val tabY = cardY + cardH - 104f
        shopTabSeedsRect.set(cardX + 24f, tabY, tabW, 48f)
        shopTabUpgradesRect.set(cardX + 36f + tabW, tabY, tabW, 48f)

        GameUiPrimitives.drawModalBackdropAndCard(
            shapes, leftX, bottomY, fullW, fullH, modalCard, GameUiPalette.ACCENT_PRIMARY,
        )

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(
            shapes, shopTabSeedsRect,
            if (shopTab == ShopTab.SEEDS) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.SURFACE_ELEVATED, 12f,
        )
        GameUiPrimitives.drawButtonFilled(
            shapes, shopTabUpgradesRect,
            if (shopTab == ShopTab.UPGRADES) GameUiPalette.ACCENT_WARN else GameUiPalette.SURFACE_ELEVATED, 12f,
        )

        if (shopTab == ShopTab.SEEDS) {
            val rowX = cardX + 20f
            val rowW = cardW - 40f
            val rowH = 82f
            val rowGap = 10f
            val firstRowTop = cardY + cardH - 118f
            val startIdx = shopSeedPage * 4
            for (slot in 0 until 4) {
                val cfg = PlantCatalog.plants[startIdx + slot]
                val rowY = firstRowTop - (slot + 1) * rowH - slot * rowGap
                val selected = sim.state.selectedPlant == cfg.type
                val affordable = sim.canAfford(cfg.type)

                GameUiPrimitives.drawRoundedRectFilled(
                    shapes, rowX, rowY, rowW, rowH, 12f,
                    if (selected) mutedGreen else GameUiPalette.SURFACE_ELEVATED,
                )
                val btnW = 114f
                val btnH = 48f
                val btnRect = shopSeedActionRects[slot].set(
                    rowX + rowW - btnW - 12f,
                    rowY + (rowH - btnH) * 0.5f,
                    btnW,
                    btnH,
                )
                val btnBg = when {
                    selected -> GameUiPalette.ACCENT_PRIMARY
                    affordable -> GameUiPalette.ACCENT_SKY
                    else -> GameUiPalette.BORDER_SUBTLE
                }
                GameUiPrimitives.drawButtonFilled(shapes, btnRect, btnBg, 10f)
            }
            shopPrevPageRect.set(cardX + 24f, cardY + 92f, 132f, 48f)
            shopNextPageRect.set(cardX + cardW - 24f - 132f, cardY + 92f, 132f, 48f)
            GameUiPrimitives.drawButtonFilled(shapes, shopPrevPageRect, GameUiPalette.SURFACE_ELEVATED, 10f)
            GameUiPrimitives.drawButtonFilled(shapes, shopNextPageRect, GameUiPalette.SURFACE_ELEVATED, 10f)
            GardenUiIcons.drawChevronIcon(
                shapes, shopPrevPageRect.x + 26f, shopPrevPageRect.centerY,
                pointingRight = false, color = GameUiPalette.TEXT_PRIMARY, scale = 0.85f,
            )
            GardenUiIcons.drawChevronIcon(
                shapes, shopNextPageRect.x + shopNextPageRect.w - 26f, shopNextPageRect.centerY,
                pointingRight = true, color = GameUiPalette.TEXT_PRIMARY, scale = 0.85f,
            )
        } else {
            val rowX = cardX + 20f
            val rowW = cardW - 40f
            val rowH = 98f
            val rowGap = 12f
            val firstRowTop = cardY + cardH - 118f
            val list = UpgradeType.entries
            for (i in list.indices) {
                val type = list[i]
                val rowY = firstRowTop - (i + 1) * rowH - i * rowGap
                val maxed = sim.upgrades.isMaxed(type)
                val nextCost = sim.upgrades.nextCost(type)
                val affordable = nextCost != null && sim.state.coins >= nextCost

                GameUiPrimitives.drawRoundedRectFilled(
                    shapes, rowX, rowY, rowW, rowH, 12f,
                    if (maxed) mutedGreen else GameUiPalette.SURFACE_ELEVATED,
                )
                val btnW = 116f
                val btnH = 48f
                val btnRect = shopUpgradeActionRects[i].set(
                    rowX + rowW - btnW - 12f,
                    rowY + (rowH - btnH) * 0.5f,
                    btnW,
                    btnH,
                )
                val btnBg = when {
                    maxed -> GameUiPalette.ACCENT_SUCCESS
                    affordable -> GameUiPalette.ACCENT_WARN
                    else -> GameUiPalette.BORDER_SUBTLE
                }
                GameUiPrimitives.drawButtonFilled(shapes, btnRect, btnBg, 10f)
            }
        }

        GameUiPrimitives.drawButtonFilled(shapes, closeSheetBtnRect, GameUiPalette.SURFACE_ELEVATED)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawLeftText(
            batch, font, layout, "GARDEN SHOP",
            cardX + 24f, cardY + cardH - 34f, 0.64f, GameUiPalette.ACCENT_PRIMARY,
        )
        GameUiPrimitives.drawRightText(
            batch, font, layout, "${sim.state.coins} COINS",
            cardX + cardW - 24f, cardY + cardH - 34f, 0.46f, GameUiPalette.ACCENT_WARN,
        )

        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "SEEDS (8)",
            shopTabSeedsRect.centerX, shopTabSeedsRect.centerY, 0.42f,
            if (shopTab == ShopTab.SEEDS) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "UPGRADES (4)",
            shopTabUpgradesRect.centerX, shopTabUpgradesRect.centerY, 0.42f,
            if (shopTab == ShopTab.UPGRADES) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY,
        )

        if (shopTab == ShopTab.SEEDS) {
            val rowX = cardX + 20f
            val rowH = 82f
            val rowGap = 10f
            val firstRowTop = cardY + cardH - 118f
            val startIdx = shopSeedPage * 4
            for (slot in 0 until 4) {
                val cfg = PlantCatalog.plants[startIdx + slot]
                val rowY = firstRowTop - (slot + 1) * rowH - slot * rowGap
                val selected = sim.state.selectedPlant == cfg.type
                val affordable = sim.canAfford(cfg.type)
                val cost = sim.effectiveCost(cfg.type)
                val reward = sim.effectiveReward(cfg.type)
                val durStr = GardenSimulation.formatDurationShort(sim.effectiveDurationMs(cfg.type))

                val iconTex = sprites.readyIcon(cfg.type)
                val iconH = 50f
                val iconW = iconH * (iconTex.width.toFloat() / iconTex.height.toFloat())
                batch.draw(iconTex, rowX + 12f, rowY + (rowH - iconH) * 0.5f, iconW, iconH)

                GameUiPrimitives.drawLeftText(
                    batch, font, layout,
                    GardenSimulation.displayName(cfg.type),
                    rowX + 74f,
                    rowY + rowH - 25f,
                    0.46f,
                    GameUiPalette.TEXT_PRIMARY,
                )

                val costStr = if (cost == 0) "FREE" else "$cost coins"
                GameUiPrimitives.drawLeftText(
                    batch, font, layout,
                    "$costStr  |  $durStr  |  +$reward",
                    rowX + 74f,
                    rowY + 24f,
                    0.35f,
                    if (cost == 0) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.TEXT_SECONDARY,
                )

                val btnRect = shopSeedActionRects[slot]
                val btnLabel = when {
                    selected -> "ACTIVE"
                    affordable -> "SELECT"
                    else -> "NEED $cost"
                }
                val btnTextColor = if (selected || affordable) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_SECONDARY
                GameUiPrimitives.drawCenteredText(
                    batch, font, layout, btnLabel,
                    btnRect.centerX, btnRect.centerY, 0.37f, btnTextColor,
                )
            }

            GameUiPrimitives.drawCenteredText(
                batch, font, layout, "PREV",
                shopPrevPageRect.centerX + 8f, shopPrevPageRect.centerY, 0.40f, GameUiPalette.TEXT_PRIMARY,
            )
            GameUiPrimitives.drawCenteredText(
                batch, font, layout, "PAGE ${shopSeedPage + 1} / 2",
                modalCard.centerX, shopPrevPageRect.centerY, 0.38f, GameUiPalette.TEXT_SECONDARY,
            )
            GameUiPrimitives.drawCenteredText(
                batch, font, layout, "NEXT",
                shopNextPageRect.centerX - 8f, shopNextPageRect.centerY, 0.40f, GameUiPalette.TEXT_PRIMARY,
            )
        } else {
            val rowX = cardX + 20f
            val rowH = 98f
            val rowGap = 12f
            val firstRowTop = cardY + cardH - 118f
            val list = UpgradeType.entries
            for (i in list.indices) {
                val type = list[i]
                val rowY = firstRowTop - (i + 1) * rowH - i * rowGap
                val maxed = sim.upgrades.isMaxed(type)
                val lvl = sim.upgrades.levelOf(type)
                val maxLvl = sim.upgrades.maxLevelOf(type)
                val nextCost = sim.upgrades.nextCost(type)
                val affordable = nextCost != null && sim.state.coins >= nextCost

                val iconTex = upgradeIcon(type)
                val iconH = 50f
                val iconW = iconH * (iconTex.width.toFloat() / iconTex.height.toFloat())
                batch.draw(iconTex, rowX + 12f, rowY + (rowH - iconH) * 0.5f, iconW, iconH)

                val lvlText = if (maxLvl == 1) {
                    if (maxed) "OWNED" else ""
                } else {
                    "Lv $lvl/$maxLvl"
                }
                val headerLine = if (lvlText.isNotEmpty()) {
                    "${GardenSimulation.upgradeName(type)}  ($lvlText)"
                } else {
                    GardenSimulation.upgradeName(type)
                }
                GameUiPrimitives.drawLeftText(
                    batch, font, layout, headerLine,
                    rowX + 74f, rowY + rowH - 28f, 0.39f, GameUiPalette.TEXT_PRIMARY,
                )
                GameUiPrimitives.drawLeftText(
                    batch, font, layout, upgradeSubtitle(type),
                    rowX + 74f, rowY + 34f, 0.32f, GameUiPalette.TEXT_SECONDARY,
                )

                val btnRect = shopUpgradeActionRects[i]
                val btnLabel = if (maxed) "MAXED" else "BUY $nextCost"
                val btnTextColor = if (maxed || affordable) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_SECONDARY
                GameUiPrimitives.drawCenteredText(
                    batch, font, layout, btnLabel,
                    btnRect.centerX, btnRect.centerY, 0.36f, btnTextColor,
                )
            }
        }

        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "CLOSE",
            closeSheetBtnRect.centerX, closeSheetBtnRect.centerY, 0.48f, GameUiPalette.TEXT_PRIMARY,
        )
        batch.end()
    }

    private fun renderCollectionModal(
        shapes: ShapeRenderer,
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        sim: GardenSimulation,
    ) {
        val cardW = 486f
        val cardH = 626f
        val cardX = (GardenLayout.WORLD_W - cardW) * 0.5f
        val cardY = (GardenLayout.WORLD_H - cardH) * 0.5f
        modalCard.set(cardX, cardY, cardW, cardH)
        closeSheetBtnRect.set(cardX + 24f, cardY + 20f, cardW - 48f, 52f)

        val colW = 216f
        val colGap = 14f
        val cellH = 104f
        val rowGap = 10f
        val gridLeft = cardX + (cardW - (colW * 2f + colGap)) * 0.5f
        val gridTop = cardY + cardH - 92f

        GameUiPrimitives.drawModalBackdropAndCard(
            shapes, leftX, bottomY, fullW, fullH, modalCard, GameUiPalette.ACCENT_WARN,
        )

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        val plants = PlantCatalog.plants
        for (i in plants.indices) {
            val row = i / 2
            val col = i % 2
            val cx = gridLeft + col * (colW + colGap)
            val cy = gridTop - (row + 1) * cellH - row * rowGap
            val stat = sim.stats[plants[i].type]
            val discovered = stat?.discovered == true
            GameUiPrimitives.drawRoundedRectFilled(
                shapes, cx, cy, colW, cellH, 12f,
                if (discovered) GameUiPalette.SURFACE_ELEVATED else scratchColor.set(0.08f, 0.11f, 0.19f, 0.92f),
            )
        }
        GameUiPrimitives.drawButtonFilled(shapes, closeSheetBtnRect, GameUiPalette.SURFACE_ELEVATED)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawLeftText(
            batch, font, layout, "PLANT COLLECTION",
            cardX + 24f, cardY + cardH - 34f, 0.60f, GameUiPalette.ACCENT_WARN,
        )
        GameUiPrimitives.drawRightText(
            batch, font, layout, "${sim.discoveredCount()} / 8",
            cardX + cardW - 24f, cardY + cardH - 34f, 0.52f, GameUiPalette.ACCENT_PRIMARY,
        )
        GameUiPrimitives.drawLeftText(
            batch, font, layout,
            "Total harvests: ${sim.totalHarvests()}   |   Golden: ${sim.totalGoldenHarvests()}",
            cardX + 24f, cardY + cardH - 66f, 0.36f, GameUiPalette.TEXT_SECONDARY,
        )

        for (i in plants.indices) {
            val cfg = plants[i]
            val row = i / 2
            val col = i % 2
            val cx = gridLeft + col * (colW + colGap)
            val cy = gridTop - (row + 1) * cellH - row * rowGap
            val stat = sim.stats[cfg.type]
            val discovered = stat?.discovered == true
            val harvests = stat?.harvestCount ?: 0
            val golden = stat?.goldenHarvestCount ?: 0

            val iconTex = sprites.readyIcon(cfg.type)
            val iconH = 52f
            val iconW = iconH * (iconTex.width.toFloat() / iconTex.height.toFloat())
            batch.setColor(if (discovered) Color.WHITE else dimWhite)
            batch.draw(iconTex, cx + 10f, cy + (cellH - iconH) * 0.5f, iconW, iconH)
            batch.setColor(Color.WHITE)

            GameUiPrimitives.drawLeftText(
                batch, font, layout,
                GardenSimulation.displayName(cfg.type),
                cx + 72f,
                cy + cellH - 24f,
                0.39f,
                if (discovered) GameUiPalette.TEXT_PRIMARY else GameUiPalette.TEXT_SECONDARY,
            )
            val countLine = if (discovered) "Harvested $harvests" else "Locked"
            GameUiPrimitives.drawLeftText(
                batch, font, layout,
                countLine,
                cx + 72f,
                cy + 48f,
                0.33f,
                if (discovered) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.TEXT_SECONDARY,
            )
            if (golden > 0) {
                GameUiPrimitives.drawLeftText(
                    batch, font, layout,
                    "GOLD x$golden",
                    cx + 72f,
                    cy + 22f,
                    0.32f,
                    GameUiPalette.ACCENT_WARN,
                )
            }
        }

        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "CLOSE",
            closeSheetBtnRect.centerX, closeSheetBtnRect.centerY, 0.48f, GameUiPalette.TEXT_PRIMARY,
        )
        batch.end()
    }

    private fun renderMilestonesModal(
        shapes: ShapeRenderer,
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        sim: GardenSimulation,
    ) {
        val cardW = 480f
        val cardH = 640f
        val cardX = (GardenLayout.WORLD_W - cardW) * 0.5f
        val cardY = (GardenLayout.WORLD_H - cardH) * 0.5f
        modalCard.set(cardX, cardY, cardW, cardH)
        closeSheetBtnRect.set(cardX + 24f, cardY + 20f, cardW - 48f, 52f)

        val rowX = cardX + 20f
        val rowW = cardW - 40f
        val rowH = 68f
        val rowGap = 10f
        val firstRowTop = cardY + cardH - 92f

        GameUiPrimitives.drawModalBackdropAndCard(
            shapes, leftX, bottomY, fullW, fullH, modalCard, GameUiPalette.ACCENT_WARN,
        )

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        val list = MilestoneCatalog.all
        for (i in list.indices) {
            val def = list[i]
            val rowY = firstRowTop - (i + 1) * rowH - i * rowGap
            val unlocked = sim.isMilestoneUnlocked(def.id)
            val claimed = sim.isMilestoneClaimed(def.id)

            GameUiPrimitives.drawRoundedRectFilled(
                shapes, rowX, rowY, rowW, rowH, 12f,
                when {
                    claimed -> mutedGreen
                    unlocked -> mutedGold
                    else -> GameUiPalette.SURFACE_ELEVATED
                },
            )
            val btnW = 120f
            val btnH = 48f
            val btnRect = milestoneActionRects[i].set(
                rowX + rowW - btnW - 10f,
                rowY + (rowH - btnH) * 0.5f,
                btnW,
                btnH,
            )
            val btnBg = when {
                claimed -> GameUiPalette.ACCENT_SUCCESS
                unlocked -> GameUiPalette.ACCENT_WARN
                else -> GameUiPalette.BORDER_SUBTLE
            }
            GameUiPrimitives.drawButtonFilled(shapes, btnRect, btnBg, 10f)
        }
        GameUiPrimitives.drawButtonFilled(shapes, closeSheetBtnRect, GameUiPalette.SURFACE_ELEVATED)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawLeftText(
            batch, font, layout, "GARDEN GOALS",
            cardX + 24f, cardY + cardH - 34f, 0.62f, GameUiPalette.ACCENT_WARN,
        )
        GameUiPrimitives.drawRightText(
            batch, font, layout, "${sim.claimedMilestones.size} / ${list.size}",
            cardX + cardW - 24f, cardY + cardH - 34f, 0.50f, GameUiPalette.ACCENT_PRIMARY,
        )
        GameUiPrimitives.drawLeftText(
            batch, font, layout, "Complete goals to earn bonus coins",
            cardX + 24f, cardY + cardH - 64f, 0.36f, GameUiPalette.TEXT_SECONDARY,
        )

        for (i in list.indices) {
            val def = list[i]
            val rowY = firstRowTop - (i + 1) * rowH - i * rowGap
            val unlocked = sim.isMilestoneUnlocked(def.id)
            val claimed = sim.isMilestoneClaimed(def.id)
            val progress = sim.milestoneProgress(def.id)

            GameUiPrimitives.drawLeftText(
                batch, font, layout, def.title,
                rowX + 14f, rowY + rowH - 22f, 0.42f, GameUiPalette.TEXT_PRIMARY,
            )
            GameUiPrimitives.drawLeftText(
                batch, font, layout, def.description,
                rowX + 14f, rowY + 20f, 0.33f, GameUiPalette.TEXT_SECONDARY,
            )

            val btnRect = milestoneActionRects[i]
            val btnLabel = when {
                claimed -> "DONE"
                unlocked -> "CLAIM +${def.rewardCoins}"
                else -> "$progress / ${def.target}"
            }
            val btnTextColor = if (claimed || unlocked) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_SECONDARY
            GameUiPrimitives.drawCenteredText(
                batch, font, layout, btnLabel,
                btnRect.centerX, btnRect.centerY, 0.34f, btnTextColor,
            )
        }

        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "CLOSE",
            closeSheetBtnRect.centerX, closeSheetBtnRect.centerY, 0.48f, GameUiPalette.TEXT_PRIMARY,
        )
        batch.end()
    }

    private fun renderSettingsModal(
        shapes: ShapeRenderer,
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
    ) {
        modalCard.set(SettingsModalLayout.card)
        topCloseBtnRect.set(SettingsModalLayout.closeButton)
        soundRowRect.set(SettingsModalLayout.soundRow)
        musicRowRect.set(SettingsModalLayout.musicRow)
        hapticsRowRect.set(SettingsModalLayout.hapticsRow)
        reducedMotionRowRect.set(SettingsModalLayout.reducedMotionRow)
        resetGardenRowRect.set(SettingsModalLayout.resetGardenRow)
        aboutRowRect.set(SettingsModalLayout.aboutRow)
        closeSheetBtnRect.set(SettingsModalLayout.doneButton)
        val textInset = SettingsModalLayout.ROW_TEXT_INSET
        val valueInset = SettingsModalLayout.ROW_VALUE_INSET

        GameUiPrimitives.drawModalBackdropAndCard(
            shapes, leftX, bottomY, fullW, fullH, modalCard, GameUiPalette.ACCENT_PRIMARY,
        )

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, topCloseBtnRect, GameUiPalette.SURFACE_ELEVATED, 10f)
        GardenUiIcons.drawCloseIcon(shapes, topCloseBtnRect.centerX, topCloseBtnRect.centerY, GameUiPalette.TEXT_PRIMARY, scale = 1.0f)

        GameUiPrimitives.drawButtonFilled(shapes, soundRowRect, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, musicRowRect, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, hapticsRowRect, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, reducedMotionRowRect, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, resetGardenRowRect, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, aboutRowRect, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, closeSheetBtnRect, GameUiPalette.ACCENT_PRIMARY)

        val iconX = soundRowRect.x + SettingsModalLayout.ROW_ICON_OFFSET
        GardenUiIcons.drawSpeakerIcon(
            shapes, iconX, soundRowRect.centerY,
            if (settings.soundEnabled) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.TEXT_SECONDARY,
            muted = !settings.soundEnabled, scale = 1.0f,
        )
        GardenUiIcons.drawMusicNoteIcon(
            shapes, iconX, musicRowRect.centerY,
            if (settings.musicEnabled) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.TEXT_SECONDARY,
            muted = !settings.musicEnabled, scale = 1.0f,
        )
        GardenUiIcons.drawHapticsIcon(
            shapes, iconX, hapticsRowRect.centerY,
            if (settings.hapticsEnabled) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.TEXT_SECONDARY,
            GameUiPalette.SURFACE_ELEVATED, muted = !settings.hapticsEnabled, scale = 1.0f,
        )
        GardenUiIcons.drawMotionIcon(
            shapes, iconX, reducedMotionRowRect.centerY,
            if (settings.reducedMotion) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.TEXT_SECONDARY,
            reduced = settings.reducedMotion, scale = 1.0f,
        )
        GardenUiIcons.drawInfoIcon(
            shapes, iconX, aboutRowRect.centerY,
            GameUiPalette.ACCENT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, scale = 0.96f,
        )
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "SETTINGS",
            modalCard.centerX, SettingsModalLayout.titleCenterY, ModalTypography.SETTINGS_TITLE,
            GameUiPalette.ACCENT_PRIMARY,
        )
        GameUiPrimitives.drawLeftText(
            batch, font, layout, "AUDIO & FEEDBACK",
            SettingsModalLayout.headerX, SettingsModalLayout.audioHeaderCenterY, ModalTypography.SECTION_HEADER,
            GameUiPalette.TEXT_SECONDARY,
        )
        drawToggleRow(batch, font, layout, soundRowRect, "Sound Effects", settings.soundEnabled)
        drawToggleRow(batch, font, layout, musicRowRect, "Cozy Music", settings.musicEnabled)
        drawToggleRow(batch, font, layout, hapticsRowRect, "Haptics", settings.hapticsEnabled)

        GameUiPrimitives.drawLeftText(
            batch, font, layout, "ACCESSIBILITY & DATA",
            SettingsModalLayout.headerX, SettingsModalLayout.accessibilityHeaderCenterY,
            ModalTypography.SECTION_HEADER, GameUiPalette.TEXT_SECONDARY,
        )
        drawToggleRow(batch, font, layout, reducedMotionRowRect, "Reduced Motion", settings.reducedMotion)

        GameUiPrimitives.drawLeftText(
            batch, font, layout, "Reset Garden",
            resetGardenRowRect.x + valueInset,
            ModalTypography.opticalCenterY(resetGardenRowRect.centerY, ModalTypography.ROW_LABEL),
            ModalTypography.ROW_LABEL,
            GameUiPalette.ACCENT_DANGER,
        )
        GameUiPrimitives.drawRightText(
            batch, font, layout, "CLEAR",
            resetGardenRowRect.x + resetGardenRowRect.w - valueInset,
            ModalTypography.opticalCenterY(resetGardenRowRect.centerY, ModalTypography.ROW_TRAILING),
            ModalTypography.ROW_TRAILING, GameUiPalette.ACCENT_DANGER,
        )

        GameUiPrimitives.drawLeftText(
            batch, font, layout, "About Simple Tiny Garden",
            aboutRowRect.x + textInset, ModalTypography.opticalCenterY(aboutRowRect.centerY, ModalTypography.ROW_LABEL),
            ModalTypography.ROW_LABEL, GameUiPalette.TEXT_PRIMARY,
        )
        GameUiPrimitives.drawRightText(
            batch, font, layout, "v${buildInfo.versionName}",
            aboutRowRect.x + aboutRowRect.w - valueInset,
            ModalTypography.opticalCenterY(aboutRowRect.centerY, ModalTypography.ROW_TRAILING),
            ModalTypography.ROW_TRAILING, GameUiPalette.TEXT_SECONDARY,
        )

        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "DONE",
            closeSheetBtnRect.centerX,
            ModalTypography.opticalCenterY(closeSheetBtnRect.centerY, ModalTypography.PRIMARY_BUTTON),
            ModalTypography.PRIMARY_BUTTON,
            GameUiPalette.BG_CANVAS,
        )
        batch.end()
    }

    private fun renderConfirmResetModal(
        shapes: ShapeRenderer,
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
    ) {
        val cardW = 416f
        val cardH = 264f
        val cardX = (GardenLayout.WORLD_W - cardW) * 0.5f
        val cardY = (GardenLayout.WORLD_H - cardH) * 0.5f
        modalCard.set(cardX, cardY, cardW, cardH)
        val halfW = (cardW - 60f) * 0.5f
        primaryBtn.set(cardX + 24f, cardY + 24f, halfW, 52f)
        secondaryBtn.set(cardX + 36f + halfW, cardY + 24f, halfW, 52f)

        GameUiPrimitives.drawModalBackdropAndCard(
            shapes, leftX, bottomY, fullW, fullH, modalCard, GameUiPalette.ACCENT_DANGER,
        )

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, primaryBtn, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, secondaryBtn, GameUiPalette.ACCENT_DANGER)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "RESET GARDEN?",
            modalCard.centerX, cardY + cardH - 46f, 0.62f, GameUiPalette.ACCENT_DANGER,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "Clears plots, coins, upgrades,",
            modalCard.centerX, cardY + 148f, 0.37f, GameUiPalette.TEXT_PRIMARY,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "goals, and your plant collection.",
            modalCard.centerX, cardY + 120f, 0.37f, GameUiPalette.TEXT_SECONDARY,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "CANCEL",
            primaryBtn.centerX, primaryBtn.centerY, 0.46f, GameUiPalette.TEXT_PRIMARY,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "RESET",
            secondaryBtn.centerX, secondaryBtn.centerY, 0.46f, GameUiPalette.BG_CANVAS,
        )
        batch.end()
    }

    private fun renderAboutModal(
        shapes: ShapeRenderer,
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
    ) {
        modalCard.set(AboutModalLayout.card)
        topCloseBtnRect.set(AboutModalLayout.closeButton)
        privacyBtnRect.set(AboutModalLayout.privacyButton)
        rateBtnRect.set(AboutModalLayout.rateButton)
        closeSheetBtnRect.set(AboutModalLayout.backButton)
        val trustPill = AboutModalLayout.trustPill
        val iconAndGap = ModalTypography.BUTTON_ICON_W + ModalTypography.BUTTON_ICON_GAP
        val privacyStartX = measureButtonWithIconStartX(privacyBtnRect, font, layout, "Privacy Policy", ModalTypography.ABOUT_LINK_BUTTON)
        val rateStartX = measureButtonWithIconStartX(rateBtnRect, font, layout, "Rate on Google Play", ModalTypography.ABOUT_LINK_BUTTON)
        val backStartX = measureButtonWithIconStartX(closeSheetBtnRect, font, layout, "BACK", ModalTypography.PRIMARY_BUTTON)

        GameUiPrimitives.drawModalBackdropAndCard(
            shapes, leftX, bottomY, fullW, fullH, modalCard, GameUiPalette.ACCENT_PRIMARY,
        )

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, topCloseBtnRect, GameUiPalette.SURFACE_ELEVATED, 10f)
        GardenUiIcons.drawCloseIcon(shapes, topCloseBtnRect.centerX, topCloseBtnRect.centerY, GameUiPalette.TEXT_PRIMARY, scale = 1.0f)

        GameUiPrimitives.drawRoundedRectFilled(
            shapes, trustPill.x, trustPill.y, trustPill.w, trustPill.h, trustPill.h * 0.5f,
            GameUiPalette.SURFACE_ELEVATED,
        )
        GameUiPrimitives.drawButtonFilled(shapes, privacyBtnRect, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, rateBtnRect, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, closeSheetBtnRect, GameUiPalette.ACCENT_PRIMARY)

        GardenUiIcons.drawShieldIcon(
            shapes,
            privacyStartX + ModalTypography.BUTTON_ICON_W * 0.5f,
            privacyBtnRect.centerY,
            GameUiPalette.TEXT_PRIMARY,
            GameUiPalette.SURFACE_ELEVATED,
            scale = 0.94f,
        )
        GardenUiIcons.drawStarIcon(
            shapes,
            rateStartX + ModalTypography.BUTTON_ICON_W * 0.5f,
            rateBtnRect.centerY,
            GameUiPalette.ACCENT_WARN,
            scale = 0.94f,
        )
        GardenUiIcons.drawBackArrowIcon(
            shapes,
            backStartX + ModalTypography.BUTTON_ICON_W * 0.5f,
            closeSheetBtnRect.centerY,
            GameUiPalette.BG_CANVAS,
            scale = 0.96f,
        )
        shapes.end()

        batch.begin()
        val logoTex: Texture = sprites.happyPuppyLogo
        val logoH = AboutModalLayout.LOGO_H
        val logoW = logoH * (logoTex.width.toFloat() / logoTex.height.toFloat())
        batch.draw(logoTex, modalCard.centerX - logoW * 0.5f, AboutModalLayout.logoBottomY, logoW, logoH)

        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "SIMPLE TINY GARDEN",
            modalCard.centerX, AboutModalLayout.appNameCenterY, ModalTypography.ABOUT_APP_NAME,
            GameUiPalette.ACCENT_PRIMARY,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "v${buildInfo.versionName} (${buildInfo.versionCode})  |  Happy Puppy Apps",
            modalCard.centerX, AboutModalLayout.versionCenterY, ModalTypography.ABOUT_VERSION,
            GameUiPalette.TEXT_SECONDARY,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "Calm 16-bit pocket garden",
            modalCard.centerX, AboutModalLayout.taglineCenterY, ModalTypography.ABOUT_TAGLINE,
            GameUiPalette.TEXT_PRIMARY,
        )
        val trustText = "Offline - Ad-free - No data collected"
        val baseTrustScale = ModalTypography.ABOUT_TRUST
        font.data.setScale(baseTrustScale)
        layout.setText(font, trustText)
        val maxTrustW = trustPill.w - AboutModalLayout.TRUST_TEXT_INSET * 2f
        val trustScale = if (layout.width > maxTrustW && layout.width > 0f) {
            baseTrustScale * (maxTrustW / layout.width)
        } else {
            baseTrustScale
        }
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, trustText,
            trustPill.centerX, ModalTypography.opticalCenterY(trustPill.centerY, trustScale), trustScale,
            GameUiPalette.ACCENT_SUCCESS,
        )
        GameUiPrimitives.drawLeftText(
            batch, font, layout, "Privacy Policy",
            privacyStartX + iconAndGap,
            ModalTypography.opticalCenterY(privacyBtnRect.centerY, ModalTypography.ABOUT_LINK_BUTTON),
            ModalTypography.ABOUT_LINK_BUTTON,
            GameUiPalette.TEXT_PRIMARY,
        )
        GameUiPrimitives.drawLeftText(
            batch, font, layout, "Rate on Google Play",
            rateStartX + iconAndGap,
            ModalTypography.opticalCenterY(rateBtnRect.centerY, ModalTypography.ABOUT_LINK_BUTTON),
            ModalTypography.ABOUT_LINK_BUTTON,
            GameUiPalette.ACCENT_WARN,
        )
        GameUiPrimitives.drawLeftText(
            batch, font, layout, "BACK",
            backStartX + iconAndGap,
            ModalTypography.opticalCenterY(closeSheetBtnRect.centerY, ModalTypography.PRIMARY_BUTTON),
            ModalTypography.PRIMARY_BUTTON,
            GameUiPalette.BG_CANVAS,
        )
        batch.end()
    }

    private fun upgradeIcon(type: UpgradeType): Texture = when (type) {
        UpgradeType.WATER_ALL_CAN -> sprites.goldCan
        UpgradeType.HARVEST_BASKET -> sprites.coin
        UpgradeType.RICH_COMPOST -> sprites.compost
        UpgradeType.GOLDEN_CLOVER -> sprites.readyIcon(PlantType.SUNFLOWER)
    }

    private fun upgradeSubtitle(type: UpgradeType): String = when (type) {
        UpgradeType.WATER_ALL_CAN -> "Unlocks WATER ALL button"
        UpgradeType.HARVEST_BASKET -> "HARVEST ALL + 10% coins"
        UpgradeType.RICH_COMPOST -> "15% faster growth per level"
        UpgradeType.GOLDEN_CLOVER -> "+10% 2x Golden crop chance"
    }

    private fun drawToggleRow(
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        rect: HitRect,
        label: String,
        enabled: Boolean,
    ) {
        GameUiPrimitives.drawLeftText(
            batch, font, layout, label,
            rect.x + SettingsModalLayout.ROW_TEXT_INSET,
            ModalTypography.opticalCenterY(rect.centerY, ModalTypography.ROW_LABEL), ModalTypography.ROW_LABEL,
            GameUiPalette.TEXT_PRIMARY,
        )
        GameUiPrimitives.drawRightText(
            batch, font, layout, if (enabled) "ON" else "OFF",
            rect.x + rect.w - SettingsModalLayout.ROW_VALUE_INSET,
            ModalTypography.opticalCenterY(rect.centerY, ModalTypography.ROW_VALUE), ModalTypography.ROW_VALUE,
            if (enabled) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.TEXT_SECONDARY,
        )
    }
}
