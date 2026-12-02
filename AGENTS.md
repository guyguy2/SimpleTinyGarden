# AGENTS.md

This file provides guidance to AI coding agents when working in this repository.

## Project

Simple Tiny Garden is a libGDX 1.14.2 Android 2D cozy gardening game (`:app`, package `com.happypuppy.simpletinygarden`) built with Kotlin, 16-bit pixel-art sprites, peak-normalized `.wav` SFX + chiptune BGM, and corruption-safe `Preferences` persistence.
Source root: `app/src/main/java/com/happypuppy/simpletinygarden`.

### SDK & Toolchain Contract

- `compileSdk = 36`, `targetSdk = 36` (Google Play 2026 floor), `minSdk = 26`.
- Bytecode and Java compatibility target JVM 17, while the Gradle daemon is pinned to JDK 21 via `gradle/gradle-daemon-jvm.properties`.
- AGP `9.5.2` includes built-in Kotlin support; do not apply `org.jetbrains.kotlin.android`.
- `:app:copyAndroidNatives` extracts 16 KB ELF-aligned `libgdx.so` (`arm64-v8a` and `x86_64`) into `app/src/main/jniLibs/` (git-ignored) on `preBuild`, with `packaging.jniLibs.useLegacyPackaging = false`.

## Commands

```bash
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
  ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleRelease
```

### Emulator & Device Rules

- Always target an explicit emulator serial (`Pixel_10` port `emulator-5564` for games):
  ```bash
  adb -s emulator-5564 install -r app/build/outputs/apk/release/app-release.apk
  adb -s emulator-5564 shell am start -W -n com.happypuppy.simpletinygarden/.AndroidLauncher
  ```
- Never run bare `adb` or bare `./gradlew connectedDebugAndroidTest`, and never install test builds onto a physical phone.
- Start parallel `Pixel_10` instances with `-read-only` (cap at 2-3 concurrent instances/builds).

## Architecture & Package Layout

- `domain/` - Pure Kotlin `PlantCatalog`, `GrowthCalculator`, `GardenRules`, `TimeProvider` (zero Android or libGDX imports)
- `sim/` - Pure Kotlin `GardenSimulation`, `GardenEvent`, `GardenSaveCodec`, `GamePhase` (zero Android or libGDX imports)
- `render/` - `GardenLayout` (pure Kotlin 540x960 bounds), `GardenSprites`, `GardenWorldRenderer`
- `audio/` - `GardenAudioController` (cooldown-throttled `.wav` SFX, looping chiptune BGM, haptics, trauma shake)
- `input/` - `GardenInputController` (viewport-unprojected touch + modal isolation + Back navigation)
- `ui/` - `GameUiPrimitives` (Option A dark palette + non-overlapping rounded rects), `GardenHudAndModals`
- `data/` - `GardenRepository` (corruption-safe libGDX `Preferences` persistence)

## Standards & Guardrails

- **Rendering hygiene:** Call `GameUiPrimitives.enableAlphaBlend()` before blended `ShapeRenderer` passes (since `SpriteBatch.end()` disables `GL_BLEND`), avoid per-frame allocations inside `render()`, and dispose all textures/fonts/audio inside `SimpleTinyGardenGdxGame.dispose()`.
- **Accessibility & Motion:** Keep all interactive touch bounds `>= 48` virtual units (`GardenLayoutTest`), honor both the in-game Reduced Motion toggle and Android `ANIMATOR_DURATION_SCALE == 0`, and never use emojis or em dashes (`U+2014`) in code, comments, commit messages, or documentation.
- **R8 Minification:** Keep `app/proguard-rules.pro` intact for `com.badlogic.gdx.**` JNI/reflection entry points.
