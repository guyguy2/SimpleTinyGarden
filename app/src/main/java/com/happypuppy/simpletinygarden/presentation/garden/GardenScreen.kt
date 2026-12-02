package com.happypuppy.simpletinygarden.presentation.garden

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Yard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happypuppy.simpletinygarden.R
import com.happypuppy.simpletinygarden.audio.LocalSoundEffectPlayer
import com.happypuppy.simpletinygarden.audio.SoundEffect
import com.happypuppy.simpletinygarden.domain.model.PlantCatalog
import com.happypuppy.simpletinygarden.domain.model.PlantType
import com.happypuppy.simpletinygarden.domain.model.PlotStage
import com.happypuppy.simpletinygarden.presentation.components.FloatingRewardEvent
import com.happypuppy.simpletinygarden.presentation.components.FloatingRewardOverlay
import com.happypuppy.simpletinygarden.presentation.components.ObserveAsEvents
import com.happypuppy.simpletinygarden.presentation.components.PlotTile
import com.happypuppy.simpletinygarden.presentation.components.PlotVisualEffects
import com.happypuppy.simpletinygarden.presentation.components.QuickSeedBar
import com.happypuppy.simpletinygarden.presentation.components.TopCoinBar
import com.happypuppy.simpletinygarden.presentation.components.displayNameRes
import com.happypuppy.simpletinygarden.presentation.components.formatRemainingTime
import com.happypuppy.simpletinygarden.presentation.components.labelRes
import com.happypuppy.simpletinygarden.ui.theme.AppShapes
import com.happypuppy.simpletinygarden.ui.theme.AppSpacing
import com.happypuppy.simpletinygarden.ui.theme.LocalHapticsEnabled
import com.happypuppy.simpletinygarden.ui.theme.TinyGardenTheme
import com.happypuppy.simpletinygarden.ui.theme.darkModeCardBorder
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

/**
 * Stateful Garden root composable connecting [GardenViewModel], lifecycle-aware 1s growth ticks,
 * non-blocking feedback snackbars, and navigation callbacks.
 */
