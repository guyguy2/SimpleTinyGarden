package com.happypuppy.simpletinygarden.ui

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Zero-allocation ShapeRenderer vector iconography for Simple Tiny Garden
 * HUD bar, pager arrows, settings toggle rows, and modal action buttons.
 *
 * Caller must have an active ShapeRenderer.begin(ShapeType.Filled) pass.
 */
object GardenUiIcons {
    private const val ARC_SEGMENTS_WAVE_INNER = 8
    private const val ARC_SEGMENTS_WAVE_OUTER = 10

    private val GEAR_COS = FloatArray(8) { i -> cos(i * 45.0 * PI / 180.0).toFloat() }
    private val GEAR_SIN = FloatArray(8) { i -> sin(i * 45.0 * PI / 180.0).toFloat() }

    private val WAVE_IN_COS = FloatArray(ARC_SEGMENTS_WAVE_INNER + 1) { i ->
        cos((48.0 - 96.0 * i / ARC_SEGMENTS_WAVE_INNER) * PI / 180.0).toFloat()
    }
    private val WAVE_IN_SIN = FloatArray(ARC_SEGMENTS_WAVE_INNER + 1) { i ->
        sin((48.0 - 96.0 * i / ARC_SEGMENTS_WAVE_INNER) * PI / 180.0).toFloat()
    }
    private val WAVE_OUT_COS = FloatArray(ARC_SEGMENTS_WAVE_OUTER + 1) { i ->
        cos((52.0 - 104.0 * i / ARC_SEGMENTS_WAVE_OUTER) * PI / 180.0).toFloat()
    }
    private val WAVE_OUT_SIN = FloatArray(ARC_SEGMENTS_WAVE_OUTER + 1) { i ->
        sin((52.0 - 104.0 * i / ARC_SEGMENTS_WAVE_OUTER) * PI / 180.0).toFloat()
    }

    private val STAR_OUTER_COS = FloatArray(5) { i -> cos((90.0 + i * 72.0) * PI / 180.0).toFloat() }
    private val STAR_OUTER_SIN = FloatArray(5) { i -> sin((90.0 + i * 72.0) * PI / 180.0).toFloat() }
    private val STAR_INNER_COS = FloatArray(5) { i -> cos((126.0 + i * 72.0) * PI / 180.0).toFloat() }
    private val STAR_INNER_SIN = FloatArray(5) { i -> sin((126.0 + i * 72.0) * PI / 180.0).toFloat() }

