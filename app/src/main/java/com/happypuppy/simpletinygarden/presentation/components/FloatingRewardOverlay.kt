package com.happypuppy.simpletinygarden.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.happypuppy.simpletinygarden.R
import com.happypuppy.simpletinygarden.ui.theme.AppShapes
import com.happypuppy.simpletinygarden.ui.theme.AppSpacing
import com.happypuppy.simpletinygarden.ui.theme.LocalReducedMotion
import com.happypuppy.simpletinygarden.ui.theme.TinyGardenTheme
import com.happypuppy.simpletinygarden.ui.theme.tabular
import kotlinx.coroutines.delay

/**
 * Ephemeral `+N` coin reward badge triggered when a plot is harvested.
 */
@Immutable
data class FloatingRewardEvent(
    val id: Long,
    val plotIndex: Int,
    val rewardCoins: Int,
    val isFirstDiscovery: Boolean,
)

/**
 * Non-blocking overlay rendering floating `+N` coin reward pills above harvested plots.
 * Uses [graphicsLayer] for zero-relayout motion and honors [LocalReducedMotion].
 */
@Composable
fun FloatingRewardOverlay(
    rewards: List<FloatingRewardEvent>,
    onRewardFinished: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = LocalReducedMotion.current

    Box(
        modifier = modifier,
        contentAlignment = Alignment.TopCenter,
    ) {
        rewards.forEach { reward ->
            key(reward.id) {
                FloatingRewardBadge(
                    reward = reward,
                    reducedMotion = reducedMotion,
                    onFinished = { onRewardFinished(reward.id) },
                )
            }
        }
    }
}

@Composable
private fun FloatingRewardBadge(
    reward: FloatingRewardEvent,
    reducedMotion: Boolean,
    onFinished: () -> Unit,
) {
    val progress = remember { Animatable(0f) }

    LaunchedEffect(reward.id, reducedMotion) {
        if (reducedMotion) {
            progress.snapTo(0.25f)
            delay(650L)
        } else {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 850, easing = LinearOutSlowInEasing),
            )
        }
        onFinished()
    }

    val containerColor = if (reward.isFirstDiscovery) {
        MaterialTheme.colorScheme.tertiaryContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val contentColor = if (reward.isFirstDiscovery) {
        MaterialTheme.colorScheme.onTertiaryContainer
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }

    Surface(
        shape = AppShapes.extraLarge,
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp,
        modifier = Modifier.graphicsLayer {
            if (!reducedMotion) {
                val p = progress.value
                translationY = -p * 38.dp.toPx()
                alpha = when {
                    p < 0.15f -> p / 0.15f
                    p > 0.72f -> ((1f - p) / 0.28f).coerceIn(0f, 1f)
                    else -> 1f
                }
                val scale = if (p < 0.2f) {
                    0.82f + (p / 0.2f) * 0.24f
                } else {
                    1.06f - ((p - 0.2f) / 0.8f) * 0.06f
                }
                scaleX = scale
                scaleY = scale
            }
        },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = AppSpacing.sm, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.MonetizationOn,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = stringResource(R.string.reward_coins_short, reward.rewardCoins),
                style = MaterialTheme.typography.labelLarge.tabular(),
                maxLines = 1,
            )
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun FloatingRewardOverlayPreview() {
    TinyGardenTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            FloatingRewardOverlay(
                rewards = listOf(
                    FloatingRewardEvent(
                        id = 1L,
                        plotIndex = 0,
                        rewardCoins = 45,
                        isFirstDiscovery = true,
                    ),
                ),
                onRewardFinished = {},
                modifier = Modifier.padding(AppSpacing.lg),
            )
        }
    }
}
