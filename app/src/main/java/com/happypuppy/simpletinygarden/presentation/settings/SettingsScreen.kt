package com.happypuppy.simpletinygarden.presentation.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happypuppy.simpletinygarden.R
import com.happypuppy.simpletinygarden.domain.model.ThemeMode
import com.happypuppy.simpletinygarden.presentation.components.AppConfirmationDialog
import com.happypuppy.simpletinygarden.presentation.components.ObserveAsEvents
import com.happypuppy.simpletinygarden.presentation.components.SettingsActionRow
import com.happypuppy.simpletinygarden.presentation.components.SettingsChoiceOption
import com.happypuppy.simpletinygarden.presentation.components.SettingsDivider
import com.happypuppy.simpletinygarden.presentation.components.SettingsScaffold
import com.happypuppy.simpletinygarden.presentation.components.SettingsSection
import com.happypuppy.simpletinygarden.presentation.components.SettingsSwitchRow
import com.happypuppy.simpletinygarden.presentation.components.ThemePickerSection
import com.happypuppy.simpletinygarden.ui.theme.TinyGardenTheme
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

/**
 * Stateful Settings root composable connecting [SettingsViewModel], dynamic version resolution,
 * confirmation snackbar feedback, and navigation to [AboutScreen].
 */
@Composable
fun SettingsRoot(
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val resources = LocalResources.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val versionInfo = remember(context) { AppVersionInfo.getFullVersionInfo(context) }

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            SettingsEvent.GardenResetCompleted -> {
                val message = resources.getString(R.string.settings_reset_completed)
                coroutineScope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(
                        message = message,
                        duration = SnackbarDuration.Short,
                    )
                }
            }
            SettingsEvent.NavigateToAbout -> onOpenAbout()
        }
    }

    SettingsScreen(
        state = state,
        versionInfo = versionInfo,
        onAction = viewModel::onAction,
        snackbarHostState = snackbarHostState,
        modifier = modifier,
    )
}

/**
 * Pure, previewable HappyPuppyApps Option A Settings screen with grouped sections:
 * Appearance, Preferences, Data, and Support & About.
 */
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    versionInfo: String,
    onAction: (SettingsAction) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val themeOptions = listOf(
        SettingsChoiceOption(
            value = ThemeMode.SYSTEM,
            label = stringResource(R.string.settings_theme_system),
        ),
        SettingsChoiceOption(
            value = ThemeMode.LIGHT,
            label = stringResource(R.string.settings_theme_light),
        ),
        SettingsChoiceOption(
            value = ThemeMode.DARK,
            label = stringResource(R.string.settings_theme_dark),
        ),
    )

    SettingsScaffold(
        title = stringResource(R.string.settings_title),
        snackbarHostState = snackbarHostState,
        modifier = modifier,
    ) {
        ThemePickerSection(
            sectionTitle = stringResource(R.string.settings_section_appearance),
            themeTitle = stringResource(R.string.settings_theme_title),
            selectedTheme = state.themeMode,
            themeOptions = themeOptions,
            onThemeSelected = { mode -> onAction(SettingsAction.OnThemeModeSelected(mode)) },
            showDynamicColor = false,
            modifier = Modifier.testTag("settings_appearance_section"),
        )

        SettingsSection(
            title = stringResource(R.string.settings_section_preferences),
            modifier = Modifier.testTag("settings_preferences_section"),
        ) {
            SettingsSwitchRow(
                title = stringResource(R.string.settings_sound_title),
                subtitle = stringResource(R.string.settings_sound_subtitle),
                icon = Icons.AutoMirrored.Outlined.VolumeUp,
                checked = state.soundEnabled,
                onCheckedChange = { enabled ->
                    onAction(SettingsAction.OnSoundEnabledChanged(enabled))
                },
                modifier = Modifier.testTag("settings_sound_switch"),
            )
            SettingsDivider()
            SettingsSwitchRow(
                title = stringResource(R.string.settings_haptics_title),
                subtitle = stringResource(R.string.settings_haptics_subtitle),
                icon = Icons.Outlined.Vibration,
                checked = state.hapticsEnabled,
                onCheckedChange = { enabled ->
                    onAction(SettingsAction.OnHapticsEnabledChanged(enabled))
                },
                modifier = Modifier.testTag("settings_haptics_switch"),
            )
        }

        SettingsSection(
            title = stringResource(R.string.settings_section_data),
            modifier = Modifier.testTag("settings_data_section"),
        ) {
            SettingsActionRow(
                title = stringResource(R.string.settings_reset_title),
                subtitle = stringResource(R.string.settings_reset_subtitle),
                icon = Icons.Outlined.DeleteOutline,
                isDestructive = true,
                showTrailingIcon = false,
                onClick = { onAction(SettingsAction.OnResetGardenClick) },
                modifier = Modifier.testTag("settings_reset_row"),
            )
        }

        SettingsSection(
            title = stringResource(R.string.settings_section_support),
            modifier = Modifier.testTag("settings_support_section"),
        ) {
            SettingsActionRow(
                title = stringResource(
                    R.string.settings_about_title,
                    stringResource(R.string.app_name),
                ),
                subtitle = stringResource(R.string.settings_version_summary, versionInfo),
                icon = Icons.Outlined.Info,
                onClick = { onAction(SettingsAction.OnOpenAboutClick) },
                modifier = Modifier.testTag("settings_about_row"),
            )
        }
    }

    if (state.showResetConfirmation) {
        AppConfirmationDialog(
            title = stringResource(R.string.settings_reset_dialog_title),
            message = stringResource(R.string.settings_reset_dialog_message),
            confirmLabel = stringResource(R.string.settings_reset_dialog_confirm),
            dismissLabel = stringResource(R.string.action_cancel),
            isDestructive = true,
            onConfirm = { onAction(SettingsAction.OnConfirmResetGarden) },
            onDismiss = { onAction(SettingsAction.OnDismissResetDialog) },
        )
    }
}

@PreviewLightDark
@PreviewFontScale
@PreviewScreenSizes
@Composable
private fun SettingsScreenPreview() {
    TinyGardenTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            SettingsScreen(
                state = SettingsUiState(
                    isLoaded = true,
                    themeMode = ThemeMode.SYSTEM,
                    soundEnabled = true,
                    hapticsEnabled = true,
                ),
                versionInfo = "1.0.0 (1)",
                onAction = {},
            )
        }
    }
}
