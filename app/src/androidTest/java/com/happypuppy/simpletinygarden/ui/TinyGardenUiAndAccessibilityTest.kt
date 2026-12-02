package com.happypuppy.simpletinygarden.ui

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.tryPerformAccessibilityChecks
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.happypuppy.simpletinygarden.MainActivity
import com.happypuppy.simpletinygarden.R
import com.happypuppy.simpletinygarden.data.local.GardenPlotDao
import com.happypuppy.simpletinygarden.domain.model.PlantType
import com.happypuppy.simpletinygarden.domain.model.ThemeMode
import com.happypuppy.simpletinygarden.domain.repository.GardenRepository
import com.happypuppy.simpletinygarden.domain.repository.PreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext

/**
 * End-to-end Compose UI and Accessibility Test Framework (ATF) instrumented tests
 * covering the plant -> water -> harvest loop, Shop/Collection/Settings/About navigation,
 * dialogs, and light/dark themes on Pixel_10.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class TinyGardenUiAndAccessibilityTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val koin get() = GlobalContext.get()

    @Before
    fun setUp() {
        rule.runOnUiThread {
            rule.activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        rule.waitUntil(timeoutMillis = 5_000) {
            rule.activity.resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT
        }
        resetAppState()
        waitUntilCoinsDisplayed(50)
        rule.onNodeWithTag("garden_plot_0").assertIsDisplayed()
        rule.enableAccessibilityChecks()
    }

    @After
    fun tearDown() {
        rule.mainClock.autoAdvance = true
        rule.runOnUiThread {
            if (!rule.activity.isDestroyed) {
                rule.activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
        resetAppState()
    }

    private fun resetAppState() = runBlocking(Dispatchers.IO) {
        koin.get<GardenRepository>().resetGarden()
        val prefs = koin.get<PreferencesRepository>()
        prefs.setThemeMode(ThemeMode.SYSTEM)
        prefs.setSoundEnabled(true)
        prefs.setHapticsEnabled(true)
    }

    private fun checkAllWindows() {
        rule.waitForIdle()
        rule.onAllNodes(isRoot()).tryPerformAccessibilityChecks()
    }

    private fun waitUntilCoinsDisplayed(expectedCoins: Int) {
        val label = rule.activity.getString(R.string.coins_label, expectedCoins)
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodes(hasTestTag("coin_balance") and hasText(label))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
    }

    private fun clickBottomTab(labelRes: Int) {
        val label = rule.activity.getString(labelRes)
        val matcher = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab) and
            hasText(label)
        rule.onNode(matcher).performClick()
    }

    @Test
    fun fullPlantWaterHarvestLoop_updatesCoinsCollectionAndPassesA11y() {
        checkAllWindows()

        // 1. Plant Carrot (cost 5: 50 -> 45 coins)
        rule.onNodeWithTag("garden_plot_0").performClick()
        waitUntilCoinsDisplayed(45)
        val waterLabel = rule.activity.getString(R.string.stage_planted_seed)
        rule.waitUntil(timeoutMillis = 5_000) {
            rule.onAllNodes(hasTestTag("garden_plot_0") and hasText(waterLabel))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        checkAllWindows()

        // 2. Water planted Carrot -> transitions to Sprout
        rule.onNodeWithTag("garden_plot_0").performClick()
        val sproutLabel = rule.activity.getString(R.string.stage_sprout)
        rule.waitUntil(timeoutMillis = 5_000) {
            rule.onAllNodes(hasTestTag("garden_plot_0") and hasText(sproutLabel))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        checkAllWindows()

        // 3. Fast-forward watered timestamp deterministically so Carrot reaches READY_TO_HARVEST
        runBlocking(Dispatchers.IO) {
            val plotDao = koin.get<GardenPlotDao>()
            val plot = plotDao.getPlot(0)
            assertNotNull("Expected planted plot 0 in Room", plot)
            assertEquals(PlantType.CARROT.name, plot!!.plantId)
            val wateredAt = plot.wateredAtEpochMs
            assertNotNull("Expected watered timestamp on plot 0", wateredAt)
            plotDao.upsertAll(listOf(plot.copy(wateredAtEpochMs = wateredAt!! - 35_000L)))
        }

        val readyLabel = rule.activity.getString(R.string.stage_ready)
        rule.waitUntil(timeoutMillis = 5_000) {
            rule.onAllNodes(hasTestTag("garden_plot_0") and hasText(readyLabel))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        checkAllWindows()

        // 4. Harvest Carrot (+10 coins: 45 -> 55 coins) and return plot to Empty
        rule.onNodeWithTag("garden_plot_0").performClick()
        waitUntilCoinsDisplayed(55)
        val emptyLabel = rule.activity.getString(R.string.stage_empty)
        rule.waitUntil(timeoutMillis = 5_000) {
            rule.onAllNodes(hasTestTag("garden_plot_0") and hasText(emptyLabel))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        checkAllWindows()

        // 5. Verify Collection reflects 1 / 5 discovered and 1 total harvest
        clickBottomTab(R.string.nav_collection)
        val ratio = rule.activity.getString(R.string.collection_discovered_ratio, 1, 5)
        rule.waitUntil(timeoutMillis = 5_000) {
            rule.onAllNodes(hasTestTag("collection_discovered_ratio") and hasText(ratio))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        rule.onNodeWithTag("collection_total_harvests").assertIsDisplayed()
        rule.onNode(hasTestTag("collection_total_harvests") and hasText("1")).assertIsDisplayed()
        val carrotName = rule.activity.getString(R.string.plant_carrot)
        val discoveredStatus = rule.activity.getString(R.string.collection_status_discovered)
        rule.onNode(
            hasTestTag("collection_card_CARROT") and
                hasAnyDescendant(hasText(carrotName)) and
                hasAnyDescendant(hasText(discoveredStatus)),
        ).performScrollTo().assertIsDisplayed()
        checkAllWindows()
    }

    @Test
    fun navigationAcrossAllScreensAndDialogs_passesAccessibilityChecks() {
        checkAllWindows()

        // Shop: select Strawberry as active seed
        clickBottomTab(R.string.nav_shop)
        rule.onNodeWithTag("shop_list").assertIsDisplayed()
        rule.onNodeWithTag("shop_list")
            .performScrollToNode(hasTestTag("shop_select_button_STRAWBERRY"))
        rule.onNodeWithTag("shop_select_button_STRAWBERRY").performClick()
        val activeSeedText = rule.activity.getString(R.string.shop_action_selected)
        rule.waitUntil(timeoutMillis = 5_000) {
            rule.onAllNodes(
                hasTestTag("shop_select_button_STRAWBERRY") and hasText(activeSeedText),
            ).fetchSemanticsNodes().isNotEmpty()
        }
        checkAllWindows()

        // Collection
        clickBottomTab(R.string.nav_collection)
        rule.onNodeWithTag("collection_summary_card").assertIsDisplayed()
        checkAllWindows()

        // Settings: verify grouped sections, switches, and reset confirmation dialog
        clickBottomTab(R.string.nav_settings)
        rule.onNodeWithTag("settings_appearance_section").assertIsDisplayed()
        rule.onNodeWithTag("settings_preferences_section").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("settings_sound_switch").performScrollTo().performClick()
        rule.onNodeWithTag("settings_haptics_switch").performScrollTo().performClick()
        checkAllWindows()

        rule.onNodeWithTag("settings_reset_row").performScrollTo().performClick()
        val resetDialogTitle = rule.activity.getString(R.string.settings_reset_dialog_title)
        rule.onNodeWithText(resetDialogTitle).assertIsDisplayed()
        checkAllWindows()
        rule.onNodeWithText(rule.activity.getString(R.string.action_cancel)).performClick()

        // About screen and open-source MIT license dialog
        rule.onNodeWithTag("settings_about_row").performScrollTo().performClick()
        rule.onNodeWithTag("about_version_pill").assertIsDisplayed()
        rule.onNodeWithTag("about_privacy_pill").assertIsDisplayed()
        checkAllWindows()

        rule.onNodeWithTag("about_licenses_row").performScrollTo().performClick()
        val licenseDialogTitle = rule.activity.getString(R.string.about_license_dialog_title)
        rule.onNodeWithText(licenseDialogTitle).assertIsDisplayed()
        checkAllWindows()
        rule.onNodeWithText(rule.activity.getString(R.string.action_close)).performClick()

        // Navigate back to Settings, then back to Garden
        rule.onNodeWithContentDescription(rule.activity.getString(R.string.nav_back)).performClick()
        rule.onNodeWithTag("settings_appearance_section").performScrollTo().assertIsDisplayed()
        clickBottomTab(R.string.nav_garden)
        rule.onNodeWithTag("garden_grid").assertIsDisplayed()
        checkAllWindows()
    }

    @Test
    fun darkThemeAndResetGardenFlow_passesAccessibilityChecks() {
        runBlocking(Dispatchers.IO) {
            koin.get<PreferencesRepository>().setThemeMode(ThemeMode.DARK)
        }
        rule.waitForIdle()
        checkAllWindows()

        // Plant Carrot on plot 0 (50 -> 45 coins)
        rule.onNodeWithTag("garden_plot_0").performClick()
        waitUntilCoinsDisplayed(45)

        // Verify Shop, Collection, Settings, and About in Dark theme
        clickBottomTab(R.string.nav_shop)
        rule.onNodeWithTag("shop_list").assertIsDisplayed()
        checkAllWindows()

        clickBottomTab(R.string.nav_collection)
        rule.onNodeWithTag("collection_summary_card").assertIsDisplayed()
        checkAllWindows()

        clickBottomTab(R.string.nav_settings)
        rule.onNodeWithTag("settings_about_row").performScrollTo().performClick()
        rule.onNodeWithTag("about_version_pill").assertIsDisplayed()
        checkAllWindows()
        rule.onNodeWithContentDescription(rule.activity.getString(R.string.nav_back)).performClick()

        // Confirm garden reset and verify Garden restores 50 coins and empty plot
        rule.onNodeWithTag("settings_reset_row").performScrollTo().performClick()
        checkAllWindows()
        rule.onNodeWithText(rule.activity.getString(R.string.settings_reset_dialog_confirm))
            .performClick()

        clickBottomTab(R.string.nav_garden)
        waitUntilCoinsDisplayed(50)
        val emptyDesc = rule.activity.getString(
            R.string.cd_plot_empty,
            1,
            rule.activity.getString(R.string.plant_carrot),
        )
        rule.waitUntil(timeoutMillis = 5_000) {
            rule.onAllNodes(hasTestTag("garden_plot_0") and hasContentDescription(emptyDesc))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        checkAllWindows()
    }
}
