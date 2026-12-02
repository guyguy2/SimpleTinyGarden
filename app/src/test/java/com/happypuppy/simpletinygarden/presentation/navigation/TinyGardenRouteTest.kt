package com.happypuppy.simpletinygarden.presentation.navigation

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Verifies Kotlinx Serialization round-trip encoding/decoding for every navigation destination.
 */
class TinyGardenRouteTest {

    @Test
    fun allRoutes_roundTripThroughKotlinxSerialization() {
        val routes: List<TinyGardenRoute> = listOf(
            TinyGardenRoute.Garden,
            TinyGardenRoute.Shop,
            TinyGardenRoute.Collection,
            TinyGardenRoute.Settings,
            TinyGardenRoute.About,
        )

        routes.forEach { route ->
            val encoded = Json.encodeToString(TinyGardenRoute.serializer(), route)
            val decoded = Json.decodeFromString(TinyGardenRoute.serializer(), encoded)
            assertEquals(route, decoded)
        }
    }
}
