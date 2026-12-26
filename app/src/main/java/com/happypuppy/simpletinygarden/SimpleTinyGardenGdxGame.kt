package com.happypuppy.simpletinygarden

import com.badlogic.gdx.ApplicationAdapter
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.utils.viewport.ExtendViewport
import com.happypuppy.simpletinygarden.audio.GardenAudioController
import com.happypuppy.simpletinygarden.data.GameSettings
import com.happypuppy.simpletinygarden.data.GardenRepository
import com.happypuppy.simpletinygarden.domain.time.SystemTimeProvider
import com.happypuppy.simpletinygarden.input.GardenInputController
import com.happypuppy.simpletinygarden.render.GardenLayout
import com.happypuppy.simpletinygarden.render.GardenSprites
import com.happypuppy.simpletinygarden.render.GardenWorldRenderer
import com.happypuppy.simpletinygarden.sim.GamePhase
import com.happypuppy.simpletinygarden.sim.GardenEvent
import com.happypuppy.simpletinygarden.sim.GardenFrameSnapshot
import com.happypuppy.simpletinygarden.sim.GardenSimulation
import com.happypuppy.simpletinygarden.ui.ActiveSheet
import com.happypuppy.simpletinygarden.ui.AppBuildInfo
import com.happypuppy.simpletinygarden.ui.GameUiPalette
import com.happypuppy.simpletinygarden.ui.GardenHudAndModals
import com.happypuppy.simpletinygarden.ui.StartupSplashController

