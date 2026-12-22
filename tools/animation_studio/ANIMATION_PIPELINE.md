# Animation Pipeline

## Contract

- One Blender writer at a time, enforced by the queue.
- Preserve previous working assets: every edit writes a new version or a backup; never overwrite an approved `.blend` in place.
- Keep rig and character identity stable across clips: same armature, bone names, proportions, materials, and scale.
- Record every completed Action in `TASKS.md` and the queue result with its evidence paths.
- Nothing is "done" from a plan. A run log, an inspect JSON, an export file, and a QA verdict are required.

## Stages

| # | Stage | Owner | Input | Output | Gate |
| --- | --- | --- | --- | --- | --- |
| 1 | Request and breakdown | Director | User brief | Queue tasks with dependencies | Scope is explicit |
| 2 | Scene/rig analysis | Technical Architect | `.blend`, character brief | Constraints and acceptance criteria | Identity contract recorded |
| 3 | Motion design | Animation Specialist | Constraints | Clip name, FPS, frame range, key poses, loop rule | Poses fit the rig; no missing frames |
| 4 | Blender build | Blender Developer | Motion spec | Action + keyframes in `.blend` | `blender_inspect.py` exit 0 |
| 5 | Export | Blender Developer | Approved Action | `.glb` / `.fbx` / sheet | `validate.py export` exit 0 |
| 6 | Visual QA | Visual QA | Rendered frames | Pass or defect list | Identity, clipping, loop seam, readability |
| 7 | Approval | Director | Reports | Approved deliverable | All evidence present |
| 8 | Game integration | Separate approved task | Approved asset | Runtime asset/baking | Not part of Phase 1 |

Stage 4 is the only stage that writes scene state. Stage 2-3 cannot run until a real `.blend` exists (AS-004).

## Clip Specification Template

```text
Clip:        ACT_<character>_<action>
Character:   <source .blend object/collection>
FPS:         <number>
Frames:      <start>-<end>
Loop:        yes/no; first pose == last pose?
Key poses:   <frame>: <pose description>
Root motion: in-place / forward distance
Ground:      foot contact frames, no sliding range
Facing:      <axis in Blender scene>
Export:      exports/<character>/<clip>.glb (+ .fbx if requested)
```

Do not fill this template with guesses before AS-005 records the real rig.

## Naming and Paths

| Artifact | Pattern |
| --- | --- |
| Action | `ACT_<character>_<clip>` |
| Scene backup | `exports/<character>/<clip>.vNNN.blend` |
| Export | `exports/<character>/<clip>.glb` or `.fbx` |
| Render frames | `exports/<character>/<clip>/frames/frame_####.png` |
| Sheet | `exports/<character>/<clip>_sheet.png` |
| Run log | `logs/run-<timestamp>-<id>.json` |

`exports/` and `logs/` are gitignored; approved files must be copied to a tracked location by the approval task.

## Validation Matrix

| Check | Stage | Status |
| --- | --- | --- |
| `.blend` header | 4 | Implemented (host) |
| Scene availability | 4 | Implemented, verified on placeholder scene (Blender 5.3.1) |
| Armature availability | 4 | Implemented, verified on placeholder scene |
| Mesh integrity (verts, scale, zero-area, non-finite) | 4 | Implemented, verified on placeholder scene |
| Action existence + assignment | 4 | Implemented, verified on placeholder scene |
| Keyframe finiteness and count | 4 | Implemented, verified on placeholder scene |
| Frame range coverage | 4 | Implemented, verified on placeholder scene |
| GLB/glTF/FBX export validity | 5 | Implemented (host) |
| Sprite sheet cell alignment and frame count | 5/6 | Implemented (host, requires explicit spec) |
| Motion playback and loop seam quality | 6 | Not implemented: needs rendered frames + vision QA |

The placeholder scene `scenes/character_pipeline_test.blend` is a rig/animation/render smoke test only. Its renders live in `exports/phase1_5/` (front, side, three-quarter) and are not production character assets.

Blender 5.x saves `.blend` files zstd-compressed by default. The host header check recognizes the zstd container (`headerVerified: false`); `blender_inspect.py` is the authoritative scene check.

Run host checks with:

```powershell
python tools/animation_studio/validation/validate.py manifest
python tools/animation_studio/validation/validate.py export exports/player/idle.glb
python tools/animation_studio/validation/validate.py export exports/player/idle_sheet.png --frame-width 224 --frame-height 224 --frames 8
python tools/animation_studio/validation/validate.py sprites
```

The scan without a frame spec is a readability/dimension census, not a pass/fail on cell size: existing game sheets use 13 different layouts.

## Sheet Export (Future Stage)

The game consumes horizontal or grid PNG strips; the existing loader derives frames from `SpriteSheetStrip` metadata. `blender/scripts/render_sprite_views.py` only renders individual transparent verification views; a frame-sequence-to-strip packer does not exist yet. When added it must:

1. Use an orthographic camera, transparent background, fixed pixel cell.
2. Render consecutive frames at the clip FPS and pack them into the agreed grid.
3. Run `validate.py export` with the exact `--frame-width`, `--frame-height`, and `--frames` spec.
4. Keep `hasBakedShadow` consistent with the game loader expectations.

## Loop and Motion QA

Automated host checks cannot prove an animation looks right. Visual QA must compare the first and last rendered frame for loops, check silhouette against the source sprite identity, and record any clipping or foot sliding with frame numbers. Until a vision-capable reviewer is connected, this gate stays open and the clip is not "complete".

## Integration Boundary

Approved Blender assets are deliverables only. Adding them to the Android game requires a separate task covering baking to sheets or a runtime 3D loader, plus performance and APK-size review. Phase 1 does not touch `app/`.
