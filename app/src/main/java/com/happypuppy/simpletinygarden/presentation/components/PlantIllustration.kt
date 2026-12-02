package com.happypuppy.simpletinygarden.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.happypuppy.simpletinygarden.domain.model.PlantCatalog
import com.happypuppy.simpletinygarden.domain.model.PlantType
import com.happypuppy.simpletinygarden.domain.model.PlotStage
import com.happypuppy.simpletinygarden.ui.theme.AppShapes
import com.happypuppy.simpletinygarden.ui.theme.AppSpacing
import com.happypuppy.simpletinygarden.ui.theme.LocalIsDarkTheme
import com.happypuppy.simpletinygarden.ui.theme.TinyGardenTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Cohesive light- and dark-tuned botanical color palette for Compose Canvas illustrations.
 */
@Immutable
internal data class BotanicalPalette(
    val leafBright: Color,
    val leafMid: Color,
    val leafDark: Color,
    val stemGreen: Color,
    val carrotOrange: Color,
    val carrotHighlight: Color,
    val carrotShadow: Color,
    val strawberryRed: Color,
    val strawberryBlush: Color,
    val strawberryHighlight: Color,
    val strawberrySeed: Color,
    val sunflowerPetal: Color,
    val sunflowerPetalDeep: Color,
    val sunflowerCenter: Color,
    val sunflowerCenterRing: Color,
    val tomatoRed: Color,
    val tomatoOrange: Color,
    val tomatoHighlight: Color,
    val pumpkinOrange: Color,
    val pumpkinShade: Color,
    val pumpkinHighlight: Color,
    val pumpkinStem: Color,
    val blossomWhite: Color,
    val blossomCenter: Color,
    val seedTan: Color,
    val seedDark: Color,
    val seedIvory: Color,
    val silhouetteFill: Color,
    val silhouetteAccent: Color,
)

@Composable
internal fun rememberBotanicalPalette(
    isDarkTheme: Boolean = LocalIsDarkTheme.current,
    silhouetteBase: Color = MaterialTheme.colorScheme.onSurfaceVariant,
): BotanicalPalette {
    val silhouetteFill = silhouetteBase.copy(alpha = if (isDarkTheme) 0.42f else 0.34f)
    val silhouetteAccent = silhouetteBase.copy(alpha = if (isDarkTheme) 0.62f else 0.54f)
    return if (isDarkTheme) {
        BotanicalPalette(
            leafBright = Color(0xFF9AE03A),
            leafMid = Color(0xFF6BBF23),
            leafDark = Color(0xFF3E7A14),
            stemGreen = Color(0xFF569E1C),
            carrotOrange = Color(0xFFFF8F38),
            carrotHighlight = Color(0xFFFFB870),
            carrotShadow = Color(0xFFD15B12),
            strawberryRed = Color(0xFFFF5E73),
            strawberryBlush = Color(0xFFFF9FB0),
            strawberryHighlight = Color(0xFFFFC8D2),
            strawberrySeed = Color(0xFFFDE68A),
            sunflowerPetal = Color(0xFFFDE047),
            sunflowerPetalDeep = Color(0xFFF59E0B),
            sunflowerCenter = Color(0xFF4B2B14),
            sunflowerCenterRing = Color(0xFF92551C),
            tomatoRed = Color(0xFFFF6350),
            tomatoOrange = Color(0xFFFF974D),
            tomatoHighlight = Color(0xFFFFC1B6),
            pumpkinOrange = Color(0xFFFF9233),
            pumpkinShade = Color(0xFFCC580C),
            pumpkinHighlight = Color(0xFFFFBC75),
            pumpkinStem = Color(0xFF8C5B2B),
            blossomWhite = Color(0xFFF8FAFC),
            blossomCenter = Color(0xFFFACC15),
            seedTan = Color(0xFFD6B17E),
            seedDark = Color(0xFF6B4C2A),
            seedIvory = Color(0xFFF3E4C4),
            silhouetteFill = silhouetteFill,
            silhouetteAccent = silhouetteAccent,
        )
    } else {
        BotanicalPalette(
            leafBright = Color(0xFF7CCB1D),
            leafMid = Color(0xFF569E13),
            leafDark = Color(0xFF356B0B),
            stemGreen = Color(0xFF478812),
            carrotOrange = Color(0xFFF97316),
            carrotHighlight = Color(0xFFFDBA74),
            carrotShadow = Color(0xFFC2410C),
            strawberryRed = Color(0xFFE11D48),
            strawberryBlush = Color(0xFFF9A8D4),
            strawberryHighlight = Color(0xFFFFD6E2),
            strawberrySeed = Color(0xFFFEF08A),
            sunflowerPetal = Color(0xFFFACC15),
            sunflowerPetalDeep = Color(0xFFD97706),
            sunflowerCenter = Color(0xFF451A03),
            sunflowerCenterRing = Color(0xFF92400E),
            tomatoRed = Color(0xFFDC2626),
            tomatoOrange = Color(0xFFEA580C),
            tomatoHighlight = Color(0xFFFCA5A5),
            pumpkinOrange = Color(0xFFEA580C),
            pumpkinShade = Color(0xFF9A3412),
            pumpkinHighlight = Color(0xFFFB923C),
            pumpkinStem = Color(0xFF6D441B),
            blossomWhite = Color(0xFFFFFFFF),
            blossomCenter = Color(0xFFFACC15),
            seedTan = Color(0xFFC89D66),
            seedDark = Color(0xFF573B1B),
            seedIvory = Color(0xFFEDE0C8),
            silhouetteFill = silhouetteFill,
            silhouetteAccent = silhouetteAccent,
        )
    }
}

/**
 * Pure Compose Canvas illustration for a single [plantType] at [stage].
 * Supports full-color, muted (unaffordable), and silhouette (undiscovered) rendering.
 */
