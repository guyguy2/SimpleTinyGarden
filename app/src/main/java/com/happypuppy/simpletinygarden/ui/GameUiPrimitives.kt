package com.happypuppy.simpletinygarden.ui

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.happypuppy.simpletinygarden.render.HitRect

/**
 * HappyPuppyApps Option A dark-first UI primitives for libGDX (Y-up world coords).
 */
object GameUiPalette {
    private fun rgb(hex: Int, alpha: Float = 1f): Color = Color(
        ((hex shr 16) and 0xFF) / 255f,
        ((hex shr 8) and 0xFF) / 255f,
        (hex and 0xFF) / 255f,
        alpha,
    )

    val BG_CANVAS: Color = rgb(GardenPaletteTokens.BG_CANVAS)
    val SURFACE_HUD: Color = rgb(GardenPaletteTokens.SURFACE_HUD, GardenPaletteTokens.SURFACE_HUD_ALPHA)
    val SURFACE_CARD: Color = rgb(GardenPaletteTokens.SURFACE_CARD)
    val SURFACE_ELEVATED: Color = rgb(GardenPaletteTokens.SURFACE_ELEVATED)
    val SURFACE_DISABLED: Color = rgb(GardenPaletteTokens.SURFACE_DISABLED)
    val BORDER_SUBTLE: Color = rgb(GardenPaletteTokens.BORDER_SUBTLE)
    val SCRIM_MODAL: Color = Color(0.027f, 0.043f, 0.086f, 0.74f)

    val TEXT_PRIMARY: Color = rgb(GardenPaletteTokens.TEXT_PRIMARY)
    val TEXT_SECONDARY: Color = rgb(GardenPaletteTokens.TEXT_SECONDARY)

    val ACCENT_PRIMARY: Color = rgb(GardenPaletteTokens.ACCENT_PRIMARY)
    val ACCENT_SKY: Color = rgb(GardenPaletteTokens.ACCENT_SKY)
    val ACCENT_WARN: Color = rgb(GardenPaletteTokens.ACCENT_WARN)
    val ACCENT_DANGER: Color = rgb(GardenPaletteTokens.ACCENT_DANGER)
    val ACCENT_SUCCESS: Color = rgb(GardenPaletteTokens.ACCENT_SUCCESS)
    val WOOD_FRAME: Color = rgb(GardenPaletteTokens.WOOD_FRAME)
    val WOOD_HIGHLIGHT: Color = rgb(GardenPaletteTokens.WOOD_HIGHLIGHT)

    val MUTED_GREEN: Color = rgb(GardenPaletteTokens.MUTED_GREEN)
    val MUTED_GOLD: Color = rgb(GardenPaletteTokens.MUTED_GOLD)
    val WATER_BTN_BG: Color = rgb(GardenPaletteTokens.WATER_BTN_BG, GardenPaletteTokens.WATER_BTN_ALPHA)
    val HARVEST_BTN_BG: Color = rgb(GardenPaletteTokens.HARVEST_BTN_BG, GardenPaletteTokens.HARVEST_BTN_ALPHA)
    val UNAFFORDABLE_CARD_BG: Color = rgb(
        GardenPaletteTokens.UNAFFORDABLE_CARD_BG,
        GardenPaletteTokens.UNAFFORDABLE_CARD_ALPHA,
    )
}

object GameUiPrimitives {
    fun enableAlphaBlend() {
        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)
    }

    fun drawRoundedRectFilled(
        shapes: ShapeRenderer,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        radius: Float,
        color: Color,
    ) {
        val r = radius.coerceAtMost(minOf(w, h) * 0.5f)
        shapes.color = color
        if (r <= 0.5f) {
            shapes.rect(x, y, w, h)
            return
        }
        // Non-overlapping strips + 90-degree corner arcs prevent double-blending on translucent surfaces.
        shapes.rect(x + r, y + r, w - 2f * r, h - 2f * r)
        shapes.rect(x + r, y, w - 2f * r, r)
        shapes.rect(x + r, y + h - r, w - 2f * r, r)
        shapes.rect(x, y + r, r, h - 2f * r)
        shapes.rect(x + w - r, y + r, r, h - 2f * r)
        shapes.arc(x + r, y + r, r, 180f, 90f, 16)
        shapes.arc(x + w - r, y + r, r, 270f, 90f, 16)
        shapes.arc(x + w - r, y + h - r, r, 0f, 90f, 16)
        shapes.arc(x + r, y + h - r, r, 90f, 90f, 16)
    }

    fun drawModalBackdropAndCard(
        shapes: ShapeRenderer,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
        card: HitRect,
        accentBorder: Color = GameUiPalette.ACCENT_PRIMARY,
    ) {
        enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.color = GameUiPalette.SCRIM_MODAL
        shapes.rect(leftX, bottomY, worldW, worldH)
        drawRoundedRectFilled(shapes, card.x - 2f, card.y - 2f, card.w + 4f, card.h + 4f, 18f, accentBorder)
        drawRoundedRectFilled(shapes, card.x, card.y, card.w, card.h, 16f, GameUiPalette.SURFACE_CARD)
        shapes.end()
    }

    fun drawButtonFilled(
        shapes: ShapeRenderer,
        rect: HitRect,
        bg: Color,
        radius: Float = 12f,
    ) {
        drawRoundedRectFilled(shapes, rect.x, rect.y, rect.w, rect.h, radius, bg)
    }

    fun drawCenteredText(
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        text: String,
        centerX: Float,
        centerY: Float,
        scale: Float = 1f,
        color: Color = GameUiPalette.TEXT_PRIMARY,
    ) {
        font.data.setScale(scale)
        font.color = color
        layout.setText(font, text)
        font.draw(batch, layout, centerX - layout.width * 0.5f, centerY + layout.height * 0.5f)
    }

    fun drawLeftText(
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        text: String,
        leftX: Float,
        centerY: Float,
        scale: Float = 1f,
        color: Color = GameUiPalette.TEXT_PRIMARY,
    ) {
        font.data.setScale(scale)
        font.color = color
        layout.setText(font, text)
        font.draw(batch, layout, leftX, centerY + layout.height * 0.5f)
    }

    fun drawRightText(
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        text: String,
        rightX: Float,
        centerY: Float,
        scale: Float = 1f,
        color: Color = GameUiPalette.TEXT_PRIMARY,
    ) {
        font.data.setScale(scale)
        font.color = color
        layout.setText(font, text)
        font.draw(batch, layout, rightX - layout.width, centerY + layout.height * 0.5f)
    }
}
