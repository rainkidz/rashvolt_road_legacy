# Studio Tasks - RashVolt Animation Studio

Status source of truth for work in `tools/animation_studio`. Update this file and the queue state together; a task is done only with evidence paths.

## Status Legend

| Status | Meaning |
| --- | --- |
| `done` | Delivered and verified; evidence recorded |
| `in_progress` | Claimed in the queue; one task at a time |
| `pending` | Ready after its dependencies |
| `blocked` | Waiting on a user decision or missing tool |
| `rejected` | Failed validation or QA; return to the owner |

## Queue

| ID | Task | Owner | Depends on | Status | Evidence |
| --- | --- | --- | --- | --- | --- |
| AS-001 | Repository audit | director | - | `done` | `ARCHITECTURE.md` audit section |
| AS-002 | Studio scaffold, controller, queue, validation | blender_developer | AS-001 | `done` | `tests/test_studio.py` (18 tests), controller `detect` output |
| AS-003 | Install/point to Blender 4.x | user | AS-002 | `done` | Blender 5.3.1 at `C:\Program Files\Blender Foundation\Blender 5.3\blender.exe`; `RASHVOLT_BLENDER` set; detect/version exit 0 |
| AS-003A | Placeholder scene + sprite render smoke test | blender_developer | AS-003 | `done` | `scenes/character_pipeline_test.blend`, `exports/phase1_5/*.png`, inspect exit 0 |
| AS-004 | Provide source character `.blend` + real rig | user | AS-003 | `pending` | Only the placeholder test scene exists |
| AS-005 | Record rig, bone names, identity constraints | technical_architect | AS-004 | `pending` | - |
| AS-006 | Write motion spec for first clip | animation_specialist | AS-005 | `pending` | - |
| AS-007 | Build first Action and keyframes | blender_developer | AS-006 | `pending` | - |
| AS-008 | Run `blender_inspect.py` on the scene | blender_developer | AS-007 | `pending` | - |
| AS-009 | Export asset and run host validation | blender_developer | AS-008 | `pending` | - |
| AS-010 | Visual QA on rendered frames | visual_qa | AS-009 | `pending` | - |
| AS-011 | Game integration plan for approved asset | director | AS-010 | `pending` | - |

## Rules

- Blender 5.3.1 is installed and configured; do not change major version without a new task.
- AS-004 is blocked on content: the repository has only the placeholder test scene, no production character `.blend`.
- Only `blender_developer` may claim a `blender` or `export` kind task; the queue enforces it.
- Do not mark AS-007..AS-010 done from planned or hypothetical output. Each needs a log path and a produced file.
- Multiplayer, gameplay, physics, rendering, and existing asset changes are out of scope for this studio until a separate approved task.

## Queue Commands

```powershell
python tools/animation_studio/pipeline/task_queue.py list
python tools/animation_studio/pipeline/task_queue.py add --title "Record rig" --kind analysis --owner technical_architect
python tools/animation_studio/pipeline/task_queue.py claim
python tools/animation_studio/pipeline/task_queue.py complete task-xxxxxxxx --result '{"report":"..."}'
```
