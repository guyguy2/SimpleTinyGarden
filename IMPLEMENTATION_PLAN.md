# Simple Tiny Garden - Implementation Plan

This document is the finalized technical and delivery plan for **Simple Tiny Garden**, derived from [plan.md](plan.md) and aligned with HappyPuppyApps workspace standards.

---

## 1. Overview and Locked Decisions

1. **Graphics / Rendering Engine:** Native Kotlin + Jetpack Compose `Canvas` and Vector Drawables (no external game engine).
2. **Repo Location and Architecture Conventions:** HappyPuppyApps Standard in `/Users/guy/dev/android/prototypes/simpleTinyGarden`:
   - Application ID and namespace: `com.happypuppy.simpletinygarden`
   - Dependency Injection: Koin `4.2.2` (`koin-bom`, `koin-core`, `koin-android`, `koin-androidx-compose`, `koin-test`)
   - UI Standard: HappyPuppyApps Option A (M3 Expressive Grouped Cards) for Settings plus a dedicated `AboutScreen` adapted from `/Users/guy/dev/android/android-hub/templates/ui-kit/`
   - Typography: Bundled offline `inter_variable.ttf` (all 15/15 M3 `Typography` slots populated, `tabular()` `tnum` on coins and countdowns)
   - Repo hygiene: `git init`, MIT `LICENSE` (`Copyright (c) 2026 guyguy2`), `AGENTS.md` with `CLAUDE.md -> AGENTS.md` symlink, shared skills symlinks via `/Users/guy/dev/android/android-hub/scripts/sync-skills.sh`, and secret-safe `.gitignore`
3. **Seed Economy and Plot Interaction Model:** Direct-Pay Active Seed
   - Player starts with `50` coins and `CARROT` selected as the active seed.
   - Player selects the active seed from the quick seed bar on the Garden screen or from the Seed Shop.
   - Tapping an `EMPTY` plot atomically deducts the active seed cost and plants it (1-tap buy and plant). If coins are insufficient for the active seed, a friendly non-blocking hint guides the player to switch seeds or open the Seed Shop.
   - Free recovery invariant: if `coins < cheapestSeedCost (5)` AND all 9 plots are `EMPTY`, planting a `CARROT` costs `0` coins ("Free Recovery Carrot") so the player can never soft-lock.
   - Tapping a `PLANTED_SEED` (unwatered) plot waters it (`wateredAtEpochMs = now`) and starts growth.
   - Tapping a `SPROUT`, `GROWING`, or `MATURE` plot shows remaining growth time and stage info without blocking gameplay.
   - Tapping a `READY_TO_HARVEST` plot atomically awards harvest coins, updates discovery and harvest statistics, and clears the plot back to `EMPTY` (prevents duplicate harvest on double-tap).
4. **Artwork and Audio:** Procedural Compose `Canvas` + Vector Illustrations + Synthesized Cozy SFX
   - Custom layered Compose `Canvas` artwork for all 5 plants (`Carrot`, `Strawberry`, `Sunflower`, `Tomato`, `Pumpkin`) across all 6 visual plot states (`EMPTY`, `PLANTED_SEED`, `SPROUT`, `GROWING`, `MATURE`, `READY_TO_HARVEST`).
   - Lightweight animations: seed pop, water droplet particles and wet soil darkening, gentle leaf sway, harvest sparkle and floating `+N` coin reward, animated coin counter, and tactile button spring. Non-essential motion respects `LocalReducedMotion` (`ANIMATOR_DURATION_SCALE == 0f`).
   - Procedural PCM cozy SFX (soil plant pop, water splash, warm harvest chime, seed select click, soft insufficient-coins bump) played via `SoundPool` or `AudioTrack` with zero binary audio asset bloat, gated by Settings `soundEnabled`, alongside haptics gated by `hapticsEnabled`.
5. **Kanban Queue Placement:** 7 sequential tickets created in `ready` status on the `android` board and chained with `--waits-on`.

---

## 2. Tech Stack and Exact Versions

Matching the verified HappyPuppyApps Android baseline (`prod/SimpleDayCounter/gradle/libs.versions.toml` and `gradle-wrapper.properties`):

