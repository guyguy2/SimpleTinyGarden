# AGENTS.md

This file provides guidance to AI coding agents when working in this repository.

## Project

Simple Tiny Garden is a single-module offline Android app (`:app`, package `com.happypuppy.simpletinygarden`) built with Kotlin, Jetpack Compose, Material 3, Room, DataStore Preferences, Koin (`4.2.2`), and type-safe Navigation Compose.
Source root: `app/src/main/java/com/happypuppy/simpletinygarden`.

### SDK & Toolchain Rationale

- `compileSdk` uses `release(37) { minorApiLevel = 1 }` because `androidx.core:core-ktx:1.19.1` requires `minCompileSdk = 37` in its AAR metadata.
- `targetSdk = 36` (Google Play 2026 floor) and `minSdk = 26`.
- Bytecode and Java compatibility target JVM 17, while the Gradle daemon is pinned to JDK 21 via `gradle/gradle-daemon-jvm.properties`.
- AGP `9.5.2` includes built-in Kotlin support; do not apply `org.jetbrains.kotlin.android`.

## Commands

```bash
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleRelease
```

### Emulator & Device Rules

- Always target an explicit emulator serial (default `Pixel_10` port `emulator-5564` for games/prototypes):
  ```bash
  adb -s emulator-5564 install -r -t app/build/outputs/apk/debug/app-debug.apk
  ```
- Never run bare `adb` or bare `./gradlew connectedDebugAndroidTest`, and never install test builds onto a physical phone.
- Start parallel `Pixel_10` instances with `-read-only` (cap at 2-3 concurrent instances/builds).

## Architecture & Package Layout

- `data/local/` - Room database (`TinyGardenDatabase`), entities, DAOs, and `UserPreferencesDataStore`
- `data/repository/` - Repository implementations
- `domain/model/` - Domain models (`ThemeMode`, plant catalog, plot states)
- `domain/time/` - Injectable `TimeProvider` and `SystemTimeProvider`
- `domain/engine/` - Pure deterministic `GrowthCalculator` and `GardenRules`
- `domain/repository/` - Repository interfaces
- `di/` - Koin modules (`dataModule`, `domainModule`, `presentationModule`)
- `ui/theme/` - `Color.kt`, `Theme.kt`, `Type.kt`, `SharedUiTokens.kt`
- `presentation/navigation/` - `@Serializable` `TinyGardenRoute` and `TinyGardenNavHost`
- `presentation/garden/`, `shop/`, `collection/`, `settings/` - Feature screens and ViewModels

## UI, Accessibility & R8 Standards

- **Typography:** All 15/15 Material 3 `Typography` slots use bundled `inter_variable.ttf` (`R.font.inter_variable`) with `Color.Unspecified`, weights >= 400 on body/label slots, and `tabular()` (`tnum`) for numeric readouts.
- **UI Standard:** Follow HappyPuppyApps Option A (M3 Expressive Grouped Cards) for Settings and dedicated `AboutScreen`, using `AppSpacing`, `AppShapes`, and `darkModeCardBorder()`.
- **Accessibility:** Minimum `48.dp` touch targets, non-color-only state cues, WCAG-AA contrast (`>= 4.5:1` text, `>= 3.0:1` UI), `2.0x` font-scale resilience, and `LocalReducedMotion` (`ANIMATOR_DURATION_SCALE == 0f`).
- **Strings & Style:** Externalize all user-facing strings in `res/values/strings.xml` using ASCII XML entities (`&#8230;`, `&#8211;`, `&#169;`, `&#183;`). Never use emojis in code, comments, commit messages, or documentation.
- **R8 Minification:** Keep `app/proguard-rules.pro` updated for `di.**`, `data.local.**`, `ViewModel` subclasses, and `presentation.navigation.**` (`@Serializable` route `Companion` and `serializer(...)`).
