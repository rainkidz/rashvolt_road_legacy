---
description: Compact repo map and token-efficient, high-precision coding rules for RashVolt Road Legacy
---

# RashVolt Road Legacy — Agent Rules

## 1. Context & Token Efficiency
- **Never read large files in full.** Locate target functions/symbols first with `rg -n`, then view only the relevant line range (especially in 1.7k–4.3k line files: `WorldSceneryRenderer.kt`, `RoadRashGameEngine.kt`, `BikerSpriteRenderer.kt`, `SpriteAssetCache.kt`, `Retro3DCanvas.kt`).
- **Keep command output small.** Cap logs with `tail`/`head`/`rg` or `--quiet` instead of dumping full build/git logs into context.
- **Keep scratch files out of the repo.** Store temporary scripts, previews, and generated intermediates in the agent scratch/artifact directory, never in the workspace.

## 2. Minimal, Precise Engineering
- **Aturan layout & visual:** baca `docs/ATURAN_LAYOUT_VISUAL.md` sebelum mengubah UI, HUD, race layout, atau motion.
- **Visi game, balance & kontrak animasi:** baca `docs/GAME_VISION_BALANCE.md` sebelum mengubah physics, durability, combat, atau sprite; verifikasi dengan `python3 scripts/audit_game_assets.py`.
- **Edit only what the task requires.** No opportunistic refactors, speculative wrappers/abstractions, or new dependencies when Kotlin/Android/Compose Canvas stdlib suffices.
- **Preserve invariants & existing comments** unrelated to the change (e.g., garage speed tuning, combat punch-vs-kick balance, off-road steering recovery, touch input reset on rematch).
- **Match base art on sprite changes.** Before creating or regenerating any drawable in `app/src/main/res/drawable/`, inspect the corresponding base `img_sheet_*` / `img_sprite_*` asset to match silhouette, dimensions, palette, lighting, shadow direction, and ground margin.

## 3. Repository Map (`app/src/main/java/com/example/`)
- `game/RoadRashGameEngine.kt` (~3.4k L): Core race loop, player/rival physics, off-road caps, punch/kick combat, wipeout & remount state, rival AI.
- `model/GameModels.kt`: Bike specs, race/HUD state, combat & remount data models.
- `engine/TrackGenerator.kt`, `engine/RetroSoundEngine.kt`: Track segments/scenery generation and synth audio.
- `ui/Retro3DCanvas.kt` (~1.7k L): Pseudo-3D road projection, barriers, horizon, camera & render pass order.
- `ui/renderer/BikerSpriteRenderer.kt` (~2.1k L): Rider/bike sprite sheet rendering (lean, punch, kick, wipeout, remount).
- `ui/renderer/SpriteAssetCache.kt` (~1.9k L): Drawable cache, sheet slicing, bottom ground-margin normalization.
- `ui/renderer/WorldSceneryRenderer.kt` (~4.3k L): Roadside buildings, trees, spectators, traffic cars, props.
- `ui/ActiveRaceScreen.kt`, `ui/GameHud.kt`, `ui/hud/ClassicDashboardConsole.kt`, `ui/hud/GamingControls.kt`: Race screen, HUD/health bars, touch controls.
- `ui/GarageScreen.kt`, `ui/MainMenuScreen.kt`, `ui/PauseMenuDialog.kt`, `ui/RaceResultsDialog.kt`, `ui/MultiplayerLobbyScreen.kt`: Menus, garage tuning UI, dialogs, lobby.
- `data/` (`AppDatabase.kt`, `Entities.kt`, `GarageDao.kt`, `GarageRepository.kt`): Room DB & bike/upgrade persistence.
- `multiplayer/` (`MultiplayerModels.kt`, `OnlineMultiplayerManager.kt`): Online multiplayer sync.
- `MainActivity.kt`: App entry point & screen/engine lifecycle wiring.
- `app/src/main/res/drawable/`: 162 drawables (`img_sheet_*`, `img_sprite_*`, `img_bg_*`).

## 4. Verification & Repo Hygiene
- After Kotlin/resource edits, verify locally with `./gradlew :app:compileDebugKotlin --no-daemon` and `git diff --check`.
- Race HUD screenshot goldens live in `app/src/test/screenshots/`; verify with `./gradlew :app:verifyRoborazziDebug` (update with `:app:recordRoborazziDebug` only for intentional visual changes).
- Never commit `debug.keystore`, `.env`, `local.properties`, or temporary scratch files.
- CI (`.github/workflows/build-debug-apk.yml`) builds `road-rash-debug.apk` via `./gradlew :app:assembleDebug` on pushes to `main` and `feat/**`.
