package com.happypuppy.simpletinygarden.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.happypuppy.simpletinygarden.R
import com.happypuppy.simpletinygarden.domain.model.PlantCatalog
import com.happypuppy.simpletinygarden.domain.model.PlantType
import com.happypuppy.simpletinygarden.domain.model.PlotStage
import com.happypuppy.simpletinygarden.presentation.garden.SeedOptionUi
import com.happypuppy.simpletinygarden.ui.theme.AppShapes
import com.happypuppy.simpletinygarden.ui.theme.AppSpacing
import com.happypuppy.simpletinygarden.ui.theme.TinyGardenTheme
import com.happypuppy.simpletinygarden.ui.theme.darkModeCardBorder
import com.happypuppy.simpletinygarden.ui.theme.tabular

/**
 * Bottom quick active-seed selector card displaying all 5 plant seeds, effective costs,
 * affordability/recovery badges, and quick navigation shortcuts to Shop and Collection.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickSeedBar(
    seedOptions: List<SeedOptionUi>,
    onSelectSeed: (PlantType) -> Unit,
    onOpenShop: () -> Unit,
    onOpenCollection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = AppShapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = darkModeCardBorder(),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(AppSpacing.md),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(AppSpacing.xs),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.quick_seed_section_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onOpenShop,
                        contentPadding = PaddingValues(horizontal = AppSpacing.sm, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = AppSpacing.minTouchTarget)
                            .testTag("quick_nav_shop"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Storefront,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.quick_action_shop),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }

                    TextButton(
                        onClick = onOpenCollection,
                        contentPadding = PaddingValues(horizontal = AppSpacing.sm, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = AppSpacing.minTouchTarget)
                            .testTag("quick_nav_collection"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoStories,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.quick_action_collection),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(
                    items = seedOptions,
                    key = { it.plantType.name },
                ) { option ->
                    SeedOptionChip(
                        option = option,
                        onClick = { onSelectSeed(option.plantType) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SeedOptionChip(
    option: SeedOptionUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val plantName = stringResource(option.plantType.displayNameRes())
    val growthLabel = formatRemainingTime(option.growthDurationMs)
    val stateLabel = stringResource(
        if (option.isSelected) {
            R.string.cd_seed_state_selected
        } else {
            R.string.cd_seed_state_not_selected
        },
    )
    val contentDesc = when {
        option.isFreeRecovery -> stringResource(
            R.string.cd_seed_option_free,
            plantName,
            growthLabel,
            option.harvestReward,
            stateLabel,
        )
        option.isAffordable -> stringResource(
            R.string.cd_seed_option_affordable,
            plantName,
            option.effectiveCost,
            growthLabel,
            option.harvestReward,
            stateLabel,
        )
        else -> stringResource(
            R.string.cd_seed_option_unaffordable,
            plantName,
            option.effectiveCost,
            stateLabel,
        )
    }

    val containerColor = when {
        option.isSelected -> MaterialTheme.colorScheme.primaryContainer
        option.isAffordable -> MaterialTheme.colorScheme.surfaceContainerLowest
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentColor = when {
        option.isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
        option.isAffordable -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val borderStroke = if (option.isSelected) {
        BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }
    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = AppShapes.medium,
        color = containerColor,
        contentColor = contentColor,
        border = borderStroke,
        modifier = modifier
            .tactilePressScale(interactionSource = interactionSource, pressedScale = 0.96f)
            .defaultMinSize(minWidth = 92.dp, minHeight = AppSpacing.minTouchTarget)
            .semantics(mergeDescendants = true) {
                role = Role.RadioButton
                selected = option.isSelected
                contentDescription = contentDesc
            }
            .testTag("seed_option_${option.plantType.name}"),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = AppSpacing.md, vertical = AppSpacing.sm),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AppSpacing.xs),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PlantIllustrationCanvas(
                    plantType = option.plantType,
                    stage = PlotStage.READY_TO_HARVEST,
                    muted = !option.isAffordable && !option.isSelected,
                    modifier = Modifier.size(28.dp),
                )
                if (option.isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                } else if (!option.isAffordable) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }

            Text(
                text = plantName,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (option.isFreeRecovery) {
                    Surface(
                        shape = AppShapes.small,
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ) {
                        Text(
                            text = stringResource(R.string.seed_free_badge),
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            maxLines = 1,
                        )
                    }
                } else {
                    Icon(
                        imageVector = Icons.Rounded.MonetizationOn,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = if (option.isAffordable) {
                            stringResource(R.string.seed_cost_coins, option.effectiveCost)
                        } else {
                            stringResource(R.string.seed_locked_badge, option.effectiveCost)
                        },
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun QuickSeedBarPreview() {
    val sampleOptions = PlantCatalog.plants.mapIndexed { index, config ->
        SeedOptionUi(
            plantType = config.type,
            baseCost = config.seedCost,
            effectiveCost = config.seedCost,
            harvestReward = config.harvestReward,
            growthDurationMs = config.growthDurationMs,
            isSelected = index == 0,
            isAffordable = config.seedCost <= 15,
            isFreeRecovery = false,
        )
    }
    TinyGardenTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            QuickSeedBar(
                seedOptions = sampleOptions,
                onSelectSeed = {},
                onOpenShop = {},
                onOpenCollection = {},
                modifier = Modifier.padding(AppSpacing.md),
            )
        }
    }
}
