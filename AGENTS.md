# Simple Tiny Garden - AGENTS.md

Repo-specific contract for **Simple Tiny Garden**. Workspace rules in [../AGENTS.md](../AGENTS.md) also apply.

## Identity
- **Package ID:** `com.happypuppy.simpletinygarden` (`cicd/apps.json` alias: `tinygarden`)
- **Stack:** libGDX (Kotlin, JVM 17); `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`; `portrait` (`ExtendViewport(540f, 960f)`); zero `INTERNET` permission

## Architecture & Invariants
- `domain/` (`PlantCatalog`, `GrowthCalculator`, `GardenRules`, `TimeProvider`), `sim/` (`GardenSimulation`, `GardenEvent`, `GardenSaveCodec`, `GamePhase`), `render/GardenLayout.kt`, and `ui/StartupSplashController.kt` MUST have zero `android.*` or `com.badlogic.gdx.*` imports.
- `render/` (`GardenSprites`, `GardenWorldRenderer`), `audio/` (`GardenAudioController`), `input/` (`GardenInputController`), `ui/` (`GameUiPrimitives`, `GardenHudAndModals`), and `data/` (`GardenRepository`).
- Preserve interactive touch bounds `>= 48` virtual units (`GardenLayoutTest`), the free recovery Carrot rule (`0` coins when `coins < 5` and all 9 plots are `EMPTY`), Reduced Motion compliance (both in-app toggle and `ANIMATOR_DURATION_SCALE == 0`), and minimal JNI-only rules in `app/proguard-rules.pro` (no blanket `com.badlogic.gdx.**` `-keep` wildcards, per `games/AGENTS.md`).

## Build & Verify
See [README.md](README.md) (`emulator-5564` for `Pixel_10`).

## Agent Execution
Follow [../AGENTS.md](../AGENTS.md) (`games/AGENTS.md`) Section 6 for subagents, Rex panes, one-at-a-time prompting, and UI icon-over-text rules.
