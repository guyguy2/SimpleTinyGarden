# Simple Tiny Garden (Android / libGDX 1.14.2)

A calm, cozy, offline-first 16-bit pocket gardening game for Android built in Kotlin with **libGDX 1.14.2** (~4.3 MB R8-minified release APK, 60 FPS, 16 KB ELF page aligned, `targetSdk = 36`).

Fully free, zero ads, zero accounts, zero tracking, and zero internet permission required.

## Screenshots

| Title | Garden | Seed Shop | Upgrades |
|---|---|---|---|
| ![Title](screenshots/title.png) | ![Playing](screenshots/playing.png) | ![Shop](screenshots/shop.png) | ![Upgrades](screenshots/upgrades.png) |

| Collection | Goals | Settings | About |
|---|---|---|---|
| ![Collection](screenshots/collection.png) | ![Goals](screenshots/milestones.png) | ![Settings](screenshots/settings.png) | ![About](screenshots/about.png) |

## Features

- **16-Bit SNES/Stardew-Style Pixel Art & Ambient World:**
  - Full-bleed cozy sunlit meadow backdrop (`bg_garden_meadow.png`) with rustic picket fence, wildflowers, flagstones, and cover-aspect `ExtendViewport` scaling (zero letterboxing).
  - Alpha-cut 16-bit sprites for dry and wet wooden-framed soil plots, seeds, baby sprouts, growing and ready stages for all **8 crops**, golden leaf-embossed coins, standard and copper watering cans, compost sack, and fluttering meadow butterflies.
  - Pooled soil puffs, water droplet splashes, harvest gold sparkles, gentle breeze sway, and floating reward popups, all gated on Reduced Motion.
- **Tap or Drag Pocket Gardening Loop:**
  - Start with a 3x3 raised garden bed (`9` plots), `50` coins, and Carrot seeds selected.
  - Tap individual plots or drag smoothly across the 3x3 bed to sow, water (`wateredAtEpochMs`), or harvest multiple plots in one motion.
  - Crops grow deterministically across 6 stages (`EMPTY`, `PLANTED_SEED`, `SPROUT`, `GROWING`, `MATURE`, `READY_TO_HARVEST`) from persisted timestamps even while closed and never wither.
  - **Free Recovery Carrot invariant:** if `coins < 5` and all `9` plots are `EMPTY`, planting a Carrot costs `0` coins so you can never soft-lock.
- **Upgrades, Golden Harvests & Garden Goals:**
  - **4 Permanent Shop Upgrades:** Copper Water Can (`WATER ALL` button), Harvest Basket (`HARVEST ALL` button + `+10%` harvest coins), Rich Compost (`15%`/`30%`/`45%` faster crop growth), and Golden Clover (`20%`/`30%` Golden crop chance).
  - **Rare Golden Crops:** Watered plots can bloom with a radiant golden glow worth `2x` harvest coins, tracked per species in your 2x4 **Plant Collection** (`X / 8`).
  - **6 Offline Garden Goals:** Claim bonus coins for First Harvest, Green Thumb, Full Garden Bed, Botanist, Master Gardener, and Golden Touch.
- **16-Bit Audio, Haptics & Option A Accessibility:**
  - 9 peak-normalized (`-0.7 dB`) 16-bit mono PCM `.wav` sound effects (`plant`, `water`, `harvest`, `discovery`, `ready_chime`, `select_seed`, `insufficient`, `ui_click`, `upgrade`) plus a seamless looping 108 BPM pastoral chiptune BGM track (`garden_theme.wav`, `-6.0 dB` peak).
  - Option A dark-first HUD, paged Quick Seed Bar, and input-isolated modals using baked `36px` anti-aliased BMFont with fixed-width tabular digits (`0123456789`) and `>= 48` virtual-unit touch targets.
  - Independent Sound Effects, Cozy Music, Haptics, and Reduced Motion toggles (also honoring Android `ANIMATOR_DURATION_SCALE == 0`), auto-pause on background, and Android Back navigation.

## Plant Catalog

All balancing constants live in [`PlantCatalog.kt`](app/src/main/java/com/happypuppy/simpletinygarden/domain/model/PlantCatalog.kt):

| Plant | Seed Cost | Growth Duration | Harvest Reward |
|---|---:|---:|---:|
| Carrot | 5 coins | 30 sec | +10 coins |
| Radish | 8 coins | 45 sec | +16 coins |
| Strawberry | 10 coins | 1 min | +20 coins |
| Blueberry | 12 coins | 1m 30s | +26 coins |
| Sunflower | 15 coins | 2 min | +30 coins |
| Tomato | 20 coins | 3 min | +45 coins |
| Pumpkin | 30 coins | 5 min | +70 coins |
| Watermelon | 50 coins | 7 min | +125 coins |

## Architecture

The domain and simulation layers are 100% pure Kotlin with zero `android.*` or `com.badlogic.gdx.*` imports:

```text
app/src/main/
├── assets/
│   ├── fonts/          # 36px anti-aliased BMFont with fixed-width digits (arcade_ui.fnt + .png)
│   ├── images/         # Happy Puppy Apps brand badge
│   ├── music/          # Looping 108 BPM pastoral chiptune BGM (garden_theme.wav)
│   ├── sfx/            # 9 peak-normalized 16-bit WAV SFX
│   └── sprites/        # 16-bit meadow backdrop, dry/wet soil plots, 8 crop growth lines, props
├── res/                # Adaptive vector icon, splash icon, zero-flash #0B1020 styles
└── java/com/happypuppy/simpletinygarden/
    ├── AndroidLauncher.kt            # SplashScreen hold, edge-to-edge dark bars, reduced-motion reader
    ├── SimpleTinyGardenGdxGame.kt    # ApplicationAdapter, ExtendViewport (540x960), lifecycle wiring
    ├── domain/                       # Pure-Kotlin PlantCatalog, GardenUpgrades, GardenMilestone, GrowthCalculator, GardenRules
    ├── sim/                          # Pure-Kotlin GardenSimulation, GardenEvent, GardenSaveCodec, GamePhase
    ├── render/                       # GardenLayout, GardenSprites, GardenWorldRenderer (pooled VFX)
    ├── audio/                        # GardenAudioController (SFX pool, BGM loop, haptics, micro-shake)
    ├── input/                        # GardenInputController (drag-tending + modal isolation + Back)
    ├── ui/                           # GameUiPrimitives, GardenHudAndModals (HUD, Quick Actions, Paged Seed Bar, Modals)
    └── data/                         # GardenRepository (corruption-safe libGDX Preferences persistence)
docs/
├── privacy.html                      # Offline-first privacy policy page
└── store-assets/                     # Play Store 512x512 icon, 1024x500 feature graphic, v1.1 copy & screenshots
```

## Build & Verify

Requires JDK 17+ (e.g., Android Studio JBR) and Android SDK Platform 36.

```bash
# Run all 29 pure-JVM unit tests, debug lint, and R8-minified release APK build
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
- **Testing:** JUnit `4.13.2` (29 JVM unit tests)

## License

[MIT](LICENSE)
