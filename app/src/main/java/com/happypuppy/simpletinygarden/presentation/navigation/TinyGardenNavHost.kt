package com.happypuppy.simpletinygarden.presentation.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Yard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.happypuppy.simpletinygarden.R
import com.happypuppy.simpletinygarden.presentation.collection.CollectionRoot
import com.happypuppy.simpletinygarden.presentation.garden.GardenRoot
import com.happypuppy.simpletinygarden.presentation.settings.AboutScreen
import com.happypuppy.simpletinygarden.presentation.settings.SettingsRoot
import com.happypuppy.simpletinygarden.presentation.shop.ShopRoot

private data class TopLevelTab(
    val route: TinyGardenRoute,
    @param:StringRes val labelRes: Int,
    val icon: ImageVector,
)

private val topLevelTabs = listOf(
    TopLevelTab(
        route = TinyGardenRoute.Garden,
        labelRes = R.string.nav_garden,
        icon = Icons.Rounded.Yard,
    ),
    TopLevelTab(
        route = TinyGardenRoute.Shop,
        labelRes = R.string.nav_shop,
        icon = Icons.Rounded.Storefront,
    ),
    TopLevelTab(
        route = TinyGardenRoute.Collection,
        labelRes = R.string.nav_collection,
        icon = Icons.Rounded.AutoStories,
    ),
    TopLevelTab(
        route = TinyGardenRoute.Settings,
        labelRes = R.string.nav_settings,
        icon = Icons.Rounded.Settings,
    ),
)

/**
 * Root navigation shell wiring the 4 top-level tabs and the About destination
 * using type-safe `@Serializable` routes.
 */
@Composable
fun TinyGardenNavHost(
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val showBottomBar = currentDestination?.hierarchy?.any {
        it.hasRoute<TinyGardenRoute.About>()
    } != true

    val navigateTopLevel: (TinyGardenRoute) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    topLevelTabs.forEach { tab ->
                        val selected = currentDestination?.hierarchy?.any {
                            it.hasRoute(tab.route::class)
                        } == true
                        val label = stringResource(tab.labelRes)
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateTopLevel(tab.route) },
                            icon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = label,
                                )
                            },
                            label = { Text(text = label) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TinyGardenRoute.Garden,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            composable<TinyGardenRoute.Garden> {
                GardenRoot(
                    onOpenShop = { navigateTopLevel(TinyGardenRoute.Shop) },
                    onOpenCollection = { navigateTopLevel(TinyGardenRoute.Collection) },
                    onOpenSettings = { navigateTopLevel(TinyGardenRoute.Settings) },
                )
            }
            composable<TinyGardenRoute.Shop> {
                ShopRoot(
                    onNavigateToGarden = { navigateTopLevel(TinyGardenRoute.Garden) },
                )
            }
            composable<TinyGardenRoute.Collection> {
                CollectionRoot()
            }
            composable<TinyGardenRoute.Settings> {
                SettingsRoot(
                    onOpenAbout = {
                        navController.navigate(TinyGardenRoute.About) {
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable<TinyGardenRoute.About> {
                AboutScreen(
                    onBack = { navController.navigateUp() },
                )
            }
        }
    }
}