| Component | Version / Configuration |
|---|---|
| Gradle Wrapper | `9.9.2` (`gradle-9.9.2-bin.zip`) |
| Android Gradle Plugin (`agp`) | `9.5.2` |
| Kotlin | `2.4.21` |
| KSP | `2.3.14` |
| `compileSdk` / `targetSdk` | `36` |
| `minSdk` | `26` |
| Jetpack Compose BOM | `2026.11.01` |
| Material 3 + Icons Extended | Via Compose BOM + `1.7.8` |
| Compose Navigation | `2.10.2` (type-safe `@Serializable` routes) |
| `kotlinx-serialization-json` | `1.13.0` |
| Lifecycle / ViewModel / Activity Compose | `2.11.1` / `1.13.0` |
| Core KTX / Core SplashScreen | `1.19.1` / `1.2.0` |
| Koin BOM | `4.2.2` (`koin-core`, `koin-android`, `koin-androidx-compose`, `koin-test`) |
| Room | `2.8.5` (`room-runtime`, `room-ktx`, `room-compiler`, `room-testing`, `exportSchema = true`) |
| DataStore Preferences | `1.3.0` |
| Coroutines / Turbine / JUnit | `1.11.0` / `1.2.1` / JUnit `4.13.2` + AndroidX Test `1.3.0` |
| Release Build | `isMinifyEnabled = true`, `isShrinkResources = true`, explicit `proguard-rules.pro` |

---

## 3. Gameplay Specification and Domain Contracts

### 3.1 Centralized Plant Catalog (`PlantCatalog`)

All balancing constants live in one centralized immutable catalog:

| Plant (`PlantType`) | Seed Cost | Growth Duration | Harvest Reward |
|---|---:|---:|---:|
| `CARROT` | 5 coins | 30 seconds (`30_000 ms`) | 10 coins |
| `STRAWBERRY` | 10 coins | 60 seconds (`60_000 ms`) | 20 coins |
| `SUNFLOWER` | 15 coins | 120 seconds (`120_000 ms`) | 30 coins |
| `TOMATO` | 20 coins | 180 seconds (`180_000 ms`) | 45 coins |
| `PUMPKIN` | 30 coins | 300 seconds (`300_000 ms`) | 70 coins |

- Starting coin balance: `50` coins.
- Starting active seed: `CARROT`.
- Garden grid: `3x3` (`9` plots indexed `0..8`).

### 3.2 Deterministic 6-Stage Growth Engine (`GrowthCalculator`)

Growth uses an injectable `TimeProvider` (`nowEpochMs(): Long`, backed by `SystemTimeProvider` in production) and persisted timestamps rather than background timers or `WorkManager`:

- `EMPTY`: `plantType == null`
- `PLANTED_SEED`: `plantType != null && wateredAtEpochMs == null`
- `SPROUT`: watered, `progress in 0.00f..<0.33f`
- `GROWING`: watered, `progress in 0.33f..<0.70f`
- `MATURE`: watered, `progress in 0.70f..<1.00f`
- `READY_TO_HARVEST`: watered, `progress >= 1.00f`

Rules:
- `elapsedMs = (nowEpochMs - wateredAtEpochMs).coerceAtLeast(0L)` (negative clock-skew clamp prevents negative progress).
- `progress = (elapsedMs.toDouble() / growthDurationMs.toDouble()).toFloat().coerceIn(0f, 1f)`.
- `remainingMs = (growthDurationMs - elapsedMs).coerceAtLeast(0L)`.
- Offline growth: closing the app pauses nothing; returning later computes `nowEpochMs - wateredAtEpochMs` deterministically.
- Mature/ready plants never wither or die from neglect.

### 3.3 Garden Rules and Free Recovery (`GardenRules`)

- `cheapestSeedCost = 5` (`CARROT`).
- `isFreeRecoveryActive(coins, plots) = coins < cheapestSeedCost && plots.all { it.plantType == null }`.
- `effectivePlantCost(plantType, coins, plots)`: returns `0` when `isFreeRecoveryActive(coins, plots) && plantType == PlantType.CARROT`, otherwise `plantType.seedCost`.
- `canAfford(plantType, coins, plots)`: `coins >= effectivePlantCost(plantType, coins, plots)`.
- Invalid plot transitions (e.g., planting into an occupied plot, watering an `EMPTY` or already-watered plot, harvesting an unready plot) return a typed non-crashing `PlotActionResult` error/no-op.

---

## 4. Persistence Schema and Atomic Transactions

