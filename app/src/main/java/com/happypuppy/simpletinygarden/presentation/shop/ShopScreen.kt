package com.happypuppy.simpletinygarden.presentation.shop

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.happypuppy.simpletinygarden.R
import com.happypuppy.simpletinygarden.presentation.components.PlaceholderDestinationContent
import com.happypuppy.simpletinygarden.ui.theme.TinyGardenTheme

/** Seed shop destination placeholder (implemented in Ticket #38). */
@Composable
fun ShopScreen(
    modifier: Modifier = Modifier,
) {
    PlaceholderDestinationContent(
        title = stringResource(R.string.nav_shop),
        subtitle = stringResource(R.string.shop_placeholder_subtitle),
        icon = Icons.Rounded.Storefront,
        modifier = modifier,
    )
}

@PreviewLightDark
@Composable
private fun ShopScreenPreview() {
    TinyGardenTheme {
        ShopScreen()
    }
}
