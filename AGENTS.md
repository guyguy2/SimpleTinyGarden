# Simple Tiny Garden - AGENTS.md

Repo-specific contract for **Simple Tiny Garden**. Workspace rules in [../AGENTS.md](../AGENTS.md) also apply.

## Identity
- **Package ID:** `com.happypuppy.simpletinygarden` (`cicd/apps.json` alias: `tinygarden`)
- **Stack:** libGDX (Kotlin, JVM 17); `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`; `portrait` (`ExtendViewport(540f, 960f)`); zero `INTERNET` permission

## Architecture & Invariants
- `domain/` (`PlantCatalog`, `GrowthCalculator`, `GardenRules`, `TimeProvider`), `sim/` (`GardenSimulation`, `GardenEvent`, `GardenSaveCodec`, `GamePhase`), `render/GardenLayout.kt`, and `ui/StartupSplashController.kt` MUST have zero `android.*` or `com.badlogic.gdx.*` imports.
- `render/` (`GardenSprites`, `GardenWorldRenderer`), `audio/` (`GardenAudioController`), `input/` (`GardenInputController`), `ui/` (`GameUiPrimitives`, `GardenHudAndModals`), and `data/` (`GardenRepository`).
- Preserve interactive touch bounds `>= 48` virtual units (`GardenLayoutTest`), the free recovery Carrot rule (`0` coins when `coins < 5` and all 9 plots are `EMPTY`), Reduced Motion compliance (both in-app toggle and `ANIMATOR_DURATION_SCALE == 0`), and `app/proguard-rules.pro` keep rules for `com.badlogic.gdx.**`.

## Build & Verify
See [README.md](README.md) (`emulator-5564` for `Pixel_10`).

## Agent Execution

- Use subagents (`invoke_subagent`, `run_workflow`, `/swarm`) and/or Rex panes running separate `agy` instances (`rex split` / `rex window new ... -- agy -i "..."` or `agy -p "..."`) as needed when parallelism, context isolation, or a live monitorable session makes sense. Skip delegation for trivial edits; isolate concurrent writers via `workspace: "share"` or `git worktree add`, and follow `/Users/guy/dev/android/AGENTS.md` (Section 4) and `android-orchestration`.
- Prompt the user **one decision or action at a time** (multiple choice via `ask_question` when available, with `(Recommended)` first and a brief reason; see `/Users/guy/dev/android/AGENTS.md` Section 5).
- **UI Controls:** Prefer clear, recognizable icons over text labels in buttons, toolbars, and compact controls whenever the meaning is obvious (pair icon-only controls with localized `contentDescription`, tooltips where helpful, and `>= 48.dp` touch targets; keep concise text only when an icon alone would be ambiguous).
