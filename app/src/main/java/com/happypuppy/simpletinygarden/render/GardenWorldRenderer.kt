package com.happypuppy.simpletinygarden.render

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.happypuppy.simpletinygarden.domain.model.PlantCatalog
import com.happypuppy.simpletinygarden.domain.model.PlotStage
import com.happypuppy.simpletinygarden.sim.GardenEvent
import com.happypuppy.simpletinygarden.sim.GardenFrameSnapshot
import com.happypuppy.simpletinygarden.sim.GardenSimulation
import com.happypuppy.simpletinygarden.sim.RemainingTimeStringCache
import com.happypuppy.simpletinygarden.ui.GameUiPalette
import com.happypuppy.simpletinygarden.ui.GameUiPrimitives
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/**
 * Strict painter's order 16-bit garden renderer with pooled particles, floating popups,
 * Golden crop highlights, watering can animation, and ambient meadow butterflies.
 */
class GardenWorldRenderer(
    private val sprites: GardenSprites,
) {
    private class Particle {
        var active = false
        var x = 0f
        var y = 0f
        var vx = 0f
        var vy = 0f
        var size = 4f
        var life = 0f
        var maxLife = 0.5f
        val color = Color(1f, 1f, 1f, 1f)
    }

    private class FloatingPopup {
        var active = false
        var x = 0f
        var y = 0f
        var vy = 42f
        var life = 0f
        var maxLife = 1.1f
        var text = ""
        val color = Color(1f, 1f, 1f, 1f)
    }

    private class Butterfly(
        var baseX: Float,
        var baseY: Float,
        var phase: Float,
        var radiusX: Float,
        var radiusY: Float,
        var speed: Float,
    )

    private val rng = Random(77)
    private val plotPopTimers = FloatArray(PlantCatalog.PLOT_COUNT)
    private var activeWaterPlot = -1
    private var waterCanTimer = 0f
    private var elapsed = 0f

    private val particles = Array(96) { Particle() }
    private val popups = Array(16) { FloatingPopup() }
    private val butterflies = arrayOf(
        Butterfly(baseX = 95f, baseY = 762f, phase = 0.3f, radiusX = 52f, radiusY = 18f, speed = 0.9f),
        Butterfly(baseX = 435f, baseY = 742f, phase = 2.1f, radiusX = 46f, radiusY = 22f, speed = 0.75f),
        Butterfly(baseX = 270f, baseY = 220f, phase = 4.2f, radiusX = 68f, radiusY = 14f, speed = 0.85f),
    )

    private val scratchColor = Color()
    private val remainingLabels = RemainingTimeStringCache(PlantCatalog.PLOT_COUNT)
    private val goldenTint = Color(1f, 0.95f, 0.65f, 1f)
    private val matureTint = Color(0.92f, 0.96f, 0.88f, 1f)
    private val soilShadowColor = Color(0.05f, 0.04f, 0.03f, 0.45f)
    private val bedShadowColor = Color(0.04f, 0.03f, 0.02f, 0.55f)
    private val badgeBgColor = Color(0.067f, 0.094f, 0.173f, 0.90f)
    private val readyBgColor = Color(0.06f, 0.30f, 0.20f, 0.94f)
    private val goldenBgColor = Color(0.36f, 0.23f, 0.04f, 0.96f)
    private val waterBgColor = Color(0.07f, 0.25f, 0.42f, 0.94f)

    fun emitFromEvents(
        events: List<GardenEvent>,
        reducedMotion: Boolean,
        coinAnchorRect: HitRect = GardenLayout.hudCoinRect,
    ) {
        for (i in 0 until events.size) {
            when (val ev = events[i]) {
                is GardenEvent.PlotPlanted -> {
                    plotPopTimers[ev.plotIndex] = 1f
                    val rect = GardenLayout.plotRects[ev.plotIndex]
                    if (!reducedMotion) {
                        spawnBurst(rect.centerX, rect.centerY - 12f, 8, Color.valueOf("A16207"))
                    }
                    val label = if (ev.usedFreeRecovery) "FREE" else "-${ev.costPaid}"
                    spawnPopup(rect.centerX, rect.y + rect.h - 14f, label, GameUiPalette.TEXT_PRIMARY)
                }
                is GardenEvent.PlotWatered -> {
                    plotPopTimers[ev.plotIndex] = 1f
                    activeWaterPlot = ev.plotIndex
                    waterCanTimer = if (reducedMotion) 0f else 0.70f
                    val rect = GardenLayout.plotRects[ev.plotIndex]
                    if (!reducedMotion) {
                        spawnBurst(rect.centerX, rect.centerY + 8f, 10, GameUiPalette.ACCENT_SKY)
                    }
                }
                is GardenEvent.WaterAllTriggered -> {
                    if (!reducedMotion) {
                        for (idx in ev.wateredPlotIndices) {
                            val rect = GardenLayout.plotRects[idx]
                            spawnBurst(rect.centerX, rect.centerY + 8f, 8, GameUiPalette.ACCENT_SKY)
                        }
                    }
                }
                is GardenEvent.PlotHarvested -> {
                    plotPopTimers[ev.plotIndex] = 1f
                    val rect = GardenLayout.plotRects[ev.plotIndex]
                    if (!reducedMotion) {
                        spawnBurst(
                            rect.centerX,
                            rect.centerY + 12f,
                            if (ev.isGolden) 22 else 14,
                            GameUiPalette.ACCENT_WARN,
                        )
                        spawnBurst(rect.centerX, rect.centerY + 12f, 8, GameUiPalette.ACCENT_PRIMARY)
                    }
                    val label = when {
                        ev.isGolden -> "+${ev.rewardCoins} GOLD!"
                        ev.isFirstDiscovery -> "+${ev.rewardCoins} NEW!"
                        else -> "+${ev.rewardCoins}"
                    }
                    val color = when {
                        ev.isGolden -> GameUiPalette.ACCENT_WARN
                        ev.isFirstDiscovery -> GameUiPalette.ACCENT_PRIMARY
                        else -> GameUiPalette.ACCENT_WARN
                    }
                    spawnPopup(rect.centerX, rect.y + rect.h - 10f, label, color)
                }
                is GardenEvent.HarvestAllTriggered -> {
                    spawnPopup(
                        coinAnchorRect.centerX,
                        coinAnchorRect.y - 10f,
                        "+${ev.totalCoins}",
                        GameUiPalette.ACCENT_WARN,
                    )
                }
                is GardenEvent.UpgradePurchased -> {
                    spawnPopup(
                        coinAnchorRect.centerX,
                        coinAnchorRect.y - 10f,
                        "-${ev.costPaid}",
                        GameUiPalette.ACCENT_PRIMARY,
                    )
                }
                is GardenEvent.MilestoneClaimed -> {
                    spawnPopup(
                        coinAnchorRect.centerX,
                        coinAnchorRect.y - 10f,
                        "+${ev.rewardCoins}",
                        GameUiPalette.ACCENT_WARN,
                    )
                }
                is GardenEvent.PlotBecameReady -> {
                    val rect = GardenLayout.plotRects[ev.plotIndex]
                    if (!reducedMotion) {
                        spawnBurst(rect.centerX, rect.centerY + 18f, 8, GameUiPalette.ACCENT_PRIMARY)
                    }
                }
                is GardenEvent.InsufficientCoins -> {
                    spawnPopup(
                        coinAnchorRect.centerX,
                        coinAnchorRect.y - 8f,
                        "Need ${ev.requiredCoins}",
                        GameUiPalette.ACCENT_DANGER,
                    )
                }
                is GardenEvent.GardenReset -> {
                    plotPopTimers.fill(0f)
                    activeWaterPlot = -1
                    waterCanTimer = 0f
                }
                is GardenEvent.PlotInspected,
                is GardenEvent.SeedSelected,
                is GardenEvent.MilestoneUnlocked,
                -> Unit
            }
        }
    }

    fun update(dt: Float, reducedMotion: Boolean) {
        if (!reducedMotion) {
            elapsed += dt
        }
        for (i in plotPopTimers.indices) {
            if (plotPopTimers[i] > 0f) {
                plotPopTimers[i] = (plotPopTimers[i] - dt * 2.6f).coerceAtLeast(0f)
            }
        }
        if (waterCanTimer > 0f) {
            waterCanTimer = (waterCanTimer - dt).coerceAtLeast(0f)
            if (waterCanTimer == 0f) activeWaterPlot = -1
        }
        for (p in particles) {
            if (!p.active) continue
            p.life += dt
            if (p.life >= p.maxLife) {
                p.active = false
                continue
            }
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.vy -= 140f * dt
        }
        for (pop in popups) {
            if (!pop.active) continue
            pop.life += dt
            if (pop.life >= pop.maxLife) {
                pop.active = false
                continue
            }
            pop.y += pop.vy * dt
        }
    }

    fun render(
        shapes: ShapeRenderer,
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        sim: GardenSimulation,
        snapshot: GardenFrameSnapshot,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
        reducedMotion: Boolean,
    ) {
        // 1. Cover-aspect full-bleed 16-bit meadow backdrop
        batch.begin()
        batch.setColor(0.95f, 0.95f, 0.92f, 1f)
        val tex = sprites.backdrop
        val scale = max(worldW / tex.width.toFloat(), worldH / tex.height.toFloat())
        val drawW = tex.width * scale
        val drawH = tex.height * scale
        batch.draw(
            tex,
            leftX + (worldW - drawW) * 0.5f,
            bottomY + (worldH - drawH) * 0.5f,
            drawW,
            drawH,
        )
        batch.setColor(Color.WHITE)
        batch.end()

        // 2. Raised wooden garden bed border + plot shadows
        val bed = GardenLayout.bedBounds
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, bed.x - 4f, bed.y - 8f, bed.w + 8f, bed.h + 10f, 22f, bedShadowColor,
        )
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, bed.x, bed.y, bed.w, bed.h, 20f, GameUiPalette.WOOD_FRAME,
        )
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, bed.x + 5f, bed.y + 5f, bed.w - 10f, bed.h - 10f, 16f, GameUiPalette.WOOD_HIGHLIGHT,
        )
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, bed.x + 10f, bed.y + 10f, bed.w - 20f, bed.h - 20f, 12f,
            scratchColor.set(0.20f, 0.14f, 0.09f, 0.92f),
        )
        for (i in 0 until PlantCatalog.PLOT_COUNT) {
            val r = GardenLayout.plotRects[i]
            GameUiPrimitives.drawRoundedRectFilled(
                shapes, r.x + 3f, r.y - 4f, r.w - 6f, r.h, 12f, soilShadowColor,
            )
        }
        shapes.end()

        // 3. Soil plots, plants, watering can, and butterflies
        val freeRecoveryCarrot = snapshot.freeRecoveryActive &&
            sim.state.selectedPlant == PlantCatalog.RECOVERY_PLANT
        val canIcon = if (sim.upgrades.waterAllUnlocked) sprites.goldCan else sprites.wateringCan

        batch.begin()
        for (i in 0 until PlantCatalog.PLOT_COUNT) {
            val plot = sim.state.plots[i]
            val stage = snapshot.plotStages[i]
            val r = GardenLayout.plotRects[i]

            val soilTex = sprites.soil(plot.isWatered)
            batch.setColor(Color.WHITE)
            batch.draw(soilTex, r.x, r.y, r.w, r.h)

            val plantType = plot.plantType
            if (plantType != null && stage != PlotStage.EMPTY) {
                val plantTex = sprites.plantSprite(plantType, stage)
                if (plantTex != null) {
                    val pop = plotPopTimers[i]
                    val popScale = if (!reducedMotion && pop > 0f) {
                        1f + sin(pop * PI).toFloat() * 0.22f
                    } else {
                        1f
                    }
                    val stageScale = when (stage) {
                        PlotStage.PLANTED_SEED -> 0.44f
                        PlotStage.SPROUT -> 0.54f
                        PlotStage.GROWING -> 0.68f
                        PlotStage.MATURE -> 0.72f
                        PlotStage.READY_TO_HARVEST -> 0.84f
                        PlotStage.EMPTY -> 0f
                    }
                    val bobY = if (!reducedMotion && stage == PlotStage.READY_TO_HARVEST) {
                        sin(elapsed * 3.6f + i * 0.7f) * 3.5f
                    } else {
                        0f
                    }
                    val swayDeg = if (!reducedMotion && stage != PlotStage.PLANTED_SEED) {
                        sin(elapsed * 2.2f + i * 0.9f) * 3.2f
                    } else {
                        0f
                    }
                    val targetH = r.h * stageScale * popScale
                    val aspect = plantTex.width.toFloat() / plantTex.height.toFloat().coerceAtLeast(1f)
                    val targetW = targetH * aspect
                    val drawX = r.centerX - targetW * 0.5f
                    val drawY = r.centerY - targetH * 0.44f + bobY

                    if (plot.isGolden &&
                        (stage == PlotStage.MATURE || stage == PlotStage.READY_TO_HARVEST)
                    ) {
                        batch.setColor(goldenTint)
                    } else if (stage == PlotStage.MATURE) {
                        batch.setColor(matureTint)
                    } else {
                        batch.setColor(Color.WHITE)
                    }
                    batch.draw(
                        plantTex,
                        drawX,
                        drawY,
                        targetW * 0.5f,
                        targetH * 0.15f,
                        targetW,
                        targetH,
                        1f,
                        1f,
                        swayDeg,
                        0,
                        0,
                        plantTex.width,
                        plantTex.height,
                        false,
                        false,
                    )
                    batch.setColor(Color.WHITE)
                }

                if (stage == PlotStage.PLANTED_SEED) {
                    val canBob = if (reducedMotion) 0f else sin(elapsed * 4.5f + i) * 3f
                    val iconH = 38f
                    val iconW = iconH * (canIcon.width.toFloat() / canIcon.height.toFloat())
                    batch.draw(
                        canIcon,
                        r.x + r.w - iconW - 6f,
                        r.y + r.h - iconH - 6f + canBob,
                        iconW,
                        iconH,
                    )
                }
            }
        }

        if (activeWaterPlot in 0 until PlantCatalog.PLOT_COUNT && waterCanTimer > 0f) {
            val targetRect = GardenLayout.plotRects[activeWaterPlot]
            val iconH = 68f
            val iconW = iconH * (canIcon.width.toFloat() / canIcon.height.toFloat())
            val tilt = 16f + sin((1f - waterCanTimer / 0.70f) * PI).toFloat() * 14f
            batch.draw(
                canIcon,
                targetRect.centerX + 4f,
                targetRect.centerY + 12f,
                iconW * 0.3f,
                iconH * 0.3f,
                iconW,
                iconH,
                1f,
                1f,
                tilt,
                0,
                0,
                canIcon.width,
                canIcon.height,
                false,
                false,
            )
        }

        if (!reducedMotion) {
            val bfTex = sprites.butterfly
            for (b in butterflies) {
                val t = elapsed * b.speed + b.phase
                val bx = b.baseX + sin(t) * b.radiusX
                val by = b.baseY + sin(t * 2f) * b.radiusY
                val flap = 0.75f + 0.25f * absSin(t * 11f)
                val bw = 26f * flap
                val bh = 24f
                val angle = cos(t) * 18f
                batch.draw(
                    bfTex,
                    bx - bw * 0.5f,
                    by - bh * 0.5f,
                    bw * 0.5f,
                    bh * 0.5f,
                    bw,
                    bh,
                    1f,
                    1f,
                    angle,
                    0,
                    0,
                    bfTex.width,
                    bfTex.height,
                    false,
                    false,
                )
            }
        }
        batch.end()

        // 4. Plot highlights, unified progress capsules, badge backgrounds, and particles
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        for (i in 0 until PlantCatalog.PLOT_COUNT) {
            val plot = sim.state.plots[i]
            val stage = snapshot.plotStages[i]
            val progress = snapshot.plotProgress[i]
            val r = GardenLayout.plotRects[i]

            when (stage) {
                PlotStage.EMPTY -> {
                    if (freeRecoveryCarrot) {
                        GameUiPrimitives.drawRoundedRectFilled(
                            shapes, r.centerX - 30f, r.y + 8f, 60f, 22f, 8f, readyBgColor,
                        )
                    }
                }
                PlotStage.PLANTED_SEED -> {
                    GameUiPrimitives.drawRoundedRectFilled(
                        shapes, r.centerX - 38f, r.y + 8f, 76f, 22f, 8f, waterBgColor,
                    )
                }
                PlotStage.SPROUT, PlotStage.GROWING, PlotStage.MATURE -> {
                    if (plot.isGolden) {
                        scratchColor.set(GameUiPalette.ACCENT_WARN.r, GameUiPalette.ACCENT_WARN.g, GameUiPalette.ACCENT_WARN.b, 0.55f)
                        shapes.color = scratchColor
                        shapes.rect(r.x + 2f, r.y + 2f, r.w - 4f, 2f)
                        shapes.rect(r.x + 2f, r.y + r.h - 4f, r.w - 4f, 2f)
                        shapes.rect(r.x + 2f, r.y + 2f, 2f, r.h - 4f)
                        shapes.rect(r.x + r.w - 4f, r.y + 2f, 2f, r.h - 4f)
                    }
                    GameUiPrimitives.drawRoundedRectFilled(
                        shapes, r.x + 10f, r.y + 6f, r.w - 20f, 28f, 8f, badgeBgColor,
                    )
                    val barW = r.w - 36f
                    val barX = r.x + 18f
                    val barY = r.y + 10f
                    shapes.color = GameUiPalette.BORDER_SUBTLE
                    shapes.rect(barX, barY, barW, 4f)
                    shapes.color = if (plot.isGolden) GameUiPalette.ACCENT_WARN else GameUiPalette.ACCENT_PRIMARY
                    shapes.rect(barX, barY, barW * progress.coerceIn(0.03f, 1f), 4f)
                }
                PlotStage.READY_TO_HARVEST -> {
                    val pulse = if (reducedMotion) 0.85f else (0.55f + 0.45f * sin(elapsed * 4.5f + i))
                    scratchColor.set(
                        GameUiPalette.ACCENT_WARN.r,
                        GameUiPalette.ACCENT_WARN.g,
                        GameUiPalette.ACCENT_WARN.b,
                        if (plot.isGolden) 0.70f + 0.30f * pulse else 0.45f + 0.40f * pulse,
                    )
                    shapes.color = scratchColor
                    val thickness = if (plot.isGolden) 4f else 3f
                    shapes.rect(r.x + 2f, r.y + 2f, r.w - 4f, thickness)
                    shapes.rect(r.x + 2f, r.y + r.h - 2f - thickness, r.w - 4f, thickness)
                    shapes.rect(r.x + 2f, r.y + 2f, thickness, r.h - 4f)
                    shapes.rect(r.x + r.w - 2f - thickness, r.y + 2f, thickness, r.h - 4f)
                    GameUiPrimitives.drawRoundedRectFilled(
                        shapes,
                        r.centerX - 46f,
                        r.y + 8f,
                        92f,
                        23f,
                        8f,
                        if (plot.isGolden) goldenBgColor else readyBgColor,
                    )
                }
            }
        }

        for (p in particles) {
            if (!p.active) continue
            val alpha = (1f - p.life / p.maxLife).coerceIn(0f, 1f)
            scratchColor.set(p.color.r, p.color.g, p.color.b, alpha)
            shapes.color = scratchColor
            shapes.circle(p.x, p.y, p.size * (0.5f + 0.5f * alpha), 8)
        }
        shapes.end()

        // 5. Plot labels + floating reward popups
        batch.begin()
        for (i in 0 until PlantCatalog.PLOT_COUNT) {
            val plot = sim.state.plots[i]
            val stage = snapshot.plotStages[i]
            val r = GardenLayout.plotRects[i]
            when (stage) {
                PlotStage.EMPTY -> {
                    if (freeRecoveryCarrot) {
                        GameUiPrimitives.drawCenteredText(
                            batch, font, layout, "FREE",
                            r.centerX, r.y + 19f, 0.36f, GameUiPalette.ACCENT_SUCCESS,
                        )
                    }
                }
                PlotStage.PLANTED_SEED -> {
                    GameUiPrimitives.drawCenteredText(
                        batch, font, layout, "WATER",
                        r.centerX, r.y + 19f, 0.36f, GameUiPalette.ACCENT_SKY,
                    )
                }
                PlotStage.SPROUT, PlotStage.GROWING, PlotStage.MATURE -> {
                    GameUiPrimitives.drawCenteredText(
                        batch, font, layout, remainingLabels.labelFor(i, snapshot.plotRemainingMs[i]),
                        r.centerX, r.y + 24f, 0.34f,
                        if (plot.isGolden) GameUiPalette.ACCENT_WARN else GameUiPalette.TEXT_PRIMARY,
                    )
                }
                PlotStage.READY_TO_HARVEST -> {
                    GameUiPrimitives.drawCenteredText(
                        batch, font, layout, if (plot.isGolden) "GOLD 2X!" else "READY!",
                        r.centerX, r.y + 19f, 0.36f, GameUiPalette.ACCENT_WARN,
                    )
                }
            }
        }

        for (pop in popups) {
            if (!pop.active) continue
            val alpha = (1f - pop.life / pop.maxLife).coerceIn(0f, 1f)
            scratchColor.set(pop.color.r, pop.color.g, pop.color.b, alpha)
            GameUiPrimitives.drawCenteredText(
                batch, font, layout, pop.text, pop.x, pop.y, 0.46f, scratchColor,
            )
        }
        batch.end()
    }

    private fun spawnBurst(x: Float, y: Float, count: Int, color: Color) {
        var spawned = 0
        for (p in particles) {
            if (p.active) continue
            p.active = true
            p.x = x
            p.y = y
            val angle = rng.nextFloat() * 2f * PI.toFloat()
            val speed = 45f + rng.nextFloat() * 95f
            p.vx = cos(angle) * speed
            p.vy = sin(angle) * speed + 50f
            p.size = 3.2f + rng.nextFloat() * 3.0f
            p.life = 0f
            p.maxLife = 0.35f + rng.nextFloat() * 0.25f
            p.color.set(color)
            spawned++
            if (spawned >= count) break
        }
    }

    private fun spawnPopup(x: Float, y: Float, text: String, color: Color) {
        for (pop in popups) {
            if (pop.active) continue
            pop.active = true
            pop.x = x
            pop.y = y
            pop.vy = 38f
            pop.life = 0f
            pop.maxLife = 1.05f
            pop.text = text
            pop.color.set(color)
            return
        }
    }

    private fun absSin(v: Float): Float {
        val s = sin(v)
        return if (s < 0f) -s else s
    }
}
