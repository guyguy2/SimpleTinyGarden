package com.happypuppy.simpletinygarden.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.happypuppy.simpletinygarden.domain.model.PlantType
import com.happypuppy.simpletinygarden.domain.model.PlotStage
import com.happypuppy.simpletinygarden.ui.theme.AppShapes
import com.happypuppy.simpletinygarden.ui.theme.AppSpacing
import com.happypuppy.simpletinygarden.ui.theme.LocalGardenColors
import com.happypuppy.simpletinygarden.ui.theme.LocalIsDarkTheme
import com.happypuppy.simpletinygarden.ui.theme.LocalReducedMotion
import com.happypuppy.simpletinygarden.ui.theme.TinyGardenTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Ephemeral one-shot animation triggers for a single plot tile.
 * Incrementing a nonce fires the corresponding non-blocking burst or bounce animation.
 */
@Immutable
data class PlotVisualEffects(
    val plantNonce: Int = 0,
    val waterNonce: Int = 0,
    val harvestNonce: Int = 0,
)

/**
 * Applies a tactile spring press scale to buttons and plot tiles, strictly disabled under
 * [LocalReducedMotion].
 */
fun Modifier.tactilePressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.95f,
): Modifier = composed {
    if (LocalReducedMotion.current) return@composed this
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "tactilePressScale",
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Layered Compose Canvas rendering a rounded warm garden soil plot, wet-soil darkening,
 * stage-appropriate botanical artwork, gentle breeze sway, ready-to-harvest glow,
 * seed pop bounce, water droplet burst, and harvest sparkle burst.
 *
 * Non-essential continuous sway, particles, and decorative springs respect [LocalReducedMotion].
 */
@Composable
fun GardenArtworkCanvas(
    plotIndex: Int,
    plantType: PlantType?,
    stage: PlotStage,
    isWatered: Boolean,
    modifier: Modifier = Modifier,
    effects: PlotVisualEffects = PlotVisualEffects(),
) {
    val gardenColors = LocalGardenColors.current
    val isDarkTheme = LocalIsDarkTheme.current
    val reducedMotion = LocalReducedMotion.current
    val palette = rememberBotanicalPalette(isDarkTheme = isDarkTheme)

    val targetSoilColor = if (isWatered) gardenColors.soilWet else gardenColors.soilDry
    val soilColor by animateColorAsState(
        targetValue = targetSoilColor,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 320),
        label = "soilColor",
    )

    val plantPopScale = remember { Animatable(1f) }
    LaunchedEffect(effects.plantNonce, reducedMotion) {
        if (effects.plantNonce > 0 && !reducedMotion) {
            plantPopScale.snapTo(0.42f)
            plantPopScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.48f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        } else {
            plantPopScale.snapTo(1f)
        }
    }

    val waterBurstProgress = remember { Animatable(0f) }
    LaunchedEffect(effects.waterNonce, reducedMotion) {
        if (effects.waterNonce > 0 && !reducedMotion) {
            waterBurstProgress.snapTo(0.01f)
            waterBurstProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = LinearOutSlowInEasing),
            )
            waterBurstProgress.snapTo(0f)
        } else {
            waterBurstProgress.snapTo(0f)
        }
    }

    val harvestBurstProgress = remember { Animatable(0f) }
    LaunchedEffect(effects.harvestNonce, reducedMotion) {
        if (effects.harvestNonce > 0 && !reducedMotion) {
            harvestBurstProgress.snapTo(0.01f)
            harvestBurstProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 620, easing = LinearOutSlowInEasing),
            )
            harvestBurstProgress.snapTo(0f)
        } else {
            harvestBurstProgress.snapTo(0f)
        }
    }

    val shouldSway = !reducedMotion && (
        stage == PlotStage.SPROUT ||
            stage == PlotStage.GROWING ||
            stage == PlotStage.MATURE ||
            stage == PlotStage.READY_TO_HARVEST
        )
    val shouldPulseReady = !reducedMotion && stage == PlotStage.READY_TO_HARVEST

    val swayDegrees: Float
    val readyGlowAlpha: Float
    if (shouldSway || shouldPulseReady) {
        val transition = rememberInfiniteTransition(label = "gardenPlotAmbient_$plotIndex")
        val animatedSway by if (shouldSway) {
            val phaseOffset = if (plotIndex % 2 == 0) 1f else -1f
            transition.animateFloat(
                initialValue = -3.2f * phaseOffset,
                targetValue = 3.2f * phaseOffset,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = 2400 + (plotIndex % 4) * 260,
                        easing = FastOutSlowInEasing,
                    ),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "breezeSway",
            )
        } else {
            remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
        }
        val animatedGlow by if (shouldPulseReady) {
            transition.animateFloat(
                initialValue = 0.18f,
                targetValue = 0.42f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "readyGlow",
            )
        } else {
            remember { androidx.compose.runtime.mutableFloatStateOf(0.26f) }
        }
        swayDegrees = animatedSway
        readyGlowAlpha = animatedGlow
    } else {
        swayDegrees = 0f
        readyGlowAlpha = if (stage == PlotStage.READY_TO_HARVEST) 0.26f else 0f
    }

    val soilHighlight = if (isDarkTheme) {
        Color.White.copy(alpha = if (isWatered) 0.10f else 0.14f)
    } else {
        Color.White.copy(alpha = if (isWatered) 0.12f else 0.20f)
    }
    val soilFurrow = if (isDarkTheme) {
        Color.Black.copy(alpha = if (isWatered) 0.38f else 0.28f)
    } else {
        Color(0xFF3E2202).copy(alpha = if (isWatered) 0.34f else 0.24f)
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val groundY = h * 0.78f
        val cx = w * 0.5f

        if (stage == PlotStage.READY_TO_HARVEST && readyGlowAlpha > 0f) {
            drawReadyGlow(
                center = Offset(cx, h * 0.44f),
                radius = minOf(w, h) * 0.46f,
                glowColor = gardenColors.sunshineAccent,
                alpha = readyGlowAlpha,
            )
        }

        drawSoilBed(
            width = w,
            height = h,
            groundY = groundY,
            soilColor = soilColor,
            furrowColor = soilFurrow,
            highlightColor = soilHighlight,
            isWatered = isWatered,
            waterRippleColor = gardenColors.waterAccent,
            waterBurstProgress = waterBurstProgress.value,
        )

        if (plantType != null && stage != PlotStage.EMPTY) {
            val scale = plantPopScale.value
            if (scale != 1f) {
                withTransform({
                    scale(scaleX = scale, scaleY = scale, pivot = Offset(cx, groundY))
                }) {
                    drawPlantStage(
                        plantType = plantType,
                        stage = stage,
                        palette = palette,
                        isDarkTheme = isDarkTheme,
                        swayDegrees = swayDegrees,
                        showFullRootInReady = false,
                        groundLineRatio = 0.78f,
                    )
                }
            } else {
                drawPlantStage(
                    plantType = plantType,
                    stage = stage,
                    palette = palette,
                    isDarkTheme = isDarkTheme,
                    swayDegrees = swayDegrees,
                    showFullRootInReady = false,
                    groundLineRatio = 0.78f,
                )
            }
        }

        if (waterBurstProgress.value in 0.01f..0.99f) {
            drawWaterDropletBurst(
                center = Offset(cx, groundY - minOf(w, h) * 0.14f),
                radiusSpan = minOf(w, h) * 0.42f,
                progress = waterBurstProgress.value,
                dropletColor = gardenColors.waterAccent,
            )
        }

        if (harvestBurstProgress.value in 0.01f..0.99f) {
            drawHarvestSparkleBurst(
                center = Offset(cx, h * 0.44f),
                radiusSpan = minOf(w, h) * 0.46f,
                progress = harvestBurstProgress.value,
                sparklePrimary = gardenColors.sunshineAccent,
                sparkleSecondary = palette.blossomWhite,
            )
        }
    }
}

