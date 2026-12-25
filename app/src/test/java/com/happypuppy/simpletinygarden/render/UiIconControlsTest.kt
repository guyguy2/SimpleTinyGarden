package com.happypuppy.simpletinygarden.render

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class UiIconControlsTest {

    private fun resolveFile(relPath: String): File {
        val candidates = listOf(File(relPath), File("app/$relPath"))
        return candidates.firstOrNull { it.exists() }
            ?: error("$relPath not found from ${File(".").absolutePath}")
    }

    private fun rectGap(a: HitRect, b: HitRect): Float {
        val dx = maxOf(0f, b.x - (a.x + a.w), a.x - (b.x + b.w))
        val dy = maxOf(0f, b.y - (a.y + a.h), a.y - (b.y + b.h))
        return maxOf(dx, dy)
    }

    @Test
    fun registryIsPureKotlinWithNoAndroidOrGdxImports() {
        val src = resolveFile("src/main/java/com/happypuppy/simpletinygarden/render/GardenUiControls.kt").readText()
        assertFalse("GardenUiControls.kt must not import android.*", src.contains("import android."))
        assertFalse("GardenUiControls.kt must not import com.badlogic.gdx.*", src.contains("import com.badlogic.gdx."))
    }

    @Test
    fun allControlsHaveUniqueIdsContentDescriptionsAndTouchTargetFloor() {
        val controls = GardenUiControls.ALL
        val ids = controls.map { it.id }
        assertEquals("Control IDs must be unique", ids.size, ids.toSet().size)
        assertTrue("Registry must cover all screens", controls.size >= 18)

        for (spec in controls) {
            val r = spec.bounds
            assertTrue("${spec.id} contentDescription must be non-blank", spec.contentDescription.isNotBlank())
            assertTrue("${spec.id} width ${r.w} >= ${GardenUiControls.MIN_TOUCH_TARGET}", r.w >= GardenUiControls.MIN_TOUCH_TARGET)
            assertTrue("${spec.id} height ${r.h} >= ${GardenUiControls.MIN_TOUCH_TARGET}", r.h >= GardenUiControls.MIN_TOUCH_TARGET)
            assertTrue("${spec.id} inside 540x960 world", r.x >= 0f && r.x + r.w <= GardenLayout.WORLD_W && r.y >= 0f && r.y + r.h <= GardenLayout.WORLD_H)
        }
    }

    @Test
    fun toggleRowsDeclareVisualToggleStateAndSiblingControlsMaintain8UnitGap() {
        val toggleIds = GardenUiControls.ALL.filter { it.hasToggleVisualState }.map { it.id }.toSet()
        assertEquals(
            setOf("settings_sound", "settings_music", "settings_haptics", "settings_reduced_motion"),
            toggleIds,
        )

        val byScreen = GardenUiControls.ALL.groupBy { it.screen }
        for ((screen, items) in byScreen) {
            for (i in items.indices) {
                for (j in i + 1 until items.size) {
                    val a = items[i]
                    val b = items[j]
                    val gap = rectGap(a.bounds, b.bounds)
                    assertTrue(
                        "$screen: ${a.id} vs ${b.id} gap=$gap must be >= ${GardenUiControls.MIN_GAP}",
                        gap >= GardenUiControls.MIN_GAP - 0.01f,
                    )
                }
            }
        }
    }

    @Test
    fun hudSettingsAndSeedPagersUseVectorIconsInsteadOfAsciiOrMenuText() {
        val hudSrc = resolveFile("src/main/java/com/happypuppy/simpletinygarden/ui/GardenHudAndModals.kt").readText()
        assertFalse("HUD must use gear icon instead of MENU text", hudSrc.contains("\"MENU\""))
        assertFalse("Seed bar must use chevron icon instead of raw <", hudSrc.contains("\"<\""))
        assertFalse("Seed bar must use chevron icon instead of raw >", hudSrc.contains("\">\""))
        assertFalse("Shop pager must use vector chevron instead of '< PREV'", hudSrc.contains("\"< PREV\""))
        assertFalse("Shop pager must use vector chevron instead of 'NEXT >'", hudSrc.contains("\"NEXT >\""))
    }
}
