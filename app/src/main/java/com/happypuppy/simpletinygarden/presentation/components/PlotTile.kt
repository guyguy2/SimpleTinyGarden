package com.happypuppy.simpletinygarden.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.happypuppy.simpletinygarden.R
import com.happypuppy.simpletinygarden.domain.model.PlantCatalog
import com.happypuppy.simpletinygarden.domain.model.PlantType
import com.happypuppy.simpletinygarden.domain.model.PlotStage
import com.happypuppy.simpletinygarden.presentation.garden.PlotTileUi
import com.happypuppy.simpletinygarden.ui.theme.AppShapes
import com.happypuppy.simpletinygarden.ui.theme.AppSpacing
import com.happypuppy.simpletinygarden.ui.theme.LocalGardenColors
import com.happypuppy.simpletinygarden.ui.theme.LocalReducedMotion
import com.happypuppy.simpletinygarden.ui.theme.TinyGardenTheme
import com.happypuppy.simpletinygarden.ui.theme.tabular

/**
 * Interactive tile representing one plot in the 3x3 garden grid with non-color-only stage badges,
 * growth progress, and accessible countdown readouts.
 */
@Composable
fun PlotTile(
    plot: PlotTileUi,
    selectedSeed: PlantType,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    effects: PlotVisualEffects = PlotVisualEffects(),
) {
    val gardenColors = LocalGardenColors.current
    val reducedMotion = LocalReducedMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val animatedProgress by animateFloatAsState(
        targetValue = plot.progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 250),
        label = "plotProgress",
    )
    val displayProgress = if (reducedMotion) plot.progress.coerceIn(0f, 1f) else animatedProgress

    val containerColor: Color
    val contentColor: Color
    val borderStroke: BorderStroke
    when (plot.stage) {
        PlotStage.EMPTY -> {
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            borderStroke = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        }
        PlotStage.PLANTED_SEED -> {
            containerColor = MaterialTheme.colorScheme.secondaryContainer
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            borderStroke = BorderStroke(1.5.dp, gardenColors.soilDry)
        }
        PlotStage.SPROUT, PlotStage.GROWING, PlotStage.MATURE -> {
            containerColor = MaterialTheme.colorScheme.surfaceContainer
            contentColor = MaterialTheme.colorScheme.onSurface
            borderStroke = BorderStroke(1.5.dp, gardenColors.soilWet)
        }
        PlotStage.READY_TO_HARVEST -> {
            containerColor = MaterialTheme.colorScheme.primaryContainer
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            borderStroke = BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        }
    }

    val plotNumber = plot.plotIndex + 1
    val plantName = plot.plantType?.let { stringResource(it.displayNameRes()) }
    val selectedSeedName = stringResource(selectedSeed.displayNameRes())
    val stageLabel = stringResource(plot.stage.labelRes())
    val remainingLabel = formatRemainingTime(plot.remainingMs)

    val accessibilityDescription = when (plot.stage) {
        PlotStage.EMPTY -> stringResource(R.string.cd_plot_empty, plotNumber, selectedSeedName)
        PlotStage.PLANTED_SEED -> stringResource(
            R.string.cd_plot_planted,
            plotNumber,
            plantName ?: selectedSeedName,
        )
        PlotStage.SPROUT, PlotStage.GROWING, PlotStage.MATURE -> stringResource(
            R.string.cd_plot_growing,
            plotNumber,
            plantName ?: selectedSeedName,
            stageLabel,
            remainingLabel,
        )
        PlotStage.READY_TO_HARVEST -> {
            val reward = plot.plantType?.let { PlantCatalog.configFor(it).harvestReward } ?: 0
            stringResource(
                R.string.cd_plot_ready,
                plotNumber,
                plantName ?: selectedSeedName,
                reward,
            )
        }
    }

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = AppShapes.large,
        color = containerColor,
        contentColor = contentColor,
        border = borderStroke,
        modifier = modifier
            .tactilePressScale(interactionSource = interactionSource, pressedScale = 0.95f)
            .defaultMinSize(
                minWidth = AppSpacing.minTouchTarget,
                minHeight = AppSpacing.minTouchTarget,
            )
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = accessibilityDescription
            }
            .testTag("garden_plot_${plot.plotIndex}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(AppSpacing.sm),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .heightIn(min = 44.dp),
            ) {
                GardenArtworkCanvas(
                    plotIndex = plot.plotIndex,
                    plantType = plot.plantType,
                    stage = plot.stage,
                    isWatered = plot.isWatered,
                    effects = effects,
                    modifier = Modifier.fillMaxSize(),
                )
                Icon(
                    imageVector = plot.stage.iconVector(),
                    contentDescription = null,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(14.dp),
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (plantName != null) {
                    Text(
                        text = plantName,
                        style = MaterialTheme.typography.labelMedium,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                when (plot.stage) {
                    PlotStage.EMPTY -> {
                        Text(
                            text = stageLabel,
                            style = MaterialTheme.typography.labelMedium,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    PlotStage.PLANTED_SEED -> {
                        Surface(
                            shape = AppShapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ) {
                            Text(
                                text = stageLabel,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                maxLines = 1,
                            )
                        }
                    }
                    PlotStage.SPROUT, PlotStage.GROWING, PlotStage.MATURE -> {
                        Text(
                            text = stageLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = remainingLabel,
                            style = MaterialTheme.typography.labelMedium.tabular(),
                            maxLines = 1,
                        )
                    }
                    PlotStage.READY_TO_HARVEST -> {
                        val reward = plot.plantType?.let { PlantCatalog.configFor(it).harvestReward } ?: 0
                        Text(
                            text = stageLabel,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                        )
                        Surface(
                            shape = AppShapes.small,
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ) {
                            Text(
                                text = stringResource(R.string.reward_coins_short, reward),
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            if (plot.stage == PlotStage.SPROUT ||
                plot.stage == PlotStage.GROWING ||
                plot.stage == PlotStage.MATURE
            ) {
                LinearProgressIndicator(
                    progress = { displayProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp),
                    color = gardenColors.leafAccent,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    strokeCap = StrokeCap.Round,
                )
            }
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun PlotTileStatesPreview() {
    TinyGardenTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Row(
                modifier = Modifier.padding(AppSpacing.md),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
            ) {
                PlotTile(
                    plot = PlotTileUi(0, null, PlotStage.EMPTY, 0f, 0L, false),
                    selectedSeed = PlantType.CARROT,
                    onClick = {},
                    modifier = Modifier.size(104.dp),
                )
                PlotTile(
                    plot = PlotTileUi(1, PlantType.CARROT, PlotStage.PLANTED_SEED, 0f, 30_000L, false),
                    selectedSeed = PlantType.CARROT,
                    onClick = {},
                    modifier = Modifier.size(104.dp),
                )
                PlotTile(
                    plot = PlotTileUi(2, PlantType.STRAWBERRY, PlotStage.GROWING, 0.52f, 29_000L, true),
                    selectedSeed = PlantType.CARROT,
                    onClick = {},
                    modifier = Modifier.size(104.dp),
                )
                PlotTile(
                    plot = PlotTileUi(3, PlantType.SUNFLOWER, PlotStage.READY_TO_HARVEST, 1f, 0L, true),
                    selectedSeed = PlantType.CARROT,
                    onClick = {},
                    modifier = Modifier.size(104.dp),
                )
            }
        }
    }
}
