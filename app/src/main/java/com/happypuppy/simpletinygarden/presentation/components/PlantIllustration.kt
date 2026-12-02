package com.happypuppy.simpletinygarden.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.happypuppy.simpletinygarden.domain.model.PlantType
import com.happypuppy.simpletinygarden.ui.theme.AppShapes

/**
 * Reusable botanical illustration badge slot for Shop and Collection cards.
 * Serves as the drop-in seam for procedural Canvas plant artwork in Ticket #39.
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
    val contentColor = when {
        !discovered || muted -> MaterialTheme.colorScheme.onSurfaceVariant
        plantType == PlantType.CARROT -> MaterialTheme.colorScheme.onSecondaryContainer
        plantType == PlantType.STRAWBERRY -> MaterialTheme.colorScheme.onTertiaryContainer
        plantType == PlantType.SUNFLOWER -> MaterialTheme.colorScheme.onPrimaryContainer
        plantType == PlantType.TOMATO -> MaterialTheme.colorScheme.onTertiaryContainer
        plantType == PlantType.PUMPKIN -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onPrimaryContainer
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
        contentColor = contentColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (discovered) plantType.iconVector() else Icons.AutoMirrored.Rounded.HelpOutline,
                contentDescription = null,
                modifier = Modifier.size(size * 0.52f),
            )
        }
    }
}