class SimpleTinyGardenGdxGame(
    private val buildInfo: AppBuildInfo,
    private val onRateApp: () -> Unit = {},
    private val onOpenPrivacyPolicy: () -> Unit = {},
    private val onFirstFrameRendered: () -> Unit = {},
) : ApplicationAdapter() {

    private lateinit var camera: OrthographicCamera
    private lateinit var viewport: ExtendViewport
    private lateinit var shapes: ShapeRenderer
    private lateinit var batch: SpriteBatch
    private lateinit var font: BitmapFont
    private lateinit var layout: GlyphLayout

    private val timeProvider = SystemTimeProvider()
    private lateinit var repository: GardenRepository
    private lateinit var simulation: GardenSimulation
    private lateinit var sprites: GardenSprites
    private lateinit var worldRenderer: GardenWorldRenderer
    private lateinit var audio: GardenAudioController
    private lateinit var hudAndModals: GardenHudAndModals
    private lateinit var inputController: GardenInputController

    private val frameEvents = ArrayList<GardenEvent>(16)
    private val frameSnapshot = GardenFrameSnapshot()
    private val shakeOffset = FloatArray(2)
    private val startupSplash = StartupSplashController()
    private var visibleLeftX = 0f
    private var visibleBottomY = 0f
    private var screenWidthPx = 0
    private var screenHeightPx = 0
    @Volatile
    private var rawInsetLeftPx = 0
    @Volatile
    private var rawInsetTopPx = 0
    @Volatile
    private var rawInsetRightPx = 0
    @Volatile
    private var rawInsetBottomPx = 0
    @Volatile
    private var safeInsetsDirty = false
    private var systemReducedMotion = buildInfo.systemReducedMotion
    private var firstFrameNotified = false

    fun updateSafeAreaInsetsPx(leftPx: Int, topPx: Int, rightPx: Int, bottomPx: Int) {
        if (rawInsetLeftPx == leftPx &&
            rawInsetTopPx == topPx &&
            rawInsetRightPx == rightPx &&
            rawInsetBottomPx == bottomPx
        ) {
            return
        }
        rawInsetLeftPx = leftPx
        rawInsetTopPx = topPx
        rawInsetRightPx = rightPx
        rawInsetBottomPx = bottomPx
        safeInsetsDirty = true
    }

    override fun create() {
        camera = OrthographicCamera()
        viewport = ExtendViewport(GardenLayout.WORLD_W, GardenLayout.WORLD_H, camera)

        shapes = ShapeRenderer()
        batch = SpriteBatch()
        val fontFile = Gdx.files.internal("fonts/arcade_ui.fnt")
        font = if (fontFile.exists()) {
            BitmapFont(fontFile).apply {
                region.texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
                setFixedWidthGlyphs("0123456789")
            }
        } else {
            BitmapFont().apply {
                region.texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
                setFixedWidthGlyphs("0123456789")
            }
        }
        layout = GlyphLayout()

        repository = GardenRepository()
        val savedSnapshot = repository.loadGarden()
        val savedSettings = repository.loadSettings()
        systemReducedMotion = buildInfo.systemReducedMotionProvider()

        simulation = GardenSimulation(
            timeProvider = timeProvider,
            initialSnapshot = savedSnapshot,
        )
        sprites = GardenSprites()
        worldRenderer = GardenWorldRenderer(sprites)
        audio = GardenAudioController().apply {
            load()
            soundEnabled = savedSettings.soundEnabled
            musicEnabled = savedSettings.musicEnabled
            hapticsEnabled = savedSettings.hapticsEnabled
            reducedMotion = savedSettings.reducedMotion || systemReducedMotion
        }

        hudAndModals = GardenHudAndModals(
            buildInfo = buildInfo,
            sprites = sprites,
            onStartGame = { simulation.startGame() },
            onResumeGame = { simulation.resumeGame() },
            onSelectSeed = { plantType ->
                simulation.selectSeed(plantType)
                persistGarden()
            },
            onPurchaseUpgrade = { upgradeType ->
                if (simulation.purchaseUpgrade(upgradeType)) {
                    persistGarden()
                }
            },
            onClaimMilestone = { id ->
                if (simulation.claimMilestone(id)) {
                    persistGarden()
                }
            },
            onWaterAll = {
                if (simulation.waterAll(timeProvider.nowEpochMs()) > 0) {
                    persistGarden()
                }
            },
            onHarvestAll = {
                if (simulation.harvestAll(timeProvider.nowEpochMs()) > 0) {
                    persistGarden()
                }
            },
            onUpdateSettings = { next -> applySettings(next) },
            onResetGarden = {
                simulation.resetGarden()
                persistGarden()
            },
            onRateApp = onRateApp,
            onOpenPrivacyPolicy = onOpenPrivacyPolicy,
            onUiClick = { audio.playUiClick() },
        ).apply {
            settings = savedSettings
            systemReducedMotion = this@SimpleTinyGardenGdxGame.systemReducedMotion
            syncSeedPageFor(simulation.state.selectedPlant)
        }

        inputController = GardenInputController(
            viewport = viewport,
            sim = simulation,
            ui = hudAndModals,
            timeProvider = timeProvider,
            onStateMutated = { persistGarden() },
            onBackPressed = { handleBackNavigation() },
        )
        applyEdgeToEdgeViewport(Gdx.graphics.width, Gdx.graphics.height)

        Gdx.input.setCatchKey(Input.Keys.BACK, true)
        Gdx.input.inputProcessor = object : InputAdapter() {
            override fun touchDown(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
                if (startupSplash.isActive) {
                    if (startupSplash.skip()) {
                        audio.playUiClick()
                    }
                    return true
                }
                return inputController.touchDown(screenX, screenY, pointer, button)
            }

            override fun touchDragged(screenX: Int, screenY: Int, pointer: Int): Boolean {
                if (startupSplash.isActive) return true
                return inputController.touchDragged(screenX, screenY, pointer)
            }

            override fun touchUp(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
                if (startupSplash.isActive) return true
                return inputController.touchUp(screenX, screenY, pointer, button)
            }

            override fun touchCancelled(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
                if (startupSplash.isActive) return true
                return inputController.touchCancelled(screenX, screenY, pointer, button)
            }

            override fun keyDown(keycode: Int): Boolean {
                if (startupSplash.isActive) {
                    if (keycode == Input.Keys.BACK ||
                        keycode == Input.Keys.ESCAPE ||
                        keycode == Input.Keys.ENTER ||
                        keycode == Input.Keys.SPACE
                    ) {
                        if (startupSplash.skip()) {
                            audio.playUiClick()
                        }
                        return true
                    }
                    return false
                }
                return inputController.keyDown(keycode)
            }
        }
    }

    private fun persistGarden() {
        repository.saveGarden(simulation.exportSnapshot())
    }

    private fun applySettings(next: GameSettings) {
        repository.saveSettings(next)
        audio.soundEnabled = next.soundEnabled
        audio.musicEnabled = next.musicEnabled
        audio.hapticsEnabled = next.hapticsEnabled
        audio.reducedMotion = next.reducedMotion || systemReducedMotion
    }

    private fun handleBackNavigation() {
        when (hudAndModals.activeSheet) {
            ActiveSheet.CONFIRM_RESET, ActiveSheet.ABOUT -> {
                hudAndModals.openSettings()
                return
            }
            ActiveSheet.SHOP, ActiveSheet.COLLECTION, ActiveSheet.MILESTONES, ActiveSheet.SETTINGS -> {
                hudAndModals.closeSheet()
                return
            }
            ActiveSheet.NONE -> Unit
        }
        when (simulation.phase) {
            GamePhase.PLAYING -> {
                simulation.pauseGame()
                audio.stopAll()
            }
            GamePhase.PAUSED -> simulation.resumeGame()
            GamePhase.READY -> Unit
        }
    }

    private fun applyEdgeToEdgeViewport(width: Int, height: Int) {
        if (width <= 0 || height <= 0) return
        screenWidthPx = width
        screenHeightPx = height
        viewport.update(width, height, false)
        val extraW = (viewport.worldWidth - GardenLayout.WORLD_W).coerceAtLeast(0f)
        val extraH = (viewport.worldHeight - GardenLayout.WORLD_H).coerceAtLeast(0f)
        visibleLeftX = -extraW * 0.5f
        visibleBottomY = -extraH * 0.5f
        camera.position.set(GardenLayout.WORLD_W * 0.5f, GardenLayout.WORLD_H * 0.5f, 0f)
        camera.update()
        hudAndModals.updateViewportBounds(
            visibleLeftX = visibleLeftX,
            visibleBottomY = visibleBottomY,
            worldW = viewport.worldWidth,
            worldH = viewport.worldHeight,
        )
        applySafeAreaInsetsIfReady()
    }

    private fun applySafeAreaInsetsIfReady() {
        if (screenWidthPx <= 0 || screenHeightPx <= 0) return
        safeInsetsDirty = false
        val safeInsets = GardenLayout.computeSafeAreaInsetsFromPixels(
            screenWidthPx = screenWidthPx,
            screenHeightPx = screenHeightPx,
            visibleLeftX = visibleLeftX,
            visibleBottomY = visibleBottomY,
            worldW = viewport.worldWidth,
            worldH = viewport.worldHeight,
            leftPx = rawInsetLeftPx,
            topPx = rawInsetTopPx,
            rightPx = rawInsetRightPx,
            bottomPx = rawInsetBottomPx,
        )
        hudAndModals.updateSafeAreaInsets(safeInsets)
    }

    override fun resize(width: Int, height: Int) {
        applyEdgeToEdgeViewport(width, height)
    }

    override fun render() {
        if (safeInsetsDirty) {
            applySafeAreaInsetsIfReady()
        }
        val rawDt = Gdx.graphics.deltaTime
        val dt = rawDt.coerceIn(0f, 0.05f)
        val nowEpochMs = timeProvider.nowEpochMs()
        val effectiveReducedMotion = hudAndModals.settings.reducedMotion || systemReducedMotion

        if (startupSplash.isActive) {
            startupSplash.step(rawDt, effectiveReducedMotion)
            frameEvents.clear()
        } else {
            if (!hudAndModals.hasModalOpen) {
                simulation.tick(dt, nowEpochMs)
            }

            frameEvents.clear()
            simulation.drainEvents(frameEvents)
            if (frameEvents.isNotEmpty()) {
                audio.handleEvents(frameEvents)
                worldRenderer.emitFromEvents(frameEvents, effectiveReducedMotion, hudAndModals.chromeLayout.hudCoinRect)
            }

            worldRenderer.update(dt, effectiveReducedMotion)
            audio.updateShake(dt, shakeOffset)
        }
        audio.updateMusicForPhase(simulation.phase, hudAndModals.hasModalOpen || startupSplash.isActive)

        camera.position.set(
            GardenLayout.WORLD_W * 0.5f + shakeOffset[0],
            GardenLayout.WORLD_H * 0.5f + shakeOffset[1],
            0f,
        )
        camera.update()

        Gdx.gl.glClearColor(
            GameUiPalette.BG_CANVAS.r,
            GameUiPalette.BG_CANVAS.g,
            GameUiPalette.BG_CANVAS.b,
            1f,
        )
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)

        shapes.projectionMatrix = camera.combined
        batch.projectionMatrix = camera.combined

        if (!startupSplash.isActive || startupSplash.isRevealingUnderlying) {
            simulation.refreshFrameSnapshot(nowEpochMs, frameSnapshot)
            worldRenderer.render(
                shapes = shapes,
                batch = batch,
                font = font,
                layout = layout,
                sim = simulation,
                snapshot = frameSnapshot,
                leftX = visibleLeftX,
                bottomY = visibleBottomY,
                worldW = viewport.worldWidth,
                worldH = viewport.worldHeight,
                reducedMotion = effectiveReducedMotion,
            )

            // Reset camera shake before HUD and modals so UI stays steady.
            camera.position.set(GardenLayout.WORLD_W * 0.5f, GardenLayout.WORLD_H * 0.5f, 0f)
            camera.update()
            shapes.projectionMatrix = camera.combined
            batch.projectionMatrix = camera.combined

            hudAndModals.render(shapes, batch, font, layout, simulation, frameSnapshot)
        }

        if (startupSplash.isActive) {
            camera.position.set(GardenLayout.WORLD_W * 0.5f, GardenLayout.WORLD_H * 0.5f, 0f)
            camera.update()
            shapes.projectionMatrix = camera.combined
            batch.projectionMatrix = camera.combined

            hudAndModals.renderStartupSplash(
                shapes = shapes,
                batch = batch,
                font = font,
                layout = layout,
                backdropAlpha = startupSplash.backdropAlpha,
                contentAlpha = startupSplash.contentAlpha,
                contentScale = startupSplash.contentScale,
                progress = startupSplash.progress,
            )
        }

        if (!firstFrameNotified) {
            firstFrameNotified = true
            onFirstFrameRendered()
        }
    }

    override fun pause() {
        persistGarden()
        if (simulation.phase == GamePhase.PLAYING) {
            simulation.pauseGame()
        }
        audio.stopAll()
    }

    override fun resume() {
        systemReducedMotion = buildInfo.systemReducedMotionProvider()
        hudAndModals.systemReducedMotion = systemReducedMotion
        audio.reducedMotion = hudAndModals.settings.reducedMotion || systemReducedMotion
        audio.onResume()
    }

    override fun dispose() {
        shapes.dispose()
        batch.dispose()
        font.dispose()
        sprites.dispose()
        audio.dispose()
    }

    companion object {
        fun playStoreMarketUri(packageName: String): String =
            "market://details?id=$packageName"

        fun playStoreWebUrl(packageName: String): String =
            "https://play.google.com/store/apps/details?id=$packageName"

        const val PRIVACY_POLICY_URL: String =
            "https://guyguy2.github.io/SimpleTinyGarden/privacy.html"
    }
}
