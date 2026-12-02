package com.happypuppy.simpletinygarden.presentation.shop

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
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
import com.happypuppy.simpletinygarden.audio.LocalSoundEffectPlayer
import com.happypuppy.simpletinygarden.audio.SoundEffect
import com.happypuppy.simpletinygarden.domain.model.PlantType
import com.happypuppy.simpletinygarden.presentation.components.AppTopBar
import com.happypuppy.simpletinygarden.presentation.components.ObserveAsEvents
import com.happypuppy.simpletinygarden.presentation.components.PlantIllustrationSlot
import com.happypuppy.simpletinygarden.presentation.components.displayNameRes
import com.happypuppy.simpletinygarden.presentation.components.formatGrowthDuration
import com.happypuppy.simpletinygarden.presentation.components.tactilePressScale
import com.happypuppy.simpletinygarden.ui.theme.AppShapes
import com.happypuppy.simpletinygarden.ui.theme.AppSpacing
import com.happypuppy.simpletinygarden.ui.theme.LocalHapticsEnabled
import com.happypuppy.simpletinygarden.ui.theme.LocalReducedMotion
import com.happypuppy.simpletinygarden.ui.theme.TinyGardenTheme
import com.happypuppy.simpletinygarden.ui.theme.darkModeCardBorder
import com.happypuppy.simpletinygarden.ui.theme.tabular
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

/**
 * Stateful Seed Shop root composable connecting [ShopViewModel], feedback snackbars,
 * and navigation back to the Garden screen.
 */
@Composable
fun ShopRoot(
    onNavigateToGarden: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ShopViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val resources = LocalResources.current
    val coroutineScope = rememberCoroutineScope()
    val soundPlayer = LocalSoundEffectPlayer.current
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            is ShopEvent.SeedSelected -> {
                soundPlayer.play(SoundEffect.SELECT)
                if (hapticsEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                }
                val plantName = resources.getString(event.plantType.displayNameRes())
                val message = resources.getString(R.string.shop_feedback_selected, plantName)
                val actionLabel = resources.getString(R.string.shop_action_go_to_garden)
                coroutineScope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val result = snackbarHostState.showSnackbar(
                        message = message,
                        actionLabel = actionLabel,
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        onNavigateToGarden()
                    }
                }
            }
            is ShopEvent.SeedUnaffordable -> {
                soundPlayer.play(SoundEffect.BUMP)
                if (hapticsEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.Reject)
                }
                val plantName = resources.getString(event.plantType.displayNameRes())
                val message = resources.getString(
                    R.string.shop_feedback_unaffordable,
                    event.coinsShort,
                    plantName,
                    event.availableCoins,
                    event.requiredCoins,
                )
                coroutineScope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(
                        message = message,
                        duration = SnackbarDuration.Short,
                    )
                }
            }
            ShopEvent.NavigateToGarden -> onNavigateToGarden()
        }
    }

    ShopScreen(
        state = state,
        onAction = viewModel::onAction,
        snackbarHostState = snackbarHostState,
        modifier = modifier,
    )
}

/**
 * Pure, previewable Seed Shop screen displaying all 5 plant seeds with cost,
 * growth duration, harvest reward, affordability state, and active seed selection.
 */
@Composable
fun ShopScreen(
    state: ShopUiState,
    onAction: (ShopAction) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            AppTopBar(
                title = stringResource(R.string.shop_title),
                actions = {
                    CoinBalancePill(
                        coins = state.coins,
                        modifier = Modifier.padding(end = AppSpacing.md),
                    )
                },
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = AppSpacing.maxContentWidth)
                    .fillMaxSize()
                    .testTag("shop_list"),
                contentPadding = PaddingValues(
                    horizontal = AppSpacing.lg,
                    vertical = AppSpacing.sm,
                ),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
            ) {
                item(key = "shop_subtitle") {
                    Text(
                        text = stringResource(R.string.shop_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (state.isFreeRecoveryActive) {
                    item(key = "free_recovery_banner") {
                        FreeRecoveryBanner()
                    }
                }

                items(
                    items = state.items,
                    key = { it.plantType.name },
                ) { item ->
                    ShopSeedCard(
                        item = item,
                        onSelectClick = { onAction(ShopAction.OnSelectSeed(item.plantType)) },
                    )
                }

                item(key = "bottom_spacer") {
                    Spacer(modifier = Modifier.height(AppSpacing.md))
                }
            }
        }
    }
}

