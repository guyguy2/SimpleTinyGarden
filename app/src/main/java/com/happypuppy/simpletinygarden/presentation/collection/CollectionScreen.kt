package com.happypuppy.simpletinygarden.presentation.collection

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happypuppy.simpletinygarden.R
import com.happypuppy.simpletinygarden.domain.model.PlantCatalog
import com.happypuppy.simpletinygarden.domain.model.PlantType
import com.happypuppy.simpletinygarden.presentation.components.AppTopBar
import com.happypuppy.simpletinygarden.presentation.components.PlantIllustrationSlot
import com.happypuppy.simpletinygarden.presentation.components.displayNameRes
import com.happypuppy.simpletinygarden.presentation.components.formatGrowthDuration
import com.happypuppy.simpletinygarden.ui.theme.AppShapes
import com.happypuppy.simpletinygarden.ui.theme.AppSpacing
import com.happypuppy.simpletinygarden.ui.theme.TinyGardenTheme
import com.happypuppy.simpletinygarden.ui.theme.darkModeCardBorder
import com.happypuppy.simpletinygarden.ui.theme.tabular
import org.koin.androidx.compose.koinViewModel

/**
 * Stateful Collection root composable observing live plant discovery and harvest stats.
 */
@Composable
fun CollectionRoot(
    modifier: Modifier = Modifier,
    viewModel: CollectionViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CollectionScreen(
        state = state,
        modifier = modifier,
    )
}

/**
 * Pure, previewable Collection screen displaying discovery progress (`X / 5`),
 * total harvests, and per-plant discovered/undiscovered cards.
 */
@Composable
fun CollectionScreen(
    state: CollectionUiState,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            AppTopBar(title = stringResource(R.string.collection_title))
        },
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            val useTwoColumns = maxWidth >= 600.dp && LocalDensity.current.fontScale < 1.5f

            Column(
                modifier = Modifier
                    .widthIn(max = AppSpacing.maxContentWidth)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.lg),
            ) {
                CollectionSummaryCard(state = state)

                if (useTwoColumns) {
                    val rows = state.entries.chunked(2)
                    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.md)) {
                        rows.forEach { rowEntries ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
                            ) {
                                rowEntries.forEach { entry ->
                                    CollectionPlantCard(
                                        entry = entry,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                    )
                                }
                                if (rowEntries.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.md)) {
                        state.entries.forEach { entry ->
                            CollectionPlantCard(entry = entry)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(AppSpacing.md))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CollectionSummaryCard(
    state: CollectionUiState,
    modifier: Modifier = Modifier,
) {
    val progressDescription = stringResource(
        R.string.cd_collection_progress,
        state.discoveredCount,
        state.totalPlants,
    )
    val summaryMessage = when {
        state.discoveredCount == 0 -> stringResource(R.string.collection_summary_empty)
        state.discoveredCount >= state.totalPlants -> stringResource(R.string.collection_summary_complete)
        else -> stringResource(R.string.collection_summary_in_progress)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("collection_summary_card"),
        shape = AppShapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = darkModeCardBorder(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)) {
                    Text(
                        text = stringResource(R.string.collection_discovered_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(
                            R.string.collection_discovered_ratio,
                            state.discoveredCount,
                            state.totalPlants,
                        ),
                        style = MaterialTheme.typography.headlineMedium.tabular(),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("collection_discovered_ratio"),
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)) {
                    Text(
                        text = stringResource(R.string.collection_total_harvests_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = state.totalHarvests.toString(),
                            style = MaterialTheme.typography.headlineMedium.tabular(),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("collection_total_harvests"),
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { state.completionProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(AppShapes.small)
                    .semantics { contentDescription = progressDescription },
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                strokeCap = StrokeCap.Round,
            )

            Text(
                text = summaryMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CollectionPlantCard(
    entry: CollectionPlantItemUi,
    modifier: Modifier = Modifier,
) {
    val plantName = stringResource(entry.plantType.displayNameRes())
    val harvestLabel = if (entry.harvestCount > 0) {
        pluralStringResource(
            R.plurals.collection_harvest_count,
            entry.harvestCount,
            entry.harvestCount,
        )
    } else {
        stringResource(R.string.collection_not_harvested_yet)
    }

    val containerColor = if (entry.discovered) {
        MaterialTheme.colorScheme.surfaceContainerLow
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val borderStroke = if (entry.discovered) {
        darkModeCardBorder() ?: BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("collection_card_${entry.plantType.name}"),
        shape = AppShapes.large,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = borderStroke,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppSpacing.lg),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlantIllustrationSlot(
                plantType = entry.plantType,
                discovered = entry.discovered,
                muted = !entry.discovered,
                size = 56.dp,
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.xs),
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.xs),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = plantName,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (entry.discovered) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Surface(
                        shape = AppShapes.small,
                        color = if (entry.discovered) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                        contentColor = if (entry.discovered) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = AppSpacing.sm, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = if (entry.discovered) {
                                    Icons.Rounded.CheckCircle
                                } else {
                                    Icons.Rounded.Lock
                                },
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = stringResource(
                                    if (entry.discovered) {
                                        R.string.collection_status_discovered
                                    } else {
                                        R.string.collection_status_undiscovered
                                    },
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                            )
                        }
                    }
                }

                Text(
                    text = if (entry.discovered) {
                        harvestLabel
                    } else {
                        stringResource(R.string.collection_undiscovered_hint, plantName)
                    },
                    style = MaterialTheme.typography.bodyMedium.tabular(),
                    color = if (entry.discovered) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.xs),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = formatGrowthDuration(entry.growthDurationMs),
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MonetizationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = stringResource(R.string.shop_reward_label, entry.harvestReward),
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@PreviewScreenSizes
@Composable
private fun CollectionScreenPreview() {
    val sampleEntries = PlantCatalog.plants.map { config ->
        when (config.type) {
            PlantType.CARROT -> CollectionPlantItemUi(
                plantType = config.type,
                discovered = true,
                harvestCount = 7,
                growthDurationMs = config.growthDurationMs,
                harvestReward = config.harvestReward,
            )
            PlantType.STRAWBERRY -> CollectionPlantItemUi(
                plantType = config.type,
                discovered = true,
                harvestCount = 1,
                growthDurationMs = config.growthDurationMs,
                harvestReward = config.harvestReward,
            )
            else -> CollectionPlantItemUi(
                plantType = config.type,
                discovered = false,
                harvestCount = 0,
                growthDurationMs = config.growthDurationMs,
                harvestReward = config.harvestReward,
            )
        }
    }
    TinyGardenTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            CollectionScreen(
                state = CollectionUiState(
                    isLoaded = true,
                    discoveredCount = 2,
                    totalPlants = 5,
                    totalHarvests = 8,
                    completionProgress = 0.4f,
                    entries = sampleEntries,
                ),
            )
        }
    }
}
