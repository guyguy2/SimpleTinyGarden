# Simple Tiny Garden (Android / libGDX 1.14.2)

A calm, cozy, offline-first 16-bit pocket gardening game for Android built in Kotlin with **libGDX 1.14.2** (~4.1 MB R8-minified release APK, 60 FPS, 16 KB ELF page aligned, `targetSdk = 36`).

Fully free, zero ads, zero accounts, zero tracking, and zero internet permission required.

## Screenshots

| Title | Garden | Seed Shop | Collection | Settings | About |
|---|---|---|---|---|---|
| ![Title](screenshots/title.png) | ![Playing](screenshots/playing.png) | ![Shop](screenshots/shop.png) | ![Collection](screenshots/collection.png) | ![Settings](screenshots/settings.png) | ![About](screenshots/about.png) |

## Features

- **16-Bit SNES/Stardew-Style Pixel Art & Ambient World:**
  - Full-bleed cozy sunlit meadow backdrop (`bg_garden_meadow.png`) with rustic picket fence, wildflowers, flagstones, and cover-aspect `ExtendViewport` scaling (zero letterboxing).
  - Alpha-cut 16-bit sprites for dry and wet wooden-framed soil plots, seeds, baby sprouts, growing and ready stages for all 5 crops, golden leaf-embossed coins, tilting watering can animations, and fluttering meadow butterflies.
  - Pooled soil puffs, water droplet splashes, harvest gold sparkles, gentle breeze sway, and floating reward popups, all gated on Reduced Motion.
- **Deterministic Real-Time Pocket Gardening Loop:**
  - Start with a 3x3 raised garden bed (`9` plots), `50` coins, and Carrot seeds selected.
  - Tap an `EMPTY` plot to sow a seed, tap `PLANTED_SEED` to water it (`wateredAtEpochMs`), and watch it grow across 6 deterministic stages (`EMPTY`, `PLANTED_SEED`, `SPROUT`, `GROWING`, `MATURE`, `READY_TO_HARVEST`) from persisted wall-clock timestamps even while the app is closed.
  - Tap `READY_TO_HARVEST` crops to collect coins, unlock species in your **Plant Collection** (`X / 5`), and track total harvests.
  - **Free Recovery Carrot invariant:** if `coins < 5` and all `9` plots are `EMPTY`, planting a Carrot costs `0` coins so you can never soft-lock.
- **16-Bit Audio, Haptics & Option A Accessibility:**
  - 8 peak-normalized (`-0.7 dB`) 16-bit mono PCM `.wav` sound effects (`plant`, `water`, `harvest`, `discovery`, `ready_chime`, `select_seed`, `insufficient`, `ui_click`) with cooldown throttling plus a seamless looping 108 BPM pastoral chiptune BGM track (`garden_theme.wav`, `-6.0 dB` peak).
  - Option A dark-first HUD, bottom Quick Seed Bar, and input-isolated modal cards (Seed Shop, Plant Collection, Settings, Reset Confirmation, About) using baked `36px` anti-aliased BMFont with fixed-width tabular digits (`0123456789`) and `>= 48` virtual-unit touch targets.
  - Independent Sound Effects, Cozy Music, Haptics, and Reduced Motion toggles (also honoring Android `ANIMATOR_DURATION_SCALE == 0`), auto-pause on background, and Android Back navigation.

## Plant Catalog

All balancing constants live in [`PlantCatalog.kt`](app/src/main/java/com/happypuppy/simpletinygarden/domain/model/PlantCatalog.kt):

| Plant | Seed Cost | Growth Duration | Harvest Reward |
|---|---:|---:|---:|
| Carrot | 5 coins | 30 sec | +10 coins |
| Strawberry | 10 coins | 1 min | +20 coins |
| Sunflower | 15 coins | 2 min | +30 coins |
| Tomato | 20 coins | 3 min | +45 coins |
| Pumpkin | 30 coins | 5 min | +70 coins |

## Architecture

The domain and simulation layers are 100% pure Kotlin with zero `android.*` or `com.badlogic.gdx.*` imports:

```text
app/src/main/
├── assets/
│   ├── fonts/          # 36px anti-aliased BMFont with fixed-width digits (arcade_ui.fnt + .png)
│   ├── images/         # Happy Puppy Apps brand badge
│   ├── music/          # Looping 108 BPM pastoral chiptune BGM (garden_theme.wav)
│   ├── sfx/            # 8 peak-normalized 16-bit WAV SFX
│   └── sprites/        # 16-bit meadow backdrop, dry/wet soil plots, 5 crop growth lines, props
├── res/                # Adaptive vector icon, splash icon, zero-flash #0B1020 styles
└── java/com/happypuppy/simpletinygarden/
    ├── AndroidLauncher.kt            # SplashScreen hold, edge-to-edge dark bars, reduced-motion reader
    ├── SimpleTinyGardenGdxGame.kt    # ApplicationAdapter, ExtendViewport (540x960), lifecycle wiring
    ├── domain/                       # Pure-Kotlin PlantCatalog, GrowthCalculator, GardenRules, TimeProvider
    ├── sim/                          # Pure-Kotlin GardenSimulation, GardenEvent, GardenSaveCodec, GamePhase
    ├── render/                       # GardenLayout, GardenSprites, GardenWorldRenderer (pooled VFX)
    ├── audio/                        # GardenAudioController (SFX pool, BGM loop, haptics, micro-shake)
    ├── input/                        # GardenInputController (unprojected touch + modal isolation + Back)
    ├── ui/                           # GameUiPrimitives, GardenHudAndModals (HUD, Quick Seed Bar, Modals)
    └── data/                         # GardenRepository (corruption-safe libGDX Preferences persistence)
```

## Build & Verify

Requires JDK 17+ (e.g., Android Studio JBR) and Android SDK Platform 36.

```bash
# Run all 24 pure-JVM unit tests, debug lint, and R8-minified release APK build
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
  ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleRelease
```

The `:app:copyAndroidNatives` Gradle task automatically extracts 16 KB ELF-aligned `libgdx.so` libraries (`arm64-v8a` and `x86_64`) into `app/src/main/jniLibs/` (git-ignored) before compilation.

### Install & Run on Emulator (`emulator-5564`)

```bash
adb -s emulator-5564 install -r app/build/outputs/apk/release/app-release.apk
adb -s emulator-5564 shell am start -W -n com.happypuppy.simpletinygarden/.AndroidLauncher
```

## Tech Stack

- **Engine:** libGDX `1.14.2`
- **Language:** Kotlin (JVM 17 target)
- **Android SDK:** `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`
- **Build:** Android Gradle Plugin `9.5.2`, Gradle `9.9.2`, R8 minification + resource shrinking, 16 KB ELF aligned `arm64-v8a` & `x86_64`
- **Testing:** JUnit `4.13.2` (24 JVM unit tests)

## License

[MIT](LICENSE)