@Composable
fun GardenRoot(
    onOpenShop: () -> Unit,
    onOpenCollection: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GardenViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val resources = LocalResources.current
    val coroutineScope = rememberCoroutineScope()
    val soundPlayer = LocalSoundEffectPlayer.current
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val plotEffects = remember { mutableStateMapOf<Int, PlotVisualEffects>() }
    val floatingRewards = remember { mutableStateListOf<FloatingRewardEvent>() }
    var nextRewardId by remember { mutableLongStateOf(1L) }

    LifecycleStartEffect(Unit) {
        viewModel.onAction(GardenAction.OnLifecycleStart)
        onStopOrDispose {
            viewModel.onAction(GardenAction.OnLifecycleStop)
        }
    }

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            GardenEvent.NavigateToShop -> onOpenShop()
            GardenEvent.NavigateToCollection -> onOpenCollection()
            GardenEvent.NavigateToSettings -> onOpenSettings()
            is GardenEvent.PlotPlanted -> {
                soundPlayer.play(SoundEffect.PLANT)
                if (hapticsEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                }
                val current = plotEffects[event.plotIndex] ?: PlotVisualEffects()
                plotEffects[event.plotIndex] = current.copy(plantNonce = current.plantNonce + 1)
                snackbarHostState.currentSnackbarData?.dismiss()
            }
            is GardenEvent.PlotWatered -> {
                soundPlayer.play(SoundEffect.WATER)
                if (hapticsEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                val current = plotEffects[event.plotIndex] ?: PlotVisualEffects()
                plotEffects[event.plotIndex] = current.copy(waterNonce = current.waterNonce + 1)
                snackbarHostState.currentSnackbarData?.dismiss()
            }
            is GardenEvent.PlotStillGrowing -> {
                soundPlayer.play(SoundEffect.SELECT)
                if (hapticsEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                val plantName = resources.getString(event.plantType.displayNameRes())
                val stageName = resources.getString(event.stage.labelRes())
                val remaining = formatRemainingTime(resources, event.remainingMs)
                val message = resources.getString(
                    R.string.feedback_still_growing,
                    plantName,
                    stageName,
                    remaining,
                )
                coroutineScope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(
                        message = message,
                        duration = SnackbarDuration.Short,
                    )
                }
            }
            is GardenEvent.PlotHarvested -> {
                soundPlayer.play(SoundEffect.HARVEST)
                if (hapticsEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                }
                val current = plotEffects[event.plotIndex] ?: PlotVisualEffects()
                plotEffects[event.plotIndex] = current.copy(harvestNonce = current.harvestNonce + 1)
                floatingRewards.add(
                    FloatingRewardEvent(
                        id = nextRewardId++,
                        plotIndex = event.plotIndex,
                        rewardCoins = event.rewardCoins,
                        isFirstDiscovery = event.isFirstDiscovery,
                    ),
                )
                val plantName = resources.getString(event.plantType.displayNameRes())
                val message = if (event.isFirstDiscovery) {
                    resources.getString(
                        R.string.feedback_harvested_discovery,
                        plantName,
                        event.rewardCoins,
                    )
                } else {
                    resources.getString(
                        R.string.feedback_harvested,
                        plantName,
                        event.rewardCoins,
                    )
                }
                coroutineScope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(
                        message = message,
                        duration = SnackbarDuration.Short,
                    )
                }
            }
            is GardenEvent.InsufficientCoins -> {
                soundPlayer.play(SoundEffect.BUMP)
                if (hapticsEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.Reject)
                }
                val plantName = resources.getString(event.plantType.displayNameRes())
                val message = if (event.isFreeRecoveryActive) {
                    resources.getString(
                        R.string.feedback_insufficient_coins_recovery,
                        event.requiredCoins,
                        plantName,
                    )
                } else {
                    resources.getString(
                        R.string.feedback_insufficient_coins,
                        event.requiredCoins,
                        plantName,
                        event.availableCoins,
                    )
                }
                val actionLabel = if (event.isFreeRecoveryActive) {
                    resources.getString(R.string.feedback_action_carrot)
                } else {
                    resources.getString(R.string.feedback_action_shop)
                }
                coroutineScope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val result = snackbarHostState.showSnackbar(
                        message = message,
                        actionLabel = actionLabel,
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        if (event.isFreeRecoveryActive) {
                            viewModel.onAction(GardenAction.OnSelectSeed(PlantType.CARROT))
                        } else {
                            onOpenShop()
                        }
                    }
                }
            }
        }
    }

    val handleAction: (GardenAction) -> Unit = { action ->
        if (action is GardenAction.OnSelectSeed) {
            val isAffordable = state.seedOptions
                .firstOrNull { it.plantType == action.plantType }
                ?.isAffordable ?: true
            soundPlayer.play(if (isAffordable) SoundEffect.SELECT else SoundEffect.BUMP)
            if (hapticsEnabled) {
                haptic.performHapticFeedback(
                    if (isAffordable) HapticFeedbackType.Confirm else HapticFeedbackType.Reject,
                )
            }
        }
        viewModel.onAction(action)
    }

    GardenScreen(
        state = state,
        onAction = handleAction,
        snackbarHostState = snackbarHostState,
        plotEffects = plotEffects,
        floatingRewards = floatingRewards,
        onFloatingRewardFinished = { id ->
            floatingRewards.removeAll { it.id == id }
        },
        modifier = modifier,
    )
}

/**
 * Pure, previewable Garden screen presenting the top coin HUD, contextual instruction banner,
 * centered 3x3 garden bed grid, and bottom active-seed bar.
 */
