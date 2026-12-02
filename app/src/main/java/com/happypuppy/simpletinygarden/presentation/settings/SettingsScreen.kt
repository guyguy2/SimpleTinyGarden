package com.happypuppy.simpletinygarden.presentation.settings

import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.happypuppy.simpletinygarden.R
import com.happypuppy.simpletinygarden.presentation.components.PlaceholderDestinationContent
import com.happypuppy.simpletinygarden.ui.theme.AppSpacing
import com.happypuppy.simpletinygarden.ui.theme.TinyGardenTheme

/** Settings destination placeholder (full Option A implementation in Ticket #38). */
@Composable
fun SettingsScreen(
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PlaceholderDestinationContent(
        title = stringResource(R.string.nav_settings),
        subtitle = stringResource(R.string.settings_placeholder_subtitle),
        icon = Icons.Rounded.Settings,
        modifier = modifier,
        footerContent = {
            OutlinedButton(
                onClick = onOpenAbout,
                modifier = Modifier.defaultMinSize(minHeight = AppSpacing.minTouchTarget),
            ) {
                Text(text = stringResource(R.string.settings_open_about))
            }
        },
    )
}

@PreviewLightDark
@Composable
private fun SettingsScreenPreview() {
    TinyGardenTheme {
        SettingsScreen(onOpenAbout = {})
    }
}