private fun DrawScope.drawReadyGlow(
    center: Offset,
    radius: Float,
    glowColor: Color,
    alpha: Float,
) {
    if (radius <= 0f) return
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                glowColor.copy(alpha = alpha),
                glowColor.copy(alpha = alpha * 0.35f),
                Color.Transparent,
            ),
            center = center,
            radius = radius,
        ),
        radius = radius,
        center = center,
    )
}

private fun DrawScope.drawSoilBed(
    width: Float,
    height: Float,
    groundY: Float,
    soilColor: Color,
    furrowColor: Color,
    highlightColor: Color,
    isWatered: Boolean,
    waterRippleColor: Color,
    waterBurstProgress: Float,
) {
    val bedLeft = width * 0.08f
    val bedWidth = width * 0.84f
    val bedTop = groundY - height * 0.08f
    val bedHeight = (height - bedTop).coerceAtLeast(height * 0.18f)
    val corner = bedHeight * 0.55f

    // Base rounded soil mound
    drawRoundRect(
        color = soilColor,
        topLeft = Offset(bedLeft, bedTop),
        size = Size(bedWidth, bedHeight),
        cornerRadius = CornerRadius(corner, corner),
    )

    // Soft top rim highlight
    drawLine(
        color = highlightColor,
        start = Offset(bedLeft + bedWidth * 0.14f, bedTop + bedHeight * 0.24f),
        end = Offset(bedLeft + bedWidth * 0.86f, bedTop + bedHeight * 0.24f),
        strokeWidth = (bedHeight * 0.10f).coerceAtLeast(1.5f),
        cap = StrokeCap.Round,
    )

    // Tilled furrow lines + tiny organic soil pebbles
    val furrowStroke = (bedHeight * 0.08f).coerceAtLeast(1.4f)
    drawLine(
        color = furrowColor,
        start = Offset(bedLeft + bedWidth * 0.20f, bedTop + bedHeight * 0.56f),
        end = Offset(bedLeft + bedWidth * 0.45f, bedTop + bedHeight * 0.56f),
        strokeWidth = furrowStroke,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = furrowColor,
        start = Offset(bedLeft + bedWidth * 0.56f, bedTop + bedHeight * 0.62f),
        end = Offset(bedLeft + bedWidth * 0.80f, bedTop + bedHeight * 0.62f),
        strokeWidth = furrowStroke,
        cap = StrokeCap.Round,
    )

    val pebbleR = (bedHeight * 0.07f).coerceAtLeast(1.4f)
    drawCircle(furrowColor, pebbleR, Offset(bedLeft + bedWidth * 0.26f, bedTop + bedHeight * 0.78f))
    drawCircle(furrowColor, pebbleR * 0.85f, Offset(bedLeft + bedWidth * 0.72f, bedTop + bedHeight * 0.76f))

    if (isWatered) {
        drawOval(
            color = waterRippleColor.copy(alpha = 0.22f),
            topLeft = Offset(bedLeft + bedWidth * 0.24f, bedTop + bedHeight * 0.14f),
            size = Size(bedWidth * 0.52f, bedHeight * 0.30f),
        )
    }

    if (waterBurstProgress in 0.01f..0.99f) {
        val rippleScale = 0.45f + waterBurstProgress * 0.55f
        val rippleW = bedWidth * 0.72f * rippleScale
        val rippleH = bedHeight * 0.46f * rippleScale
        drawOval(
            color = waterRippleColor.copy(alpha = (1f - waterBurstProgress) * 0.65f),
            topLeft = Offset(width * 0.5f - rippleW * 0.5f, groundY - rippleH * 0.35f),
            size = Size(rippleW, rippleH),
            style = Stroke(width = 2.2f),
        )
    }
}

