# Deliverables Contract

Every handoff - analysis, motion spec, Blender edit, QA verdict - uses this report shape. A deliverable without evidence is rejected, not marked done.

## Required Report Fields

| Field | Content |
| --- | --- |
| `taskId` | Queue id (`task-xxxxxxxx`) |
| `owner` | Role id from `agents/roles.json` |
| `status` | `done`, `failed`, or `blocked` |
| `summary` | What changed, in 3 sentences or fewer |
| `artifacts` | Paths to every produced or modified file, relative to the repo root |
| `commands` | Exact command, exit code, and log path for each execution |
| `checks` | Check name -> `ok` / `failed` / `not_run`, with reason |
| `risks` | Known limits of the result |
| `next` | The single next action, or `none` |

## Per-Role Deliverables

| Role | Must deliver |
| --- | --- |
| Technical Architect | Scene/rig inventory, bone and object names, constraints, acceptance criteria, risks |
| Animation Specialist | Clip name, frame range, FPS, key poses with frame numbers, loop in/out pose, root motion rule |
| Blender Developer | Modified `.blend`, inspect JSON (`RASHVOLT_JSON_BEGIN..END`), exported file, controller log path |
| Visual QA | Verdict, screenshots reviewed, defect list with frame numbers, pass/fail per criterion |
| Director | Queue state, review decision, final report to the user |

## Evidence Rules

- Quote the real exit code; a PowerShell `NativeCommandError` wrapper around stderr is not a failure by itself.
- Attach the controller JSON log path for every Blender run (`logs/run-*.json`).
- A rendered image must exist on disk before Visual QA can pass it.
- `implemented_unexecuted` checks in `validation/validate.py::CHECK_MATRIX` must be reported as such, never as passed.
- Do not simulate an unavailable model or agent. If a routed model is not connected, the local session does the work or the task stays pending.

## Task Result Payload

```json
{
  "taskId": "task-1a2b3c4d",
  "owner": "blender_developer",
  "status": "done",
  "summary": "Built ACT_player_idle with 48 keyed frames.",
  "artifacts": ["exports/player/idle.glb"],
  "commands": [
    {"command": "controller.py run validation/blender_inspect.py --blend ...", "exitCode": 0, "log": "logs/run-20260101T000000Z-abcd1234.json"}
  ],
  "checks": {
    "scene_availability": "ok",
    "animation_action_existence": "ok",
    "keyframe_validation": "ok",
    "motion_playback": "not_run"
  },
  "risks": ["Loop seam not inspected by a vision model yet"],
  "next": "visual_qa review"
}
```

## Completion Gate

A clip is complete only when all are true:

1. A Blender Action exists and is assigned.
2. Keyframes are finite and cover the declared frame range.
3. Mesh, scale, and armature checks pass (`blender_inspect.py` exit 0).
4. The exported file passes `validate.py export`.
5. Visual QA passes.
6. The report and queue result reference the files above.

Items 1-4 are implemented. Item 5 needs a render plus a vision-capable reviewer; see `ANIMATION_PIPELINE.md`.
