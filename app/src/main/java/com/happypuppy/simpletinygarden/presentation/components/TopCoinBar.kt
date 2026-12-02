package com.happypuppy.simpletinygarden.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.happypuppy.simpletinygarden.R
import com.happypuppy.simpletinygarden.ui.theme.AppShapes
import com.happypuppy.simpletinygarden.ui.theme.AppSpacing
import com.happypuppy.simpletinygarden.ui.theme.LocalReducedMotion
import com.happypuppy.simpletinygarden.ui.theme.TinyGardenTheme
import com.happypuppy.simpletinygarden.ui.theme.darkModeCardBorder
import com.happypuppy.simpletinygarden.ui.theme.tabular

/**
 * Top HUD bar displaying the screen title, animated tabular coin balance pill, and Settings button.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TopCoinBar(
    coins: Int,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = LocalReducedMotion.current
    val animatedCoins by animateIntAsState(
        targetValue = coins,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 420),
        label = "coinCounter",
    )
    val displayCoins = if (reducedMotion) coins else animatedCoins

    var previousCoins by remember { mutableIntStateOf(coins) }
    val pillScale = remember { Animatable(1f) }
    LaunchedEffect(coins, reducedMotion) {
        if (!reducedMotion && coins > previousCoins) {
            pillScale.snapTo(1.07f)
            pillScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        } else {
            pillScale.snapTo(1f)
        }
        previousCoins = coins
    }

    val balanceDescription = stringResource(R.string.cd_coin_balance, coins)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = AppSpacing.xs),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.xs),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.garden_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Surface(
                shape = AppShapes.extraLarge,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                border = darkModeCardBorder(),
                modifier = Modifier
                    .graphicsLayer {
                        if (!reducedMotion) {
                            scaleX = pillScale.value
                            scaleY = pillScale.value
                        }
                    }
                    .defaultMinSize(minHeight = 40.dp)
                    .semantics(mergeDescendants = true) {
                        contentDescription = balanceDescription
                    }
                    .testTag("coin_balance"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = AppSpacing.md, vertical = AppSpacing.xs),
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
                        style = MaterialTheme.typography.titleMedium.tabular(),
                        maxLines = 1,
                    )
                }
            }
        }

        IconButton(
            onClick = onSettingsClick,
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
            modifier = Modifier
                .sizeIn(
                    minWidth = AppSpacing.minTouchTarget,
                    minHeight = AppSpacing.minTouchTarget,
                )
                .testTag("open_settings_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = stringResource(R.string.cd_open_settings),
            )
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun TopCoinBarPreview() {
    TinyGardenTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            TopCoinBar(
                coins = 125,
                onSettingsClick = {},
                modifier = Modifier.padding(AppSpacing.lg),
            )
        }
    }
}
