package com.happypuppy.simpletinygarden.render

/**
 * Pure-Kotlin registry of Simple Tiny Garden icon controls per common_ui/STANDARDS.md Section 2.4.
 * Zero android.* or com.badlogic.gdx.* imports so JVM tests verify touch targets, gaps,
 * non-overlap, and contentDescriptions deterministically.
 */
enum class GardenControlTier {
    ICON_ONLY,
    ICON_AND_LABEL,
}

enum class GardenControlScreen {
    HUD,
    SEED_BAR,
    READY,
    PAUSED,
    SETTINGS,
    ABOUT,
    SHOP_SEEDS,
    SHOP_UPGRADES,
    COLLECTION,
    MILESTONES,
}

data class GardenIconControlSpec(
    val id: String,
    val screen: GardenControlScreen,
    val contentDescription: String,
    val tier: GardenControlTier,
    val bounds: HitRect,
    val hasToggleVisualState: Boolean = false,
)

object GardenUiControls {
    const val MIN_TOUCH_TARGET: Float = GardenLayout.MIN_TOUCH_TARGET_WORLD
    const val MIN_GAP: Float = 8f

    val ALL: List<GardenIconControlSpec> = listOf(
        // Top HUD bar
        GardenIconControlSpec(
            id = "hud_shop",
            screen = GardenControlScreen.HUD,
            contentDescription = "Open garden shop",
            tier = GardenControlTier.ICON_AND_LABEL,
            bounds = GardenLayout.hudShopRect,
        ),
        GardenIconControlSpec(
            id = "hud_collection",
            screen = GardenControlScreen.HUD,
            contentDescription = "Open plant collection book",
            tier = GardenControlTier.ICON_AND_LABEL,
            bounds = GardenLayout.hudCollectionRect,
        ),
        GardenIconControlSpec(
            id = "hud_milestones",
            screen = GardenControlScreen.HUD,
            contentDescription = "Open garden goals",
            tier = GardenControlTier.ICON_AND_LABEL,
            bounds = GardenLayout.hudMilestonesRect,
        ),
        GardenIconControlSpec(
            id = "hud_settings",
            screen = GardenControlScreen.HUD,
            contentDescription = "Open settings",
            tier = GardenControlTier.ICON_ONLY,
            bounds = GardenLayout.hudSettingsRect,
        ),

        // Bottom seed bar pagination arrows (Tier 1 icon-only)
        GardenIconControlSpec(
            id = "seed_prev_page",
            screen = GardenControlScreen.SEED_BAR,
            contentDescription = "Previous seed page",
            tier = GardenControlTier.ICON_ONLY,
            bounds = GardenLayout.seedPrevPageRect,
        ),
        GardenIconControlSpec(
            id = "seed_next_page",
            screen = GardenControlScreen.SEED_BAR,
            contentDescription = "Next seed page",
            tier = GardenControlTier.ICON_ONLY,
            bounds = GardenLayout.seedNextPageRect,
        ),

        // Ready / Title modal
        GardenIconControlSpec(
            id = "ready_settings",
            screen = GardenControlScreen.READY,
            contentDescription = "Open settings",
            tier = GardenControlTier.ICON_AND_LABEL,
            bounds = ReadyModalLayout.settingsButton,
        ),

        // Paused modal
        GardenIconControlSpec(
            id = "paused_settings",
            screen = GardenControlScreen.PAUSED,
            contentDescription = "Open settings",
            tier = GardenControlTier.ICON_AND_LABEL,
            bounds = PausedModalLayout.settingsButton,
        ),
        GardenIconControlSpec(
            id = "paused_about",
            screen = GardenControlScreen.PAUSED,
            contentDescription = "About Simple Tiny Garden",
            tier = GardenControlTier.ICON_AND_LABEL,
            bounds = PausedModalLayout.aboutButton,
        ),

        // Settings modal
        GardenIconControlSpec(
            id = "settings_close",
            screen = GardenControlScreen.SETTINGS,
            contentDescription = "Close settings",
            tier = GardenControlTier.ICON_ONLY,
            bounds = SettingsModalLayout.closeButton,
        ),
        GardenIconControlSpec(
            id = "settings_sound",
            screen = GardenControlScreen.SETTINGS,
            contentDescription = "Toggle sound effects",
            tier = GardenControlTier.ICON_AND_LABEL,
            bounds = SettingsModalLayout.soundRow,
            hasToggleVisualState = true,
        ),
        GardenIconControlSpec(
            id = "settings_music",
            screen = GardenControlScreen.SETTINGS,
            contentDescription = "Toggle cozy music",
            tier = GardenControlTier.ICON_AND_LABEL,
            bounds = SettingsModalLayout.musicRow,
            hasToggleVisualState = true,
        ),
        GardenIconControlSpec(
            id = "settings_haptics",
            screen = GardenControlScreen.SETTINGS,
            contentDescription = "Toggle haptics",
            tier = GardenControlTier.ICON_AND_LABEL,
            bounds = SettingsModalLayout.hapticsRow,
            hasToggleVisualState = true,
        ),
        GardenIconControlSpec(
            id = "settings_reduced_motion",
            screen = GardenControlScreen.SETTINGS,
            contentDescription = "Toggle reduced motion",
            tier = GardenControlTier.ICON_AND_LABEL,
            bounds = SettingsModalLayout.reducedMotionRow,
            hasToggleVisualState = true,
        ),
        GardenIconControlSpec(
            id = "settings_reset_garden",
            screen = GardenControlScreen.SETTINGS,
            contentDescription = "Reset garden progress",
            tier = GardenControlTier.ICON_AND_LABEL,
            bounds = SettingsModalLayout.resetGardenRow,
        ),
        GardenIconControlSpec(
            id = "settings_about",
            screen = GardenControlScreen.SETTINGS,
            contentDescription = "About Simple Tiny Garden",
            tier = GardenControlTier.ICON_AND_LABEL,
            bounds = SettingsModalLayout.aboutRow,
        ),

        // About modal
        GardenIconControlSpec(
            id = "about_close",
            screen = GardenControlScreen.ABOUT,
            contentDescription = "Close about modal",
            tier = GardenControlTier.ICON_ONLY,
            bounds = AboutModalLayout.closeButton,
        ),
        GardenIconControlSpec(
            id = "about_privacy",
            screen = GardenControlScreen.ABOUT,
            contentDescription = "Open privacy policy",
            tier = GardenControlTier.ICON_AND_LABEL,
            bounds = AboutModalLayout.privacyButton,
        ),
        GardenIconControlSpec(
            id = "about_rate",
            screen = GardenControlScreen.ABOUT,
            contentDescription = "Rate on Google Play",
            tier = GardenControlTier.ICON_AND_LABEL,
            bounds = AboutModalLayout.rateButton,
        ),
        GardenIconControlSpec(
            id = "about_back",
            screen = GardenControlScreen.ABOUT,
            contentDescription = "Back to settings",
            tier = GardenControlTier.ICON_AND_LABEL,
            bounds = AboutModalLayout.backButton,
        ),

        // Shop modal (Seeds tab + shared header/tabs)
        GardenIconControlSpec(
            id = "shop_close",
            screen = GardenControlScreen.SHOP_SEEDS,
            contentDescription = "Close shop",
            tier = GardenControlTier.ICON_ONLY,
            bounds = ShopModalLayout.closeButton,
        ),
        GardenIconControlSpec(
            id = "shop_tab_seeds",
            screen = GardenControlScreen.SHOP_SEEDS,
            contentDescription = "Seeds tab",
            tier = GardenControlTier.ICON_AND_LABEL,
            bounds = ShopModalLayout.tabSeeds,
        ),
        GardenIconControlSpec(
            id = "shop_tab_upgrades",
            screen = GardenControlScreen.SHOP_SEEDS,
            contentDescription = "Upgrades tab",
            tier = GardenControlTier.ICON_AND_LABEL,
            bounds = ShopModalLayout.tabUpgrades,
        ),
        GardenIconControlSpec(
            id = "shop_prev_page",
            screen = GardenControlScreen.SHOP_SEEDS,
            contentDescription = "Previous shop seed page",
            tier = GardenControlTier.ICON_ONLY,
            bounds = ShopModalLayout.prevPageButton,
        ),
        GardenIconControlSpec(
            id = "shop_next_page",
            screen = GardenControlScreen.SHOP_SEEDS,
            contentDescription = "Next shop seed page",
            tier = GardenControlTier.ICON_ONLY,
            bounds = ShopModalLayout.nextPageButton,
        ),
    ) + ShopModalLayout.seedActionButtons.mapIndexed { idx, rect ->
        GardenIconControlSpec(
            id = "shop_seed_action_$idx",
            screen = GardenControlScreen.SHOP_SEEDS,
            contentDescription = "Select or view seed option ${idx + 1}",
            tier = GardenControlTier.ICON_AND_LABEL,
            bounds = rect,
        )
    } + ShopModalLayout.upgradeActionButtons.mapIndexed { idx, rect ->
        GardenIconControlSpec(
            id = "shop_upgrade_action_$idx",
            screen = GardenControlScreen.SHOP_UPGRADES,
            contentDescription = "Purchase or view upgrade ${idx + 1}",
            tier = GardenControlTier.ICON_AND_LABEL,
            bounds = rect,
        )
    } + listOf(
        // Collection modal
        GardenIconControlSpec(
            id = "collection_close",
            screen = GardenControlScreen.COLLECTION,
            contentDescription = "Close plant collection",
            tier = GardenControlTier.ICON_ONLY,
            bounds = CollectionModalLayout.closeButton,
        ),

        // Milestones modal
        GardenIconControlSpec(
            id = "milestones_close",
            screen = GardenControlScreen.MILESTONES,
            contentDescription = "Close garden goals",
            tier = GardenControlTier.ICON_ONLY,
            bounds = MilestonesModalLayout.closeButton,
        ),
    ) + MilestonesModalLayout.actionButtons.mapIndexed { idx, rect ->
        GardenIconControlSpec(
            id = "milestones_action_$idx",
            screen = GardenControlScreen.MILESTONES,
            contentDescription = "Goal status or claim reward ${idx + 1}",
            tier = GardenControlTier.ICON_AND_LABEL,
            bounds = rect,
        )
    }
}