### 4.1 Room Database (`TinyGardenDatabase`, version 1, `exportSchema = true`)

1. **`garden_state`** (singleton row `id = 1`):
   - `id: Int` (PK, always `1`)
   - `coins: Int` (default `50`)
   - `selectedPlantId: String` (default `"CARROT"`)
2. **`garden_plots`** (`9` rows, `plotIndex` `0..8`):
   - `plotIndex: Int` (PK, `0..8`)
   - `plantId: String?` (nullable `PlantType.name`)
   - `plantedAtEpochMs: Long?`
   - `wateredAtEpochMs: Long?`
3. **`plant_stats`** (`5` rows, one per `PlantType`):
   - `plantId: String` (PK)
   - `discovered: Boolean` (default `false`)
   - `harvestCount: Int` (default `0`)
   - `firstHarvestedAtEpochMs: Long?`

### 4.2 Transactional Integrity (`GardenRepositoryImpl`)

Every state-mutating operation runs inside `database.withTransaction { ... }`:
- `ensureInitialized()`: idempotently seeds `garden_state` (`50` coins, `CARROT`), `9` empty `garden_plots`, and `5` `plant_stats` rows.
- `selectSeed(plantType)`: updates `selectedPlantId`.
- `plantSeed(plotIndex, plantType, nowEpochMs)`: verifies plot is `EMPTY`, verifies `coins >= effectiveCost`, atomically deducts `effectiveCost` and writes `plantId` + `plantedAtEpochMs` (never produces negative balance).
- `waterPlot(plotIndex, nowEpochMs)`: verifies plot has `plantId != null` and `wateredAtEpochMs == null`, writes `wateredAtEpochMs = nowEpochMs`.
- `harvestPlot(plotIndex, nowEpochMs)`: verifies `GrowthCalculator` evaluates stage as `READY_TO_HARVEST`, clears plot (`plantId = null`, `plantedAtEpochMs = null`, `wateredAtEpochMs = null`), increments `coins += plant.harvestReward`, and marks `plant_stats` `discovered = true`, `harvestCount += 1`, and sets `firstHarvestedAtEpochMs` if null. Clearing the plot in the same transaction prevents double-harvesting on rapid double-taps.
- `resetGarden()`: resets `coins = 50`, `selectedPlantId = "CARROT"`, clears all 9 plots, and resets `plant_stats` inside one transaction.

### 4.3 User Preferences (`UserPreferencesDataStore`)

Stored via DataStore Preferences:
- `themeMode: ThemeMode` (`SYSTEM` default, `LIGHT`, `DARK`)
- `soundEnabled: Boolean` (default `true`)
- `hapticsEnabled: Boolean` (default `true`)

---

## 5. Package Structure and Navigation

Root package: `com.happypuppy.simpletinygarden`

- `data/local/` (`TinyGardenDatabase`, entities, DAOs, `UserPreferencesDataStore`)
- `data/repository/` (`GardenRepositoryImpl`, `PreferencesRepositoryImpl`)
- `domain/model/` (`PlantType`, `PlantConfig`, `PlantCatalog`, `PlotStage`, `GardenPlot`, `GardenState`, `PlantStat`, `PlotActionResult`, `ThemeMode`)
- `domain/time/` (`TimeProvider`, `SystemTimeProvider`)
- `domain/engine/` (`GrowthCalculator`, `GardenRules`)
- `domain/repository/` (`GardenRepository`, `PreferencesRepository`)
- `audio/` (`PcmSoundSynthesizer`, `GardenSoundEngine`, `SoundEffect`)
- `di/` (`dataModule`, `domainModule`, `presentationModule`)
- `ui/theme/` (`Color.kt`, `Theme.kt`, `Type.kt`, `SharedUiTokens.kt`)
- `presentation/navigation/` (`TinyGardenRoute` `@Serializable` objects: `Garden`, `Shop`, `Collection`, `Settings`, `About`; `TinyGardenNavHost`)
- `presentation/components/` (`GardenArtworkCanvas.kt`, `PlantIllustration.kt`, `PlotTile.kt`, `FloatingRewardOverlay.kt`, `TopCoinBar.kt`, shared Option A chrome/settings/dialog components)
- `presentation/garden/` (`GardenScreen`, `GardenViewModel`, `GardenUiState`, `GardenAction`, `GardenEvent`)
- `presentation/shop/` (`ShopScreen`, `ShopViewModel`, `ShopUiState`)
- `presentation/collection/` (`CollectionScreen`, `CollectionViewModel`, `CollectionUiState`)
- `presentation/settings/` (`SettingsScreen`, `AboutScreen`, `SettingsViewModel`, `SettingsUiState`)

