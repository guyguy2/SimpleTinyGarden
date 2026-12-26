package com.happypuppy.simpletinygarden.render

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Guards the enlarged Settings and About modal typography (ticket #236): every scale must be
 * noticeably larger than its legacy value, still downsample the 36px atlas, and every string must
 * fit its container without overlapping neighbours, measured with real `arcade_ui.fnt` advances.
 */
class ModalTypographyTest {

    private class FontMetrics(val advances: Map<Char, Int>, val cellPx: Int, val fixedDigitAdvance: Int)

    private val metrics: FontMetrics by lazy { loadFont() }

    private fun loadFont(): FontMetrics {
        val fnt = listOf(
            File("src/main/assets/fonts/arcade_ui.fnt"),
            File("app/src/main/assets/fonts/arcade_ui.fnt"),
        ).firstOrNull { it.exists() } ?: error("arcade_ui.fnt not found from ${File(".").absolutePath}")
        val advances = HashMap<Char, Int>()
        var cellPx = 0
        fnt.readLines().filter { it.startsWith("char ") }.forEach { line ->
            val fields = line.split(Regex("\\s+")).mapNotNull { token ->
                val parts = token.split("=")
                if (parts.size == 2) parts[0] to parts[1] else null
            }.toMap()
            val id = fields["id"]?.toIntOrNull() ?: return@forEach
            advances[id.toChar()] = fields["xadvance"]?.toIntOrNull() ?: return@forEach
            cellPx = maxOf(cellPx, fields["height"]?.toIntOrNull() ?: 0)
        }
        // SimpleTinyGardenGdxGame calls setFixedWidthGlyphs("0123456789"): digits share the widest advance.
        val fixedDigit = ('0'..'9').maxOf { advances[it] ?: 0 }
        return FontMetrics(advances, cellPx, fixedDigit)
    }

    /** GlyphLayout width: advances plus the first/last glyph overhang (xoffset=-2, width=xadvance+4). */
    private fun textWidth(text: String, scale: Float): Float {
        val px = text.sumOf { ch ->
            if (ch.isDigit()) metrics.fixedDigitAdvance else metrics.advances[ch] ?: error("Glyph '$ch' missing")
        } + 4
        return px * scale
    }

    /** Glyph cell height that GameUiPrimitives.draw*Text centers on its Y coordinate. */
    private fun cellHeight(scale: Float): Float = metrics.cellPx * scale

    private fun centeredBox(text: String, centerX: Float, centerY: Float, scale: Float): HitRect {
        val w = textWidth(text, scale)
        val h = cellHeight(scale)
        return HitRect(centerX - w * 0.5f, centerY - h * 0.5f, w, h)
    }

    private fun leftBox(text: String, leftX: Float, centerY: Float, scale: Float): HitRect {
        val h = cellHeight(scale)
        return HitRect(leftX, centerY - h * 0.5f, textWidth(text, scale), h)
    }

    private fun rightBox(text: String, rightX: Float, centerY: Float, scale: Float): HitRect {
        val w = textWidth(text, scale)
        val h = cellHeight(scale)
        return HitRect(rightX - w, centerY - h * 0.5f, w, h)
    }

    private fun centeredIconAndTextBox(text: String, centerX: Float, centerY: Float, scale: Float): HitRect {
        val w = ModalTypography.BUTTON_ICON_W + ModalTypography.BUTTON_ICON_GAP + textWidth(text, scale)
        val h = cellHeight(scale)
        return HitRect(centerX - w * 0.5f, centerY - h * 0.5f, w, h)
    }

    private fun overlaps(a: HitRect, b: HitRect): Boolean =
        a.x < b.x + b.w && a.x + a.w > b.x && a.y < b.y + b.h && a.y + a.h > b.y

    private fun inside(inner: HitRect, outer: HitRect, pad: Float = 0f): Boolean =
        inner.x >= outer.x + pad && inner.y >= outer.y + pad &&
            inner.x + inner.w <= outer.x + outer.w - pad && inner.y + inner.h <= outer.y + outer.h - pad

    private fun assertNoOverlaps(tag: String, boxes: List<Pair<String, HitRect>>) {
        for (i in boxes.indices) {
            for (j in i + 1 until boxes.size) {
                assertFalse(
                    "$tag: '${boxes[i].first}' ${boxes[i].second} overlaps '${boxes[j].first}' ${boxes[j].second}",
                    overlaps(boxes[i].second, boxes[j].second),
                )
            }
        }
    }

    @Test
    fun modalScalesAreNoticeablyLargerThanLegacyAndStayCrisp() {
        // token to legacy scale before ticket #236
        val tokens = listOf(
            "SETTINGS_TITLE" to (ModalTypography.SETTINGS_TITLE to 0.70f),
            "SECTION_HEADER" to (ModalTypography.SECTION_HEADER to 0.34f),
            "ROW_LABEL" to (ModalTypography.ROW_LABEL to 0.44f),
            "ROW_VALUE" to (ModalTypography.ROW_VALUE to 0.44f),
            "ROW_TRAILING" to (ModalTypography.ROW_TRAILING to 0.40f),
            "PRIMARY_BUTTON" to (ModalTypography.PRIMARY_BUTTON to 0.52f),
            "ABOUT_APP_NAME" to (ModalTypography.ABOUT_APP_NAME to 0.56f),
            "ABOUT_VERSION" to (ModalTypography.ABOUT_VERSION to 0.37f),
            "ABOUT_TAGLINE" to (ModalTypography.ABOUT_TAGLINE to 0.39f),
            "ABOUT_TRUST" to (ModalTypography.ABOUT_TRUST to 0.36f),
            "ABOUT_LINK_BUTTON" to (ModalTypography.ABOUT_LINK_BUTTON to 0.44f),
        )
        for ((name, pair) in tokens) {
            val (scale, legacy) = pair
            assertTrue("$name $scale must be >= 20% larger than legacy $legacy", scale >= legacy * 1.20f)
            assertTrue("$name $scale must downsample the 36px atlas", scale <= 1.0f)
        }
        // Body labels reach ~16 sp on Pixel 10 (2 px per world unit, 420 dpi): 36 * scale * 2 / 2.625.
        val rowLabelSp = 36f * ModalTypography.ROW_LABEL * 2f / 2.625f
        assertTrue("Row labels should render near 16 sp, was $rowLabelSp", rowLabelSp >= 15.5f)
    }

    @Test
    fun settingsTextFitsRowsAndNeverOverlaps() {
        val l = SettingsModalLayout
        val rows = listOf(
            Triple(l.soundRow, "Sound Effects" to l.ROW_TEXT_INSET, "OFF" to ModalTypography.ROW_VALUE),
            Triple(l.musicRow, "Cozy Music" to l.ROW_TEXT_INSET, "OFF" to ModalTypography.ROW_VALUE),
            Triple(l.hapticsRow, "Haptics" to l.ROW_TEXT_INSET, "OFF" to ModalTypography.ROW_VALUE),
            // Worst-case system-locked Reduced Motion label ("ON (SYS)")
            Triple(l.reducedMotionRow, "Reduced Motion" to l.ROW_TEXT_INSET, "ON (SYS)" to ModalTypography.ROW_VALUE),
            Triple(l.resetGardenRow, "Reset Garden" to l.ROW_VALUE_INSET, "CLEAR" to ModalTypography.ROW_TRAILING),
            // Worst-case semver for the version suffix
            Triple(l.aboutRow, "About Simple Tiny Garden" to l.ROW_TEXT_INSET, "v10.10.10" to ModalTypography.ROW_TRAILING),
        )
        val boxes = mutableListOf<Pair<String, HitRect>>()
        for ((row, labelPair, trailing) in rows) {
            val (label, leftInset) = labelPair
            val (value, valueScale) = trailing
            val labelBox = leftBox(
                label, row.x + leftInset, ModalTypography.opticalCenterY(row.centerY, ModalTypography.ROW_LABEL),
                ModalTypography.ROW_LABEL,
            )
            val valueBox = rightBox(
                value, row.x + row.w - l.ROW_VALUE_INSET, ModalTypography.opticalCenterY(row.centerY, valueScale), valueScale,
            )
            assertTrue("'$label' cell must fit row $row", inside(labelBox, row))
            assertTrue("'$value' cell must fit row $row", inside(valueBox, row))
            assertTrue(
                "'$label' (${labelBox.x + labelBox.w}) must clear '$value' (${valueBox.x}) by >= 12",
                labelBox.x + labelBox.w <= valueBox.x - 12f,
            )
            assertTrue("Row $row needs >= 8 vertical padding around text", cellHeight(ModalTypography.ROW_LABEL) <= row.h - 8f)
            boxes += "row:$label" to row
        }

        val title = centeredBox("SETTINGS", l.card.centerX, l.titleCenterY, ModalTypography.SETTINGS_TITLE)
        val audioHeader = leftBox("AUDIO & FEEDBACK", l.headerX, l.audioHeaderCenterY, ModalTypography.SECTION_HEADER)
        val a11yHeader =
            leftBox("ACCESSIBILITY & DATA", l.headerX, l.accessibilityHeaderCenterY, ModalTypography.SECTION_HEADER)
        val done = centeredBox(
            "DONE", l.doneButton.centerX,
            ModalTypography.opticalCenterY(l.doneButton.centerY, ModalTypography.PRIMARY_BUTTON),
            ModalTypography.PRIMARY_BUTTON,
        )

        for ((name, box) in listOf("title" to title, "audio header" to audioHeader, "a11y header" to a11yHeader)) {
            assertTrue("$name $box must sit inside card ${l.card} with padding", inside(box, l.card, 12f))
            boxes += name to box
        }
        boxes += "close button" to l.closeButton
        assertTrue("DONE label $done must fit button ${l.doneButton}", inside(done, l.doneButton, 4f))
        boxes += "done button" to l.doneButton

        assertNoOverlaps("Settings", boxes)
    }

    @Test
    fun aboutTextFitsCardAndNeverOverlaps() {
        val l = AboutModalLayout
        val cx = l.card.centerX
        val logo = HitRect(cx - 40f, l.logoBottomY, 80f, l.LOGO_H)
        val name = centeredBox("SIMPLE TINY GARDEN", cx, l.appNameCenterY, ModalTypography.ABOUT_APP_NAME)
        // Worst-case versionName / versionCode
        val version = centeredBox(
            "v10.10.10 (1000)  |  Happy Puppy Apps", cx, l.versionCenterY, ModalTypography.ABOUT_VERSION,
        )
        val tagline = centeredBox("Calm 16-bit pocket garden", cx, l.taglineCenterY, ModalTypography.ABOUT_TAGLINE)

        for ((label, box) in listOf("logo" to logo, "name" to name, "version" to version, "tagline" to tagline)) {
            assertTrue("$label $box must sit inside card ${l.card} with padding", inside(box, l.card, 16f))
        }

        val trust = centeredBox(
            "Offline - Ad-free - No data collected", l.trustPill.centerX,
            ModalTypography.opticalCenterY(l.trustPill.centerY, ModalTypography.ABOUT_TRUST), ModalTypography.ABOUT_TRUST,
        )
        assertTrue(
            "Trust text ${trust.w} must fit pill without auto-shrink",
            trust.w <= l.trustPill.w - l.TRUST_TEXT_INSET * 2f,
        )
        assertTrue("Trust text cell $trust must fit pill ${l.trustPill}", inside(trust, l.trustPill))

        val buttons = listOf(
            Triple(l.privacyButton, "Privacy Policy", ModalTypography.ABOUT_LINK_BUTTON),
            Triple(l.rateButton, "Rate on Google Play", ModalTypography.ABOUT_LINK_BUTTON),
            Triple(l.backButton, "BACK", ModalTypography.PRIMARY_BUTTON),
        )
        for ((rect, label, scale) in buttons) {
            val box = centeredIconAndTextBox(label, rect.centerX, ModalTypography.opticalCenterY(rect.centerY, scale), scale)
            assertTrue("'$label' + icon $box must fit button $rect", inside(box, rect, 4f))
        }

        assertNoOverlaps(
            "About",
            listOf(
                "logo" to logo,
                "close" to l.closeButton,
                "name" to name,
                "version" to version,
                "tagline" to tagline,
                "trust pill" to l.trustPill,
                "privacy" to l.privacyButton,
                "rate" to l.rateButton,
                "back" to l.backButton,
            ),
        )
    }
}