    fun drawCloseIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        scale: Float = 1f,
    ) {
        val r = 7.4f * scale
        val thick = 2.8f * scale
        shapes.color = color
        drawThickLine(shapes, cx - r, cy - r, cx + r, cy + r, thick)
        drawThickLine(shapes, cx - r, cy + r, cx + r, cy - r, thick)
    }

    fun drawChevronIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        pointingRight: Boolean,
        color: Color,
        scale: Float = 1f,
    ) {
        val dir = if (pointingRight) 1f else -1f
        val thick = 2.8f * scale
        shapes.color = color
        drawThickLine(
            shapes,
            cx - 4.0f * dir * scale, cy + 7.2f * scale,
            cx + 4.0f * dir * scale, cy,
            thick,
        )
        drawThickLine(
            shapes,
            cx + 4.0f * dir * scale, cy,
            cx - 4.0f * dir * scale, cy - 7.2f * scale,
            thick,
        )
    }

    fun drawBackArrowIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        scale: Float = 1f,
    ) {
        shapes.color = color
        shapes.triangle(
            cx - 8.8f * scale, cy,
            cx - 0.8f * scale, cy + 7.0f * scale,
            cx - 0.8f * scale, cy - 7.0f * scale,
        )
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, cx - 2.4f * scale, cy - 2.3f * scale, 11.4f * scale, 4.6f * scale, 1.6f * scale, color,
        )
    }

    fun drawShopBagIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        scale: Float = 1f,
    ) {
        // Handle arch
        shapes.color = color
        shapes.circle(cx, cy + 4.6f * scale, 4.6f * scale, 16)
        shapes.color = bgCutout
        shapes.circle(cx, cy + 4.6f * scale, 2.5f * scale, 14)
        // Bag body
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, cx - 7.6f * scale, cy - 8.2f * scale, 15.2f * scale, 12.2f * scale, 2.2f * scale, color,
        )
    }

    fun drawBookIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        scale: Float = 1f,
    ) {
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, cx - 8.8f * scale, cy - 7.2f * scale, 17.6f * scale, 14.4f * scale, 2.0f * scale, color,
        )
        // Spine divider + page insets
        shapes.color = bgCutout
        shapes.rect(cx - 1.0f * scale, cy - 6.4f * scale, 2.0f * scale, 12.8f * scale)
        shapes.rect(cx - 6.8f * scale, cy + 1.8f * scale, 4.2f * scale, 1.8f * scale)
        shapes.rect(cx - 6.8f * scale, cy - 1.8f * scale, 4.2f * scale, 1.8f * scale)
        shapes.rect(cx + 2.6f * scale, cy + 1.8f * scale, 4.2f * scale, 1.8f * scale)
        shapes.rect(cx + 2.6f * scale, cy - 1.8f * scale, 4.2f * scale, 1.8f * scale)
    }

    fun drawTrophyIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        scale: Float = 1f,
    ) {
        shapes.color = color
        // Side handles
        shapes.circle(cx - 6.6f * scale, cy + 3.0f * scale, 3.4f * scale, 12)
        shapes.circle(cx + 6.6f * scale, cy + 3.0f * scale, 3.4f * scale, 12)
        shapes.color = bgCutout
        shapes.circle(cx - 6.6f * scale, cy + 3.0f * scale, 1.7f * scale, 10)
        shapes.circle(cx + 6.6f * scale, cy + 3.0f * scale, 1.7f * scale, 10)

        // Cup bowl
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, cx - 5.6f * scale, cy - 1.2f * scale, 11.2f * scale, 9.6f * scale, 3.2f * scale, color,
        )
        shapes.color = color
        // Stem and base
        shapes.rect(cx - 1.8f * scale, cy - 6.0f * scale, 3.6f * scale, 5.2f * scale)
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, cx - 5.8f * scale, cy - 8.4f * scale, 11.6f * scale, 3.0f * scale, 1.2f * scale, color,
        )
    }

    fun drawSpeakerIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        muted: Boolean,
        scale: Float = 1f,
    ) {
        shapes.color = color
        shapes.rect(cx - 8.5f * scale, cy - 3.6f * scale, 4.2f * scale, 7.2f * scale)
        drawQuad(
            shapes,
            cx - 4.6f * scale, cy - 3.6f * scale,
            cx + 1.0f * scale, cy - 8.2f * scale,
            cx + 1.0f * scale, cy + 8.2f * scale,
            cx - 4.6f * scale, cy + 3.6f * scale,
        )
        if (!muted) {
            drawPrecomputedArc(shapes, cx + 1.6f * scale, cy, 3.2f * scale, 5.0f * scale, WAVE_IN_COS, WAVE_IN_SIN)
            drawPrecomputedArc(shapes, cx + 1.6f * scale, cy, 6.8f * scale, 8.6f * scale, WAVE_OUT_COS, WAVE_OUT_SIN)
        } else {
            drawThickLine(shapes, cx + 3.4f * scale, cy - 4.2f * scale, cx + 9.4f * scale, cy + 4.2f * scale, 2.2f * scale)
            drawThickLine(shapes, cx + 3.4f * scale, cy + 4.2f * scale, cx + 9.4f * scale, cy - 4.2f * scale, 2.2f * scale)
        }
    }

    fun drawMusicNoteIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        muted: Boolean,
        scale: Float = 1f,
    ) {
        shapes.color = color
        shapes.circle(cx - 5.2f * scale, cy - 5.2f * scale, 3.0f * scale, 12)
        shapes.circle(cx + 4.4f * scale, cy - 3.8f * scale, 3.0f * scale, 12)
        shapes.rect(cx - 3.2f * scale, cy - 5.2f * scale, 2.2f * scale, 12.2f * scale)
        shapes.rect(cx + 6.4f * scale, cy - 3.8f * scale, 2.2f * scale, 12.6f * scale)
        drawQuad(
            shapes,
            cx - 3.2f * scale, cy + 7.0f * scale,
            cx + 8.6f * scale, cy + 9.2f * scale,
            cx + 8.6f * scale, cy + 6.4f * scale,
            cx - 3.2f * scale, cy + 4.2f * scale,
        )
        if (muted) {
            drawThickLine(shapes, cx - 9.0f * scale, cy - 8.2f * scale, cx + 9.0f * scale, cy + 8.6f * scale, 2.4f * scale)
        }
    }

    fun drawHapticsIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        muted: Boolean,
        scale: Float = 1f,
    ) {
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, cx - 4.6f * scale, cy - 8.2f * scale, 9.2f * scale, 16.4f * scale, 2.0f * scale, color,
        )
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, cx - 3.0f * scale, cy - 5.4f * scale, 6.0f * scale, 10.8f * scale, 1.0f * scale, bgCutout,
        )
        shapes.color = color
        if (!muted) {
            shapes.rect(cx - 7.8f * scale, cy - 5.2f * scale, 1.8f * scale, 10.4f * scale)
            shapes.rect(cx + 6.0f * scale, cy - 5.2f * scale, 1.8f * scale, 10.4f * scale)
            shapes.rect(cx - 10.6f * scale, cy - 2.8f * scale, 1.6f * scale, 5.6f * scale)
            shapes.rect(cx + 9.0f * scale, cy - 2.8f * scale, 1.6f * scale, 5.6f * scale)
        } else {
            drawThickLine(shapes, cx - 8.8f * scale, cy - 7.8f * scale, cx + 8.8f * scale, cy + 7.8f * scale, 2.3f * scale)
        }
    }

    fun drawMotionIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        reduced: Boolean,
        scale: Float = 1f,
    ) {
        shapes.color = color
        val r = 5.4f * scale
        shapes.triangle(cx + 3.0f * scale, cy + r, cx + 3.0f * scale + r, cy, cx + 3.0f * scale, cy - r)
        shapes.triangle(cx + 3.0f * scale, cy + r, cx + 3.0f * scale - r, cy, cx + 3.0f * scale, cy - r)
        if (!reduced) {
            shapes.rect(cx - 9.4f * scale, cy + 3.2f * scale, 6.6f * scale, 2.0f * scale)
            shapes.rect(cx - 10.8f * scale, cy - 1.0f * scale, 7.6f * scale, 2.0f * scale)
            shapes.rect(cx - 8.4f * scale, cy - 5.2f * scale, 5.6f * scale, 2.0f * scale)
        } else {
            shapes.rect(cx - 9.2f * scale, cy - 1.0f * scale, 5.8f * scale, 2.0f * scale)
        }
    }

    fun drawSettingsGearIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        scale: Float = 1f,
    ) {
        shapes.color = color
        val innerR = 6.2f * scale
        val outerR = 10.6f * scale
        val halfW = 2.0f * scale
        for (i in 0 until 8) {
            val ux = GEAR_COS[i]
            val uy = GEAR_SIN[i]
            val px = -uy * halfW
            val py = ux * halfW
            val x1 = cx + ux * innerR
            val y1 = cy + uy * innerR
            val x2 = cx + ux * outerR
            val y2 = cy + uy * outerR
            drawQuad(
                shapes,
                x1 - px, y1 - py,
                x1 + px, y1 + py,
                x2 + px * 0.82f, y2 + py * 0.82f,
                x2 - px * 0.82f, y2 - py * 0.82f,
            )
        }
        shapes.circle(cx, cy, 7.6f * scale, 20)
        shapes.color = bgCutout
        shapes.circle(cx, cy, 3.6f * scale, 16)
    }

    fun drawInfoIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        scale: Float = 1f,
    ) {
        shapes.color = color
        shapes.circle(cx, cy, 10.0f * scale, 22)
        shapes.color = bgCutout
        shapes.circle(cx, cy, 7.9f * scale, 20)
        shapes.color = color
        shapes.circle(cx, cy + 4.2f * scale, 1.55f * scale, 12)
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, cx - 1.4f * scale, cy - 5.4f * scale, 2.8f * scale, 7.2f * scale, 1.2f * scale, color,
        )
    }

    fun drawShieldIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        scale: Float = 1f,
    ) {
        val w = 8.0f * scale
        val topY = cy + 9.4f * scale
        val midY = cy + 6.4f * scale
        val waistY = cy - 1.4f * scale
        val botY = cy - 9.4f * scale
        shapes.color = color
        shapes.triangle(cx, topY, cx - w, midY, cx + w, midY)
        shapes.rect(cx - w, waistY, w * 2f, midY - waistY)
        shapes.triangle(cx - w, waistY, cx + w, waistY, cx, botY)

        val iw = 5.4f * scale
        val iTop = cy + 6.8f * scale
        val iMid = cy + 4.6f * scale
        val iWaist = cy - 1.0f * scale
        val iBot = cy - 6.4f * scale
        shapes.color = bgCutout
        shapes.triangle(cx, iTop, cx - iw, iMid, cx + iw, iMid)
        shapes.rect(cx - iw, iWaist, iw * 2f, iMid - iWaist)
        shapes.triangle(cx - iw, iWaist, cx + iw, iWaist, cx, iBot)

        shapes.color = color
        drawThickLine(shapes, cx - 3.2f * scale, cy - 0.4f * scale, cx - 0.6f * scale, cy - 3.0f * scale, 1.9f * scale)
        drawThickLine(shapes, cx - 1.0f * scale, cy - 2.8f * scale, cx + 3.6f * scale, cy + 2.4f * scale, 1.9f * scale)
    }

    fun drawStarIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        scale: Float = 1f,
    ) {
        val outerR = 10.2f * scale
        val innerR = 4.4f * scale
        shapes.color = color
        for (i in 0 until 5) {
            val prevInner = (i + 4) % 5
            shapes.triangle(
                cx, cy,
                cx + STAR_OUTER_COS[i] * outerR, cy + STAR_OUTER_SIN[i] * outerR,
                cx + STAR_INNER_COS[i] * innerR, cy + STAR_INNER_SIN[i] * innerR,
            )
            shapes.triangle(
                cx, cy,
                cx + STAR_OUTER_COS[i] * outerR, cy + STAR_OUTER_SIN[i] * outerR,
                cx + STAR_INNER_COS[prevInner] * innerR, cy + STAR_INNER_SIN[prevInner] * innerR,
            )
        }
    }

    fun drawCheckIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        scale: Float = 1f,
    ) {
        val thick = 2.8f * scale
        val vx = cx - 2.2f * scale
        val vy = cy - 5.2f * scale
        shapes.color = color
        drawThickLine(shapes, cx - 7.4f * scale, cy - 0.2f * scale, vx, vy, thick)
        drawThickLine(shapes, vx, vy, cx + 7.6f * scale, cy + 5.6f * scale, thick)
        shapes.circle(vx, vy, thick * 0.48f, 10)
    }

    fun drawPadlockIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        scale: Float = 1f,
    ) {
        // Shackle arch
        shapes.color = color
        shapes.circle(cx, cy + 3.0f * scale, 5.2f * scale, 16)
        shapes.color = bgCutout
        shapes.circle(cx, cy + 3.0f * scale, 2.8f * scale, 14)
        // Lock body
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, cx - 7.0f * scale, cy - 8.2f * scale, 14.0f * scale, 11.4f * scale, 2.2f * scale, color,
        )
        // Keyhole cutout
        shapes.color = bgCutout
        shapes.circle(cx, cy - 1.6f * scale, 1.8f * scale, 12)
        shapes.rect(cx - 0.9f * scale, cy - 5.2f * scale, 1.8f * scale, 3.6f * scale)
    }

    fun drawCoinIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        scale: Float = 1f,
    ) {
        shapes.color = color
        shapes.circle(cx, cy, 9.0f * scale, 20)
        shapes.color = bgCutout
        shapes.circle(cx, cy, 6.6f * scale, 18)
        shapes.color = color
        shapes.circle(cx, cy, 5.2f * scale, 16)
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, cx - 1.2f * scale, cy - 3.3f * scale, 2.4f * scale, 6.6f * scale, 0.9f * scale, bgCutout,
        )
    }

    fun drawSproutIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        scale: Float = 1f,
    ) {
        shapes.color = color
        // Soil base + central stem
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, cx - 4.8f * scale, cy - 8.6f * scale, 9.6f * scale, 2.2f * scale, 1.1f * scale, color,
        )
        shapes.rect(cx - 1.2f * scale, cy - 7.4f * scale, 2.4f * scale, 10.2f * scale)
        // Left leaf
        shapes.triangle(
            cx - 0.4f * scale, cy - 0.8f * scale,
            cx - 8.8f * scale, cy + 6.8f * scale,
            cx - 7.4f * scale, cy + 0.4f * scale,
        )
        shapes.triangle(
            cx - 0.4f * scale, cy - 0.8f * scale,
            cx - 8.8f * scale, cy + 6.8f * scale,
            cx - 1.8f * scale, cy + 5.2f * scale,
        )
        // Right leaf (slightly higher for natural sprout silhouette)
        shapes.triangle(
            cx + 0.4f * scale, cy + 0.8f * scale,
            cx + 8.8f * scale, cy + 8.2f * scale,
            cx + 7.4f * scale, cy + 1.8f * scale,
        )
        shapes.triangle(
            cx + 0.4f * scale, cy + 0.8f * scale,
            cx + 8.8f * scale, cy + 8.2f * scale,
            cx + 1.8f * scale, cy + 6.6f * scale,
        )
    }

    fun drawSparkleIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        scale: Float = 1f,
    ) {
        shapes.color = color
        drawFourPointStar(shapes, cx - 1.6f * scale, cy - 1.0f * scale, 8.6f * scale, 2.5f * scale)
        drawFourPointStar(shapes, cx + 6.0f * scale, cy + 5.6f * scale, 3.8f * scale, 1.2f * scale)
    }

    fun drawTrashIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        scale: Float = 1f,
    ) {
        // Lid bar + top handle
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, cx - 8.0f * scale, cy + 4.4f * scale, 16.0f * scale, 2.6f * scale, 1.1f * scale, color,
        )
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, cx - 3.2f * scale, cy + 6.4f * scale, 6.4f * scale, 2.4f * scale, 1.0f * scale, color,
        )
        // Tapered bin body
        shapes.color = color
        drawQuad(
            shapes,
            cx - 6.2f * scale, cy + 3.2f * scale,
            cx + 6.2f * scale, cy + 3.2f * scale,
            cx + 5.0f * scale, cy - 8.4f * scale,
            cx - 5.0f * scale, cy - 8.4f * scale,
        )
        // Slit cutouts
        shapes.color = bgCutout
        shapes.rect(cx - 2.7f * scale, cy - 6.0f * scale, 1.7f * scale, 6.8f * scale)
        shapes.rect(cx + 1.0f * scale, cy - 6.0f * scale, 1.7f * scale, 6.8f * scale)
    }

    private fun drawFourPointStar(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        outerR: Float,
        innerR: Float,
    ) {
        shapes.triangle(cx, cy + outerR, cx - innerR, cy, cx + innerR, cy)
        shapes.triangle(cx, cy - outerR, cx - innerR, cy, cx + innerR, cy)
        shapes.triangle(cx - outerR, cy, cx, cy + innerR, cx, cy - innerR)
        shapes.triangle(cx + outerR, cy, cx, cy + innerR, cx, cy - innerR)
    }

    private fun drawPrecomputedArc(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        rIn: Float,
        rOut: Float,
        cosTable: FloatArray,
        sinTable: FloatArray,
    ) {
        for (i in 0 until cosTable.size - 1) {
            val c0 = cosTable[i]
            val s0 = sinTable[i]
            val c1 = cosTable[i + 1]
            val s1 = sinTable[i + 1]
            drawQuad(
                shapes,
                cx + c0 * rIn, cy + s0 * rIn,
                cx + c0 * rOut, cy + s0 * rOut,
                cx + c1 * rOut, cy + s1 * rOut,
                cx + c1 * rIn, cy + s1 * rIn,
            )
        }
    }

    private fun drawThickLine(
        shapes: ShapeRenderer,
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        thickness: Float,
    ) {
        val dx = x2 - x1
        val dy = y2 - y1
        val len = sqrt(dx * dx + dy * dy)
        if (len < 1e-4f) return
        val nx = -dy / len * (thickness * 0.5f)
        val ny = dx / len * (thickness * 0.5f)
        drawQuad(
            shapes,
            x1 - nx, y1 - ny,
            x1 + nx, y1 + ny,
            x2 + nx, y2 + ny,
            x2 - nx, y2 - ny,
        )
    }

    private fun drawQuad(
        shapes: ShapeRenderer,
        x1: Float, y1: Float,
        x2: Float, y2: Float,
        x3: Float, y3: Float,
        x4: Float, y4: Float,
    ) {
        shapes.triangle(x1, y1, x2, y2, x3, y3)
        shapes.triangle(x1, y1, x3, y3, x4, y4)
    }
}