@Composable
fun GardenScreen(
    state: GardenUiState,
    onAction: (GardenAction) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    plotEffects: Map<Int, PlotVisualEffects> = emptyMap(),
    floatingRewards: List<FloatingRewardEvent> = emptyList(),
    onFloatingRewardFinished: (Long) -> Unit = {},
) {
    Box(modifier = modifier.fillMaxSize()) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            val isWideLayout = maxWidth >= 700.dp

            if (isWideLayout) {
                Column(
                    modifier = Modifier
                        .widthIn(max = AppSpacing.maxContentWidth)
                        .fillMaxSize()
                        .padding(horizontal = AppSpacing.xl, vertical = AppSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
                ) {
                    TopCoinBar(
                        coins = state.coins,
                        onSettingsClick = { onAction(GardenAction.OnOpenSettingsClick) },
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.xl),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            contentAlignment = Alignment.Center,
                        ) {
                            GardenPlotGrid(
                                plots = state.plots,
                                selectedSeed = state.selectedPlant,
                                onPlotTap = { plotIndex -> onAction(GardenAction.OnPlotTap(plotIndex)) },
                                plotEffects = plotEffects,
                                floatingRewards = floatingRewards,
                                onFloatingRewardFinished = onFloatingRewardFinished,
                                modifier = Modifier.widthIn(max = 420.dp),
                            )
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
                        ) {
                            GardenGuidanceBanner(
                                guidance = state.guidance,
                                onSelectFreeCarrot = {
                                    onAction(GardenAction.OnSelectSeed(PlantType.CARROT))
                                },
                            )
                            QuickSeedBar(
                                seedOptions = state.seedOptions,
                                onSelectSeed = { onAction(GardenAction.OnSelectSeed(it)) },
                                onOpenShop = { onAction(GardenAction.OnOpenShopClick) },
                                onOpenCollection = { onAction(GardenAction.OnOpenCollectionClick) },
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .widthIn(max = AppSpacing.maxContentWidth)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.sm),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
                ) {
                    TopCoinBar(
                        coins = state.coins,
                        onSettingsClick = { onAction(GardenAction.OnOpenSettingsClick) },
                    )

                    GardenGuidanceBanner(
                        guidance = state.guidance,
                        onSelectFreeCarrot = {
                            onAction(GardenAction.OnSelectSeed(PlantType.CARROT))
                        },
                    )

                    GardenPlotGrid(
                        plots = state.plots,
                        selectedSeed = state.selectedPlant,
                        onPlotTap = { plotIndex -> onAction(GardenAction.OnPlotTap(plotIndex)) },
                        plotEffects = plotEffects,
                        floatingRewards = floatingRewards,
                        onFloatingRewardFinished = onFloatingRewardFinished,
                        modifier = Modifier.widthIn(max = 420.dp),
                    )

                    QuickSeedBar(
                        seedOptions = state.seedOptions,
                        onSelectSeed = { onAction(GardenAction.OnSelectSeed(it)) },
                        onOpenShop = { onAction(GardenAction.OnOpenShopClick) },
                        onOpenCollection = { onAction(GardenAction.OnOpenCollectionClick) },
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(AppSpacing.md),
        )
    }
}

@Composable
private fun GardenGuidanceBanner(
    guidance: GardenGuidance,
    onSelectFreeCarrot: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val containerColor = when (guidance) {
        is GardenGuidance.FreeRecoveryReady,
        is GardenGuidance.ReadyToHarvest,
        -> MaterialTheme.colorScheme.primaryContainer
        is GardenGuidance.NeedsWater -> MaterialTheme.colorScheme.secondaryContainer
        is GardenGuidance.Growing -> MaterialTheme.colorScheme.surfaceContainer
        is GardenGuidance.PlantFirstSeed -> if (guidance.canAffordSelected) {
            MaterialTheme.colorScheme.surfaceContainerLow
        } else {
            MaterialTheme.colorScheme.errorContainer
        }
    }
    val contentColor = when (guidance) {
        is GardenGuidance.FreeRecoveryReady,
        is GardenGuidance.ReadyToHarvest,
        -> MaterialTheme.colorScheme.onPrimaryContainer
        is GardenGuidance.NeedsWater -> MaterialTheme.colorScheme.onSecondaryContainer
        is GardenGuidance.Growing -> MaterialTheme.colorScheme.onSurface
        is GardenGuidance.PlantFirstSeed -> if (guidance.canAffordSelected) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onErrorContainer
        }
    }
    val icon = when (guidance) {
        is GardenGuidance.FreeRecoveryReady,
        is GardenGuidance.ReadyToHarvest,
        -> Icons.Rounded.AutoAwesome
        is GardenGuidance.NeedsWater -> Icons.Rounded.WaterDrop
        is GardenGuidance.Growing -> Icons.Rounded.Yard
        is GardenGuidance.PlantFirstSeed -> if (guidance.canAffordSelected) {
            Icons.Rounded.Eco
        } else {
            Icons.Rounded.Info
        }
    }

    val message = when (guidance) {
        is GardenGuidance.FreeRecoveryReady -> if (guidance.isCarrotSelected) {
            stringResource(R.string.banner_free_recovery_ready)
        } else {
            stringResource(R.string.banner_free_recovery_switch)
        }
        is GardenGuidance.ReadyToHarvest -> if (guidance.readyCount == 1) {
            stringResource(R.string.banner_ready_single)
        } else {
            stringResource(R.string.banner_ready_multiple, guidance.readyCount)
        }
        is GardenGuidance.NeedsWater -> if (guidance.unwateredCount == 1) {
            stringResource(R.string.banner_needs_water_single)
        } else {
            stringResource(R.string.banner_needs_water_multiple, guidance.unwateredCount)
        }
        is GardenGuidance.Growing -> stringResource(
            R.string.banner_growing,
            formatRemainingTime(guidance.soonestRemainingMs),
        )
        is GardenGuidance.PlantFirstSeed -> {
            val plantName = stringResource(guidance.selectedPlant.displayNameRes())
            if (guidance.canAffordSelected) {
                stringResource(R.string.banner_plant_prompt, plantName, guidance.effectiveCost)
            } else {
                stringResource(R.string.banner_plant_unaffordable, plantName, guidance.effectiveCost)
            }
        }
    }

    Surface(
        shape = AppShapes.large,
        color = containerColor,
        contentColor = contentColor,
        border = darkModeCardBorder(),
        modifier = modifier
            .fillMaxWidth()
            .testTag("garden_banner"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = AppSpacing.md, vertical = AppSpacing.sm),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            if (guidance is GardenGuidance.FreeRecoveryReady && !guidance.isCarrotSelected) {
                TextButton(
                    onClick = onSelectFreeCarrot,
                    modifier = Modifier
                        .heightIn(min = AppSpacing.minTouchTarget)
                        .testTag("banner_select_free_carrot"),
                ) {
                    Text(
                        text = stringResource(R.string.banner_action_use_free_carrot),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun GardenPlotGrid(
    plots: List<PlotTileUi>,
    selectedSeed: PlantType,
    onPlotTap: (Int) -> Unit,
    plotEffects: Map<Int, PlotVisualEffects>,
    floatingRewards: List<FloatingRewardEvent>,
    onFloatingRewardFinished: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isLargeFont = LocalDensity.current.fontScale > 1.3f

    Surface(
        shape = AppShapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = darkModeCardBorder(),
        modifier = modifier
            .fillMaxWidth()
            .testTag("garden_grid"),
    ) {
        Column(
            modifier = Modifier.padding(AppSpacing.md),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
        ) {
            for (rowIndex in 0 until PlantCatalog.GRID_ROWS) {
                val rowModifier = if (isLargeFont) {
                    Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                } else {
                    Modifier.fillMaxWidth()
                }
                Row(
                    modifier = rowModifier,
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                ) {
                    for (colIndex in 0 until PlantCatalog.GRID_COLUMNS) {
                        val plotIndex = rowIndex * PlantCatalog.GRID_COLUMNS + colIndex
                        val plot = plots.getOrNull(plotIndex) ?: PlotTileUi(
                            plotIndex = plotIndex,
                            plantType = null,
                            stage = PlotStage.EMPTY,
                            progress = 0f,
                            remainingMs = 0L,
                            isWatered = false,
                        )
                        val tileModifier = if (isLargeFont) {
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .heightIn(min = 120.dp)
                        } else {
                            Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                        }
                        val plotRewards = floatingRewards.filter { it.plotIndex == plot.plotIndex }
                        Box(modifier = tileModifier) {
                            PlotTile(
                                plot = plot,
                                selectedSeed = selectedSeed,
                                onClick = { onPlotTap(plot.plotIndex) },
                                effects = plotEffects[plot.plotIndex] ?: PlotVisualEffects(),
                                modifier = Modifier.fillMaxSize(),
                            )
                            if (plotRewards.isNotEmpty()) {
                                FloatingRewardOverlay(
                                    rewards = plotRewards,
                                    onRewardFinished = onFloatingRewardFinished,
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .padding(top = AppSpacing.xs),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun previewSeedOptions(
    selected: PlantType = PlantType.CARROT,
    coins: Int = 50,
    freeRecovery: Boolean = false,
): List<SeedOptionUi> = PlantCatalog.plants.map { config ->
    val effectiveCost = if (freeRecovery && config.type == PlantCatalog.RECOVERY_PLANT) 0 else config.seedCost
    SeedOptionUi(
        plantType = config.type,
        baseCost = config.seedCost,
        effectiveCost = effectiveCost,
        harvestReward = config.harvestReward,
        growthDurationMs = config.growthDurationMs,
        isSelected = config.type == selected,
        isAffordable = coins >= effectiveCost,
        isFreeRecovery = freeRecovery && config.type == PlantCatalog.RECOVERY_PLANT,
    )
}

@PreviewLightDark
@PreviewFontScale
@PreviewScreenSizes
@Composable
private fun GardenScreenActivePreview() {
    val plots = GardenUiState.defaultEmptyPlotTiles().toMutableList().apply {
        this[0] = PlotTileUi(0, PlantType.CARROT, PlotStage.READY_TO_HARVEST, 1f, 0L, true)
        this[1] = PlotTileUi(1, PlantType.STRAWBERRY, PlotStage.GROWING, 0.50f, 30_000L, true)
        this[2] = PlotTileUi(2, PlantType.SUNFLOWER, PlotStage.PLANTED_SEED, 0f, 120_000L, false)
        this[4] = PlotTileUi(4, PlantType.TOMATO, PlotStage.MATURE, 0.85f, 27_000L, true)
    }
    TinyGardenTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            GardenScreen(
                state = GardenUiState(
                    isLoaded = true,
                    coins = 45,
                    selectedPlant = PlantType.CARROT,
                    plots = plots,
                    seedOptions = previewSeedOptions(coins = 45),
                    guidance = GardenGuidance.ReadyToHarvest(readyCount = 1),
                ),
                onAction = {},
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun GardenScreenFreeRecoveryPreview() {
    TinyGardenTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            GardenScreen(
                state = GardenUiState(
                    isLoaded = true,
                    coins = 2,
                    selectedPlant = PlantType.STRAWBERRY,
                    plots = GardenUiState.defaultEmptyPlotTiles(),
                    seedOptions = previewSeedOptions(
                        selected = PlantType.STRAWBERRY,
                        coins = 2,
                        freeRecovery = true,
                    ),
                    isFreeRecoveryActive = true,
                    guidance = GardenGuidance.FreeRecoveryReady(isCarrotSelected = false),
                ),
                onAction = {},
            )
        }
    }
}
