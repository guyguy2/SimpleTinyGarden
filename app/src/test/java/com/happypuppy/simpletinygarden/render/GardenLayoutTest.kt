package com.happypuppy.simpletinygarden.render

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GardenLayoutTest {
    private val minWorldFor48dpOnPixel10: Float =
        GardenLayout.MIN_TOUCH_TARGET_DP * (GardenLayout.WORLD_W / GardenLayout.PIXEL_10_WIDTH_DP)

    private fun overlaps(a: HitRect, b: HitRect): Boolean =
        a.x < b.x + b.w && a.x + a.w > b.x && a.y < b.y + b.h && a.y + a.h > b.y

    private fun insideWorld(r: HitRect): Boolean =
        r.x >= 0f && r.y >= 0f && r.x + r.w <= GardenLayout.WORLD_W && r.y + r.h <= GardenLayout.WORLD_H

    private fun assertPhysical48dpFloor(label: String, r: HitRect) {
        val wDp = r.w * (GardenLayout.PIXEL_10_WIDTH_DP / GardenLayout.WORLD_W)
        val hDp = r.h * (GardenLayout.PIXEL_10_WIDTH_DP / GardenLayout.WORLD_W)
        assertTrue(
            "$label: expected >= 48dp (${minWorldFor48dpOnPixel10}u) touch width, was ${r.w}u (${wDp}dp)",
            r.w >= minWorldFor48dpOnPixel10,
        )
        assertTrue(
            "$label: expected >= 48dp (${minWorldFor48dpOnPixel10}u) touch height, was ${r.h}u (${hDp}dp)",
            r.h >= minWorldFor48dpOnPixel10,
        )
    }

    @Test
    fun allInteractiveRectsMeetTouchMinimumStayInBoundsAndNeverOverlap() {
        val allInteractive = GardenLayout.plotRects + GardenLayout.defaultChrome.allInteractiveRects

        for (r in allInteractive) {
            assertPhysical48dpFloor("Main screen $r", r)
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
    fun allModalTargetsMeetPhysical48dpFloorStayInCardAndNeverOverlap() {
        val modals = listOf(
            "Ready" to (ReadyModalLayout.card to ReadyModalLayout.interactiveRects),
            "Paused" to (PausedModalLayout.card to PausedModalLayout.interactiveRects),
            "Shop (Seeds)" to (ShopModalLayout.card to ShopModalLayout.seedTabInteractiveRects),
            "Shop (Upgrades)" to (ShopModalLayout.card to ShopModalLayout.upgradeTabInteractiveRects),
            "Collection" to (CollectionModalLayout.card to CollectionModalLayout.interactiveRects),
            "Milestones" to (MilestonesModalLayout.card to MilestonesModalLayout.interactiveRects),
            "Settings" to (SettingsModalLayout.card to SettingsModalLayout.interactiveRects),
            "ConfirmReset" to (ConfirmResetModalLayout.card to ConfirmResetModalLayout.interactiveRects),
            "About" to (AboutModalLayout.card to AboutModalLayout.interactiveRects),
        )
        for ((name, pair) in modals) {
            val (card, rects) = pair
            assertTrue("$name card inside 540x960 world: $card", insideWorld(card))
            for (r in rects) {
                assertPhysical48dpFloor("$name $r", r)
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

    @Test
    fun confirmResetButtonsNeverOverlapSettingsResetGardenRow() {
        assertFalse(
            "Rapid double-tap on Reset Garden must not hit Confirm Reset button: " +
                "${SettingsModalLayout.resetGardenRow} vs ${ConfirmResetModalLayout.confirmButton}",
            overlaps(SettingsModalLayout.resetGardenRow, ConfirmResetModalLayout.confirmButton),
        )
        assertFalse(
            "Rapid double-tap on Reset Garden must not accidentally hit Cancel button: " +
                "${SettingsModalLayout.resetGardenRow} vs ${ConfirmResetModalLayout.cancelButton}",
            overlaps(SettingsModalLayout.resetGardenRow, ConfirmResetModalLayout.cancelButton),
        )
    }

    @Test
    fun safeAreaInsetsKeepHudAndSeedBarInsideCutoutAndGestureBoundsWithoutOverlap() {
        val cases = listOf(
            "Pixel 10 20:9 cutout + gesture edges" to GardenLayout.computeSafeAreaInsetsFromPixels(
                screenWidthPx = 1080,
                screenHeightPx = 2424,
                visibleLeftX = 0f,
                visibleBottomY = -126f,
                worldW = 540f,
                worldH = 1212f,
                leftPx = 79,
                topPx = 136,
                rightPx = 79,
                bottomPx = 84,
            ),
            "16:9 phone with top cutout, bottom nav bar, and side gesture zones" to
                GardenLayout.computeSafeAreaInsetsFromPixels(
                    screenWidthPx = 1080,
                    screenHeightPx = 1920,
                    visibleLeftX = 0f,
                    visibleBottomY = 0f,
                    worldW = 540f,
                    worldH = 960f,
                    leftPx = 72,
                    topPx = 120,
                    rightPx = 72,
                    bottomPx = 84,
                ),
            "Maximum clamped safe-area insets" to SafeAreaInsets(
                left = GardenLayout.MAX_HORIZONTAL_SAFE_INSET,
                top = GardenLayout.MAX_TOP_SAFE_INSET,
                right = GardenLayout.MAX_HORIZONTAL_SAFE_INSET,
                bottom = GardenLayout.MAX_BOTTOM_SAFE_INSET,
            ),
        )

        for ((label, insets) in cases) {
            val chrome = GardenLayout.computeSafeChrome(insets)
            val safeMinX = insets.left
            val safeMaxX = GardenLayout.WORLD_W - insets.right
            val safeMinY = insets.bottom
            val safeMaxY = GardenLayout.WORLD_H - insets.top

            val chromeRects = chrome.allInteractiveRects + listOf(chrome.statusBannerRect, chrome.seedBarBounds)
            for (r in chromeRects) {
                assertTrue("$label: $r left < safeMinX ($safeMinX)", r.x >= safeMinX - 0.01f)
                assertTrue("$label: $r right > safeMaxX ($safeMaxX)", r.x + r.w <= safeMaxX + 0.01f)
                assertTrue("$label: $r bottom < safeMinY ($safeMinY)", r.y >= safeMinY - 0.01f)
                assertTrue("$label: $r top > safeMaxY ($safeMaxY)", r.y + r.h <= safeMaxY + 0.01f)
            }
            assertTrue("$label: HUD bar top exceeds safeMaxY", chrome.hudBarY + chrome.hudBarH <= safeMaxY + 0.01f)

            val allInteractive = GardenLayout.plotRects + chrome.allInteractiveRects
            for (r in allInteractive) {
                assertPhysical48dpFloor("$label $r", r)
                assertTrue("$label: $r outside world", insideWorld(r))
            }
            for (i in allInteractive.indices) {
                for (j in i + 1 until allInteractive.size) {
                    assertFalse(
                        "$label: overlapped ${allInteractive[i]} vs ${allInteractive[j]}",
                        overlaps(allInteractive[i], allInteractive[j]),
                    )
                }
            }
            assertFalse("$label: status banner overlaps bedBounds", overlaps(chrome.statusBannerRect, GardenLayout.bedBounds))
            assertFalse("$label: waterAll overlaps bedBounds", overlaps(chrome.waterAllBtnRect, GardenLayout.bedBounds))
            assertFalse("$label: harvestAll overlaps bedBounds", overlaps(chrome.harvestAllBtnRect, GardenLayout.bedBounds))
            assertFalse("$label: seedBar overlaps bedBounds", overlaps(chrome.seedBarBounds, GardenLayout.bedBounds))
        }
    }
}
