# Blender Setup

## Current Installation

| Item | Value |
| --- | --- |
| Version | **Blender 5.3.1** (build hash `6dba84d904e6`, 2026-12-08, Release) |
| Executable | `C:\Program Files\Blender Foundation\Blender 5.3\blender.exe` |
| Source | Official Blender distribution via `winget` (`BlenderFoundation.Blender`) |
| Configuration | `RASHVOLT_BLENDER` user environment variable; `config/studio.json` path left null |
| Verified | 2026-12-22: `detect` exit 0, `version` `versionStatus: "ok"` |
| Python API | `bpy` available in background mode; layered/slotted actions (5.x) handled by `blender_inspect.py` |

## Requirement

| Item | Value |
| --- | --- |
| Minimum version | **4.0** (`blender.minimumVersion` in `config/studio.json`) |
| Tested version | 5.3.1 |
| Mode | Headless `--background` only |
| Platform used here | Windows |

## Installing on Another Machine

Choose one:

1. Package manager (interactive approval needed):
   ```powershell
   winget install --id BlenderFoundation.Blender -e
   ```
2. Portable ZIP from blender.org, extracted outside the repo (for example `D:\tools\blender-4.x`).

Then point the studio at it, either:

- `config/studio.json` -> `"blender": { "path": "D:\\tools\\blender-4.x\\blender.exe", ... }`, or
- environment variable `RASHVOLT_BLENDER` (takes precedence over config, after an explicit `--explicit`).

Auto-detection also checks `%ProgramFiles%\Blender Foundation\Blender*/blender.exe`, `%ProgramFiles(x86)%`, `D:\Program Files`, and `%LOCALAPPDATA%\Programs\Blender Foundation`.

## Verify

From the repo root:

```powershell
python tools/animation_studio/blender/controller.py detect
python tools/animation_studio/blender/controller.py version
```

Expected when configured and valid: `found: true`, `versionStatus: "ok"`, exit 0. On this machine they exit 0 with version 5.3.1. If Blender is missing, `detect` exits 1 with `found: false` and `version` exits 2 with `blender_missing`.

## Run a Script

```powershell
python tools/animation_studio/blender/controller.py run validation/blender_inspect.py --blend "path\to\character.blend" -- --require-armature --require-mesh --expect-action ACT_player_idle --start-frame 1 --end-frame 48
```

The controller:

- verifies the Blender version before running (rejects `< 4.0`),
- uses `--background --factory-startup` and `--python-exit-code 1`,
- captures stdout/stderr and writes `logs/<kind>-<timestamp>-<id>.{json,stdout.log,stderr.log}`,
- enforces the 900 s default timeout from config,
- returns JSON with `status`, `exitCode`, `durationSec`, `logPath`.

## Inspect Output

`blender_inspect.py` prints one JSON document between `RASHVOLT_JSON_BEGIN` and `RASHVOLT_JSON_END`, containing `scene_availability`, `armature_availability`, `character_mesh_integrity`, `animation_action_existence`, `keyframe_validation`, and `frame_range_validation`. It reads legacy `action.fcurves` on 4.x and layered action channelbags on 5.x. It exits 1 when any required check fails.

## Exit Codes

| Code | Meaning |
| --- | --- |
| 0 | Run succeeded and version is acceptable |
| 1 | Script failed, scene check failed, or Blender not found (`detect`) |
| 2 | Blender missing (`version`) or launch failure mapping |
| 3 | Version older than minimum |
| 4 | Timeout |
| 5 | Script path does not exist |
| 6 | Launch error |

## Troubleshooting

| Symptom | Action |
| --- | --- |
| `blender_missing` | Set `blender.path`, `RASHVOLT_BLENDER`, or add Blender to `PATH` |
| `version_too_old` | Install 4.x; 3.x is rejected |
| Script fails immediately | Check `logs/run-*.stderr.log`; `--factory-startup` means add-ons are not loaded |
| Timeout | Raise `blender.scriptTimeoutSec` only for known-heavy renders |
| Path errors on Windows | Quote paths; prefer absolute paths or repo-relative paths |

## Security Note

`controller.py` executes whatever Python file it is given inside Blender. Treat scene scripts and `.blend` files from outside this repo as untrusted; review before running.