---

## 6. Visual Identity, Artwork, Audio, and Accessibility

### 6.1 Color Palette and Theme Tokens

Cozy miniature garden palette from [plan.md](plan.md):
- Leaf Green: `#65A30D`
- Forest Green: `#3F6212`
- Cream: `#FFF8E7`
- Soil Brown: `#A16207`
- Sky Blue: `#BAE6FD`
- Soft Pink: `#F9A8D4`
- Sunshine Yellow: `#FDE047`

Mapped to WCAG-AA compliant light and dark Material 3 `ColorScheme` tokens (`>= 4.5:1` contrast for normal text, `>= 3.0:1` for large text and interactive UI elements). Dark mode grouped cards include `BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)`.

### 6.2 Canvas Art, Motion, and Audio

- Original Compose `Canvas` and vector artwork for all 5 plants across all 6 plot states, with zero emoji production artwork.
- Non-blocking animations: seed bounce, water droplets and wet soil darkening, gentle breeze sway, harvest sparkle and floating `+N` coin reward, smooth animated coin counter, and tactile button spring.
- `LocalReducedMotion`: reads `Settings.Global.ANIMATOR_DURATION_SCALE == 0f` to disable continuous sway, particles, and decorative springs while preserving functional state clarity.
- Synthesized cozy PCM SFX (`PcmSoundSynthesizer` + `GardenSoundEngine`) for plant, water, harvest, select, and bump events, gated by `soundEnabled`, plus haptics gated by `hapticsEnabled`.

### 6.3 Accessibility and Quality Standards

- `>= 48.dp` minimum touch targets on every plot tile, seed chip, nav item, and settings row.
- Non-color-only state cues (icons, stage labels, progress rings/bars, countdowns) plus descriptive `contentDescription` semantics on every plot tile.
- All user-facing strings externalized in `res/values/strings.xml` with XML entities (`&#8230;`, `&#8211;`, `&#169;`).
- Edge-to-edge layout (`enableEdgeToEdge()`), SplashScreen polarity, `2.0x` font-scale resilience (theme picker switches cleanly from segmented buttons to stacked radio rows on narrow/large-font configurations), and adaptive `WindowSizeClass` / `maxContentWidth = 840.dp` layouts.

---

## 7. Phased Delivery Roadmap (Mapped 1:1 to Kanban Tickets)

| Ticket | Phase | Focus | Key Verification |
|---|---|---|---|
| **1/7** | Foundation | Repo hygiene, Gradle SDK 36, Koin 4.2.2, Theme & `inter_variable.ttf`, Nav shell | `:app:assembleDebug :app:testDebugUnitTest :app:lintDebug` |
| **2/7** | Domain | `PlantCatalog`, `TimeProvider`, `GrowthCalculator`, `GardenRules`, JVM tests | `:app:testDebugUnitTest` (all 5 plants, 6 stages, offline, recovery) |
| **3/7** | Data | Room DB, atomic `withTransaction` repo, DataStore prefs, repo/DB tests | `:app:testDebugUnitTest :app:assembleDebug` (no negative coins/double harvest) |
| **4/7** | Core Gameplay | `GardenViewModel`, 1s lifecycle tick, 3x3 interactive grid, quick seed bar | ViewModel + Turbine tests + `:app:lintDebug` |
| **5/7** | Supporting Screens | `ShopScreen`, `CollectionScreen`, Option A `SettingsScreen` + `AboutScreen` | ViewModel tests + `:app:lintDebug` |
| **6/7** | Polish & Audio | Compose `Canvas` botanical art (5x6), animations, `LocalReducedMotion`, PCM SFX | Previews, audio synthesizer JVM tests, `:app:assembleDebug :app:lintDebug` |
| **7/7** | Verification & Docs | WCAG/Typography/String guards, Compose UI + ATF on `Pixel_10`, R8 release, `README.md` | `:app:testDebugUnitTest :app:lintRelease :app:assembleRelease` + `emulator-5564` |
