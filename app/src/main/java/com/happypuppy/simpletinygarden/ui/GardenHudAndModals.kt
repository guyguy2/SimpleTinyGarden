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
import com.happypuppy.simpletinygarden.render.CollectionModalLayout
import com.happypuppy.simpletinygarden.render.ConfirmResetModalLayout
import com.happypuppy.simpletinygarden.render.GardenChromeLayout
import com.happypuppy.simpletinygarden.render.GardenLayout
import com.happypuppy.simpletinygarden.render.GardenSprites
import com.happypuppy.simpletinygarden.render.HitRect
import com.happypuppy.simpletinygarden.render.MilestonesModalLayout
import com.happypuppy.simpletinygarden.render.ModalTypography
import com.happypuppy.simpletinygarden.render.PausedModalLayout
import com.happypuppy.simpletinygarden.render.ReadyModalLayout
import com.happypuppy.simpletinygarden.render.SafeAreaInsets
import com.happypuppy.simpletinygarden.render.SettingsModalLayout
import com.happypuppy.simpletinygarden.render.ShopModalLayout
import com.happypuppy.simpletinygarden.sim.GamePhase
import com.happypuppy.simpletinygarden.sim.GardenFrameSnapshot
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
    var systemReducedMotion: Boolean = buildInfo.systemReducedMotion

    var chromeLayout: GardenChromeLayout = GardenLayout.defaultChrome
        private set
    private var lastSafeInsets: SafeAreaInsets = SafeAreaInsets()

    private var leftX = 0f
    private var bottomY = 0f
    private var fullW = GardenLayout.WORLD_W
    private var fullH = GardenLayout.WORLD_H

    private val scratchColor = Color()
    private val scratchAccent = Color()
    private val scratchGold = Color()
    private val scratchTextPrimary = Color()
    private val scratchTextSecondary = Color()
    private val dimWhite = Color(1f, 1f, 1f, 0.28f)
    private val unaffordableIconTint = Color(0.65f, 0.65f, 0.70f, 0.7f)

    private val scratchSeedLabels = Array(GardenLayout.SEEDS_PER_PAGE) { "" }
    private val scratchSeedStartX = FloatArray(GardenLayout.SEEDS_PER_PAGE)
    private val scratchUpgradeLabels = Array(UpgradeType.entries.size) { "" }
    private val scratchUpgradeStartX = FloatArray(UpgradeType.entries.size)
    private val scratchMilestoneLabels = Array(MilestoneCatalog.all.size) { "" }
    private val scratchMilestoneStartX = FloatArray(MilestoneCatalog.all.size)

    // Steady-state HUD string caches (eliminate per-frame String allocations in render())
    private var cachedCoins = Int.MIN_VALUE
    private var cachedCoinsText = ""
    private var cachedDiscovered = Int.MIN_VALUE
    private var cachedBookLabel = ""
    private var cachedUnclaimed = Int.MIN_VALUE
    private var cachedClaimed = Int.MIN_VALUE
    private var cachedGoalLabel = ""
    private var cachedWaterCount = Int.MIN_VALUE
    private var cachedWaterLabel = ""
    private var cachedHarvestCount = Int.MIN_VALUE
    private var cachedHarvestLabel = ""
    private var cachedSeedHeaderPage = -1
    private var cachedSeedHeaderPlant: PlantType? = null
    private var cachedSeedHeaderLabel = ""
    private val cachedSeedSlotCost = IntArray(GardenLayout.SEEDS_PER_PAGE) { Int.MIN_VALUE }
    private val cachedSeedSlotCostLabel = Array(GardenLayout.SEEDS_PER_PAGE) { "" }

    private var cachedBannerKind = -1
    private var cachedBannerNum = Long.MIN_VALUE
    private var cachedBannerPlant: PlantType? = null
    private var cachedBannerCost = Int.MIN_VALUE
    private var cachedBannerText = ""

    val hasModalOpen: Boolean
        get() = activeSheet != ActiveSheet.NONE

    fun updateViewportBounds(visibleLeftX: Float, visibleBottomY: Float, worldW: Float, worldH: Float) {
        leftX = visibleLeftX
        bottomY = visibleBottomY
        fullW = worldW
        fullH = worldH
    }

    fun updateSafeAreaInsets(insets: SafeAreaInsets) {
        if (insets == lastSafeInsets) return
        lastSafeInsets = insets
        chromeLayout = GardenLayout.computeSafeChrome(insets)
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
        snapshot: GardenFrameSnapshot,
    ) {
        renderTopHud(shapes, batch, font, layout, snapshot)
        renderStatusBanner(shapes, batch, font, layout, sim, snapshot)
        renderQuickActions(shapes, batch, font, layout, sim, snapshot)
        renderQuickSeedBar(shapes, batch, font, layout, sim, snapshot)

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
            handleModalTouch(wx, wy)
            return true
        }
        when (sim.phase) {
            GamePhase.READY -> {
                if (ReadyModalLayout.tendButton.contains(wx, wy)) {
                    onUiClick()
                    onStartGame()
                } else if (ReadyModalLayout.settingsButton.contains(wx, wy)) {
                    onUiClick()
                    activeSheet = ActiveSheet.SETTINGS
                }
                return true
            }
            GamePhase.PAUSED -> {
                if (PausedModalLayout.resumeButton.contains(wx, wy)) {
                    onUiClick()
                    onResumeGame()
                } else if (PausedModalLayout.settingsButton.contains(wx, wy)) {
                    onUiClick()
                    activeSheet = ActiveSheet.SETTINGS
                } else if (PausedModalLayout.aboutButton.contains(wx, wy)) {
                    onUiClick()
                    activeSheet = ActiveSheet.ABOUT
                }
                return true
            }
            GamePhase.PLAYING -> {
                val chrome = chromeLayout
                if (chrome.hudShopRect.contains(wx, wy)) {
                    onUiClick()
                    activeSheet = ActiveSheet.SHOP
                    return true
                }
                if (chrome.hudCollectionRect.contains(wx, wy)) {
                    onUiClick()
                    activeSheet = ActiveSheet.COLLECTION
                    return true
                }
                if (chrome.hudMilestonesRect.contains(wx, wy)) {
                    onUiClick()
                    activeSheet = ActiveSheet.MILESTONES
                    return true
                }
                if (chrome.hudSettingsRect.contains(wx, wy)) {
                    onUiClick()
                    activeSheet = ActiveSheet.SETTINGS
                    return true
                }
                if (sim.upgrades.waterAllUnlocked &&
                    sim.countWaterNeedPlots() > 0 &&
                    chrome.waterAllBtnRect.contains(wx, wy)
                ) {
                    onWaterAll()
                    return true
                }
                if (sim.upgrades.harvestAllUnlocked &&
                    sim.countReadyPlots() > 0 &&
                    chrome.harvestAllBtnRect.contains(wx, wy)
                ) {
                    onHarvestAll()
                    return true
                }
                if (chrome.seedPrevPageRect.contains(wx, wy)) {
                    onUiClick()
                    seedPage = if (seedPage == 0) 1 else 0
                    return true
                }
                if (chrome.seedNextPageRect.contains(wx, wy)) {
                    onUiClick()
                    seedPage = if (seedPage == 1) 0 else 1
                    return true
                }
                val startIdx = seedPage * GardenLayout.SEEDS_PER_PAGE
                for (slot in 0 until GardenLayout.SEEDS_PER_PAGE) {
                    val plantIdx = startIdx + slot
                    if (plantIdx in PlantCatalog.plants.indices &&
                        chrome.seedCardRects[slot].contains(wx, wy)
                    ) {
                        onSelectSeed(PlantCatalog.plants[plantIdx].type)
                        return true
                    }
                }
                return false
            }
        }
    }

    private fun handleModalTouch(wx: Float, wy: Float) {
        when (activeSheet) {
            ActiveSheet.SHOP -> {
                if (ShopModalLayout.closeButton.contains(wx, wy)) {
                    onUiClick()
                    activeSheet = ActiveSheet.NONE
                    return
                }
                if (ShopModalLayout.tabSeeds.contains(wx, wy)) {
                    onUiClick()
                    shopTab = ShopTab.SEEDS
                    return
                }
                if (ShopModalLayout.tabUpgrades.contains(wx, wy)) {
                    onUiClick()
                    shopTab = ShopTab.UPGRADES
                    return
                }
                if (shopTab == ShopTab.SEEDS) {
                    if (ShopModalLayout.prevPageButton.contains(wx, wy)) {
                        onUiClick()
                        shopSeedPage = if (shopSeedPage == 0) 1 else 0
                        return
                    }
                    if (ShopModalLayout.nextPageButton.contains(wx, wy)) {
                        onUiClick()
                        shopSeedPage = if (shopSeedPage == 1) 0 else 1
                        return
                    }
                    val startIdx = shopSeedPage * 4
                    for (slot in 0 until 4) {
                        val plantIdx = startIdx + slot
                        if (plantIdx in PlantCatalog.plants.indices &&
                            ShopModalLayout.seedActionButtons[slot].contains(wx, wy)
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
                        if (ShopModalLayout.upgradeActionButtons[i].contains(wx, wy)) {
                            onPurchaseUpgrade(upgradesList[i])
                            return
                        }
                    }
                }
            }
            ActiveSheet.COLLECTION -> {
                if (CollectionModalLayout.closeButton.contains(wx, wy)) {
                    onUiClick()
                    activeSheet = ActiveSheet.NONE
                }
            }
            ActiveSheet.MILESTONES -> {
                if (MilestonesModalLayout.closeButton.contains(wx, wy)) {
                    onUiClick()
                    activeSheet = ActiveSheet.NONE
                    return
                }
                val list = MilestoneCatalog.all
                for (i in list.indices) {
                    if (MilestonesModalLayout.actionButtons[i].contains(wx, wy)) {
                        onClaimMilestone(list[i].id)
                        return
                    }
                }
            }
            ActiveSheet.SETTINGS -> {
                if (SettingsModalLayout.soundRow.contains(wx, wy)) {
                    onUiClick()
                    settings = settings.copy(soundEnabled = !settings.soundEnabled)
                    onUpdateSettings(settings)
                } else if (SettingsModalLayout.musicRow.contains(wx, wy)) {
                    onUiClick()
                    settings = settings.copy(musicEnabled = !settings.musicEnabled)
                    onUpdateSettings(settings)
                } else if (SettingsModalLayout.hapticsRow.contains(wx, wy)) {
                    onUiClick()
                    settings = settings.copy(hapticsEnabled = !settings.hapticsEnabled)
                    onUpdateSettings(settings)
                } else if (SettingsModalLayout.reducedMotionRow.contains(wx, wy)) {
                    if (!systemReducedMotion) {
                        onUiClick()
                        val nextReduced = ReducedMotionPolicy.nextUserPrefOnTap(
                            userPref = settings.reducedMotion,
                            systemLocked = systemReducedMotion,
                        )
                        settings = settings.copy(reducedMotion = nextReduced)
                        onUpdateSettings(settings)
                    }
                } else if (SettingsModalLayout.resetGardenRow.contains(wx, wy)) {
                    onUiClick()
                    activeSheet = ActiveSheet.CONFIRM_RESET
                } else if (SettingsModalLayout.aboutRow.contains(wx, wy)) {
                    onUiClick()
                    activeSheet = ActiveSheet.ABOUT
                } else if (SettingsModalLayout.doneButton.contains(wx, wy) ||
                    SettingsModalLayout.closeButton.contains(wx, wy)
                ) {
                    onUiClick()
                    activeSheet = ActiveSheet.NONE
                }
            }
            ActiveSheet.CONFIRM_RESET -> {
                if (ConfirmResetModalLayout.cancelButton.contains(wx, wy)) {
                    onUiClick()
                    activeSheet = ActiveSheet.SETTINGS
                } else if (ConfirmResetModalLayout.confirmButton.contains(wx, wy)) {
                    onResetGarden()
                    seedPage = 0
                    shopSeedPage = 0
                    activeSheet = ActiveSheet.NONE
                }
            }
            ActiveSheet.ABOUT -> {
                if (AboutModalLayout.privacyButton.contains(wx, wy)) {
                    onUiClick()
                    onOpenPrivacyPolicy()
                } else if (AboutModalLayout.rateButton.contains(wx, wy)) {
                    onUiClick()
                    onRateApp()
                } else if (AboutModalLayout.backButton.contains(wx, wy) ||
                    AboutModalLayout.closeButton.contains(wx, wy)
                ) {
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
        snapshot: GardenFrameSnapshot,
    ) {
        val chrome = chromeLayout
        val barY = chrome.hudBarY
        val barH = chrome.hudBarH
        val unclaimed = snapshot.unclaimedMilestonesCount
        val discovered = snapshot.discoveredCount
        val claimed = snapshot.claimedMilestonesCount
        val coins = snapshot.coins

        if (cachedCoins != coins) {
            cachedCoins = coins
            cachedCoinsText = coins.toString()
        }
        if (cachedDiscovered != discovered) {
            cachedDiscovered = discovered
            cachedBookLabel = "$discovered/8"
        }
        if (cachedUnclaimed != unclaimed || cachedClaimed != claimed) {
            cachedUnclaimed = unclaimed
            cachedClaimed = claimed
            cachedGoalLabel = if (unclaimed > 0) "CLAIM $unclaimed" else "$claimed/6"
        }

        val hudIconW = 16f
        val hudIconGap = 5f
        val shopStartX = measureButtonWithIconStartX(chrome.hudShopRect, font, layout, "SHOP", 0.37f, hudIconW, hudIconGap)
        val bookStartX = measureButtonWithIconStartX(chrome.hudCollectionRect, font, layout, cachedBookLabel, 0.38f, hudIconW, hudIconGap)
        val goalScale = if (unclaimed > 0) 0.34f else 0.38f
        val goalStartX = measureButtonWithIconStartX(chrome.hudMilestonesRect, font, layout, cachedGoalLabel, goalScale, hudIconW, hudIconGap)

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.color = GameUiPalette.SURFACE_HUD
        shapes.rect(leftX, barY, fullW, barH)
        shapes.color = GameUiPalette.BORDER_SUBTLE
        shapes.rect(leftX, barY, fullW, 2f)

        GameUiPrimitives.drawButtonFilled(shapes, chrome.hudCoinRect, GameUiPalette.SURFACE_ELEVATED, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, chrome.hudShopRect, GameUiPalette.SURFACE_ELEVATED, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, chrome.hudCollectionRect, GameUiPalette.SURFACE_ELEVATED, 12f)
        val goalBg = if (unclaimed > 0) GameUiPalette.MUTED_GOLD else GameUiPalette.SURFACE_ELEVATED
        if (unclaimed > 0) {
            val gRect = chrome.hudMilestonesRect
            GameUiPrimitives.drawRoundedRectFilled(
                shapes, gRect.x - 1.5f, gRect.y - 1.5f, gRect.w + 3f, gRect.h + 3f, 13f, GameUiPalette.ACCENT_WARN,
            )
            GameUiPrimitives.drawButtonFilled(shapes, gRect, GameUiPalette.MUTED_GOLD, 12f)
        } else {
            GameUiPrimitives.drawButtonFilled(shapes, chrome.hudMilestonesRect, GameUiPalette.SURFACE_ELEVATED, 12f)
        }
        GameUiPrimitives.drawButtonFilled(shapes, chrome.hudSettingsRect, GameUiPalette.SURFACE_ELEVATED, 12f)

        // HUD icons (Shop bag, Collection book, Milestones trophy, Tier 1 icon-only Settings gear)
        GardenUiIcons.drawShopBagIcon(
            shapes, shopStartX + hudIconW * 0.5f, chrome.hudShopRect.centerY,
            GameUiPalette.ACCENT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, scale = 0.84f,
        )
        GardenUiIcons.drawBookIcon(
            shapes, bookStartX + hudIconW * 0.5f, chrome.hudCollectionRect.centerY,
            GameUiPalette.TEXT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, scale = 0.84f,
        )
        GardenUiIcons.drawTrophyIcon(
            shapes, goalStartX + hudIconW * 0.5f, chrome.hudMilestonesRect.centerY,
            if (unclaimed > 0) GameUiPalette.ACCENT_WARN else GameUiPalette.TEXT_PRIMARY,
            goalBg, scale = 0.86f,
        )
        GardenUiIcons.drawSettingsGearIcon(
            shapes, chrome.hudSettingsRect.centerX, chrome.hudSettingsRect.centerY,
            GameUiPalette.TEXT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, scale = 1.0f,
        )
        shapes.end()

        batch.begin()
        val coinRect = chrome.hudCoinRect
        val coinTex = sprites.coin
        val coinSize = 26f
        batch.draw(coinTex, coinRect.x + 8f, coinRect.centerY - coinSize * 0.5f, coinSize, coinSize)
        GameUiPrimitives.drawRightText(
            batch, font, layout,
            cachedCoinsText,
            coinRect.x + coinRect.w - 8f,
            coinRect.centerY,
            0.46f,
            GameUiPalette.ACCENT_WARN,
        )

        GameUiPrimitives.drawLeftText(
            batch, font, layout, "SHOP",
            shopStartX + hudIconW + hudIconGap, chrome.hudShopRect.centerY,
            0.37f, GameUiPalette.ACCENT_PRIMARY,
        )
        GameUiPrimitives.drawLeftText(
            batch, font, layout, cachedBookLabel,
            bookStartX + hudIconW + hudIconGap, chrome.hudCollectionRect.centerY,
            0.38f, GameUiPalette.TEXT_PRIMARY,
        )
        GameUiPrimitives.drawLeftText(
            batch, font, layout, cachedGoalLabel,
            goalStartX + hudIconW + hudIconGap, chrome.hudMilestonesRect.centerY,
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
        snapshot: GardenFrameSnapshot,
    ) {
        val r = chromeLayout.statusBannerRect
        val message = computeBannerMessage(sim, snapshot)
        val accent = when {
            snapshot.freeRecoveryActive -> GameUiPalette.ACCENT_PRIMARY
            snapshot.readyCount > 0 -> GameUiPalette.ACCENT_WARN
            snapshot.waterNeedCount > 0 -> GameUiPalette.ACCENT_SKY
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

    private fun computeBannerMessage(sim: GardenSimulation, snapshot: GardenFrameSnapshot): String {
        if (sim.feedbackBannerTimer > 0f && sim.feedbackBannerText.isNotEmpty()) {
            return sim.feedbackBannerText
        }
        val readyCount = snapshot.readyCount
        if (readyCount == 1) return "1 plant ready! Tap or drag to harvest"
        if (readyCount > 1) {
            if (cachedBannerKind != 1 || cachedBannerNum != readyCount.toLong()) {
                cachedBannerKind = 1
                cachedBannerNum = readyCount.toLong()
                cachedBannerText = "$readyCount plants ready! Tap or drag to harvest"
            }
            return cachedBannerText
        }

        val waterCount = snapshot.waterNeedCount
        if (waterCount == 1) return "Tap or drag over planted seed to water"
        if (waterCount > 1) {
            if (cachedBannerKind != 2 || cachedBannerNum != waterCount.toLong()) {
                cachedBannerKind = 2
                cachedBannerNum = waterCount.toLong()
                cachedBannerText = "$waterCount seeds need water - tap or drag across"
            }
            return cachedBannerText
        }

        if (snapshot.freeRecoveryActive) {
            return if (sim.state.selectedPlant == PlantCatalog.RECOVERY_PLANT) {
                "Free recovery active: tap any plot for a FREE Carrot!"
            } else {
                "Low coins! Select Carrot below for a FREE seed"
            }
        }

        if (snapshot.hasNextReady) {
            val sec = ((snapshot.nextReadyRemainingMs + 999L) / 1_000L).coerceAtLeast(0L)
            if (cachedBannerKind != 3 || cachedBannerNum != sec) {
                cachedBannerKind = 3
                cachedBannerNum = sec
                cachedBannerText = "Growing calmly! Next harvest in ${GardenSimulation.formatRemaining(snapshot.nextReadyRemainingMs)}"
            }
            return cachedBannerText
        }

        val selected = sim.state.selectedPlant
        val cost = snapshot.effectiveCost(selected)
        val affordable = snapshot.canAfford(selected)
        val kind = if (affordable) 4 else 5
        if (cachedBannerKind != kind || cachedBannerPlant != selected || cachedBannerCost != cost) {
            cachedBannerKind = kind
            cachedBannerPlant = selected
            cachedBannerCost = cost
            cachedBannerText = if (affordable) {
                "Tap or drag across plots to sow ${GardenSimulation.displayName(selected)} ($cost)"
            } else {
                "Need $cost coins for ${GardenSimulation.displayName(selected)} - pick a cheaper seed"
            }
        }
        return cachedBannerText
    }

    private fun renderQuickActions(
        shapes: ShapeRenderer,
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        sim: GardenSimulation,
        snapshot: GardenFrameSnapshot,
    ) {
        val waterCount = snapshot.waterNeedCount
        val readyCount = snapshot.readyCount
        val showWaterAll = sim.upgrades.waterAllUnlocked && waterCount > 0
        val showHarvestAll = sim.upgrades.harvestAllUnlocked && readyCount > 0
        if (!showWaterAll && !showHarvestAll) return

        val chrome = chromeLayout
        if (showWaterAll && cachedWaterCount != waterCount) {
            cachedWaterCount = waterCount
            cachedWaterLabel = "WATER ALL ($waterCount)"
        }
        if (showHarvestAll && cachedHarvestCount != readyCount) {
            cachedHarvestCount = readyCount
            cachedHarvestLabel = "HARVEST ALL ($readyCount)"
        }

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        if (showWaterAll) {
            val r = chrome.waterAllBtnRect
            GameUiPrimitives.drawRoundedRectFilled(
                shapes, r.x - 1.5f, r.y - 1.5f, r.w + 3f, r.h + 3f, 13f, GameUiPalette.ACCENT_SKY,
            )
            GameUiPrimitives.drawButtonFilled(shapes, r, GameUiPalette.WATER_BTN_BG, 12f)
        }
        if (showHarvestAll) {
            val r = chrome.harvestAllBtnRect
            GameUiPrimitives.drawRoundedRectFilled(
                shapes, r.x - 1.5f, r.y - 1.5f, r.w + 3f, r.h + 3f, 13f, GameUiPalette.ACCENT_PRIMARY,
            )
            GameUiPrimitives.drawButtonFilled(shapes, r, GameUiPalette.HARVEST_BTN_BG, 12f)
        }
        shapes.end()

        batch.begin()
        if (showWaterAll) {
            val r = chrome.waterAllBtnRect
            val iconTex = sprites.goldCan
            val ih = 28f
            val iw = ih * (iconTex.width.toFloat() / iconTex.height.toFloat())
            batch.draw(iconTex, r.x + 12f, r.centerY - ih * 0.5f, iw, ih)
            GameUiPrimitives.drawCenteredText(
                batch, font, layout, cachedWaterLabel,
                r.centerX + 12f, r.centerY, 0.37f, GameUiPalette.TEXT_PRIMARY,
            )
        }
        if (showHarvestAll) {
            val r = chrome.harvestAllBtnRect
            val iconTex = sprites.coin
            val ih = 26f
            batch.draw(iconTex, r.x + 12f, r.centerY - ih * 0.5f, ih, ih)
            GameUiPrimitives.drawCenteredText(
                batch, font, layout, cachedHarvestLabel,
                r.centerX + 12f, r.centerY, 0.36f, GameUiPalette.TEXT_PRIMARY,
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
        snapshot: GardenFrameSnapshot,
    ) {
        val chrome = chromeLayout
        val bar = chrome.seedBarBounds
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

        GameUiPrimitives.drawButtonFilled(shapes, chrome.seedPrevPageRect, GameUiPalette.SURFACE_ELEVATED, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, chrome.seedNextPageRect, GameUiPalette.SURFACE_ELEVATED, 12f)
        GardenUiIcons.drawChevronIcon(
            shapes, chrome.seedPrevPageRect.centerX, chrome.seedPrevPageRect.centerY,
            pointingRight = false, color = GameUiPalette.TEXT_PRIMARY, scale = 1.1f,
        )
        GardenUiIcons.drawChevronIcon(
            shapes, chrome.seedNextPageRect.centerX, chrome.seedNextPageRect.centerY,
            pointingRight = true, color = GameUiPalette.TEXT_PRIMARY, scale = 1.1f,
        )

        for (slot in 0 until GardenLayout.SEEDS_PER_PAGE) {
            val plantIdx = startIdx + slot
            if (plantIdx !in plants.indices) continue
            val cfg = plants[plantIdx]
            val r = chrome.seedCardRects[slot]
            val selected = sim.state.selectedPlant == cfg.type
            val affordable = snapshot.canAfford(cfg.type)

            val borderColor = if (selected) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.BORDER_SUBTLE
            val bgColor = when {
                selected -> GameUiPalette.MUTED_GREEN
                affordable -> GameUiPalette.SURFACE_ELEVATED
                else -> GameUiPalette.UNAFFORDABLE_CARD_BG
            }
            GameUiPrimitives.drawRoundedRectFilled(shapes, r.x - 1.5f, r.y - 1.5f, r.w + 3f, r.h + 3f, 13f, borderColor)
            GameUiPrimitives.drawRoundedRectFilled(shapes, r.x, r.y, r.w, r.h, 12f, bgColor)
        }
        shapes.end()

        if (cachedSeedHeaderPage != seedPage || cachedSeedHeaderPlant != sim.state.selectedPlant) {
            cachedSeedHeaderPage = seedPage
            cachedSeedHeaderPlant = sim.state.selectedPlant
            cachedSeedHeaderLabel =
                "SEEDS (${seedPage + 1}/2)  -  ${GardenSimulation.displayNameUpper(sim.state.selectedPlant)}"
        }

        batch.begin()
        GameUiPrimitives.drawCenteredText(
            batch, font, layout,
            cachedSeedHeaderLabel,
            bar.centerX,
            bar.y + bar.h - 14f,
            0.34f,
            GameUiPalette.TEXT_SECONDARY,
        )

        for (slot in 0 until GardenLayout.SEEDS_PER_PAGE) {
            val plantIdx = startIdx + slot
            if (plantIdx !in plants.indices) continue
            val cfg = plants[plantIdx]
            val r = chrome.seedCardRects[slot]
            val affordable = snapshot.canAfford(cfg.type)
            val cost = snapshot.effectiveCost(cfg.type)

            val iconTex = sprites.readyIcon(cfg.type)
            val iconH = 48f
            val iconW = iconH * (iconTex.width.toFloat() / iconTex.height.toFloat())
            batch.setColor(if (affordable) Color.WHITE else unaffordableIconTint)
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

            if (cachedSeedSlotCost[slot] != cost) {
                cachedSeedSlotCost[slot] = cost
                cachedSeedSlotCostLabel[slot] = if (cost == 0) "FREE" else cost.toString()
            }
            val costColor = when {
                cost == 0 -> GameUiPalette.ACCENT_SUCCESS
                affordable -> GameUiPalette.ACCENT_WARN
                else -> GameUiPalette.ACCENT_DANGER
            }
            GameUiPrimitives.drawCenteredText(
                batch, font, layout,
                cachedSeedSlotCostLabel[slot],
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
        val card = ReadyModalLayout.card
        val infoPanel = ReadyModalLayout.infoPanel
        val tendBtn = ReadyModalLayout.tendButton
        val settingsBtn = ReadyModalLayout.settingsButton
        val cardX = card.x
        val cardY = card.y
        val cardW = card.w
        val cardH = card.h
        val settingsStartX = measureButtonWithIconStartX(settingsBtn, font, layout, "SETTINGS", 0.50f)

        GameUiPrimitives.drawModalBackdropAndCard(
            shapes, leftX, bottomY, fullW, fullH, card, GameUiPalette.ACCENT_PRIMARY,
        )

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, infoPanel.x, infoPanel.y, infoPanel.w, infoPanel.h, 12f, GameUiPalette.SURFACE_ELEVATED,
        )
        GameUiPrimitives.drawButtonFilled(shapes, tendBtn, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawButtonFilled(shapes, settingsBtn, GameUiPalette.SURFACE_ELEVATED)
        GardenUiIcons.drawSettingsGearIcon(
            shapes,
            settingsStartX + ModalTypography.BUTTON_ICON_W * 0.5f,
            settingsBtn.centerY,
            GameUiPalette.TEXT_PRIMARY,
            GameUiPalette.SURFACE_ELEVATED,
            scale = 0.92f,
        )
        shapes.end()

        batch.begin()
        val sunTex = sprites.readyIcon(PlantType.SUNFLOWER)
        val iconH = 54f
        val iconW = iconH * (sunTex.width.toFloat() / sunTex.height.toFloat())
        batch.draw(sunTex, card.centerX - iconW * 0.5f, cardY + cardH - 72f, iconW, iconH)

        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "SIMPLE TINY GARDEN",
            card.centerX, cardY + cardH - 94f, 0.72f, GameUiPalette.ACCENT_PRIMARY,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "Cozy 16-bit pocket gardening",
            card.centerX, cardY + cardH - 126f, 0.42f, GameUiPalette.TEXT_SECONDARY,
        )

        GameUiPrimitives.drawLeftText(
            batch, font, layout, "COINS: ${sim.state.coins}",
            cardX + 44f, infoPanel.y + 50f, 0.43f, GameUiPalette.ACCENT_WARN,
        )
        GameUiPrimitives.drawRightText(
            batch, font, layout, "PLANTS: ${sim.discoveredCount()}/8  |  GOALS: ${sim.claimedMilestones.size}/6",
            cardX + cardW - 44f, infoPanel.y + 50f, 0.37f, GameUiPalette.ACCENT_PRIMARY,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "Sow, water, upgrade & discover Golden crops",
            card.centerX, infoPanel.y + 20f, 0.35f, GameUiPalette.TEXT_SECONDARY,
        )

        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "TEND GARDEN",
            tendBtn.centerX, tendBtn.centerY, 0.58f, GameUiPalette.BG_CANVAS,
        )
        GameUiPrimitives.drawLeftText(
            batch, font, layout, "SETTINGS",
            settingsStartX + ModalTypography.BUTTON_ICON_W + ModalTypography.BUTTON_ICON_GAP,
            settingsBtn.centerY, 0.50f, GameUiPalette.TEXT_PRIMARY,
        )
        batch.end()
    }

    private fun renderPausedModal(
        shapes: ShapeRenderer,
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
    ) {
        val card = PausedModalLayout.card
        val resumeBtn = PausedModalLayout.resumeButton
        val settingsBtn = PausedModalLayout.settingsButton
        val aboutBtn = PausedModalLayout.aboutButton
        val cardY = card.y
        val cardH = card.h
        val settingsStartX = measureButtonWithIconStartX(settingsBtn, font, layout, "SETTINGS", 0.48f)
        val aboutStartX = measureButtonWithIconStartX(aboutBtn, font, layout, "ABOUT", 0.48f)

        GameUiPrimitives.drawModalBackdropAndCard(
            shapes, leftX, bottomY, fullW, fullH, card, GameUiPalette.ACCENT_WARN,
        )

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, resumeBtn, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawButtonFilled(shapes, settingsBtn, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, aboutBtn, GameUiPalette.SURFACE_ELEVATED)
        GardenUiIcons.drawSettingsGearIcon(
            shapes,
            settingsStartX + ModalTypography.BUTTON_ICON_W * 0.5f,
            settingsBtn.centerY,
            GameUiPalette.TEXT_PRIMARY,
            GameUiPalette.SURFACE_ELEVATED,
            scale = 0.90f,
        )
        GardenUiIcons.drawInfoIcon(
            shapes,
            aboutStartX + ModalTypography.BUTTON_ICON_W * 0.5f,
            aboutBtn.centerY,
            GameUiPalette.TEXT_SECONDARY,
            GameUiPalette.SURFACE_ELEVATED,
            scale = 0.90f,
        )
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "PAUSED",
            card.centerX, cardY + cardH - 44f, 0.76f, GameUiPalette.ACCENT_WARN,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "Plants keep growing in real time",
            card.centerX, cardY + cardH - 76f, 0.39f, GameUiPalette.TEXT_SECONDARY,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "RESUME",
            resumeBtn.centerX, resumeBtn.centerY, 0.54f, GameUiPalette.BG_CANVAS,
        )
        GameUiPrimitives.drawLeftText(
            batch, font, layout, "SETTINGS",
            settingsStartX + ModalTypography.BUTTON_ICON_W + ModalTypography.BUTTON_ICON_GAP,
            settingsBtn.centerY, 0.48f, GameUiPalette.TEXT_PRIMARY,
        )
        GameUiPrimitives.drawLeftText(
            batch, font, layout, "ABOUT",
            aboutStartX + ModalTypography.BUTTON_ICON_W + ModalTypography.BUTTON_ICON_GAP,
            aboutBtn.centerY, 0.48f, GameUiPalette.TEXT_SECONDARY,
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
        val card = ShopModalLayout.card
        val closeBtn = ShopModalLayout.closeButton
        val tabSeeds = ShopModalLayout.tabSeeds
        val tabUpgrades = ShopModalLayout.tabUpgrades
        val coinsLabel = "${sim.state.coins} COINS"
        val coinIconW = 18f
        val coinIconGap = 7f
        val tabIconW = 18f
        val tabIconGap = 7f
        val actionIconW = 16f
        val actionIconGap = 6f
        val tabScale = 0.40f
        val actionScale = 0.36f
        val actionNumScale = 0.38f

        val coinsStartX = measureButtonWithIconStartX(
            card, font, layout, coinsLabel, 0.42f, coinIconW, coinIconGap,
        )
        val tabSeedsStartX = measureButtonWithIconStartX(
            tabSeeds, font, layout, "SEEDS (8)", tabScale, tabIconW, tabIconGap,
        )
        val tabUpgradesStartX = measureButtonWithIconStartX(
            tabUpgrades, font, layout, "UPGRADES (4)", tabScale, tabIconW, tabIconGap,
        )
        val seedsFg = if (shopTab == ShopTab.SEEDS) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY
        val upgradesFg = if (shopTab == ShopTab.UPGRADES) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY

        GameUiPrimitives.drawModalBackdropAndCard(
            shapes, leftX, bottomY, fullW, fullH, card, GameUiPalette.ACCENT_PRIMARY,
        )

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, closeBtn, GameUiPalette.SURFACE_ELEVATED, 10f)
        GardenUiIcons.drawCloseIcon(shapes, closeBtn.centerX, closeBtn.centerY, GameUiPalette.TEXT_PRIMARY, scale = 1.0f)

        GardenUiIcons.drawCoinIcon(
            shapes,
            coinsStartX + coinIconW * 0.5f,
            ShopModalLayout.subtitleCenterY,
            GameUiPalette.ACCENT_WARN,
            GameUiPalette.SURFACE_CARD,
            scale = 0.88f,
        )

        GameUiPrimitives.drawButtonFilled(
            shapes, tabSeeds,
            if (shopTab == ShopTab.SEEDS) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.SURFACE_ELEVATED, 12f,
        )
        GameUiPrimitives.drawButtonFilled(
            shapes, tabUpgrades,
            if (shopTab == ShopTab.UPGRADES) GameUiPalette.ACCENT_WARN else GameUiPalette.SURFACE_ELEVATED, 12f,
        )
        GardenUiIcons.drawSproutIcon(
            shapes, tabSeedsStartX + tabIconW * 0.5f, tabSeeds.centerY, seedsFg, scale = 0.88f,
        )
        GardenUiIcons.drawSparkleIcon(
            shapes, tabUpgradesStartX + tabIconW * 0.5f, tabUpgrades.centerY, upgradesFg, scale = 0.88f,
        )

        if (shopTab == ShopTab.SEEDS) {
            val startIdx = shopSeedPage * 4
            for (slot in 0 until 4) {
                val cfg = PlantCatalog.plants[startIdx + slot]
                val row = ShopModalLayout.seedRowRects[slot]
                val btnRect = ShopModalLayout.seedActionButtons[slot]
                val selected = sim.state.selectedPlant == cfg.type
                val affordable = sim.canAfford(cfg.type)
                val cost = sim.effectiveCost(cfg.type)

                GameUiPrimitives.drawRoundedRectFilled(
                    shapes, row.x, row.y, row.w, row.h, 12f,
                    if (selected) GameUiPalette.MUTED_GREEN else GameUiPalette.SURFACE_ELEVATED,
                )
                val btnBg = when {
                    selected -> GameUiPalette.ACCENT_PRIMARY
                    affordable -> GameUiPalette.ACCENT_SKY
                    else -> GameUiPalette.SURFACE_DISABLED
                }
                val btnFg = if (selected || affordable) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_SECONDARY
                val btnLabel = when {
                    selected -> "ACTIVE"
                    affordable -> "SELECT"
                    else -> cost.toString()
                }
                val labelScale = if (selected || affordable) actionScale else actionNumScale
                val startX = measureButtonWithIconStartX(btnRect, font, layout, btnLabel, labelScale, actionIconW, actionIconGap)
                scratchSeedLabels[slot] = btnLabel
                scratchSeedStartX[slot] = startX

                GameUiPrimitives.drawButtonFilled(shapes, btnRect, btnBg, 10f)
                val iconCx = startX + actionIconW * 0.5f
                when {
                    selected -> GardenUiIcons.drawCheckIcon(shapes, iconCx, btnRect.centerY, btnFg, scale = 0.82f)
                    affordable -> GardenUiIcons.drawSproutIcon(shapes, iconCx, btnRect.centerY, btnFg, scale = 0.78f)
                    else -> GardenUiIcons.drawPadlockIcon(shapes, iconCx, btnRect.centerY, btnFg, btnBg, scale = 0.78f)
                }
            }
            val prevBtn = ShopModalLayout.prevPageButton
            val nextBtn = ShopModalLayout.nextPageButton
            GameUiPrimitives.drawButtonFilled(shapes, prevBtn, GameUiPalette.SURFACE_ELEVATED, 12f)
            GameUiPrimitives.drawButtonFilled(shapes, nextBtn, GameUiPalette.SURFACE_ELEVATED, 12f)
            GardenUiIcons.drawChevronIcon(
                shapes, prevBtn.centerX, prevBtn.centerY,
                pointingRight = false, color = GameUiPalette.TEXT_PRIMARY, scale = 1.1f,
            )
            GardenUiIcons.drawChevronIcon(
                shapes, nextBtn.centerX, nextBtn.centerY,
                pointingRight = true, color = GameUiPalette.TEXT_PRIMARY, scale = 1.1f,
            )
        } else {
            val list = UpgradeType.entries
            for (i in list.indices) {
                val type = list[i]
                val row = ShopModalLayout.upgradeRowRects[i]
                val btnRect = ShopModalLayout.upgradeActionButtons[i]
                val maxed = sim.upgrades.isMaxed(type)
                val nextCost = sim.upgrades.nextCost(type)
                val affordable = nextCost != null && sim.state.coins >= nextCost

                GameUiPrimitives.drawRoundedRectFilled(
                    shapes, row.x, row.y, row.w, row.h, 12f,
                    if (maxed) GameUiPalette.MUTED_GREEN else GameUiPalette.SURFACE_ELEVATED,
                )
                val btnBg = when {
                    maxed -> GameUiPalette.ACCENT_SUCCESS
                    affordable -> GameUiPalette.ACCENT_WARN
                    else -> GameUiPalette.SURFACE_DISABLED
                }
                val btnFg = if (maxed || affordable) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_SECONDARY
                val btnLabel = if (maxed) "MAXED" else nextCost.toString()
                val labelScale = if (maxed) actionScale else actionNumScale
                val startX = measureButtonWithIconStartX(btnRect, font, layout, btnLabel, labelScale, actionIconW, actionIconGap)
                scratchUpgradeLabels[i] = btnLabel
                scratchUpgradeStartX[i] = startX

                GameUiPrimitives.drawButtonFilled(shapes, btnRect, btnBg, 10f)
                val iconCx = startX + actionIconW * 0.5f
                when {
                    maxed -> GardenUiIcons.drawCheckIcon(shapes, iconCx, btnRect.centerY, btnFg, scale = 0.82f)
                    affordable -> GardenUiIcons.drawCoinIcon(shapes, iconCx, btnRect.centerY, btnFg, btnBg, scale = 0.82f)
                    else -> GardenUiIcons.drawPadlockIcon(shapes, iconCx, btnRect.centerY, btnFg, btnBg, scale = 0.78f)
                }
            }
        }
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "GARDEN SHOP",
            card.centerX,
            ModalTypography.opticalCenterY(ShopModalLayout.titleCenterY, 0.66f),
            0.66f, GameUiPalette.ACCENT_PRIMARY,
        )
        GameUiPrimitives.drawLeftText(
            batch, font, layout, coinsLabel,
            coinsStartX + coinIconW + coinIconGap,
            ModalTypography.opticalCenterY(ShopModalLayout.subtitleCenterY, 0.42f),
            0.42f, GameUiPalette.ACCENT_WARN,
        )

        GameUiPrimitives.drawLeftText(
            batch, font, layout, "SEEDS (8)",
            tabSeedsStartX + tabIconW + tabIconGap,
            ModalTypography.opticalCenterY(tabSeeds.centerY, tabScale),
            tabScale, seedsFg,
        )
        GameUiPrimitives.drawLeftText(
            batch, font, layout, "UPGRADES (4)",
            tabUpgradesStartX + tabIconW + tabIconGap,
            ModalTypography.opticalCenterY(tabUpgrades.centerY, tabScale),
            tabScale, upgradesFg,
        )

        if (shopTab == ShopTab.SEEDS) {
            val startIdx = shopSeedPage * 4
            for (slot in 0 until 4) {
                val cfg = PlantCatalog.plants[startIdx + slot]
                val row = ShopModalLayout.seedRowRects[slot]
                val btnRect = ShopModalLayout.seedActionButtons[slot]
                val selected = sim.state.selectedPlant == cfg.type
                val affordable = sim.canAfford(cfg.type)
                val cost = sim.effectiveCost(cfg.type)
                val reward = sim.effectiveReward(cfg.type)
                val durStr = GardenSimulation.formatDurationShort(sim.effectiveDurationMs(cfg.type))

                val iconTex = sprites.readyIcon(cfg.type)
                val iconH = 50f
                val iconW = iconH * (iconTex.width.toFloat() / iconTex.height.toFloat())
                batch.draw(iconTex, row.x + 12f, row.y + (row.h - iconH) * 0.5f, iconW, iconH)

                GameUiPrimitives.drawLeftText(
                    batch, font, layout,
                    GardenSimulation.displayName(cfg.type),
                    row.x + 74f,
                    row.y + row.h - 27f,
                    0.46f,
                    GameUiPalette.TEXT_PRIMARY,
                )

                val costStr = if (cost == 0) "FREE" else "$cost coins"
                GameUiPrimitives.drawLeftText(
                    batch, font, layout,
                    "$costStr  |  $durStr  |  +$reward",
                    row.x + 74f,
                    row.y + 26f,
                    0.35f,
                    if (cost == 0) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.TEXT_SECONDARY,
                )

                val btnTextColor = if (selected || affordable) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_SECONDARY
                val labelScale = if (selected || affordable) actionScale else actionNumScale
                GameUiPrimitives.drawLeftText(
                    batch, font, layout,
                    scratchSeedLabels[slot],
                    scratchSeedStartX[slot] + actionIconW + actionIconGap,
                    ModalTypography.opticalCenterY(btnRect.centerY, labelScale),
                    labelScale, btnTextColor,
                )
            }

            val prevBtn = ShopModalLayout.prevPageButton
            GameUiPrimitives.drawCenteredText(
                batch, font, layout, "PAGE ${shopSeedPage + 1} / 2",
                card.centerX,
                ModalTypography.opticalCenterY(prevBtn.centerY, 0.38f),
                0.38f, GameUiPalette.TEXT_SECONDARY,
            )
        } else {
            val list = UpgradeType.entries
            for (i in list.indices) {
                val type = list[i]
                val row = ShopModalLayout.upgradeRowRects[i]
                val btnRect = ShopModalLayout.upgradeActionButtons[i]
                val maxed = sim.upgrades.isMaxed(type)
                val lvl = sim.upgrades.levelOf(type)
                val maxLvl = sim.upgrades.maxLevelOf(type)
                val nextCost = sim.upgrades.nextCost(type)
                val affordable = nextCost != null && sim.state.coins >= nextCost

                val iconTex = upgradeIcon(type)
                val iconH = 50f
                val iconW = iconH * (iconTex.width.toFloat() / iconTex.height.toFloat())
                batch.draw(iconTex, row.x + 12f, row.y + (row.h - iconH) * 0.5f, iconW, iconH)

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
                    row.x + 74f, row.y + row.h - 30f, 0.39f, GameUiPalette.TEXT_PRIMARY,
                )
                GameUiPrimitives.drawLeftText(
                    batch, font, layout, upgradeSubtitle(type),
                    row.x + 74f, row.y + 34f, 0.32f, GameUiPalette.TEXT_SECONDARY,
                )

                val btnTextColor = if (maxed || affordable) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_SECONDARY
                val labelScale = if (maxed) actionScale else actionNumScale
                GameUiPrimitives.drawLeftText(
                    batch, font, layout,
                    scratchUpgradeLabels[i],
                    scratchUpgradeStartX[i] + actionIconW + actionIconGap,
                    ModalTypography.opticalCenterY(btnRect.centerY, labelScale),
                    labelScale, btnTextColor,
                )
            }
        }
        batch.end()
    }

    private fun renderCollectionModal(
        shapes: ShapeRenderer,
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        sim: GardenSimulation,
    ) {
        val card = CollectionModalLayout.card
        val closeBtn = CollectionModalLayout.closeButton

        GameUiPrimitives.drawModalBackdropAndCard(
            shapes, leftX, bottomY, fullW, fullH, card, GameUiPalette.ACCENT_WARN,
        )

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, closeBtn, GameUiPalette.SURFACE_ELEVATED, 10f)
        GardenUiIcons.drawCloseIcon(shapes, closeBtn.centerX, closeBtn.centerY, GameUiPalette.TEXT_PRIMARY, scale = 1.0f)

        val plants = PlantCatalog.plants
        for (i in plants.indices) {
            val cell = CollectionModalLayout.cellRects[i]
            val stat = sim.stats[plants[i].type]
            val discovered = stat?.discovered == true
            GameUiPrimitives.drawRoundedRectFilled(
                shapes, cell.x, cell.y, cell.w, cell.h, 12f,
                if (discovered) GameUiPalette.SURFACE_ELEVATED else GameUiPalette.UNAFFORDABLE_CARD_BG,
            )
        }
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "PLANT COLLECTION",
            card.centerX,
            ModalTypography.opticalCenterY(CollectionModalLayout.titleCenterY, 0.60f),
            0.60f, GameUiPalette.ACCENT_WARN,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout,
            "${sim.discoveredCount()} / 8  |  Harvests: ${sim.totalHarvests()}  |  Golden: ${sim.totalGoldenHarvests()}",
            card.centerX,
            ModalTypography.opticalCenterY(CollectionModalLayout.subtitleCenterY, 0.34f),
            0.34f, GameUiPalette.TEXT_SECONDARY,
        )

        for (i in plants.indices) {
            val cfg = plants[i]
            val cell = CollectionModalLayout.cellRects[i]
            val stat = sim.stats[cfg.type]
            val discovered = stat?.discovered == true
            val harvests = stat?.harvestCount ?: 0
            val golden = stat?.goldenHarvestCount ?: 0

            val iconTex = sprites.readyIcon(cfg.type)
            val iconH = 52f
            val iconW = iconH * (iconTex.width.toFloat() / iconTex.height.toFloat())
            batch.setColor(if (discovered) Color.WHITE else dimWhite)
            batch.draw(iconTex, cell.x + 10f, cell.y + (cell.h - iconH) * 0.5f, iconW, iconH)
            batch.setColor(Color.WHITE)

            GameUiPrimitives.drawLeftText(
                batch, font, layout,
                GardenSimulation.displayName(cfg.type),
                cell.x + 72f,
                cell.y + cell.h - 24f,
                0.39f,
                if (discovered) GameUiPalette.TEXT_PRIMARY else GameUiPalette.TEXT_SECONDARY,
            )
            val countLine = if (discovered) "Harvested $harvests" else "Locked"
            GameUiPrimitives.drawLeftText(
                batch, font, layout,
                countLine,
                cell.x + 72f,
                cell.y + 48f,
                0.33f,
                if (discovered) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.TEXT_SECONDARY,
            )
            if (golden > 0) {
                GameUiPrimitives.drawLeftText(
                    batch, font, layout,
                    "GOLD x$golden",
                    cell.x + 72f,
                    cell.y + 22f,
                    0.32f,
                    GameUiPalette.ACCENT_WARN,
                )
            }
        }
        batch.end()
    }

    private fun renderMilestonesModal(
        shapes: ShapeRenderer,
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        sim: GardenSimulation,
    ) {
        val card = MilestonesModalLayout.card
        val closeBtn = MilestonesModalLayout.closeButton
        val list = MilestoneCatalog.all
        val actionIconW = 16f
        val actionIconGap = 6f
        val doneScale = 0.36f
        val claimScale = 0.38f

        GameUiPrimitives.drawModalBackdropAndCard(
            shapes, leftX, bottomY, fullW, fullH, card, GameUiPalette.ACCENT_WARN,
        )

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, closeBtn, GameUiPalette.SURFACE_ELEVATED, 10f)
        GardenUiIcons.drawCloseIcon(shapes, closeBtn.centerX, closeBtn.centerY, GameUiPalette.TEXT_PRIMARY, scale = 1.0f)

        for (i in list.indices) {
            val def = list[i]
            val row = MilestonesModalLayout.rowRects[i]
            val btnRect = MilestonesModalLayout.actionButtons[i]
            val unlocked = sim.isMilestoneUnlocked(def.id)
            val claimed = sim.isMilestoneClaimed(def.id)

            GameUiPrimitives.drawRoundedRectFilled(
                shapes, row.x, row.y, row.w, row.h, 12f,
                when {
                    claimed -> GameUiPalette.MUTED_GREEN
                    unlocked -> GameUiPalette.MUTED_GOLD
                    else -> GameUiPalette.SURFACE_ELEVATED
                },
            )
            val btnBg = when {
                claimed -> GameUiPalette.ACCENT_SUCCESS
                unlocked -> GameUiPalette.ACCENT_WARN
                else -> GameUiPalette.SURFACE_DISABLED
            }
            GameUiPrimitives.drawButtonFilled(shapes, btnRect, btnBg, 10f)
            if (claimed) {
                val startX = measureButtonWithIconStartX(btnRect, font, layout, "DONE", doneScale, actionIconW, actionIconGap)
                scratchMilestoneLabels[i] = "DONE"
                scratchMilestoneStartX[i] = startX
                GardenUiIcons.drawCheckIcon(
                    shapes, startX + actionIconW * 0.5f, btnRect.centerY, GameUiPalette.BG_CANVAS, scale = 0.82f,
                )
            } else if (unlocked) {
                val label = "+${def.rewardCoins}"
                val startX = measureButtonWithIconStartX(btnRect, font, layout, label, claimScale, actionIconW, actionIconGap)
                scratchMilestoneLabels[i] = label
                scratchMilestoneStartX[i] = startX
                GardenUiIcons.drawCoinIcon(
                    shapes, startX + actionIconW * 0.5f, btnRect.centerY, GameUiPalette.BG_CANVAS, btnBg, scale = 0.82f,
                )
            } else {
                scratchMilestoneLabels[i] = "${sim.milestoneProgress(def.id)} / ${def.target}"
                scratchMilestoneStartX[i] = 0f
            }
        }
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "GARDEN GOALS",
            card.centerX,
            ModalTypography.opticalCenterY(MilestonesModalLayout.titleCenterY, 0.66f),
            0.66f, GameUiPalette.ACCENT_WARN,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "${sim.claimedMilestones.size} / ${list.size}  |  Earn bonus coins",
            card.centerX,
            ModalTypography.opticalCenterY(MilestonesModalLayout.subtitleCenterY, 0.35f),
            0.35f, GameUiPalette.TEXT_SECONDARY,
        )

        for (i in list.indices) {
            val def = list[i]
            val row = MilestonesModalLayout.rowRects[i]
            val btnRect = MilestonesModalLayout.actionButtons[i]
            val unlocked = sim.isMilestoneUnlocked(def.id)
            val claimed = sim.isMilestoneClaimed(def.id)

            GameUiPrimitives.drawLeftText(
                batch, font, layout, def.title,
                row.x + 14f, row.y + row.h - 24f, 0.42f, GameUiPalette.TEXT_PRIMARY,
            )
            GameUiPrimitives.drawLeftText(
                batch, font, layout, def.description,
                row.x + 14f, row.y + 22f, 0.33f, GameUiPalette.TEXT_SECONDARY,
            )

            if (claimed) {
                GameUiPrimitives.drawLeftText(
                    batch, font, layout,
                    scratchMilestoneLabels[i],
                    scratchMilestoneStartX[i] + actionIconW + actionIconGap,
                    ModalTypography.opticalCenterY(btnRect.centerY, doneScale),
                    doneScale, GameUiPalette.BG_CANVAS,
                )
            } else if (unlocked) {
                GameUiPrimitives.drawLeftText(
                    batch, font, layout,
                    scratchMilestoneLabels[i],
                    scratchMilestoneStartX[i] + actionIconW + actionIconGap,
                    ModalTypography.opticalCenterY(btnRect.centerY, claimScale),
                    claimScale, GameUiPalette.BG_CANVAS,
                )
            } else {
                GameUiPrimitives.drawCenteredText(
                    batch, font, layout,
                    scratchMilestoneLabels[i],
                    btnRect.centerX,
                    ModalTypography.opticalCenterY(btnRect.centerY, 0.34f),
                    0.34f, GameUiPalette.TEXT_SECONDARY,
                )
            }
        }
        batch.end()
    }

    private fun renderSettingsModal(
        shapes: ShapeRenderer,
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
    ) {
        val card = SettingsModalLayout.card
        val topCloseBtn = SettingsModalLayout.closeButton
        val soundRow = SettingsModalLayout.soundRow
        val musicRow = SettingsModalLayout.musicRow
        val hapticsRow = SettingsModalLayout.hapticsRow
        val reducedMotionRow = SettingsModalLayout.reducedMotionRow
        val resetGardenRow = SettingsModalLayout.resetGardenRow
        val aboutRow = SettingsModalLayout.aboutRow
        val doneBtn = SettingsModalLayout.doneButton
        val textInset = SettingsModalLayout.ROW_TEXT_INSET
        val valueInset = SettingsModalLayout.ROW_VALUE_INSET
        val effectiveReduced = ReducedMotionPolicy.isEffective(settings.reducedMotion, systemReducedMotion)

        GameUiPrimitives.drawModalBackdropAndCard(
            shapes, leftX, bottomY, fullW, fullH, card, GameUiPalette.ACCENT_PRIMARY,
        )

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, topCloseBtn, GameUiPalette.SURFACE_ELEVATED, 10f)
        GardenUiIcons.drawCloseIcon(shapes, topCloseBtn.centerX, topCloseBtn.centerY, GameUiPalette.TEXT_PRIMARY, scale = 1.0f)

        GameUiPrimitives.drawButtonFilled(shapes, soundRow, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, musicRow, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, hapticsRow, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, reducedMotionRow, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, resetGardenRow, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, aboutRow, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, doneBtn, GameUiPalette.ACCENT_PRIMARY)

        val iconX = soundRow.x + SettingsModalLayout.ROW_ICON_OFFSET
        GardenUiIcons.drawSpeakerIcon(
            shapes, iconX, soundRow.centerY,
            if (settings.soundEnabled) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.TEXT_SECONDARY,
            muted = !settings.soundEnabled, scale = 1.0f,
        )
        GardenUiIcons.drawMusicNoteIcon(
            shapes, iconX, musicRow.centerY,
            if (settings.musicEnabled) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.TEXT_SECONDARY,
            muted = !settings.musicEnabled, scale = 1.0f,
        )
        GardenUiIcons.drawHapticsIcon(
            shapes, iconX, hapticsRow.centerY,
            if (settings.hapticsEnabled) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.TEXT_SECONDARY,
            GameUiPalette.SURFACE_ELEVATED, muted = !settings.hapticsEnabled, scale = 1.0f,
        )
        GardenUiIcons.drawMotionIcon(
            shapes, iconX, reducedMotionRow.centerY,
            if (effectiveReduced) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.TEXT_SECONDARY,
            reduced = effectiveReduced, scale = 1.0f,
        )
        GardenUiIcons.drawTrashIcon(
            shapes, iconX, resetGardenRow.centerY,
            GameUiPalette.ACCENT_DANGER, GameUiPalette.SURFACE_ELEVATED, scale = 0.92f,
        )
        GardenUiIcons.drawInfoIcon(
            shapes, iconX, aboutRow.centerY,
            GameUiPalette.ACCENT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, scale = 0.96f,
        )
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "SETTINGS",
            card.centerX, SettingsModalLayout.titleCenterY, ModalTypography.SETTINGS_TITLE,
            GameUiPalette.ACCENT_PRIMARY,
        )
        GameUiPrimitives.drawLeftText(
            batch, font, layout, "AUDIO & FEEDBACK",
            SettingsModalLayout.headerX, SettingsModalLayout.audioHeaderCenterY, ModalTypography.SECTION_HEADER,
            GameUiPalette.TEXT_SECONDARY,
        )
        drawToggleRow(batch, font, layout, soundRow, "Sound Effects", settings.soundEnabled)
        drawToggleRow(batch, font, layout, musicRow, "Cozy Music", settings.musicEnabled)
        drawToggleRow(batch, font, layout, hapticsRow, "Haptics", settings.hapticsEnabled)

        GameUiPrimitives.drawLeftText(
            batch, font, layout, "ACCESSIBILITY & DATA",
            SettingsModalLayout.headerX, SettingsModalLayout.accessibilityHeaderCenterY,
            ModalTypography.SECTION_HEADER, GameUiPalette.TEXT_SECONDARY,
        )
        drawToggleRowWithLabel(
            batch = batch,
            font = font,
            layout = layout,
            rect = reducedMotionRow,
            label = "Reduced Motion",
            valueLabel = ReducedMotionPolicy.rowValueLabel(settings.reducedMotion, systemReducedMotion),
            highlighted = effectiveReduced,
        )

        GameUiPrimitives.drawLeftText(
            batch, font, layout, "Reset Garden",
            resetGardenRow.x + textInset,
            ModalTypography.opticalCenterY(resetGardenRow.centerY, ModalTypography.ROW_LABEL),
            ModalTypography.ROW_LABEL,
            GameUiPalette.ACCENT_DANGER,
        )
        GameUiPrimitives.drawRightText(
            batch, font, layout, "CLEAR",
            resetGardenRow.x + resetGardenRow.w - valueInset,
            ModalTypography.opticalCenterY(resetGardenRow.centerY, ModalTypography.ROW_TRAILING),
            ModalTypography.ROW_TRAILING, GameUiPalette.ACCENT_DANGER,
        )

        GameUiPrimitives.drawLeftText(
            batch, font, layout, "About Simple Tiny Garden",
            aboutRow.x + textInset, ModalTypography.opticalCenterY(aboutRow.centerY, ModalTypography.ROW_LABEL),
            ModalTypography.ROW_LABEL, GameUiPalette.TEXT_PRIMARY,
        )
        GameUiPrimitives.drawRightText(
            batch, font, layout, "v${buildInfo.versionName}",
            aboutRow.x + aboutRow.w - valueInset,
            ModalTypography.opticalCenterY(aboutRow.centerY, ModalTypography.ROW_TRAILING),
            ModalTypography.ROW_TRAILING, GameUiPalette.TEXT_SECONDARY,
        )

        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "DONE",
            doneBtn.centerX,
            ModalTypography.opticalCenterY(doneBtn.centerY, ModalTypography.PRIMARY_BUTTON),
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
        val card = ConfirmResetModalLayout.card
        val cancelBtn = ConfirmResetModalLayout.cancelButton
        val confirmBtn = ConfirmResetModalLayout.confirmButton
        val cardY = card.y
        val cardH = card.h

        GameUiPrimitives.drawModalBackdropAndCard(
            shapes, leftX, bottomY, fullW, fullH, card, GameUiPalette.ACCENT_DANGER,
        )

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, cancelBtn, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, confirmBtn, GameUiPalette.ACCENT_DANGER)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "RESET GARDEN?",
            card.centerX, cardY + cardH - 46f, 0.62f, GameUiPalette.ACCENT_DANGER,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "Clears plots, coins, upgrades,",
            card.centerX, cardY + 162f, 0.37f, GameUiPalette.TEXT_PRIMARY,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "goals, and your plant collection.",
            card.centerX, cardY + 132f, 0.37f, GameUiPalette.TEXT_SECONDARY,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "CANCEL",
            cancelBtn.centerX, cancelBtn.centerY, 0.46f, GameUiPalette.TEXT_PRIMARY,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "RESET",
            confirmBtn.centerX, confirmBtn.centerY, 0.46f, GameUiPalette.BG_CANVAS,
        )
        batch.end()
    }

    private fun renderAboutModal(
        shapes: ShapeRenderer,
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
    ) {
        val card = AboutModalLayout.card
        val topCloseBtn = AboutModalLayout.closeButton
        val privacyBtn = AboutModalLayout.privacyButton
        val rateBtn = AboutModalLayout.rateButton
        val backBtn = AboutModalLayout.backButton
        val trustPill = AboutModalLayout.trustPill
        val iconAndGap = ModalTypography.BUTTON_ICON_W + ModalTypography.BUTTON_ICON_GAP
        val privacyStartX = measureButtonWithIconStartX(privacyBtn, font, layout, "Privacy Policy", ModalTypography.ABOUT_LINK_BUTTON)
        val rateStartX = measureButtonWithIconStartX(rateBtn, font, layout, "Rate on Google Play", ModalTypography.ABOUT_LINK_BUTTON)
        val backStartX = measureButtonWithIconStartX(backBtn, font, layout, "BACK", ModalTypography.PRIMARY_BUTTON)

        GameUiPrimitives.drawModalBackdropAndCard(
            shapes, leftX, bottomY, fullW, fullH, card, GameUiPalette.ACCENT_PRIMARY,
        )

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, topCloseBtn, GameUiPalette.SURFACE_ELEVATED, 10f)
        GardenUiIcons.drawCloseIcon(shapes, topCloseBtn.centerX, topCloseBtn.centerY, GameUiPalette.TEXT_PRIMARY, scale = 1.0f)

        GameUiPrimitives.drawRoundedRectFilled(
            shapes, trustPill.x, trustPill.y, trustPill.w, trustPill.h, trustPill.h * 0.5f,
            GameUiPalette.SURFACE_ELEVATED,
        )
        GameUiPrimitives.drawButtonFilled(shapes, privacyBtn, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, rateBtn, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, backBtn, GameUiPalette.ACCENT_PRIMARY)

        GardenUiIcons.drawShieldIcon(
            shapes,
            privacyStartX + ModalTypography.BUTTON_ICON_W * 0.5f,
            privacyBtn.centerY,
            GameUiPalette.TEXT_PRIMARY,
            GameUiPalette.SURFACE_ELEVATED,
            scale = 0.94f,
        )
        GardenUiIcons.drawStarIcon(
            shapes,
            rateStartX + ModalTypography.BUTTON_ICON_W * 0.5f,
            rateBtn.centerY,
            GameUiPalette.ACCENT_WARN,
            scale = 0.94f,
        )
        GardenUiIcons.drawBackArrowIcon(
            shapes,
            backStartX + ModalTypography.BUTTON_ICON_W * 0.5f,
            backBtn.centerY,
            GameUiPalette.BG_CANVAS,
            scale = 0.96f,
        )
        shapes.end()

        batch.begin()
        val logoTex: Texture = sprites.happyPuppyLogo
        val logoH = AboutModalLayout.LOGO_H
        val logoW = logoH * (logoTex.width.toFloat() / logoTex.height.toFloat())
        batch.draw(logoTex, card.centerX - logoW * 0.5f, AboutModalLayout.logoBottomY, logoW, logoH)

        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "SIMPLE TINY GARDEN",
            card.centerX, AboutModalLayout.appNameCenterY, ModalTypography.ABOUT_APP_NAME,
            GameUiPalette.ACCENT_PRIMARY,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "v${buildInfo.versionName} (${buildInfo.versionCode})  |  Happy Puppy Apps",
            card.centerX, AboutModalLayout.versionCenterY, ModalTypography.ABOUT_VERSION,
            GameUiPalette.TEXT_SECONDARY,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "Calm 16-bit pocket garden",
            card.centerX, AboutModalLayout.taglineCenterY, ModalTypography.ABOUT_TAGLINE,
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
            ModalTypography.opticalCenterY(privacyBtn.centerY, ModalTypography.ABOUT_LINK_BUTTON),
            ModalTypography.ABOUT_LINK_BUTTON,
            GameUiPalette.TEXT_PRIMARY,
        )
        GameUiPrimitives.drawLeftText(
            batch, font, layout, "Rate on Google Play",
            rateStartX + iconAndGap,
            ModalTypography.opticalCenterY(rateBtn.centerY, ModalTypography.ABOUT_LINK_BUTTON),
            ModalTypography.ABOUT_LINK_BUTTON,
            GameUiPalette.ACCENT_WARN,
        )
        GameUiPrimitives.drawLeftText(
            batch, font, layout, "BACK",
            backStartX + iconAndGap,
            ModalTypography.opticalCenterY(backBtn.centerY, ModalTypography.PRIMARY_BUTTON),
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
        drawToggleRowWithLabel(
            batch = batch,
            font = font,
            layout = layout,
            rect = rect,
            label = label,
            valueLabel = if (enabled) "ON" else "OFF",
            highlighted = enabled,
        )
    }

    private fun drawToggleRowWithLabel(
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        rect: HitRect,
        label: String,
        valueLabel: String,
        highlighted: Boolean,
    ) {
        GameUiPrimitives.drawLeftText(
            batch, font, layout, label,
            rect.x + SettingsModalLayout.ROW_TEXT_INSET,
            ModalTypography.opticalCenterY(rect.centerY, ModalTypography.ROW_LABEL), ModalTypography.ROW_LABEL,
            GameUiPalette.TEXT_PRIMARY,
        )
        GameUiPrimitives.drawRightText(
            batch, font, layout, valueLabel,
            rect.x + rect.w - SettingsModalLayout.ROW_VALUE_INSET,
            ModalTypography.opticalCenterY(rect.centerY, ModalTypography.ROW_VALUE), ModalTypography.ROW_VALUE,
            if (highlighted) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.TEXT_SECONDARY,
        )
    }
}
