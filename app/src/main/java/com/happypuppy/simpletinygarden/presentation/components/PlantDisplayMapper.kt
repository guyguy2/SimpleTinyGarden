package com.happypuppy.simpletinygarden.presentation.components

import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Yard
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.happypuppy.simpletinygarden.R
import com.happypuppy.simpletinygarden.domain.model.PlantType
import com.happypuppy.simpletinygarden.domain.model.PlotStage

/** Maps a [PlantType] to its localized display name resource. */
@StringRes
fun PlantType.displayNameRes(): Int = when (this) {
    PlantType.CARROT -> R.string.plant_carrot
    PlantType.STRAWBERRY -> R.string.plant_strawberry
    PlantType.SUNFLOWER -> R.string.plant_sunflower
    PlantType.TOMATO -> R.string.plant_tomato
    PlantType.PUMPKIN -> R.string.plant_pumpkin
}

/** Maps a [PlotStage] to its localized concise stage badge label resource. */
@StringRes
fun PlotStage.labelRes(): Int = when (this) {
    PlotStage.EMPTY -> R.string.stage_empty
    PlotStage.PLANTED_SEED -> R.string.stage_planted_seed
    PlotStage.SPROUT -> R.string.stage_sprout
    PlotStage.GROWING -> R.string.stage_growing
    PlotStage.MATURE -> R.string.stage_mature
    PlotStage.READY_TO_HARVEST -> R.string.stage_ready
}

/** Returns a distinct Material Rounded icon vector representing [PlantType]. */
fun PlantType.iconVector(): ImageVector = when (this) {
    PlantType.CARROT -> Icons.Rounded.Eco
    PlantType.STRAWBERRY -> Icons.Rounded.LocalFlorist
    PlantType.SUNFLOWER -> Icons.Rounded.WbSunny
    PlantType.TOMATO -> Icons.Rounded.Spa
    PlantType.PUMPKIN -> Icons.Rounded.Park
}

/** Returns a non-color-only status icon representing [PlotStage]. */
fun PlotStage.iconVector(): ImageVector = when (this) {
    PlotStage.EMPTY -> Icons.Rounded.Add
    PlotStage.PLANTED_SEED -> Icons.Rounded.WaterDrop
    PlotStage.SPROUT -> Icons.Rounded.Spa
    PlotStage.GROWING -> Icons.Rounded.Yard
    PlotStage.MATURE -> Icons.Rounded.LocalFlorist
    PlotStage.READY_TO_HARVEST -> Icons.Rounded.AutoAwesome
}

/** Formats [remainingMs] into a compact localized countdown string (e.g., `24s` or `1:05`). */
@Composable
fun formatRemainingTime(remainingMs: Long): String {
    val totalSeconds = remainingMs.toDisplaySeconds()
    return if (totalSeconds < 60) {
        stringResource(R.string.countdown_seconds, totalSeconds)
    } else {
        stringResource(R.string.countdown_minutes_seconds, totalSeconds / 60, totalSeconds % 60)
    }
}

/** Formats [remainingMs] into a compact localized countdown string using [Resources]. */
fun formatRemainingTime(resources: Resources, remainingMs: Long): String {
    val totalSeconds = remainingMs.toDisplaySeconds()
    return if (totalSeconds < 60) {
        resources.getString(R.string.countdown_seconds, totalSeconds)
    } else {
        resources.getString(R.string.countdown_minutes_seconds, totalSeconds / 60, totalSeconds % 60)
    }
}

/** Formats a plant's total growth duration into a human-friendly label (e.g., `30 sec`, `2 min`). */
@Composable
fun formatGrowthDuration(durationMs: Long): String {
    val totalSeconds = durationMs.toDisplaySeconds()
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return when {
        minutes == 0 -> stringResource(R.string.duration_seconds, seconds)
        seconds == 0 -> stringResource(R.string.duration_minutes, minutes)
        else -> stringResource(R.string.duration_minutes_seconds, minutes, seconds)
    }
}

private fun Long.toDisplaySeconds(): Int =
    if (this <= 0L) 0 else ((this + 999L) / 1000L).toInt()
