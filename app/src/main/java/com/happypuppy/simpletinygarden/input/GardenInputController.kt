package com.happypuppy.simpletinygarden.input

import com.badlogic.gdx.Input
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.viewport.Viewport
import com.happypuppy.simpletinygarden.domain.model.PlantCatalog
import com.happypuppy.simpletinygarden.domain.time.TimeProvider
import com.happypuppy.simpletinygarden.render.GardenLayout
import com.happypuppy.simpletinygarden.sim.GamePhase
import com.happypuppy.simpletinygarden.sim.GardenSimulation
import com.happypuppy.simpletinygarden.ui.GardenHudAndModals

/**
 * Unprojects touch coordinates to Y-up virtual world units and enforces strict modal input isolation.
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

    override fun touchDown(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
        if (pointer != 0) return false
        viewport.unproject(scratch.set(screenX.toFloat(), screenY.toFloat()))
        val wx = scratch.x
        val wy = scratch.y

        // Modal overlays and top/bottom HUD always consume touches before plots underneath.
        if (ui.handleTouch(wx, wy, sim)) {
            return true
        }

        if (sim.phase == GamePhase.PLAYING && !ui.hasModalOpen) {
            for (i in 0 until PlantCatalog.PLOT_COUNT) {
                if (GardenLayout.plotRects[i].contains(wx, wy)) {
                    sim.tapPlot(i, timeProvider.nowEpochMs())
                    onStateMutated()
                    return true
                }
            }
        }
        return true
    }

    override fun keyDown(keycode: Int): Boolean {
        if (keycode == Input.Keys.BACK || keycode == Input.Keys.ESCAPE) {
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
                else -> -1
            }
            if (digitIdx in PlantCatalog.plants.indices) {
                sim.selectSeed(PlantCatalog.plants[digitIdx].type)
                onStateMutated()
                return true
            }
        }
        return false
    }
}
