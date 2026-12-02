package com.happypuppy.simpletinygarden.ui

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.happypuppy.simpletinygarden.data.GameSettings
import com.happypuppy.simpletinygarden.domain.model.PlantCatalog
import com.happypuppy.simpletinygarden.domain.model.PlantType
import com.happypuppy.simpletinygarden.render.GardenLayout
import com.happypuppy.simpletinygarden.render.GardenSprites
import com.happypuppy.simpletinygarden.render.HitRect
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
    SETTINGS,
    CONFIRM_RESET,
    ABOUT,
}

/**
 * HappyPuppyApps Option A dark-first HUD, Quick Seed Bar, and input-isolated modal sheets.
 */
class GardenHudAndModals(
    private val buildInfo: AppBuildInfo,
    private val sprites: GardenSprites,
    private val onStartGame: () -> Unit,
    private val onResumeGame: () -> Unit,
    private val onSelectSeed: (PlantType) -> Unit,
    private val onUpdateSettings: (GameSettings) -> Unit,
    private val onResetGarden: () -> Unit,
    private val onRateApp: () -> Unit,
    private val onOpenPrivacyPolicy: () -> Unit,
    private val onUiClick: () -> Unit,
) {
    var activeSheet: ActiveSheet = ActiveSheet.NONE
        private set

    var settings: GameSettings = GameSettings()

    private var leftX = 0f
    private var bottomY = 0f
    private var fullW = GardenLayout.WORLD_W
    private var fullH = GardenLayout.WORLD_H

    // Modal hit rectangles
    private val modalCard = HitRect()
    private val primaryBtn = HitRect()
    private val secondaryBtn = HitRect()
    private val tertiaryBtn = HitRect()
    private val closeSheetBtnRect = HitRect()

    private val shopSelectRects = Array(PlantType.entries.size) { HitRect() }

    private val soundRowRect = HitRect()
    private val musicRowRect = HitRect()
    private val hapticsRowRect = HitRect()
    private val reducedMotionRowRect = HitRect()
    private val resetGardenRowRect = HitRect()
    private val aboutRowRect = HitRect()

    private val privacyBtnRect = HitRect()
    private val rateBtnRect = HitRect()

    private val scratchColor = Color()
    private val mutedGreen = Color(0.08f, 0.24f, 0.19f, 1f)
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

    fun openShop() {
        activeSheet = ActiveSheet.SHOP
    }

    fun openCollection() {
        activeSheet = ActiveSheet.COLLECTION
    }

    fun openSettings() {
        activeSheet = ActiveSheet.SETTINGS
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
        renderQuickSeedBar(shapes, batch, font, layout, sim)

        if (activeSheet != ActiveSheet.NONE) {
            when (activeSheet) {
                ActiveSheet.SHOP -> renderShopModal(shapes, batch, font, layout, sim)
                ActiveSheet.COLLECTION -> renderCollectionModal(shapes, batch, font, layout, sim)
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
                if (GardenLayout.hudSettingsRect.contains(wx, wy)) {
                    onUiClick()
                    activeSheet = ActiveSheet.SETTINGS
                    return true
                }
                val plants = PlantCatalog.plants
                for (i in plants.indices) {
                    if (GardenLayout.seedCardRects[i].contains(wx, wy)) {
                        onSelectSeed(plants[i].type)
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
                val plants = PlantCatalog.plants
                for (i in plants.indices) {
                    if (shopSelectRects[i].contains(wx, wy)) {
                        onSelectSeed(plants[i].type)
                        activeSheet = ActiveSheet.NONE
                        return
                    }
                }
            }
            ActiveSheet.COLLECTION -> {
                if (closeSheetBtnRect.contains(wx, wy)) {
                    onUiClick()
                    activeSheet = ActiveSheet.NONE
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
                } else if (closeSheetBtnRect.contains(wx, wy)) {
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
                } else if (closeSheetBtnRect.contains(wx, wy)) {
                    onUiClick()
                    activeSheet = ActiveSheet.SETTINGS
                }
            }
            ActiveSheet.NONE -> Unit
        }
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

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.color = GameUiPalette.SURFACE_HUD
        shapes.rect(leftX, barY, fullW, barH)
        shapes.color = GameUiPalette.BORDER_SUBTLE
        shapes.rect(leftX, barY, fullW, 2f)

        GameUiPrimitives.drawButtonFilled(shapes, GardenLayout.hudCoinRect, GameUiPalette.SURFACE_ELEVATED, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, GardenLayout.hudShopRect, GameUiPalette.SURFACE_ELEVATED, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, GardenLayout.hudCollectionRect, GameUiPalette.SURFACE_ELEVATED, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, GardenLayout.hudSettingsRect, GameUiPalette.SURFACE_ELEVATED, 12f)
        shapes.end()

        batch.begin()
        val coinRect = GardenLayout.hudCoinRect
        val coinTex = sprites.coin
        val coinSize = 28f
        batch.draw(coinTex, coinRect.x + 12f, coinRect.centerY - coinSize * 0.5f, coinSize, coinSize)
        GameUiPrimitives.drawRightText(
            batch, font, layout,
            "${sim.state.coins}",
            coinRect.x + coinRect.w - 14f,
            coinRect.centerY,
            0.52f,
            GameUiPalette.ACCENT_WARN,
        )

        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "SHOP",
            GardenLayout.hudShopRect.centerX, GardenLayout.hudShopRect.centerY,
            0.44f, GameUiPalette.ACCENT_PRIMARY,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "BOOK ${sim.discoveredCount()}/5",
            GardenLayout.hudCollectionRect.centerX, GardenLayout.hudCollectionRect.centerY,
            0.42f, GameUiPalette.TEXT_PRIMARY,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "MENU",
            GardenLayout.hudSettingsRect.centerX, GardenLayout.hudSettingsRect.centerY,
            0.44f, GameUiPalette.TEXT_SECONDARY,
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
            r.centerX, r.centerY, 0.39f, GameUiPalette.TEXT_PRIMARY,
        )
        batch.end()
    }

    private fun computeBannerMessage(sim: GardenSimulation, nowEpochMs: Long): String {
        if (sim.feedbackBannerTimer > 0f && sim.feedbackBannerText.isNotBlank()) {
            return sim.feedbackBannerText
        }
        val readyCount = sim.countReadyPlots(nowEpochMs)
        if (readyCount == 1) return "1 plant ready! Tap to harvest coins"
        if (readyCount > 1) return "$readyCount plants ready! Tap to harvest"

        val waterCount = sim.countWaterNeedPlots(nowEpochMs)
        if (waterCount == 1) return "Tap planted seed to water and grow"
        if (waterCount > 1) return "$waterCount seeds need water to start growing"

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
            "Tap an empty plot to plant ${GardenSimulation.displayName(selected)} ($cost)"
        } else {
            "Need $cost coins for ${GardenSimulation.displayName(selected)} - pick a cheaper seed"
        }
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

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, bar.x - 1.5f, bar.y - 1.5f, bar.w + 3f, bar.h + 3f, 18f, GameUiPalette.BORDER_SUBTLE,
        )
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, bar.x, bar.y, bar.w, bar.h, 16f, GameUiPalette.SURFACE_HUD,
        )

        for (i in plants.indices) {
            val cfg = plants[i]
            val r = GardenLayout.seedCardRects[i]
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
            "SEEDS  (SELECTED: ${GardenSimulation.displayName(sim.state.selectedPlant).uppercase()})",
            GardenLayout.WORLD_W * 0.5f,
            bar.y + bar.h - 14f,
            0.35f,
            GameUiPalette.TEXT_SECONDARY,
        )

        for (i in plants.indices) {
            val cfg = plants[i]
            val r = GardenLayout.seedCardRects[i]
            val affordable = sim.canAfford(cfg.type)
            val cost = sim.effectiveCost(cfg.type)

            val iconTex = sprites.readyIcon(cfg.type)
            val iconH = 50f
            val iconW = iconH * (iconTex.width.toFloat() / iconTex.height.toFloat())
            batch.setColor(if (affordable) Color.WHITE else scratchColor.set(0.65f, 0.65f, 0.70f, 0.7f))
            batch.draw(
                iconTex,
                r.centerX - iconW * 0.5f,
                r.y + 52f,
                iconW,
                iconH,
            )
            batch.setColor(Color.WHITE)

            GameUiPrimitives.drawCenteredText(
                batch, font, layout,
                GardenSimulation.shortName(cfg.type),
                r.centerX,
                r.y + 38f,
                0.35f,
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
                r.y + 17f,
                0.38f,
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
        val cardW = 436f
        val cardH = 384f
        val cardX = (GardenLayout.WORLD_W - cardW) * 0.5f
        val cardY = (GardenLayout.WORLD_H - cardH) * 0.5f
        modalCard.set(cardX, cardY, cardW, cardH)
        primaryBtn.set(cardX + 28f, cardY + 96f, cardW - 56f, 56f)
        secondaryBtn.set(cardX + 28f, cardY + 26f, cardW - 56f, 52f)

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
            cardX + 46f, cardY + 224f, 0.46f, GameUiPalette.ACCENT_WARN,
        )
        GameUiPrimitives.drawRightText(
            batch, font, layout, "PLANTS: ${sim.discoveredCount()}/5",
            cardX + cardW - 46f, cardY + 224f, 0.46f, GameUiPalette.ACCENT_PRIMARY,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "Sow, water, and harvest at your own pace",
            modalCard.centerX, cardY + 194f, 0.37f, GameUiPalette.TEXT_SECONDARY,
        )

        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "TEND GARDEN",
            primaryBtn.centerX, primaryBtn.centerY, 0.58f, GameUiPalette.BG_CANVAS,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "SETTINGS",
            secondaryBtn.centerX, secondaryBtn.centerY, 0.50f, GameUiPalette.TEXT_PRIMARY,
        )
        batch.end()
    }

    private fun renderPausedModal(
        shapes: ShapeRenderer,
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
    ) {
        val cardW = 400f
        val cardH = 310f
        val cardX = (GardenLayout.WORLD_W - cardW) * 0.5f
        val cardY = (GardenLayout.WORLD_H - cardH) * 0.5f
        modalCard.set(cardX, cardY, cardW, cardH)
        primaryBtn.set(cardX + 28f, cardY + 166f, cardW - 56f, 54f)
        secondaryBtn.set(cardX + 28f, cardY + 96f, cardW - 56f, 52f)
        tertiaryBtn.set(cardX + 28f, cardY + 26f, cardW - 56f, 52f)

        GameUiPrimitives.drawModalBackdropAndCard(
            shapes, leftX, bottomY, fullW, fullH, modalCard, GameUiPalette.ACCENT_WARN,
        )

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, primaryBtn, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawButtonFilled(shapes, secondaryBtn, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, tertiaryBtn, GameUiPalette.SURFACE_ELEVATED)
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
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "SETTINGS",
            secondaryBtn.centerX, secondaryBtn.centerY, 0.48f, GameUiPalette.TEXT_PRIMARY,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "ABOUT",
            tertiaryBtn.centerX, tertiaryBtn.centerY, 0.48f, GameUiPalette.TEXT_SECONDARY,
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
        val cardW = 472f
        val cardH = 606f
        val cardX = (GardenLayout.WORLD_W - cardW) * 0.5f
        val cardY = (GardenLayout.WORLD_H - cardH) * 0.5f
        modalCard.set(cardX, cardY, cardW, cardH)
        closeSheetBtnRect.set(cardX + 24f, cardY + 20f, cardW - 48f, 52f)

        val rowH = 74f
        val rowGap = 10f
        val firstRowTop = cardY + cardH - 96f

        GameUiPrimitives.drawModalBackdropAndCard(
            shapes, leftX, bottomY, fullW, fullH, modalCard, GameUiPalette.ACCENT_PRIMARY,
        )

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        val plants = PlantCatalog.plants
        for (i in plants.indices) {
            val rowY = firstRowTop - (i + 1) * rowH - i * rowGap
            val rowX = cardX + 20f
            val rowW = cardW - 40f
            val cfg = plants[i]
            val selected = sim.state.selectedPlant == cfg.type
            val affordable = sim.canAfford(cfg.type)

            GameUiPrimitives.drawRoundedRectFilled(
                shapes, rowX, rowY, rowW, rowH, 12f,
                if (selected) mutedGreen else GameUiPalette.SURFACE_ELEVATED,
            )

            val btnW = 116f
            val btnH = 48f
            val btnRect = shopSelectRects[i].set(rowX + rowW - btnW - 12f, rowY + (rowH - btnH) * 0.5f, btnW, btnH)
            val btnBg = when {
                selected -> GameUiPalette.ACCENT_PRIMARY
                affordable -> GameUiPalette.ACCENT_SKY
                else -> GameUiPalette.BORDER_SUBTLE
            }
            GameUiPrimitives.drawButtonFilled(shapes, btnRect, btnBg, 10f)
        }
        GameUiPrimitives.drawButtonFilled(shapes, closeSheetBtnRect, GameUiPalette.SURFACE_ELEVATED)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawLeftText(
            batch, font, layout, "SEED SHOP",
            cardX + 24f, cardY + cardH - 36f, 0.68f, GameUiPalette.ACCENT_PRIMARY,
        )
        GameUiPrimitives.drawRightText(
            batch, font, layout, "${sim.state.coins} COINS",
            cardX + cardW - 24f, cardY + cardH - 36f, 0.48f, GameUiPalette.ACCENT_WARN,
        )
        GameUiPrimitives.drawLeftText(
            batch, font, layout, "Pick an active seed to plant with one tap",
            cardX + 24f, cardY + cardH - 68f, 0.37f, GameUiPalette.TEXT_SECONDARY,
        )

        for (i in plants.indices) {
            val cfg = plants[i]
            val rowY = firstRowTop - (i + 1) * rowH - i * rowGap
            val rowX = cardX + 20f
            val selected = sim.state.selectedPlant == cfg.type
            val affordable = sim.canAfford(cfg.type)
            val cost = sim.effectiveCost(cfg.type)

            val iconTex = sprites.readyIcon(cfg.type)
            val iconH = 48f
            val iconW = iconH * (iconTex.width.toFloat() / iconTex.height.toFloat())
            batch.draw(iconTex, rowX + 12f, rowY + (rowH - iconH) * 0.5f, iconW, iconH)

            GameUiPrimitives.drawLeftText(
                batch, font, layout,
                GardenSimulation.displayName(cfg.type),
                rowX + 74f,
                rowY + rowH - 24f,
                0.46f,
                GameUiPalette.TEXT_PRIMARY,
            )

            val costStr = if (cost == 0) "FREE" else "$cost coins"
            val durStr = GardenSimulation.formatDurationShort(cfg.growthDurationMs)
            GameUiPrimitives.drawLeftText(
                batch, font, layout,
                "$costStr  |  $durStr  |  +${cfg.harvestReward}",
                rowX + 74f,
                rowY + 22f,
                0.35f,
                if (cost == 0) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.TEXT_SECONDARY,
            )

            val btnRect = shopSelectRects[i]
            val btnLabel = when {
                selected -> "ACTIVE"
                affordable -> "SELECT"
                else -> "NEED $cost"
            }
            val btnTextColor = if (selected || affordable) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_SECONDARY
            GameUiPrimitives.drawCenteredText(
                batch, font, layout, btnLabel,
                btnRect.centerX, btnRect.centerY, 0.38f, btnTextColor,
            )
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
        val cardW = 472f
        val cardH = 606f
        val cardX = (GardenLayout.WORLD_W - cardW) * 0.5f
        val cardY = (GardenLayout.WORLD_H - cardH) * 0.5f
        modalCard.set(cardX, cardY, cardW, cardH)
        closeSheetBtnRect.set(cardX + 24f, cardY + 20f, cardW - 48f, 52f)

        val rowH = 74f
        val rowGap = 10f
        val firstRowTop = cardY + cardH - 96f

        GameUiPrimitives.drawModalBackdropAndCard(
            shapes, leftX, bottomY, fullW, fullH, modalCard, GameUiPalette.ACCENT_WARN,
        )

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        val plants = PlantCatalog.plants
        for (i in plants.indices) {
            val rowY = firstRowTop - (i + 1) * rowH - i * rowGap
            val stat = sim.stats[plants[i].type]
            val discovered = stat?.discovered == true
            GameUiPrimitives.drawRoundedRectFilled(
                shapes, cardX + 20f, rowY, cardW - 40f, rowH, 12f,
                if (discovered) GameUiPalette.SURFACE_ELEVATED else scratchColor.set(0.08f, 0.11f, 0.19f, 0.9f),
            )
        }
        GameUiPrimitives.drawButtonFilled(shapes, closeSheetBtnRect, GameUiPalette.SURFACE_ELEVATED)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawLeftText(
            batch, font, layout, "PLANT COLLECTION",
            cardX + 24f, cardY + cardH - 36f, 0.62f, GameUiPalette.ACCENT_WARN,
        )
        GameUiPrimitives.drawRightText(
            batch, font, layout, "${sim.discoveredCount()} / 5",
            cardX + cardW - 24f, cardY + cardH - 36f, 0.54f, GameUiPalette.ACCENT_PRIMARY,
        )
        GameUiPrimitives.drawLeftText(
            batch, font, layout, "Total harvests across all plots: ${sim.totalHarvests()}",
            cardX + 24f, cardY + cardH - 68f, 0.37f, GameUiPalette.TEXT_SECONDARY,
        )

        for (i in plants.indices) {
            val cfg = plants[i]
            val stat = sim.stats[cfg.type]
            val discovered = stat?.discovered == true
            val harvests = stat?.harvestCount ?: 0
            val rowY = firstRowTop - (i + 1) * rowH - i * rowGap
            val rowX = cardX + 20f

            val iconTex = sprites.readyIcon(cfg.type)
            val iconH = 48f
            val iconW = iconH * (iconTex.width.toFloat() / iconTex.height.toFloat())
            batch.setColor(if (discovered) Color.WHITE else dimWhite)
            batch.draw(iconTex, rowX + 14f, rowY + (rowH - iconH) * 0.5f, iconW, iconH)
            batch.setColor(Color.WHITE)

            GameUiPrimitives.drawLeftText(
                batch, font, layout,
                GardenSimulation.displayName(cfg.type),
                rowX + 76f,
                rowY + rowH - 24f,
                0.46f,
                if (discovered) GameUiPalette.TEXT_PRIMARY else GameUiPalette.TEXT_SECONDARY,
            )
            val subText = if (discovered) {
                val noun = if (harvests == 1) "time" else "times"
                "Harvested $harvests $noun"
            } else {
                "Grow & harvest to unlock"
            }
            GameUiPrimitives.drawLeftText(
                batch, font, layout,
                subText,
                rowX + 76f,
                rowY + 22f,
                0.36f,
                GameUiPalette.TEXT_SECONDARY,
            )

            GameUiPrimitives.drawRightText(
                batch, font, layout,
                if (discovered) "FOUND" else "LOCKED",
                rowX + cardW - 56f,
                rowY + rowH * 0.5f,
                0.40f,
                if (discovered) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.TEXT_SECONDARY,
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
        val cardW = 446f
        val cardH = 556f
        val cardX = (GardenLayout.WORLD_W - cardW) * 0.5f
        val cardY = (GardenLayout.WORLD_H - cardH) * 0.5f
        modalCard.set(cardX, cardY, cardW, cardH)

        val rowX = cardX + 24f
        val rowW = cardW - 48f
        val rowH = 50f
        soundRowRect.set(rowX, cardY + cardH - 134f, rowW, rowH)
        musicRowRect.set(rowX, cardY + cardH - 194f, rowW, rowH)
        hapticsRowRect.set(rowX, cardY + cardH - 254f, rowW, rowH)
        reducedMotionRowRect.set(rowX, cardY + cardH - 336f, rowW, rowH)
        resetGardenRowRect.set(rowX, cardY + cardH - 402f, rowW, rowH)
        aboutRowRect.set(rowX, cardY + cardH - 462f, rowW, rowH)
        closeSheetBtnRect.set(rowX, cardY + 20f, rowW, 52f)

        GameUiPrimitives.drawModalBackdropAndCard(
            shapes, leftX, bottomY, fullW, fullH, modalCard, GameUiPalette.ACCENT_PRIMARY,
        )

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, soundRowRect, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, musicRowRect, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, hapticsRowRect, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, reducedMotionRowRect, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, resetGardenRowRect, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, aboutRowRect, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, closeSheetBtnRect, GameUiPalette.ACCENT_PRIMARY)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "SETTINGS",
            modalCard.centerX, cardY + cardH - 40f, 0.70f, GameUiPalette.ACCENT_PRIMARY,
        )
        GameUiPrimitives.drawLeftText(
            batch, font, layout, "AUDIO & FEEDBACK",
            rowX + 4f, cardY + cardH - 72f, 0.34f, GameUiPalette.TEXT_SECONDARY,
        )
        drawToggleRow(batch, font, layout, soundRowRect, "Sound Effects", settings.soundEnabled)
        drawToggleRow(batch, font, layout, musicRowRect, "Cozy Music", settings.musicEnabled)
        drawToggleRow(batch, font, layout, hapticsRowRect, "Haptics", settings.hapticsEnabled)

        GameUiPrimitives.drawLeftText(
            batch, font, layout, "ACCESSIBILITY & DATA",
            rowX + 4f, cardY + cardH - 274f, 0.34f, GameUiPalette.TEXT_SECONDARY,
        )
        drawToggleRow(batch, font, layout, reducedMotionRowRect, "Reduced Motion", settings.reducedMotion)

        GameUiPrimitives.drawLeftText(
            batch, font, layout, "Reset Garden",
            resetGardenRowRect.x + 16f, resetGardenRowRect.centerY, 0.44f, GameUiPalette.ACCENT_DANGER,
        )
        GameUiPrimitives.drawRightText(
            batch, font, layout, "CLEAR",
            resetGardenRowRect.x + resetGardenRowRect.w - 16f, resetGardenRowRect.centerY,
            0.40f, GameUiPalette.ACCENT_DANGER,
        )

        GameUiPrimitives.drawLeftText(
            batch, font, layout, "About Simple Tiny Garden",
            aboutRowRect.x + 16f, aboutRowRect.centerY, 0.44f, GameUiPalette.TEXT_PRIMARY,
        )
        GameUiPrimitives.drawRightText(
            batch, font, layout, "v${buildInfo.versionName}",
            aboutRowRect.x + aboutRowRect.w - 16f, aboutRowRect.centerY,
            0.40f, GameUiPalette.TEXT_SECONDARY,
        )

        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "DONE",
            closeSheetBtnRect.centerX, closeSheetBtnRect.centerY, 0.52f, GameUiPalette.BG_CANVAS,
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
            batch, font, layout, "Clears all 9 plots, resets coins to 50,",
            modalCard.centerX, cardY + 148f, 0.37f, GameUiPalette.TEXT_PRIMARY,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "and clears your plant collection.",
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
        val cardW = 436f
        val cardH = 448f
        val cardX = (GardenLayout.WORLD_W - cardW) * 0.5f
        val cardY = (GardenLayout.WORLD_H - cardH) * 0.5f
        modalCard.set(cardX, cardY, cardW, cardH)
        val btnW = cardW - 56f
        privacyBtnRect.set(cardX + 28f, cardY + 150f, btnW, 48f)
        rateBtnRect.set(cardX + 28f, cardY + 90f, btnW, 48f)
        closeSheetBtnRect.set(cardX + 28f, cardY + 24f, btnW, 50f)

        GameUiPrimitives.drawModalBackdropAndCard(
            shapes, leftX, bottomY, fullW, fullH, modalCard, GameUiPalette.ACCENT_PRIMARY,
        )

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, cardX + 46f, cardY + 220f, cardW - 92f, 34f, 17f, GameUiPalette.SURFACE_ELEVATED,
        )
        GameUiPrimitives.drawButtonFilled(shapes, privacyBtnRect, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, rateBtnRect, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, closeSheetBtnRect, GameUiPalette.ACCENT_PRIMARY)
        shapes.end()

        batch.begin()
        val logoTex: Texture = sprites.happyPuppyLogo
        val logoH = 74f
        val logoW = logoH * (logoTex.width.toFloat() / logoTex.height.toFloat())
        batch.draw(logoTex, modalCard.centerX - logoW * 0.5f, cardY + cardH - 96f, logoW, logoH)

        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "SIMPLE TINY GARDEN",
            modalCard.centerX, cardY + cardH - 122f, 0.56f, GameUiPalette.ACCENT_PRIMARY,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "v${buildInfo.versionName} (${buildInfo.versionCode})  |  HappyPuppyApps",
            modalCard.centerX, cardY + cardH - 154f, 0.37f, GameUiPalette.TEXT_SECONDARY,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "Calm 16-bit pocket garden",
            modalCard.centerX, cardY + cardH - 182f, 0.39f, GameUiPalette.TEXT_PRIMARY,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "Offline-first  -  No data collected",
            modalCard.centerX, cardY + 237f, 0.36f, GameUiPalette.ACCENT_SUCCESS,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "Privacy Policy",
            privacyBtnRect.centerX, privacyBtnRect.centerY, 0.44f, GameUiPalette.TEXT_PRIMARY,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "Rate on Google Play",
            rateBtnRect.centerX, rateBtnRect.centerY, 0.44f, GameUiPalette.ACCENT_WARN,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "BACK",
            closeSheetBtnRect.centerX, closeSheetBtnRect.centerY, 0.48f, GameUiPalette.BG_CANVAS,
        )
        batch.end()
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
            rect.x + 16f, rect.centerY, 0.44f, GameUiPalette.TEXT_PRIMARY,
        )
        GameUiPrimitives.drawRightText(
            batch, font, layout, if (enabled) "ON" else "OFF",
            rect.x + rect.w - 16f, rect.centerY, 0.44f,
            if (enabled) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.TEXT_SECONDARY,
        )
    }
}
