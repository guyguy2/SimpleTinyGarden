package com.happypuppy.simpletinygarden.presentation.garden

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Yard
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.happypuppy.simpletinygarden.R
import com.happypuppy.simpletinygarden.presentation.components.PlaceholderDestinationContent
import com.happypuppy.simpletinygarden.ui.theme.TinyGardenTheme

/** Primary garden destination placeholder (implemented in Ticket #37). */
@Composable
fun GardenScreen(
    modifier: Modifier = Modifier,
) {
    PlaceholderDestinationContent(
        title = stringResource(R.string.nav_garden),
        subtitle = stringResource(R.string.garden_placeholder_subtitle),
        icon = Icons.Rounded.Yard,
        modifier = modifier,
    )
}

@PreviewLightDark
@Composable
private fun GardenScreenPreview() {
    TinyGardenTheme {
        GardenScreen()
    }
}
