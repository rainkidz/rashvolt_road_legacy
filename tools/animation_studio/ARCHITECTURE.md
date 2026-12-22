# Animation Studio Architecture

## Scope and Guardrails

- The studio lives entirely under `tools/animation_studio/`. It is not a Gradle module and does not ship in the APK.
- No gameplay, rendering, physics, save, audio, or existing asset files are modified by this infrastructure.
- Blender 5.3.1 is installed outside the repo and configured through `RASHVOLT_BLENDER`; the in-Blender checks have run successfully on the placeholder scene.

## Repository Audit (AS-001)

### Existing Game Architecture

| Area | Location | Notes |
| --- | --- | --- |
| App shell | `app/src/main/java/com/example/MainActivity.kt` | Single-activity Compose app |
| Game loop/state | `game/RoadRashGameEngine.kt` | Frame updates, traffic, combat, wipeout, race state |
| Track/traffic | `engine/TrackGenerator.kt` | Road segments, lanes, scenery, traffic spawn |
| Rendering | `ui/Retro3DCanvas.kt` | Compose Canvas pseudo-3D projection, sprites and shadows |
| Character sprites | `ui/renderer/BikerSpriteRenderer.kt` | State -> sheet -> frame selection, wipeout/remount drawing |
| Sprite loading | `ui/renderer/SpriteAssetCache.kt` | `SpriteSheetStrip` metadata: frame size, rows, baked shadow, opaque ratios |
| Persistence | `data/*` | Room database, repositories, serialized write queue |
| Audio | `engine/RetroSoundEngine.kt` | Procedural music/SFX |
| Tests | `app/src/test/java/com/example/**` | 47 Kotlin test files; 157 tests pass at the last run |

The renderer is 2D sprite-based. There is no 3D scene, no glTF loader, no skeletal animation runtime, and no `.blend`, `.glb`, `.gltf`, or `.fbx` asset in the repo.

### Current Sprite and Animation System

- 204 drawables, including **159** `img_sheet_*.png` strips and **37** `img_sprite_*.png` single sprites.
- Sheets are not one fixed cell size. Measured layouts: 13 groups from `384x192` to `1792x224`, plus grid sheets such as `1344x896` (lean) and `1152x576`.
- Naming: `img_sheet_<action>_<livery>.png` (e.g. `img_sheet_rider_lean_player.png`, `img_sheet_police_punch.png`) and `img_sheet_rider_getup_<livery>.png`.
- Animation state is engine-owned: `CombatAction` (`PUNCH_*`, `KICK_*`, `WEAPON_ATTACK`, `HIT_STAGGER`, `WIPEOUT`, `REMOUNTING`), `HitReactionType`, `CrashType`, plus phases (`wheelPhase`, `runPhase`, `remountProgress`, `wipeout*`).
- The renderer maps state to a sheet and clamps the frame index to `frameCount - 1`. There is no imported clip or keyframe asset.

### Consequence for This Studio

The studio is additive. Blender output is not consumable by the game yet; a later, separately approved task must define baking/rendering into sprite strips or adding a runtime loader. Phase 1 only builds the production and validation spine.

## Studio Layout

```text
tools/animation_studio/
  config/studio.json        Blender path, minimum version, script timeout, log path
  agents/roles.json         Five roles, routing targets, single-writer flag
  blender/controller.py     Detect/version/run scripts, capture logs, timeouts
  blender/scripts/          Basic render test, scene builder, sprite-view renderer
  pipeline/task_queue.py    Sequential queue, dependency gates, single writer
  validation/validate.py    Host checks: PNG, GLB, glTF, FBX, BLEND headers
  validation/blender_inspect.py  In-Blender scene/rig/action/keyframe checks
  scenes/                   Source .blend scenes (placeholder test scene)
  queue/                    tasks.json runtime state (gitignored)
  exports/                  rendered/baked outputs (gitignored)
  logs/                     controller run logs (gitignored)
  tests/test_studio.py      Stdlib unittest suite
```

## Actors and Handoffs

| Role | Writes Blender | Input | Output |
| --- | --- | --- | --- |
| Director (local session) | No | User request | Queue entries, review decision |
| Technical Architect | No | Request + scene inventory | Constraints, acceptance criteria |
| Animation Specialist | No | Constraints | Motion spec (poses, frames, loop rule) |
| Blender Developer | **Yes, sole writer** | Motion spec | `.blend`, Action, exports, logs |
| Visual QA | No | Rendered frames | Verdict and defect list |

`agents/roles.json` records the protocol's routing targets. Only the local session is connected; unavailable models are never simulated, and a task stays pending rather than claiming another model did the work.

The Technical Architect and Animation Specialist are sequential design roles. Visual QA runs only after export. No role other than Blender Developer touches scene files.

## Execution Flow

```text
request
  -> director creates queued tasks with dependencies
  -> technical_architect claims AS-005, reports rig/identity constraints
  -> animation_specialist claims AS-006, reports motion spec
  -> blender_developer claims one blender task at a time
       -> controller.py run <script> --blend <file>
       -> logs/run-*.json + stdout/stderr captured
  -> blender_developer runs blender_inspect.py, then validate.py export
  -> visual_qa inspects renders, passes or rejects
  -> director reviews reports and approves export
```

### Queue Semantics

- One task may be `running` at a time; `claim` refuses while another is running.
- Dependencies must be `done` before a task is claimable.
- `kind=blender` must be owned by `blender_developer`, enforced in code and covered by a test.
- State is written atomically via temp file + replace, but the scheduler is single-process. Add locking before parallel schedulers share one queue file (noted in code).

## Boundaries and Known Gaps

- Blender 5.3.1 is installed at `C:\Program Files\Blender Foundation\Blender 5.3\blender.exe`; controller detect/version exit 0.
- `blender_inspect.py` has been executed on the placeholder scene (scene, armature, mesh, action, keyframes, frame range all pass). It has not yet run on a production character.
- Motion playback/loop seam quality has no automated check; it needs rendered frames and Visual QA (`not_implemented`).
- Only placeholder geometry and a placeholder rig exist. Real rig naming and identity rules still wait on AS-004.
- The test scene renders are smoke tests, not approved character animations.
- No CI job runs the Python tests yet; they are local-only.
