package com.happypuppy.simpletinygarden.input

import com.badlogic.gdx.Input
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.viewport.Viewport
import com.happypuppy.simpletinygarden.domain.engine.PlotTapAction
import com.happypuppy.simpletinygarden.domain.model.PlantCatalog
import com.happypuppy.simpletinygarden.domain.time.TimeProvider
import com.happypuppy.simpletinygarden.render.GardenLayout
import com.happypuppy.simpletinygarden.sim.GamePhase
import com.happypuppy.simpletinygarden.sim.GardenSimulation
import com.happypuppy.simpletinygarden.ui.GardenHudAndModals

/**
 * Unprojects touch coordinates to Y-up virtual world units, supports drag-to-plant/water/harvest
 * gestures across the 3x3 bed, and enforces strict modal input isolation.
 */
class GardenInputController(
    private val viewport: Viewport,
    private val sim: GardenSimulation,
    private val ui: GardenHudAndModals,
    private val timeProvider: TimeProvider,
    private val onStateMutated: () -> Unit,
    private val onBackPressed: () -> Unit,
) : InputAdapter() {
    private val scratch = Vector2()
    private var activeDragAction: PlotTapAction? = null
    private val visitedInDrag = BooleanArray(PlantCatalog.PLOT_COUNT)

    override fun touchDown(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
        if (pointer != 0) return false
        clearDragState()
        viewport.unproject(scratch.set(screenX.toFloat(), screenY.toFloat()))
        val wx = scratch.x
        val wy = scratch.y

        // Modal overlays, HUD, Quick Actions, and Quick Seed Bar consume touches before plots.
        if (ui.handleTouch(wx, wy, sim)) {
            return true
        }

        if (sim.phase == GamePhase.PLAYING && !ui.hasModalOpen) {
            val nowMs = timeProvider.nowEpochMs()
            for (i in 0 until PlantCatalog.PLOT_COUNT) {
                if (GardenLayout.plotRects[i].contains(wx, wy)) {
                    val action = sim.rules.determineTapAction(
                        plot = sim.state.plots[i],
                        nowEpochMs = nowMs,
                        durationMultiplier = sim.upgrades.durationMultiplier,
                    )
                    sim.tapPlot(i, nowMs)
                    onStateMutated()
                    if (action == PlotTapAction.PLANT ||
                        action == PlotTapAction.WATER ||
                        action == PlotTapAction.HARVEST
                    ) {
                        activeDragAction = action
                        visitedInDrag[i] = true
                    }
                    return true
                }
            }
        }
        return true
    }

    override fun touchDragged(screenX: Int, screenY: Int, pointer: Int): Boolean {
        if (pointer != 0) return false
        val dragAction = activeDragAction ?: return false
        if (sim.phase != GamePhase.PLAYING || ui.hasModalOpen) {
            clearDragState()
            return false
        }
        viewport.unproject(scratch.set(screenX.toFloat(), screenY.toFloat()))
        val wx = scratch.x
        val wy = scratch.y
        val nowMs = timeProvider.nowEpochMs()

        for (i in 0 until PlantCatalog.PLOT_COUNT) {
            if (visitedInDrag[i]) continue
            if (GardenLayout.plotRects[i].contains(wx, wy)) {
                visitedInDrag[i] = true
                val plotAction = sim.rules.determineTapAction(
                    plot = sim.state.plots[i],
                    nowEpochMs = nowMs,
                    durationMultiplier = sim.upgrades.durationMultiplier,
                )
                if (plotAction == dragAction) {
                    sim.tapPlot(i, nowMs)
                    onStateMutated()
                }
                return true
            }
        }
        return false
    }

    override fun touchUp(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
        if (pointer == 0) clearDragState()
        return false
    }

    override fun touchCancelled(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
        if (pointer == 0) clearDragState()
        return false
    }

    override fun keyDown(keycode: Int): Boolean {
        if (keycode == Input.Keys.BACK || keycode == Input.Keys.ESCAPE) {
            clearDragState()
            onBackPressed()
            return true
        }
        if (sim.phase == GamePhase.PLAYING && !ui.hasModalOpen) {
            val digitIdx = when (keycode) {
                Input.Keys.NUM_1 -> 0
                Input.Keys.NUM_2 -> 1
                Input.Keys.NUM_3 -> 2
                Input.Keys.NUM_4 -> 3
                Input.Keys.NUM_5 -> 4
                Input.Keys.NUM_6 -> 5
                Input.Keys.NUM_7 -> 6
                Input.Keys.NUM_8 -> 7
                else -> -1
            }
            if (digitIdx in PlantCatalog.plants.indices) {
                val plant = PlantCatalog.plants[digitIdx].type
                sim.selectSeed(plant)
                ui.syncSeedPageFor(plant)
                onStateMutated()
                return true
            }
        }
        return false
    }

    private fun clearDragState() {
        activeDragAction = null
        visitedInDrag.fill(false)
    }
}