@Composable
fun PlantIllustrationCanvas(
    plantType: PlantType,
    modifier: Modifier = Modifier,
    stage: PlotStage = PlotStage.READY_TO_HARVEST,
    discovered: Boolean = true,
    muted: Boolean = false,
    swayDegrees: Float = 0f,
    showFullRootInReady: Boolean = true,
) {
    val isDarkTheme = LocalIsDarkTheme.current
    val palette = rememberBotanicalPalette(isDarkTheme = isDarkTheme)

    Canvas(modifier = modifier) {
        drawPlantStage(
            plantType = plantType,
            stage = stage,
            palette = palette,
            isDarkTheme = isDarkTheme,
            silhouette = !discovered,
            muted = muted,
            swayDegrees = swayDegrees,
            showFullRootInReady = showFullRootInReady,
            groundLineRatio = if (showFullRootInReady && stage == PlotStage.READY_TO_HARVEST) 0.86f else 0.78f,
        )
    }
}

/**
 * Reusable botanical illustration badge slot for Shop and Collection cards.
 * Displays full-color Canvas plant artwork when discovered, muted colors when unaffordable,
 * and a recognizable species silhouette when undiscovered.
 */
@Composable
fun PlantIllustrationSlot(
    plantType: PlantType,
    modifier: Modifier = Modifier,
    discovered: Boolean = true,
    muted: Boolean = false,
    size: Dp = 56.dp,
) {
    val containerColor = when {
        !discovered || muted -> MaterialTheme.colorScheme.surfaceContainerHighest
        plantType == PlantType.CARROT -> MaterialTheme.colorScheme.secondaryContainer
        plantType == PlantType.STRAWBERRY -> MaterialTheme.colorScheme.tertiaryContainer
        plantType == PlantType.SUNFLOWER -> MaterialTheme.colorScheme.primaryContainer
        plantType == PlantType.TOMATO -> MaterialTheme.colorScheme.tertiaryContainer
        plantType == PlantType.PUMPKIN -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val borderColor = if (!discovered || muted) {
        MaterialTheme.colorScheme.outlineVariant
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    }

    Surface(
        modifier = modifier.size(size),
        shape = AppShapes.medium,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        PlantIllustrationCanvas(
            plantType = plantType,
            stage = PlotStage.READY_TO_HARVEST,
            discovered = discovered,
            muted = muted,
            showFullRootInReady = true,
            modifier = Modifier
                .fillMaxSize()
                .padding(size * 0.12f),
        )
    }
}

/**
 * Draws a layered botanical illustration of [plantType] at [stage] anchored around [groundLineRatio].
 */
internal fun DrawScope.drawPlantStage(
    plantType: PlantType,
    stage: PlotStage,
    palette: BotanicalPalette,
    isDarkTheme: Boolean,
    silhouette: Boolean = false,
    muted: Boolean = false,
    swayDegrees: Float = 0f,
    showFullRootInReady: Boolean = false,
    groundLineRatio: Float = 0.78f,
) {
    if (stage == PlotStage.EMPTY) return

    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return

    val effectivePalette = palette.resolved(silhouette = silhouette, muted = muted)
    val unit = minOf(w, h)
    val cx = w * 0.5f
    val groundY = h * groundLineRatio

    when (stage) {
        PlotStage.EMPTY -> Unit
        PlotStage.PLANTED_SEED -> drawPlantedSeeds(plantType, cx, groundY, unit, effectivePalette)
        PlotStage.SPROUT -> {
            rotate(degrees = swayDegrees * 0.65f, pivot = Offset(cx, groundY)) {
                drawSprout(plantType, cx, groundY, unit, effectivePalette)
            }
        }
        PlotStage.GROWING,
        PlotStage.MATURE,
        PlotStage.READY_TO_HARVEST,
        -> {
            val effectiveSway = if (stage == PlotStage.READY_TO_HARVEST && plantType == PlantType.PUMPKIN) {
                swayDegrees * 0.25f
            } else {
                swayDegrees
            }
            rotate(degrees = effectiveSway, pivot = Offset(cx, groundY)) {
                when (plantType) {
                    PlantType.CARROT -> drawCarrotStages(
                        stage = stage,
                        cx = cx,
                        groundY = groundY,
                        unit = unit,
                        palette = effectivePalette,
                        showFullRootInReady = showFullRootInReady,
                    )
                    PlantType.STRAWBERRY -> drawStrawberryStages(
                        stage = stage,
                        cx = cx,
                        groundY = groundY,
                        unit = unit,
                        palette = effectivePalette,
                    )
                    PlantType.SUNFLOWER -> drawSunflowerStages(
                        stage = stage,
                        cx = cx,
                        groundY = groundY,
                        unit = unit,
                        palette = effectivePalette,
                    )
                    PlantType.TOMATO -> drawTomatoStages(
                        stage = stage,
                        cx = cx,
                        groundY = groundY,
                        unit = unit,
                        palette = effectivePalette,
                    )
                    PlantType.PUMPKIN -> drawPumpkinStages(
                        stage = stage,
                        cx = cx,
                        groundY = groundY,
                        unit = unit,
                        palette = effectivePalette,
                    )
                }
            }
        }
    }

    if (silhouette && isDarkTheme) {
        // Subtle inner rim hint is already handled via silhouetteAccent in resolved palette.
    }
}

private fun BotanicalPalette.resolved(silhouette: Boolean, muted: Boolean): BotanicalPalette {
    if (silhouette) {
        return copy(
            leafBright = silhouetteFill,
            leafMid = silhouetteFill,
            leafDark = silhouetteAccent,
            stemGreen = silhouetteAccent,
            carrotOrange = silhouetteFill,
            carrotHighlight = silhouetteAccent,
            carrotShadow = silhouetteAccent,
            strawberryRed = silhouetteFill,
            strawberryBlush = silhouetteFill,
            strawberryHighlight = silhouetteAccent,
            strawberrySeed = silhouetteAccent,
            sunflowerPetal = silhouetteFill,
            sunflowerPetalDeep = silhouetteAccent,
            sunflowerCenter = silhouetteAccent,
            sunflowerCenterRing = silhouetteFill,
            tomatoRed = silhouetteFill,
            tomatoOrange = silhouetteFill,
            tomatoHighlight = silhouetteAccent,
            pumpkinOrange = silhouetteFill,
            pumpkinShade = silhouetteAccent,
            pumpkinHighlight = silhouetteAccent,
            pumpkinStem = silhouetteAccent,
            blossomWhite = silhouetteFill,
            blossomCenter = silhouetteAccent,
            seedTan = silhouetteFill,
            seedDark = silhouetteAccent,
            seedIvory = silhouetteFill,
        )
    }
    if (!muted) return this
    val alpha = 0.52f
    return copy(
        leafBright = leafBright.copy(alpha = alpha),
        leafMid = leafMid.copy(alpha = alpha),
        leafDark = leafDark.copy(alpha = alpha),
        stemGreen = stemGreen.copy(alpha = alpha),
        carrotOrange = carrotOrange.copy(alpha = alpha),
        carrotHighlight = carrotHighlight.copy(alpha = alpha),
        carrotShadow = carrotShadow.copy(alpha = alpha),
        strawberryRed = strawberryRed.copy(alpha = alpha),
        strawberryBlush = strawberryBlush.copy(alpha = alpha),
        strawberryHighlight = strawberryHighlight.copy(alpha = alpha),
        strawberrySeed = strawberrySeed.copy(alpha = alpha),
        sunflowerPetal = sunflowerPetal.copy(alpha = alpha),
        sunflowerPetalDeep = sunflowerPetalDeep.copy(alpha = alpha),
        sunflowerCenter = sunflowerCenter.copy(alpha = alpha),
        sunflowerCenterRing = sunflowerCenterRing.copy(alpha = alpha),
        tomatoRed = tomatoRed.copy(alpha = alpha),
        tomatoOrange = tomatoOrange.copy(alpha = alpha),
        tomatoHighlight = tomatoHighlight.copy(alpha = alpha),
        pumpkinOrange = pumpkinOrange.copy(alpha = alpha),
        pumpkinShade = pumpkinShade.copy(alpha = alpha),
        pumpkinHighlight = pumpkinHighlight.copy(alpha = alpha),
        pumpkinStem = pumpkinStem.copy(alpha = alpha),
        blossomWhite = blossomWhite.copy(alpha = alpha),
        blossomCenter = blossomCenter.copy(alpha = alpha),
        seedTan = seedTan.copy(alpha = alpha),
        seedDark = seedDark.copy(alpha = alpha),
        seedIvory = seedIvory.copy(alpha = alpha),
    )
}

private fun DrawScope.drawPlantedSeeds(
    plantType: PlantType,
    cx: Float,
    groundY: Float,
    unit: Float,
    palette: BotanicalPalette,
) {
    when (plantType) {
        PlantType.CARROT -> {
            drawTeardropSeed(Offset(cx - unit * 0.11f, groundY - unit * 0.05f), unit * 0.07f, -24f, palette.seedTan, palette.seedDark)
            drawTeardropSeed(Offset(cx, groundY - unit * 0.08f), unit * 0.08f, 6f, palette.seedTan, palette.seedDark)
            drawTeardropSeed(Offset(cx + unit * 0.11f, groundY - unit * 0.04f), unit * 0.07f, 28f, palette.seedTan, palette.seedDark)
        }
        PlantType.STRAWBERRY -> {
            val offsets = listOf(
                Offset(cx - unit * 0.12f, groundY - unit * 0.05f),
                Offset(cx - unit * 0.02f, groundY - unit * 0.09f),
                Offset(cx + unit * 0.09f, groundY - unit * 0.06f),
            )
            offsets.forEach { pos ->
                drawCircle(color = palette.strawberrySeed, radius = unit * 0.036f, center = pos)
                drawCircle(color = palette.seedDark.copy(alpha = 0.45f), radius = unit * 0.036f, center = pos, style = Stroke(width = unit * 0.012f))
            }
        }
        PlantType.SUNFLOWER -> {
            drawTeardropSeed(Offset(cx - unit * 0.09f, groundY - unit * 0.06f), unit * 0.10f, -18f, palette.seedDark, palette.seedIvory)
            drawTeardropSeed(Offset(cx + unit * 0.08f, groundY - unit * 0.07f), unit * 0.10f, 16f, palette.seedDark, palette.seedIvory)
        }
        PlantType.TOMATO -> {
            val centers = listOf(
                Offset(cx - unit * 0.10f, groundY - unit * 0.05f),
                Offset(cx + unit * 0.01f, groundY - unit * 0.08f),
                Offset(cx + unit * 0.11f, groundY - unit * 0.04f),
            )
            centers.forEach { pos ->
                drawOval(
                    color = palette.seedIvory,
                    topLeft = Offset(pos.x - unit * 0.045f, pos.y - unit * 0.034f),
                    size = Size(unit * 0.09f, unit * 0.068f),
                )
            }
        }
        PlantType.PUMPKIN -> {
            drawTeardropSeed(Offset(cx - unit * 0.08f, groundY - unit * 0.06f), unit * 0.11f, -20f, palette.seedIvory, palette.seedTan)
            drawTeardropSeed(Offset(cx + unit * 0.08f, groundY - unit * 0.06f), unit * 0.11f, 22f, palette.seedIvory, palette.seedTan)
        }
    }
}

private fun DrawScope.drawTeardropSeed(
    center: Offset,
    length: Float,
    angleDeg: Float,
    fill: Color,
    stripe: Color,
) {
    val w = length * 0.62f
    val path = Path().apply {
        moveTo(center.x, center.y - length * 0.55f)
        cubicTo(
            center.x + w * 0.55f,
            center.y - length * 0.1f,
            center.x + w * 0.5f,
            center.y + length * 0.45f,
            center.x,
            center.y + length * 0.5f,
        )
        cubicTo(
            center.x - w * 0.5f,
            center.y + length * 0.45f,
            center.x - w * 0.55f,
            center.y - length * 0.1f,
            center.x,
            center.y - length * 0.55f,
        )
        close()
    }
    rotate(degrees = angleDeg, pivot = center) {
        drawPath(path = path, color = fill)
        drawLine(
            color = stripe,
            start = Offset(center.x, center.y - length * 0.35f),
            end = Offset(center.x, center.y + length * 0.35f),
            strokeWidth = (length * 0.14f).coerceAtLeast(1.2f),
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawSprout(
    plantType: PlantType,
    cx: Float,
    groundY: Float,
    unit: Float,
    palette: BotanicalPalette,
) {
    val stemHeight = when (plantType) {
        PlantType.SUNFLOWER -> unit * 0.32f
        PlantType.PUMPKIN -> unit * 0.24f
        else -> unit * 0.26f
    }
    val topY = groundY - stemHeight
    val stemWidth = (unit * 0.055f).coerceAtLeast(2f)

    drawLine(
        color = palette.stemGreen,
        start = Offset(cx, groundY),
        end = Offset(cx, topY),
        strokeWidth = stemWidth,
        cap = StrokeCap.Round,
    )

    when (plantType) {
        PlantType.CARROT -> {
            // Fine feathery twin shoots
            drawLeafBlade(Offset(cx, topY + unit * 0.03f), unit * 0.18f, -45f, palette.leafBright, aspect = 0.35f)
            drawLeafBlade(Offset(cx, topY + unit * 0.03f), unit * 0.18f, 45f, palette.leafMid, aspect = 0.35f)
            drawLeafBlade(Offset(cx, topY), unit * 0.15f, 0f, palette.leafBright, aspect = 0.32f)
        }
        PlantType.STRAWBERRY -> {
            drawLeafBlade(Offset(cx, topY + unit * 0.02f), unit * 0.16f, -52f, palette.leafMid, aspect = 0.65f)
            drawLeafBlade(Offset(cx, topY + unit * 0.02f), unit * 0.16f, 52f, palette.leafBright, aspect = 0.65f)
        }
        PlantType.SUNFLOWER -> {
            drawLeafBlade(Offset(cx, topY + unit * 0.03f), unit * 0.19f, -55f, palette.leafBright, aspect = 0.60f)
            drawLeafBlade(Offset(cx, topY + unit * 0.03f), unit * 0.19f, 55f, palette.leafMid, aspect = 0.60f)
        }
        PlantType.TOMATO -> {
            drawLeafBlade(Offset(cx, topY + unit * 0.04f), unit * 0.16f, -48f, palette.leafBright, aspect = 0.48f)
            drawLeafBlade(Offset(cx, topY + unit * 0.04f), unit * 0.16f, 48f, palette.leafMid, aspect = 0.48f)
            drawLeafBlade(Offset(cx, topY), unit * 0.12f, -10f, palette.leafDark, aspect = 0.45f)
        }
        PlantType.PUMPKIN -> {
            drawLeafBlade(Offset(cx, topY + unit * 0.02f), unit * 0.21f, -58f, palette.leafMid, aspect = 0.72f)
            drawLeafBlade(Offset(cx, topY + unit * 0.02f), unit * 0.21f, 58f, palette.leafBright, aspect = 0.72f)
        }
    }
}

private fun DrawScope.drawCarrotStages(
    stage: PlotStage,
    cx: Float,
    groundY: Float,
    unit: Float,
    palette: BotanicalPalette,
    showFullRootInReady: Boolean,
) {
    when (stage) {
        PlotStage.GROWING -> {
            val frondBase = Offset(cx, groundY - unit * 0.03f)
            drawCarrotFronds(frondBase, scale = 0.72f, unit = unit, palette = palette)
            drawOval(
                color = palette.carrotOrange,
                topLeft = Offset(cx - unit * 0.07f, groundY - unit * 0.06f),
                size = Size(unit * 0.14f, unit * 0.08f),
            )
        }
        PlotStage.MATURE -> {
            drawOval(
                color = palette.carrotShadow,
                topLeft = Offset(cx - unit * 0.12f, groundY - unit * 0.14f),
                size = Size(unit * 0.24f, unit * 0.16f),
            )
            drawOval(
                color = palette.carrotOrange,
                topLeft = Offset(cx - unit * 0.105f, groundY - unit * 0.14f),
                size = Size(unit * 0.21f, unit * 0.14f),
            )
            drawCarrotFronds(Offset(cx, groundY - unit * 0.11f), scale = 0.92f, unit = unit, palette = palette)
        }
        PlotStage.READY_TO_HARVEST -> {
            if (showFullRootInReady) {
                val topY = groundY - unit * 0.42f
                val tipY = groundY + unit * 0.02f
                val bodyW = unit * 0.30f
                drawCarrotFronds(Offset(cx, topY + unit * 0.03f), scale = 0.92f, unit = unit, palette = palette)
                drawTaperedCarrotBody(cx, topY, tipY, bodyW, palette)
            } else {
                val crownY = groundY - unit * 0.28f
                val baseY = groundY + unit * 0.01f
                val bodyW = unit * 0.32f
                drawCarrotFronds(Offset(cx, crownY + unit * 0.02f), scale = 1.0f, unit = unit, palette = palette)
                drawTaperedCarrotBody(cx, crownY, baseY, bodyW, palette, flatBottom = true)
            }
        }
        else -> Unit
    }
}

private fun DrawScope.drawCarrotFronds(
    base: Offset,
    scale: Float,
    unit: Float,
    palette: BotanicalPalette,
) {
    val angles = listOf(-42f, -18f, 0f, 20f, 44f)
    val lengths = listOf(0.28f, 0.36f, 0.40f, 0.35f, 0.27f)
    angles.forEachIndexed { idx, angle ->
        val color = when {
            idx == 2 -> palette.leafBright
            idx % 2 == 0 -> palette.leafMid
            else -> palette.leafDark
        }
        drawLeafBlade(
            origin = base,
            length = unit * lengths[idx] * scale,
            angleDeg = angle,
            color = color,
            aspect = 0.32f,
        )
    }
}

private fun DrawScope.drawTaperedCarrotBody(
    cx: Float,
    topY: Float,
    bottomY: Float,
    topWidth: Float,
    palette: BotanicalPalette,
    flatBottom: Boolean = false,
) {
    val halfTop = topWidth * 0.5f
    val bottomHalf = if (flatBottom) halfTop * 0.42f else topWidth * 0.06f
    val bodyPath = Path().apply {
        moveTo(cx - halfTop, topY + topWidth * 0.16f)
        quadraticTo(cx, topY - topWidth * 0.10f, cx + halfTop, topY + topWidth * 0.16f)
        cubicTo(
            cx + halfTop * 1.02f,
            (topY + bottomY) * 0.5f,
            cx + bottomHalf * 1.3f,
            bottomY - topWidth * 0.12f,
            cx + bottomHalf,
            bottomY,
        )
        if (flatBottom) {
            lineTo(cx - bottomHalf, bottomY)
        } else {
            quadraticTo(cx, bottomY + topWidth * 0.08f, cx - bottomHalf, bottomY)
        }
        cubicTo(
            cx - bottomHalf * 1.3f,
            bottomY - topWidth * 0.12f,
            cx - halfTop * 1.02f,
            (topY + bottomY) * 0.5f,
            cx - halfTop,
            topY + topWidth * 0.16f,
        )
        close()
    }
    drawPath(path = bodyPath, color = palette.carrotOrange)

    // Subtle specular highlight on left shoulder
    drawLine(
        color = palette.carrotHighlight,
        start = Offset(cx - halfTop * 0.46f, topY + topWidth * 0.26f),
        end = Offset(cx - halfTop * 0.28f, (topY + bottomY) * 0.54f),
        strokeWidth = (topWidth * 0.12f).coerceAtLeast(1.8f),
        cap = StrokeCap.Round,
    )

    // Characteristic carrot crease lines
    val strokeW = (topWidth * 0.07f).coerceAtLeast(1.3f)
    val y1 = topY + (bottomY - topY) * 0.35f
    val y2 = topY + (bottomY - topY) * 0.62f
    drawLine(
        color = palette.carrotShadow,
        start = Offset(cx + halfTop * 0.10f, y1),
        end = Offset(cx + halfTop * 0.62f, y1),
        strokeWidth = strokeW,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = palette.carrotShadow,
        start = Offset(cx - halfTop * 0.44f, y2),
        end = Offset(cx - halfTop * 0.04f, y2),
        strokeWidth = strokeW,
        cap = StrokeCap.Round,
    )
}

private fun DrawScope.drawStrawberryStages(
    stage: PlotStage,
    cx: Float,
    groundY: Float,
    unit: Float,
    palette: BotanicalPalette,
) {
    // Shared bushy stems + leaves
    val base = Offset(cx, groundY)
    drawLine(palette.stemGreen, base, Offset(cx - unit * 0.15f, groundY - unit * 0.24f), strokeWidth = (unit * 0.045f).coerceAtLeast(1.8f), cap = StrokeCap.Round)
    drawLine(palette.stemGreen, base, Offset(cx + unit * 0.15f, groundY - unit * 0.24f), strokeWidth = (unit * 0.045f).coerceAtLeast(1.8f), cap = StrokeCap.Round)
    drawLine(palette.stemGreen, base, Offset(cx, groundY - unit * 0.34f), strokeWidth = (unit * 0.05f).coerceAtLeast(2f), cap = StrokeCap.Round)

    drawLeafBlade(Offset(cx - unit * 0.04f, groundY - unit * 0.18f), unit * 0.25f, -64f, palette.leafDark, aspect = 0.68f)
    drawLeafBlade(Offset(cx + unit * 0.04f, groundY - unit * 0.18f), unit * 0.25f, 64f, palette.leafMid, aspect = 0.68f)
    drawLeafBlade(Offset(cx, groundY - unit * 0.28f), unit * 0.24f, 0f, palette.leafBright, aspect = 0.68f)

    when (stage) {
        PlotStage.GROWING -> {
            drawBlossom(Offset(cx - unit * 0.16f, groundY - unit * 0.28f), unit * 0.09f, palette)
            drawBlossom(Offset(cx + unit * 0.15f, groundY - unit * 0.32f), unit * 0.08f, palette)
        }
        PlotStage.MATURE -> {
            drawStrawberryBerry(Offset(cx - unit * 0.14f, groundY - unit * 0.16f), unit * 0.17f, palette.strawberryBlush, palette)
            drawStrawberryBerry(Offset(cx + unit * 0.14f, groundY - unit * 0.18f), unit * 0.16f, palette.strawberryBlush, palette)
        }
        PlotStage.READY_TO_HARVEST -> {
            drawStrawberryBerry(Offset(cx - unit * 0.16f, groundY - unit * 0.16f), unit * 0.20f, palette.strawberryRed, palette)
            drawStrawberryBerry(Offset(cx + unit * 0.15f, groundY - unit * 0.18f), unit * 0.18f, palette.strawberryRed, palette)
            drawStrawberryBerry(Offset(cx, groundY - unit * 0.11f), unit * 0.24f, palette.strawberryRed, palette)
            drawBlossom(Offset(cx + unit * 0.18f, groundY - unit * 0.38f), unit * 0.085f, palette)
        }
        else -> Unit
    }
}

private fun DrawScope.drawStrawberryBerry(
    center: Offset,
    sizeUnit: Float,
    bodyColor: Color,
    palette: BotanicalPalette,
) {
    val halfW = sizeUnit * 0.50f
    val topY = center.y - sizeUnit * 0.42f
    val bottomY = center.y + sizeUnit * 0.52f
    val berryPath = Path().apply {
        moveTo(center.x, topY)
        cubicTo(
            center.x + halfW * 1.15f,
            topY,
            center.x + halfW * 1.05f,
            center.y + sizeUnit * 0.15f,
            center.x,
            bottomY,
        )
        cubicTo(
            center.x - halfW * 1.05f,
            center.y + sizeUnit * 0.15f,
            center.x - halfW * 1.15f,
            topY,
            center.x,
            topY,
        )
        close()
    }
    drawPath(path = berryPath, color = bodyColor)

    // Calyx green cap
    drawLeafBlade(Offset(center.x, topY + sizeUnit * 0.06f), sizeUnit * 0.34f, -65f, palette.leafBright, aspect = 0.48f)
    drawLeafBlade(Offset(center.x, topY + sizeUnit * 0.06f), sizeUnit * 0.34f, 65f, palette.leafDark, aspect = 0.48f)
    drawLeafBlade(Offset(center.x, topY + sizeUnit * 0.05f), sizeUnit * 0.26f, 0f, palette.leafMid, aspect = 0.46f)

    // Specular shine
    drawCircle(
        color = palette.strawberryHighlight,
        radius = sizeUnit * 0.10f,
        center = Offset(center.x - halfW * 0.35f, center.y - sizeUnit * 0.08f),
    )

    // Tiny golden seed speckles
    val seedR = (sizeUnit * 0.045f).coerceAtLeast(1f)
    drawCircle(palette.strawberrySeed, seedR, Offset(center.x + halfW * 0.30f, center.y - sizeUnit * 0.05f))
    drawCircle(palette.strawberrySeed, seedR, Offset(center.x - halfW * 0.15f, center.y + sizeUnit * 0.16f))
    drawCircle(palette.strawberrySeed, seedR, Offset(center.x + halfW * 0.18f, center.y + sizeUnit * 0.20f))
}

private fun DrawScope.drawSunflowerStages(
    stage: PlotStage,
    cx: Float,
    groundY: Float,
    unit: Float,
    palette: BotanicalPalette,
) {
    val stalkHeight = when (stage) {
        PlotStage.GROWING -> unit * 0.44f
        PlotStage.MATURE -> unit * 0.56f
        else -> unit * 0.62f
    }
    val headCenter = Offset(cx, groundY - stalkHeight)
    val stemWidth = (unit * 0.065f).coerceAtLeast(2.4f)

    drawLine(
        color = palette.stemGreen,
        start = Offset(cx, groundY),
        end = headCenter,
        strokeWidth = stemWidth,
        cap = StrokeCap.Round,
    )

    // Alternating stem leaves
    drawLeafBlade(Offset(cx, groundY - stalkHeight * 0.38f), unit * 0.24f, -60f, palette.leafMid, aspect = 0.58f)
    drawLeafBlade(Offset(cx, groundY - stalkHeight * 0.58f), unit * 0.22f, 60f, palette.leafBright, aspect = 0.58f)

    when (stage) {
        PlotStage.GROWING -> {
            // Closed bud with tiny golden peak
            drawCircle(color = palette.sunflowerPetal, radius = unit * 0.09f, center = Offset(cx, headCenter.y - unit * 0.02f))
            drawLeafBlade(Offset(cx, headCenter.y + unit * 0.05f), unit * 0.15f, -26f, palette.leafDark, aspect = 0.55f)
            drawLeafBlade(Offset(cx, headCenter.y + unit * 0.05f), unit * 0.15f, 26f, palette.leafMid, aspect = 0.55f)
        }
        PlotStage.MATURE -> {
            drawSunflowerHead(
                center = headCenter,
                outerRadius = unit * 0.22f,
                petalCount = 8,
                palette = palette,
            )
        }
        PlotStage.READY_TO_HARVEST -> {
            drawSunflowerHead(
                center = headCenter,
                outerRadius = unit * 0.28f,
                petalCount = 12,
                palette = palette,
            )
        }
        else -> Unit
    }
}

private fun DrawScope.drawSunflowerHead(
    center: Offset,
    outerRadius: Float,
    petalCount: Int,
    palette: BotanicalPalette,
) {
    // Back layer petals (deep golden)
    val halfStep = 180f / petalCount
    for (i in 0 until petalCount) {
        val angle = i * (360f / petalCount) + halfStep
        drawSunflowerPetal(center, outerRadius * 0.94f, angle, palette.sunflowerPetalDeep)
    }
    // Front layer petals (bright sunshine)
    for (i in 0 until petalCount) {
        val angle = i * (360f / petalCount)
        drawSunflowerPetal(center, outerRadius, angle, palette.sunflowerPetal)
    }
    // Seed disk
    val diskRadius = outerRadius * 0.48f
    drawCircle(color = palette.sunflowerCenterRing, radius = diskRadius * 1.12f, center = center)
    drawCircle(color = palette.sunflowerCenter, radius = diskRadius, center = center)
    // Subtle seed dots inside disk
    val dotR = (diskRadius * 0.11f).coerceAtLeast(1f)
    for (i in 0 until 6) {
        val rad = i * (PI / 3.0)
        val dx = cos(rad).toFloat() * diskRadius * 0.52f
        val dy = sin(rad).toFloat() * diskRadius * 0.52f
        drawCircle(color = palette.sunflowerCenterRing, radius = dotR, center = Offset(center.x + dx, center.y + dy))
    }
}

private fun DrawScope.drawSunflowerPetal(
    center: Offset,
    radius: Float,
    angleDeg: Float,
    color: Color,
) {
    val petalWidth = radius * 0.34f
    val topY = center.y - radius
    val path = Path().apply {
        moveTo(center.x, center.y)
        cubicTo(
            center.x - petalWidth,
            center.y - radius * 0.45f,
            center.x - petalWidth * 0.65f,
            topY,
            center.x,
            topY,
        )
        cubicTo(
            center.x + petalWidth * 0.65f,
            topY,
            center.x + petalWidth,
            center.y - radius * 0.45f,
            center.x,
            center.y,
        )
        close()
    }
    rotate(degrees = angleDeg, pivot = center) {
        drawPath(path = path, color = color)
    }
}

private fun DrawScope.drawTomatoStages(
    stage: PlotStage,
    cx: Float,
    groundY: Float,
    unit: Float,
    palette: BotanicalPalette,
) {
    val topY = groundY - unit * 0.54f
    val stemW = (unit * 0.055f).coerceAtLeast(2f)

    // Main vine + branching arms
    drawLine(palette.stemGreen, Offset(cx, groundY), Offset(cx, topY + unit * 0.08f), strokeWidth = stemW, cap = StrokeCap.Round)
    drawLine(palette.stemGreen, Offset(cx, groundY - unit * 0.24f), Offset(cx - unit * 0.18f, groundY - unit * 0.34f), strokeWidth = stemW * 0.78f, cap = StrokeCap.Round)
    drawLine(palette.stemGreen, Offset(cx, groundY - unit * 0.30f), Offset(cx + unit * 0.18f, groundY - unit * 0.40f), strokeWidth = stemW * 0.78f, cap = StrokeCap.Round)

    drawLeafBlade(Offset(cx - unit * 0.10f, groundY - unit * 0.30f), unit * 0.20f, -66f, palette.leafDark, aspect = 0.55f)
    drawLeafBlade(Offset(cx + unit * 0.10f, groundY - unit * 0.35f), unit * 0.20f, 66f, palette.leafMid, aspect = 0.55f)
    drawLeafBlade(Offset(cx, topY + unit * 0.10f), unit * 0.20f, -15f, palette.leafBright, aspect = 0.55f)

    when (stage) {
        PlotStage.GROWING -> {
            // Tiny green fruit buds and yellow tomato blossoms
            drawCircle(palette.leafBright, radius = unit * 0.065f, center = Offset(cx - unit * 0.15f, groundY - unit * 0.20f))
            drawBlossom(Offset(cx + unit * 0.16f, groundY - unit * 0.36f), unit * 0.075f, palette, petalColor = palette.sunflowerPetal)
            drawBlossom(Offset(cx - unit * 0.12f, groundY - unit * 0.42f), unit * 0.07f, palette, petalColor = palette.sunflowerPetal)
        }
        PlotStage.MATURE -> {
            drawTomatoFruit(Offset(cx - unit * 0.15f, groundY - unit * 0.20f), unit * 0.125f, palette.tomatoOrange, palette)
            drawTomatoFruit(Offset(cx + unit * 0.15f, groundY - unit * 0.24f), unit * 0.115f, palette.tomatoOrange, palette)
            drawTomatoFruit(Offset(cx, groundY - unit * 0.36f), unit * 0.11f, palette.leafBright, palette)
        }
        PlotStage.READY_TO_HARVEST -> {
            drawTomatoFruit(Offset(cx - unit * 0.17f, groundY - unit * 0.21f), unit * 0.15f, palette.tomatoRed, palette)
            drawTomatoFruit(Offset(cx + unit * 0.16f, groundY - unit * 0.24f), unit * 0.14f, palette.tomatoRed, palette)
            drawTomatoFruit(Offset(cx, groundY - unit * 0.13f), unit * 0.165f, palette.tomatoRed, palette)
        }
        else -> Unit
    }
}

private fun DrawScope.drawTomatoFruit(
    center: Offset,
    radius: Float,
    fruitColor: Color,
    palette: BotanicalPalette,
) {
    drawOval(
        color = fruitColor,
        topLeft = Offset(center.x - radius * 1.08f, center.y - radius * 0.94f),
        size = Size(radius * 2.16f, radius * 1.88f),
    )
    // Specular highlight arc
    drawCircle(
        color = palette.tomatoHighlight,
        radius = radius * 0.22f,
        center = Offset(center.x - radius * 0.42f, center.y - radius * 0.34f),
    )
    // Star calyx on top
    val calyxOrigin = Offset(center.x, center.y - radius * 0.86f)
    drawLeafBlade(calyxOrigin, radius * 0.56f, -68f, palette.leafDark, aspect = 0.42f)
    drawLeafBlade(calyxOrigin, radius * 0.56f, 68f, palette.leafDark, aspect = 0.42f)
    drawLeafBlade(calyxOrigin, radius * 0.44f, 0f, palette.leafBright, aspect = 0.42f)
}

private fun DrawScope.drawPumpkinStages(
    stage: PlotStage,
    cx: Float,
    groundY: Float,
    unit: Float,
    palette: BotanicalPalette,
) {
    when (stage) {
        PlotStage.GROWING -> {
            // Trailing vine, broad leaves, curling tendril, and yellow squash blossom
            drawPath(
                path = Path().apply {
                    moveTo(cx - unit * 0.26f, groundY - unit * 0.04f)
                    quadraticTo(cx, groundY - unit * 0.16f, cx + unit * 0.26f, groundY - unit * 0.06f)
                },
                color = palette.stemGreen,
                style = Stroke(width = (unit * 0.048f).coerceAtLeast(2f), cap = StrokeCap.Round),
            )
            drawLeafBlade(Offset(cx - unit * 0.14f, groundY - unit * 0.08f), unit * 0.24f, -40f, palette.leafDark, aspect = 0.78f)
            drawLeafBlade(Offset(cx + unit * 0.14f, groundY - unit * 0.08f), unit * 0.24f, 40f, palette.leafMid, aspect = 0.78f)
            drawBlossom(Offset(cx, groundY - unit * 0.22f), unit * 0.11f, palette, petalColor = palette.sunflowerPetal)
            drawTendril(Offset(cx + unit * 0.20f, groundY - unit * 0.09f), unit * 0.12f, palette.stemGreen)
        }
        PlotStage.MATURE -> {
            drawLeafBlade(Offset(cx - unit * 0.20f, groundY - unit * 0.06f), unit * 0.25f, -50f, palette.leafDark, aspect = 0.78f)
            drawPumpkinBody(
                center = Offset(cx, groundY - unit * 0.16f),
                width = unit * 0.44f,
                height = unit * 0.34f,
                bodyColor = palette.pumpkinHighlight,
                shadeColor = palette.pumpkinOrange,
                highlightColor = palette.sunflowerPetal,
                stemColor = palette.pumpkinStem,
            )
            drawTendril(Offset(cx + unit * 0.20f, groundY - unit * 0.24f), unit * 0.13f, palette.stemGreen)
        }
        PlotStage.READY_TO_HARVEST -> {
            drawLeafBlade(Offset(cx - unit * 0.24f, groundY - unit * 0.06f), unit * 0.26f, -54f, palette.leafDark, aspect = 0.78f)
            drawTendril(Offset(cx + unit * 0.22f, groundY - unit * 0.28f), unit * 0.14f, palette.leafBright)
            drawPumpkinBody(
                center = Offset(cx, groundY - unit * 0.21f),
                width = unit * 0.58f,
                height = unit * 0.44f,
                bodyColor = palette.pumpkinOrange,
                shadeColor = palette.pumpkinShade,
                highlightColor = palette.pumpkinHighlight,
                stemColor = palette.pumpkinStem,
            )
        }
        else -> Unit
    }
}

private fun DrawScope.drawPumpkinBody(
    center: Offset,
    width: Float,
    height: Float,
    bodyColor: Color,
    shadeColor: Color,
    highlightColor: Color,
    stemColor: Color,
) {
    // Woody curved stem
    val stemPath = Path().apply {
        moveTo(center.x - width * 0.06f, center.y - height * 0.44f)
        quadraticTo(
            center.x - width * 0.02f,
            center.y - height * 0.74f,
            center.x + width * 0.10f,
            center.y - height * 0.72f,
        )
        lineTo(center.x + width * 0.13f, center.y - height * 0.62f)
        quadraticTo(
            center.x + width * 0.05f,
            center.y - height * 0.60f,
            center.x + width * 0.06f,
            center.y - height * 0.44f,
        )
        close()
    }
    drawPath(path = stemPath, color = stemColor)

    // Outer lobes (shaded)
    drawOval(
        color = shadeColor,
        topLeft = Offset(center.x - width * 0.50f, center.y - height * 0.44f),
        size = Size(width * 0.48f, height * 0.88f),
    )
    drawOval(
        color = shadeColor,
        topLeft = Offset(center.x + width * 0.02f, center.y - height * 0.44f),
        size = Size(width * 0.48f, height * 0.88f),
    )
    // Inner lobes (warm orange)
    drawOval(
        color = bodyColor,
        topLeft = Offset(center.x - width * 0.36f, center.y - height * 0.48f),
        size = Size(width * 0.42f, height * 0.96f),
    )
    drawOval(
        color = bodyColor,
        topLeft = Offset(center.x - width * 0.06f, center.y - height * 0.48f),
        size = Size(width * 0.42f, height * 0.96f),
    )
    // Center rib lobe + highlight
    drawOval(
        color = bodyColor,
        topLeft = Offset(center.x - width * 0.19f, center.y - height * 0.50f),
        size = Size(width * 0.38f, height),
    )
    drawOval(
        color = highlightColor,
        topLeft = Offset(center.x - width * 0.11f, center.y - height * 0.36f),
        size = Size(width * 0.14f, height * 0.52f),
    )
}

private fun DrawScope.drawTendril(
    origin: Offset,
    sizeUnit: Float,
    color: Color,
) {
    val path = Path().apply {
        moveTo(origin.x, origin.y)
        cubicTo(
            origin.x + sizeUnit * 0.55f,
            origin.y - sizeUnit * 0.70f,
            origin.x + sizeUnit * 1.15f,
            origin.y - sizeUnit * 0.15f,
            origin.x + sizeUnit * 0.70f,
            origin.y + sizeUnit * 0.20f,
        )
        cubicTo(
            origin.x + sizeUnit * 0.45f,
            origin.y + sizeUnit * 0.35f,
            origin.x + sizeUnit * 0.40f,
            origin.y - sizeUnit * 0.08f,
            origin.x + sizeUnit * 0.68f,
            origin.y - sizeUnit * 0.10f,
        )
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(
            width = (sizeUnit * 0.16f).coerceAtLeast(1.5f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        ),
    )
}

private fun DrawScope.drawBlossom(
    center: Offset,
    radius: Float,
    palette: BotanicalPalette,
    petalColor: Color = palette.blossomWhite,
) {
    for (i in 0 until 5) {
        val rad = i * (2.0 * PI / 5.0) - PI / 2.0
        val px = center.x + cos(rad).toFloat() * radius * 0.62f
        val py = center.y + sin(rad).toFloat() * radius * 0.62f
        drawCircle(color = petalColor, radius = radius * 0.46f, center = Offset(px, py))
    }
    drawCircle(color = palette.blossomCenter, radius = radius * 0.34f, center = center)
}

private fun DrawScope.drawLeafBlade(
    origin: Offset,
    length: Float,
    angleDeg: Float,
    color: Color,
    aspect: Float = 0.55f,
) {
    val halfW = length * aspect * 0.5f
    val tipY = origin.y - length
    val path = Path().apply {
        moveTo(origin.x, origin.y)
        cubicTo(
            origin.x - halfW,
            origin.y - length * 0.35f,
            origin.x - halfW * 0.85f,
            origin.y - length * 0.80f,
            origin.x,
            tipY,
        )
        cubicTo(
            origin.x + halfW * 0.85f,
            origin.y - length * 0.80f,
            origin.x + halfW,
            origin.y - length * 0.35f,
            origin.x,
            origin.y,
        )
        close()
    }
    withTransform({
        rotate(degrees = angleDeg, pivot = origin)
    }) {
        drawPath(path = path, color = color)
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun PlantIllustrationMatrixPreview() {
    TinyGardenTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(AppSpacing.md),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
            ) {
                PlantCatalog.plants.forEach { config ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(config.type.displayNameRes()),
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.size(width = 64.dp, height = 20.dp),
                        )
                        PlotStage.entries.filter { it != PlotStage.EMPTY }.forEach { stage ->
                            Surface(
                                shape = AppShapes.small,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                            ) {
                                PlantIllustrationCanvas(
                                    plantType = config.type,
                                    stage = stage,
                                    showFullRootInReady = false,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .padding(4.dp),
                                )
                            }
                        }
                        PlantIllustrationSlot(
                            plantType = config.type,
                            discovered = false,
                            size = 36.dp,
                        )
                    }
                }
            }
        }
    }
}
