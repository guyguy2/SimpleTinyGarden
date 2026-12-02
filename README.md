# Simple Tiny Garden

A calm, cozy, offline-first miniature gardening game for Android built with Kotlin and Jetpack Compose.

Fully free, zero ads, zero accounts, zero tracking, and zero internet permission required.

---

## Overview

Simple Tiny Garden gives you a 3x3 garden bed (`9` plots), `50` starting coins, and five distinct plants to sow, water, grow, and harvest at your own pace. Growth runs deterministically from persisted timestamps rather than background timers or `WorkManager`, so plants continue growing while the app is closed and never wither or die from neglect.

---

## Gameplay Loop

1. **Select an active seed** from the quick seed bar on the **Garden** screen or from the **Seed Shop** (`CARROT` is selected by default).
2. **Plant with one tap**: tapping an `EMPTY` plot deducts the active seed cost and plants it atomically in Room.
3. **Water to start growth**: tapping a `PLANTED_SEED` plot waters it (`wateredAtEpochMs`) and transitions it through 6 deterministic stages:
   - `EMPTY` -> `PLANTED_SEED` -> `SPROUT` (0% to <33%) -> `GROWING` (33% to <70%) -> `MATURE` (70% to <100%) -> `READY_TO_HARVEST` (100%).
4. **Inspect anytime**: tapping a growing plot displays its current stage and remaining countdown without interrupting growth.
5. **Harvest & discover**: tapping a `READY_TO_HARVEST` plot awards harvest coins, updates your **Plant Collection** (`X / 5` discovered and total harvest counts), and resets the plot to `EMPTY`.
6. **Free Recovery Carrot invariant**: if `coins < 5` (cheapest seed) and all `9` plots are `EMPTY`, planting a `CARROT` costs `0` coins so you can never soft-lock.

---

## Plant Catalog

All balancing constants live in [`PlantCatalog.kt`](app/src/main/java/com/happypuppy/simpletinygarden/domain/model/PlantCatalog.kt):

| Plant | Seed Cost | Growth Duration | Harvest Reward |
|---|---:|---:|---:|
| Carrot | 5 coins | 30 sec | +10 coins |
| Strawberry | 10 coins | 1 min | +20 coins |
| Sunflower | 15 coins | 2 min | +30 coins |
| Tomato | 20 coins | 3 min | +45 coins |
| Pumpkin | 30 coins | 5 min | +70 coins |

---

## Visual Craft, Audio & Accessibility

- **Procedural Compose Canvas artwork**: custom layered illustrations for all 5 plants across all 6 visual stages, plus wet-soil darkening, seed pop bounce, water droplet ripples, gentle breeze sway, harvest sparkle bursts, and floating `+N` coin badges.
- **Procedural PCM sound effects**: synthesized cozy SFX (`AudioTrack` / `SoundPool` pipeline via `PcmSoundSynthesizer` and `GardenSoundEngine`) for planting, watering, harvesting, selecting seeds, and insufficient-coin bumps, with zero bundled binary audio assets.
- **Typography & theming**: bundled offline `inter_variable.ttf` across all 15 Material 3 typography slots with tabular numerals (`tnum`) on coin balances and countdowns, paired with WCAG-AA Light and Dark color schemes.
- **Accessibility & resilience**: minimum `48.dp` touch targets, non-color-only state cues (icons, stage labels, progress indicators, and descriptive `contentDescription` semantics), `2.0x` font-scale adaptation (including stacked radio theme controls in Settings), `LocalReducedMotion` (`ANIMATOR_DURATION_SCALE == 0f`) motion suppression, adaptive two-column landscape layout, and externalized `strings.xml` resources.

---

## Tech Stack

- **Language & Build**: Kotlin `2.4.21`, AGP `9.5.2`, Gradle `9.9.2`, KSP `2.3.14`
- **SDK**: `minSdk = 26`, `targetSdk = 36`, `compileSdk = 37` (minor `1`)
- **UI**: Jetpack Compose BOM `2026.11.01`, Material 3, Material Icons Extended `1.7.8`, Navigation Compose `2.10.2` (type-safe `@Serializable` routes)
- **Persistence**: Room `2.8.5` (`withTransaction` atomic economy/plot updates, exported schemas), DataStore Preferences `1.3.0`
- **DI & Async**: Koin `4.2.2`, Kotlin Coroutines `1.11.0`, `kotlinx-serialization-json` `1.13.0`
- **Testing**: JUnit `4.13.2`, Turbine `1.2.1`, Compose UI Test + Accessibility Test Framework (`ui-test-junit4-accessibility`)

---

## Architecture

Single-module MVI + Repository architecture under `app/src/main/java/com/happypuppy/simpletinygarden/`:

```text
app/src/main/java/com/happypuppy/simpletinygarden/
├── MainActivity.kt               # Single-activity host, edge-to-edge, SplashScreen
├── TinyGardenApplication.kt      # Koin initialization
├── audio/                        # PcmSoundSynthesizer, GardenSoundEngine, SoundEffect
├── data/
│   ├── local/                    # TinyGardenDatabase, entities, DAOs, UserPreferencesDataStore
│   └── repository/               # GardenRepositoryImpl, PreferencesRepositoryImpl
├── di/                           # Koin modules (data, domain, audio, presentation)
├── domain/
│   ├── engine/                   # Deterministic GrowthCalculator and GardenRules
│   ├── model/                    # PlantCatalog, PlantType, PlotStage, GardenState, ThemeMode
│   ├── repository/               # Repository interfaces
│   └── time/                     # Injectable TimeProvider and SystemTimeProvider
├── presentation/
│   ├── collection/               # CollectionScreen, CollectionViewModel, UiState
│   ├── components/               # GardenArtworkCanvas, PlantIllustration, PlotTile, QuickSeedBar, TopCoinBar, SettingsComponents
│   ├── garden/                   # GardenScreen, GardenViewModel, Action/Event/UiState
│   ├── navigation/               # TinyGardenRoute (@Serializable) and TinyGardenNavHost
│   ├── settings/                 # SettingsScreen, AboutScreen, SettingsViewModel, AppVersionInfo
│   └── shop/                     # ShopScreen, ShopViewModel, Action/Event/UiState
└── ui/theme/                     # Color.kt, Theme.kt, Type.kt, SharedUiTokens.kt
```

---

## Building & Testing

The Gradle daemon is configured for JDK 21 (`gradle/gradle-daemon-jvm.properties`), with JVM 17 bytecode compatibility.

```bash
# Run JVM unit tests (domain, repository, ViewModels, audio, WCAG contrast, typography, string-literal guards)
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew :app:testDebugUnitTest

# Build debug APK, run unit tests, and run debug lint
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug

# Run unit tests, release lint, and R8-minified release APK build
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew :app:testDebugUnitTest :app:lintRelease :app:assembleRelease

# Run Room + Compose UI + ATF accessibility instrumented tests on an explicit emulator serial
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ANDROID_SERIAL=emulator-5564 ./gradlew :app:connectedDebugAndroidTest
```

Note: Always target an explicit emulator serial (`ANDROID_SERIAL=emulator-NNNN` or `adb -s emulator-NNNN`) when running instrumented tests or installing builds.

---

## Future Roadmap

- Additional seasonal plants, pots, and decorative garden beds
- Optional cozy daily harvest goals and milestone badges
- Localization and regional translations
- Signed Google Play release pipeline and store listing assets

---

## License

[MIT](LICENSE)
