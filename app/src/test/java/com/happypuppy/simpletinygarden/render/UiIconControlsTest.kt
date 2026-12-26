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
        assertFalse("Shop pager must be icon-only without PREV label", hudSrc.contains("\"PREV\""))
        assertFalse("Shop pager must be icon-only without NEXT label", hudSrc.contains("\"NEXT\""))
        assertFalse("Modals must use top-right X close icon instead of CLOSE text bars", hudSrc.contains("\"CLOSE\""))
        assertFalse("Shop seeds must use padlock icon instead of NEED text", hudSrc.contains("\"NEED "))
        assertFalse("Shop upgrades must use coin/padlock icon instead of BUY text", hudSrc.contains("\"BUY "))
    }

    @Test
    fun shopCollectionAndMilestonesHaveTopRightCloseIconsWithSymmetricTitleClearance() {
        val fnt = resolveFile("src/main/assets/fonts/arcade_ui.fnt")
        val advances = HashMap<Char, Int>()
        fnt.readLines().filter { it.startsWith("char ") }.forEach { line ->
            val fields = line.split(Regex("\\s+")).mapNotNull { token ->
                val parts = token.split("=")
                if (parts.size == 2) parts[0] to parts[1] else null
            }.toMap()
            val id = fields["id"]?.toIntOrNull() ?: return@forEach
            advances[id.toChar()] = fields["xadvance"]?.toIntOrNull() ?: return@forEach
        }
        fun textWidth(text: String, scale: Float): Float =
            (text.sumOf { advances[it] ?: error("Glyph '$it' missing") } + 4) * scale

        data class ModalHeaderSpec(
            val name: String,
            val card: HitRect,
            val closeButton: HitRect,
            val title: String,
            val titleScale: Float,
            val titleCenterY: Float,
        )

        val headers = listOf(
            ModalHeaderSpec(
                "Shop", ShopModalLayout.card, ShopModalLayout.closeButton,
                "GARDEN SHOP", 0.66f, ShopModalLayout.titleCenterY,
            ),
            ModalHeaderSpec(
                "Collection", CollectionModalLayout.card, CollectionModalLayout.closeButton,
                "PLANT COLLECTION", 0.60f, CollectionModalLayout.titleCenterY,
            ),
            ModalHeaderSpec(
                "Milestones", MilestonesModalLayout.card, MilestonesModalLayout.closeButton,
                "GARDEN GOALS", 0.66f, MilestonesModalLayout.titleCenterY,
            ),
        )

        for (h in headers) {
            assertEquals("${h.name} close X width", GardenUiControls.MIN_TOUCH_TARGET, h.closeButton.w, 0.01f)
            assertEquals("${h.name} close X height", GardenUiControls.MIN_TOUCH_TARGET, h.closeButton.h, 0.01f)
            assertTrue("${h.name} close X must sit in upper-right quadrant", h.closeButton.x > h.card.centerX)
            assertTrue("${h.name} close X must sit in top half", h.closeButton.y > h.card.centerY)
            assertEquals("${h.name} title must align with close X centerY", h.closeButton.centerY, h.titleCenterY, 0.01f)

            val halfTitleW = textWidth(h.title, h.titleScale) * 0.5f
            val rightClearance = h.closeButton.x - (h.card.centerX + halfTitleW)
            val leftMargin = (h.card.centerX - halfTitleW) - h.card.x
            assertTrue("${h.name} title right clearance $rightClearance >= 12", rightClearance >= 12f)
            assertTrue("${h.name} title left margin $leftMargin >= 12", leftMargin >= 12f)
        }

        // Verify Shop shared header/tab controls keep >= 8 gap against Upgrade tab action buttons
        val sharedShop = listOf(ShopModalLayout.closeButton, ShopModalLayout.tabSeeds, ShopModalLayout.tabUpgrades)
        for (a in sharedShop) {
            for (b in ShopModalLayout.upgradeActionButtons) {
                val gap = rectGap(a, b)
                assertTrue("Shop shared vs upgrade action gap=$gap >= ${GardenUiControls.MIN_GAP}", gap >= GardenUiControls.MIN_GAP - 0.01f)
            }
        }
        // Verify Shop pager buttons are icon-only square 64x64 matching seed bar
        assertEquals(64f, ShopModalLayout.prevPageButton.w, 0.01f)
        assertEquals(64f, ShopModalLayout.nextPageButton.w, 0.01f)
    }
}
