# Blender Setup

Blender is **not installed** in this environment and Phase 1 must not install it. The controller reports that honestly instead of assuming a binary.

## Requirement

| Item | Value |
| --- | --- |
| Minimum version | **4.0** (`blender.minimumVersion` in `config/studio.json`) |
| Recommended | Latest 4.x LTS for the project |
| Mode | Headless `--background` only |
| Platform used here | Windows |

## When Installation Is Approved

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

Expected when configured and valid: `found: true`, `versionStatus: "ok"`, exit 0. Current machine: `found: false` and `blender_missing`, exits 1 and 2.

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

`blender_inspect.py` prints one JSON document between `RASHVOLT_JSON_BEGIN` and `RASHVOLT_JSON_END`, containing `scene_availability`, `armature_availability`, `character_mesh_integrity`, `animation_action_existence`, `keyframe_validation`, and `frame_range_validation`. It exits 1 when any required check fails.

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
