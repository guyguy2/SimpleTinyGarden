package com.happypuppy.simpletinygarden.render

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GardenLayoutTest {
    private fun overlaps(a: HitRect, b: HitRect): Boolean =
        a.x < b.x + b.w && a.x + a.w > b.x && a.y < b.y + b.h && a.y + a.h > b.y

    private fun insideWorld(r: HitRect): Boolean =
        r.x >= 0f && r.y >= 0f && r.x + r.w <= GardenLayout.WORLD_W && r.y + r.h <= GardenLayout.WORLD_H

    @Test
    fun allInteractiveRectsMeetTouchMinimumStayInBoundsAndNeverOverlap() {
        val hudButtons = listOf(
            GardenLayout.hudCoinRect,
            GardenLayout.hudShopRect,
            GardenLayout.hudCollectionRect,
            GardenLayout.hudMilestonesRect,
            GardenLayout.hudSettingsRect,
        )
        val quickActionButtons = listOf(
            GardenLayout.waterAllBtnRect,
            GardenLayout.harvestAllBtnRect,
        )
        val seedBarControls = listOf(
            GardenLayout.seedPrevPageRect,
            GardenLayout.seedNextPageRect,
        ) + GardenLayout.seedCardRects

        val allInteractive = GardenLayout.plotRects + hudButtons + quickActionButtons + seedBarControls

        for (r in allInteractive) {
            assertTrue("Expected >= 48 touch height for $r", r.h >= 48f)
            assertTrue("Expected >= 48 touch width for $r", r.w >= 48f)
            assertTrue("Expected rect inside 540x960 world: $r", insideWorld(r))
        }

        for (i in allInteractive.indices) {
            for (j in i + 1 until allInteractive.size) {
                assertFalse(
                    "Interactive rects overlapped: ${allInteractive[i]} vs ${allInteractive[j]}",
                    overlaps(allInteractive[i], allInteractive[j]),
                )
            }
        }
    }

    @Test
    fun settingsAndAboutModalTargetsMeetTouchMinimumStayInCardAndNeverOverlap() {
        val modals = listOf(
            "Settings" to (SettingsModalLayout.card to SettingsModalLayout.interactiveRects),
            "About" to (AboutModalLayout.card to AboutModalLayout.interactiveRects),
        )
        for ((name, pair) in modals) {
            val (card, rects) = pair
            assertTrue("$name card inside 540x960 world: $card", insideWorld(card))
            for (r in rects) {
                assertTrue("$name: expected >= 48 touch height for $r", r.h >= 48f)
                assertTrue("$name: expected >= 48 touch width for $r", r.w >= 48f)
                assertTrue(
                    "$name: expected $r inside card $card",
                    r.x >= card.x && r.y >= card.y && r.x + r.w <= card.x + card.w && r.y + r.h <= card.y + card.h,
                )
            }
            for (i in rects.indices) {
                for (j in i + 1 until rects.size) {
                    assertFalse("$name rects overlapped: ${rects[i]} vs ${rects[j]}", overlaps(rects[i], rects[j]))
                }
            }
        }
    }
}
