package com.happypuppy.simpletinygarden.presentation.settings

import app.cash.turbine.test
import com.happypuppy.simpletinygarden.domain.engine.GardenRules
import com.happypuppy.simpletinygarden.domain.engine.GrowthCalculator
import com.happypuppy.simpletinygarden.domain.model.ThemeMode
import com.happypuppy.simpletinygarden.domain.model.UserPreferences
import com.happypuppy.simpletinygarden.domain.time.TimeProvider
import com.happypuppy.simpletinygarden.presentation.garden.FakeGardenRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for [SettingsViewModel] covering theme selection, sound/haptics toggles,
 * confirmed Reset Garden dialog flow, and About navigation.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val growthCalculator = GrowthCalculator(TimeProvider { 10_000L })
    private val gardenRules = GardenRules(growthCalculator)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialState_reflectsPersistedPreferences() = runTest(testDispatcher) {
        val prefsRepo = FakePreferencesRepository(
            UserPreferences(
                themeMode = ThemeMode.DARK,
                soundEnabled = false,
                hapticsEnabled = true,
            ),
        )
        val gardenRepo = FakeGardenRepository(gardenRules)
        val viewModel = SettingsViewModel(prefsRepo, gardenRepo)
        runCurrent()

        val state = viewModel.uiState.value
        assertTrue(state.isLoaded)
        assertEquals(ThemeMode.DARK, state.themeMode)
        assertFalse(state.soundEnabled)
        assertTrue(state.hapticsEnabled)
        assertFalse(state.showResetConfirmation)
    }

    @Test
    fun themeAndPreferenceToggles_persistAndUpdateState() = runTest(testDispatcher) {
        val prefsRepo = FakePreferencesRepository()
        val gardenRepo = FakeGardenRepository(gardenRules)
        val viewModel = SettingsViewModel(prefsRepo, gardenRepo)
        runCurrent()

        viewModel.onAction(SettingsAction.OnThemeModeSelected(ThemeMode.LIGHT))
        viewModel.onAction(SettingsAction.OnSoundEnabledChanged(false))
        viewModel.onAction(SettingsAction.OnHapticsEnabledChanged(false))
        runCurrent()

        val state = viewModel.uiState.value
        assertEquals(ThemeMode.LIGHT, state.themeMode)
        assertFalse(state.soundEnabled)
        assertFalse(state.hapticsEnabled)
        assertEquals(ThemeMode.LIGHT, prefsRepo.current().themeMode)
        assertFalse(prefsRepo.current().soundEnabled)
        assertFalse(prefsRepo.current().hapticsEnabled)

        viewModel.onAction(SettingsAction.OnThemeModeSelected(ThemeMode.DARK))
        viewModel.onAction(SettingsAction.OnThemeModeSelected(ThemeMode.SYSTEM))
        runCurrent()
        assertEquals(ThemeMode.SYSTEM, viewModel.uiState.value.themeMode)
    }

    @Test
    fun resetGardenFlow_requiresConfirmationBeforeResettingRepository() = runTest(testDispatcher) {
        val prefsRepo = FakePreferencesRepository()
        val gardenRepo = FakeGardenRepository(gardenRules)
        val viewModel = SettingsViewModel(prefsRepo, gardenRepo)
        runCurrent()

        // Opening dialog does not reset repository.
        viewModel.onAction(SettingsAction.OnResetGardenClick)
        runCurrent()
        assertTrue(viewModel.uiState.value.showResetConfirmation)
        assertEquals(0, gardenRepo.resetCalls)

        // Dismissing dialog closes it without resetting repository.
        viewModel.onAction(SettingsAction.OnDismissResetDialog)
        runCurrent()
        assertFalse(viewModel.uiState.value.showResetConfirmation)
        assertEquals(0, gardenRepo.resetCalls)

        // Confirming resets garden, closes dialog, and emits GardenResetCompleted.
        viewModel.events.test {
            viewModel.onAction(SettingsAction.OnResetGardenClick)
            viewModel.onAction(SettingsAction.OnConfirmResetGarden)
            runCurrent()

            assertEquals(SettingsEvent.GardenResetCompleted, awaitItem())
            assertFalse(viewModel.uiState.value.showResetConfirmation)
            assertEquals(1, gardenRepo.resetCalls)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun openAboutClick_emitsNavigateToAboutEvent() = runTest(testDispatcher) {
        val viewModel = SettingsViewModel(
            preferencesRepository = FakePreferencesRepository(),
            gardenRepository = FakeGardenRepository(gardenRules),
        )
        runCurrent()

        viewModel.events.test {
            viewModel.onAction(SettingsAction.OnOpenAboutClick)
            assertEquals(SettingsEvent.NavigateToAbout, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }
}
