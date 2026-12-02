package com.happypuppy.simpletinygarden.presentation.navigation

import kotlinx.serialization.Serializable

/**
 * Type-safe Compose Navigation routes for Simple Tiny Garden.
 */
@Serializable
sealed interface TinyGardenRoute {
    @Serializable
    data object Garden : TinyGardenRoute

    @Serializable
    data object Shop : TinyGardenRoute

    @Serializable
    data object Collection : TinyGardenRoute

    @Serializable
    data object Settings : TinyGardenRoute

    @Serializable
    data object About : TinyGardenRoute
}