private fun DrawScope.drawWaterDropletBurst(
    center: Offset,
    radiusSpan: Float,
    progress: Float,
    dropletColor: Color,
) {
    val alpha = (1f - progress).coerceIn(0f, 1f)
    val count = 8
    val dropRadius = (radiusSpan * 0.085f).coerceAtLeast(2.2f)
    for (i in 0 until count) {
        val angleRad = (-PI * 0.90) + (i.toDouble() / (count - 1)) * (PI * 0.80)
        val distance = radiusSpan * (0.28f + 0.72f * progress)
        val x = center.x + cos(angleRad).toFloat() * distance
        // Slight gravity arc as droplets fall toward the soil bed
        val gravityOffset = radiusSpan * 0.36f * progress * progress
        val y = center.y + sin(angleRad).toFloat() * distance + gravityOffset
        val r = dropRadius * (1f - progress * 0.45f)
        drawCircle(
            color = dropletColor.copy(alpha = alpha),
            radius = r,
            center = Offset(x, y),
        )
    }
}

private fun DrawScope.drawHarvestSparkleBurst(
    center: Offset,
    radiusSpan: Float,
    progress: Float,
    sparklePrimary: Color,
    sparkleSecondary: Color,
) {
    val alpha = (1f - progress * 0.92f).coerceIn(0f, 1f)
    val count = 8
    for (i in 0 until count) {
        val angleRad = i * (2.0 * PI / count) + progress * 0.35
        val distance = radiusSpan * (0.22f + 0.78f * progress)
        val x = center.x + cos(angleRad).toFloat() * distance
        val y = center.y + sin(angleRad).toFloat() * distance - radiusSpan * 0.14f * progress
        val starSize = radiusSpan * (if (i % 2 == 0) 0.16f else 0.11f) * (1f - progress * 0.35f)
        val color = (if (i % 2 == 0) sparklePrimary else sparkleSecondary).copy(alpha = alpha)
        drawFourPointStar(
            center = Offset(x, y),
            radius = starSize,
            color = color,
        )
    }
}

private fun DrawScope.drawFourPointStar(
    center: Offset,
    radius: Float,
    color: Color,
) {
    val inner = radius * 0.32f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(path = path, color = color)
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun GardenArtworkCanvasPreview() {
    TinyGardenTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Row(
                modifier = Modifier.padding(AppSpacing.md),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
            ) {
                Surface(
                    shape = AppShapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    GardenArtworkCanvas(
                        plotIndex = 0,
                        plantType = null,
                        stage = PlotStage.EMPTY,
                        isWatered = false,
                        modifier = Modifier
                            .size(72.dp)
                            .padding(6.dp),
                    )
                }
                Surface(
                    shape = AppShapes.medium,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    GardenArtworkCanvas(
                        plotIndex = 1,
                        plantType = PlantType.SUNFLOWER,
                        stage = PlotStage.PLANTED_SEED,
                        isWatered = false,
                        modifier = Modifier
                            .size(72.dp)
                            .padding(6.dp),
                    )
                }
                Surface(
                    shape = AppShapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    GardenArtworkCanvas(
                        plotIndex = 2,
                        plantType = PlantType.TOMATO,
                        stage = PlotStage.GROWING,
                        isWatered = true,
                        modifier = Modifier
                            .size(72.dp)
                            .padding(6.dp),
                    )
                }
                Surface(
                    shape = AppShapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    GardenArtworkCanvas(
                        plotIndex = 3,
                        plantType = PlantType.PUMPKIN,
                        stage = PlotStage.READY_TO_HARVEST,
                        isWatered = true,
                        modifier = Modifier
                            .size(72.dp)
                            .padding(6.dp),
                    )
                }
            }
        }
    }
}
