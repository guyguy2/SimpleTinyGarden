package com.happypuppy.simpletinygarden.presentation.collection

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.happypuppy.simpletinygarden.R
import com.happypuppy.simpletinygarden.presentation.components.PlaceholderDestinationContent
import com.happypuppy.simpletinygarden.ui.theme.TinyGardenTheme

/** Plant collection destination placeholder (implemented in Ticket #38). */
@Composable
fun CollectionScreen(
    modifier: Modifier = Modifier,
) {
    PlaceholderDestinationContent(
        title = stringResource(R.string.nav_collection),
        subtitle = stringResource(R.string.collection_placeholder_subtitle),
        icon = Icons.Rounded.AutoStories,
        modifier = modifier,
    )
}

@PreviewLightDark
@Composable
private fun CollectionScreenPreview() {
    TinyGardenTheme {
        CollectionScreen()
    }
}