@Composable
private fun CoinBalancePill(
    coins: Int,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = LocalReducedMotion.current
    val animatedCoins by animateIntAsState(
        targetValue = coins,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 420),
        label = "shopCoinCounter",
    )
    val displayCoins = if (reducedMotion) coins else animatedCoins
    val balanceDescription = stringResource(R.string.cd_coin_balance, coins)
    Surface(
        shape = AppShapes.extraLarge,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        border = darkModeCardBorder(),
        modifier = modifier
            .defaultMinSize(minHeight = 36.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = balanceDescription
            }
            .testTag("shop_coin_balance"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = AppSpacing.md, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.MonetizationOn,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = stringResource(R.string.coins_label, displayCoins),
                style = MaterialTheme.typography.titleSmall.tabular(),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun FreeRecoveryBanner(
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = AppShapes.large,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        border = darkModeCardBorder(),
        modifier = modifier
            .fillMaxWidth()
            .testTag("shop_free_recovery_banner"),
    ) {
        Row(
            modifier = Modifier.padding(AppSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = stringResource(R.string.shop_free_recovery_banner),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShopSeedCard(
    item: ShopSeedItemUi,
    onSelectClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val plantName = stringResource(item.plantType.displayNameRes())
    val growthLabel = formatGrowthDuration(item.growthDurationMs)

    val cardDescription = when {
        item.isSelected -> stringResource(
            R.string.cd_shop_item_selected,
            plantName,
            item.effectiveCost,
            growthLabel,
            item.harvestReward,
        )
        item.isFreeRecovery -> stringResource(
            R.string.cd_shop_item_free,
            plantName,
            growthLabel,
            item.harvestReward,
        )
        item.isAffordable -> stringResource(
            R.string.cd_shop_item_affordable,
            plantName,
            item.effectiveCost,
            growthLabel,
            item.harvestReward,
        )
        else -> stringResource(
            R.string.cd_shop_item_unaffordable,
            plantName,
            item.effectiveCost,
            growthLabel,
            item.harvestReward,
            item.coinsShort,
        )
    }

    val containerColor = when {
        item.isSelected -> MaterialTheme.colorScheme.surfaceContainerLow
        item.isAffordable -> MaterialTheme.colorScheme.surfaceContainerLow
        else -> MaterialTheme.colorScheme.surfaceContainer
    }
    val borderStroke = when {
        item.isSelected -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        else -> darkModeCardBorder() ?: BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = false) {
                contentDescription = cardDescription
            }
            .testTag("shop_seed_card_${item.plantType.name}"),
        shape = AppShapes.large,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = borderStroke,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PlantIllustrationSlot(
                    plantType = item.plantType,
                    discovered = true,
                    muted = !item.isAffordable && !item.isSelected,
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
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (item.isSelected) {
                            StatusPill(
                                label = stringResource(R.string.shop_active_badge),
                                icon = Icons.Rounded.CheckCircle,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        } else if (item.isFreeRecovery) {
                            StatusPill(
                                label = stringResource(R.string.seed_free_badge),
                                icon = Icons.Rounded.AutoAwesome,
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.xs),
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) {
                        SeedMetricChip(
                            icon = Icons.Rounded.MonetizationOn,
                            label = if (item.isFreeRecovery) {
                                stringResource(R.string.seed_free_badge)
                            } else {
                                stringResource(R.string.shop_cost_label, item.effectiveCost)
                            },
                        )
                        SeedMetricChip(
                            icon = Icons.Rounded.Schedule,
                            label = growthLabel,
                        )
                        SeedMetricChip(
                            icon = Icons.AutoMirrored.Rounded.TrendingUp,
                            label = stringResource(R.string.shop_reward_label, item.harvestReward),
                        )
                    }
                }
            }

            val buttonInteractionSource = remember { MutableInteractionSource() }

            when {
                item.isSelected -> {
                    FilledTonalButton(
                        onClick = onSelectClick,
                        interactionSource = buttonInteractionSource,
                        modifier = Modifier
                            .fillMaxWidth()
                            .tactilePressScale(
                                interactionSource = buttonInteractionSource,
                                pressedScale = 0.97f,
                            )
                            .heightIn(min = AppSpacing.minTouchTarget)
                            .testTag("shop_select_button_${item.plantType.name}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(AppSpacing.sm))
                        Text(text = stringResource(R.string.shop_action_selected))
                    }
                }
                item.isAffordable -> {
                    Button(
                        onClick = onSelectClick,
                        interactionSource = buttonInteractionSource,
                        modifier = Modifier
                            .fillMaxWidth()
                            .tactilePressScale(
                                interactionSource = buttonInteractionSource,
                                pressedScale = 0.97f,
                            )
                            .heightIn(min = AppSpacing.minTouchTarget)
                            .testTag("shop_select_button_${item.plantType.name}"),
                    ) {
                        Text(text = stringResource(R.string.shop_action_select))
                    }
                }
                else -> {
                    OutlinedButton(
                        onClick = onSelectClick,
                        interactionSource = buttonInteractionSource,
                        modifier = Modifier
                            .fillMaxWidth()
                            .tactilePressScale(
                                interactionSource = buttonInteractionSource,
                                pressedScale = 0.97f,
                            )
                            .heightIn(min = AppSpacing.minTouchTarget)
                            .testTag("shop_select_button_${item.plantType.name}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(AppSpacing.sm))
                        Text(
                            text = stringResource(R.string.shop_action_need_more, item.coinsShort),
                            style = MaterialTheme.typography.labelLarge.tabular(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPill(
    label: String,
    icon: ImageVector,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = AppShapes.small,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = AppSpacing.sm, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SeedMetricChip(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.tabular(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@PreviewLightDark
@PreviewFontScale
@PreviewScreenSizes
@Composable
private fun ShopScreenPreview() {
    TinyGardenTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            ShopScreen(
                state = ShopUiState(
                    isLoaded = true,
                    coins = 18,
                    selectedPlant = PlantType.STRAWBERRY,
                    items = ShopUiState.defaultItems(
                        coins = 18,
                        selectedPlant = PlantType.STRAWBERRY,
                    ),
                ),
                onAction = {},
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun ShopScreenFreeRecoveryPreview() {
    TinyGardenTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            ShopScreen(
                state = ShopUiState(
                    isLoaded = true,
                    coins = 2,
                    selectedPlant = PlantType.CARROT,
                    isFreeRecoveryActive = true,
                    items = ShopUiState.defaultItems(
                        coins = 2,
                        selectedPlant = PlantType.CARROT,
                        freeRecoveryActive = true,
                    ),
                ),
                onAction = {},
            )
        }
    }
}
