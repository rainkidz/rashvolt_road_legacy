"""In-Blender inspection script (runs only under ``blender --background``).

Run through ``blender/controller.py run validation/blender_inspect.py --blend file.blend``.
Optional arguments after ``--``:
  --expect-action <name>   action must exist, be assigned, and have keyframes
  --start-frame <int>      expected clip start frame
  --end-frame <int>        expected clip end frame
  --require-armature       fail when the scene has no armature
  --require-mesh           fail when the scene has no mesh objects
  --strict-manifold        fail when any mesh has non-manifold edges

Emits one JSON document between RASHVOLT_JSON_BEGIN / RASHVOLT_JSON_END markers
and exits non-zero when any check fails. Reads legacy action.fcurves (4.x) and
layered action channelbags (5.x)."""


import json
import math
import sys

import bmesh
import bpy

BEGIN = "RASHVOLT_JSON_BEGIN"
END = "RASHVOLT_JSON_END"


def parse_args(argv):
    known = {
        "expect-action",
        "start-frame",
        "end-frame",
        "require-armature",
        "require-mesh",
        "strict-manifold",
    }
    flags = {"require-armature", "require-mesh", "strict-manifold"}
    options = {}
    index = 0
    while index < len(argv):
        raw = argv[index]
        if not raw.startswith("--"):
            index += 1
            continue
        key = raw[2:]
        if key in flags:
            options[key] = True
            index += 1
        elif key in known and index + 1 < len(argv):
            options[key] = argv[index + 1]
            index += 2
        else:
            index += 1
    return options


def numeric_option(options, key):
    if key not in options:
        return None
    try:
        return float(options[key])
    except ValueError:
        return None


def mesh_report(obj):
    mesh = obj.data
    bm = bmesh.new()
    bm.from_mesh(mesh)
    non_manifold = sum(1 for edge in bm.edges if not edge.is_manifold)
    loose_verts = sum(1 for vert in bm.verts if not vert.link_edges)
    zero_area_faces = sum(1 for face in bm.faces if face.calc_area() <= 1e-9)
    non_finite_coords = sum(
        1 for vert in bm.verts if not all(math.isfinite(c) for c in vert.co)
    )
    bm.free()
    return {
        "vertices": len(mesh.vertices),
        "polygons": len(mesh.polygons),
        "nonManifoldEdges": non_manifold,
        "looseVertices": loose_verts,
        "zeroAreaFaces": zero_area_faces,
        "nonFiniteCoords": non_finite_coords,
    }


def action_fcurves(action):
    """Support both legacy actions (4.x) and layered/slotted actions (5.x)."""
    legacy = getattr(action, "fcurves", None)
    if legacy is not None:
        return list(legacy)
    curves = []
    for layer in getattr(action, "layers", []):
        for strip in layer.strips:
            for channelbag in getattr(strip, "channelbags", []):
                curves.extend(channelbag.fcurves)
    return curves


def action_report(action):
    fcurves = action_fcurves(action)
    keyframes = 0
    bad_keyframes = 0
    first_frame = None
    last_frame = None
    for fcurve in fcurves:
        for point in fcurve.keyframe_points:
            keyframes += 1
            frame, value = point.co
            if not (math.isfinite(frame) and math.isfinite(value)):
                bad_keyframes += 1
                continue
            if first_frame is None or frame < first_frame:
                first_frame = frame
            if last_frame is None or frame > last_frame:
                last_frame = frame
    return {
        "fcurves": len(fcurves),
        "keyframes": keyframes,
        "badKeyframes": bad_keyframes,
        "firstKeyFrame": first_frame,
        "lastKeyFrame": last_frame,
        "frameRange": [float(value) for value in action.frame_range],
    }


def assigned_action_names():
    assignments = []
    for obj in bpy.data.objects:
        animation_data = getattr(obj, "animation_data", None)
        if animation_data is None:
            continue
        if animation_data.action is not None:
            assignments.append((obj.name, animation_data.action.name))
        for track in animation_data.nla_tracks:
            for strip in track.strips:
                if strip.action is not None:
                    assignments.append((obj.name, strip.action.name))
    return assignments


def main():
    argv = sys.argv[sys.argv.index("--") + 1 :] if "--" in sys.argv else []
    options = parse_args(argv)
    problems = []
    checks = {}

    scene = bpy.context.scene
    scene_ok = scene is not None
    checks["scene_availability"] = {
        "status": "ok" if scene_ok else "failed",
        "scene": scene.name if scene_ok else None,
        "objects": len(scene.objects) if scene_ok else 0,
    }
    if not scene_ok:
        problems.append("no active scene")

    armatures = [obj for obj in scene.objects if obj.type == "ARMATURE"] if scene_ok else []
    armature_ok = bool(armatures)
    checks["armature_availability"] = {
        "status": "ok" if armature_ok else ("failed" if options.get("require-armature") else "warning"),
        "count": len(armatures),
        "bones": {obj.name: len(obj.data.bones) for obj in armatures},
    }
    if options.get("require-armature") and not armature_ok:
        problems.append("no armature object in scene")

    meshes = [obj for obj in scene.objects if obj.type == "MESH"] if scene_ok else []
    mesh_entries = {}
    for obj in meshes:
        report = mesh_report(obj)
        scale_ok = all(math.isfinite(value) and abs(value) > 1e-6 for value in obj.scale)
        report["scale"] = [float(value) for value in obj.scale]
        report["scaleOk"] = scale_ok
        if obj.data.users > 1:
            report["sharedData"] = True
        mesh_entries[obj.name] = report
        if report["vertices"] == 0:
            problems.append(f"mesh {obj.name} has no vertices")
        if report["nonFiniteCoords"]:
            problems.append(f"mesh {obj.name} has non-finite vertex coordinates")
        if report["zeroAreaFaces"]:
            problems.append(f"mesh {obj.name} has {report['zeroAreaFaces']} zero-area faces")
        if not scale_ok:
            problems.append(f"mesh {obj.name} has zero or non-finite scale")
        if options.get("strict-manifold") and report["nonManifoldEdges"]:
            problems.append(f"mesh {obj.name} has {report['nonManifoldEdges']} non-manifold edges")
    mesh_status = "ok" if meshes else ("failed" if options.get("require-mesh") else "warning")
    if mesh_entries and any(
        entry["vertices"] == 0
        or entry["nonFiniteCoords"]
        or entry["zeroAreaFaces"]
        or not entry["scaleOk"]
        for entry in mesh_entries.values()
    ):
        mesh_status = "failed"
    elif mesh_entries:
        mesh_status = "ok"
    if options.get("require-mesh") and not meshes:
        problems.append("no mesh objects in scene")
    checks["character_mesh_integrity"] = {"status": mesh_status, "meshes": mesh_entries}

    all_actions = {action.name: action_report(action) for action in bpy.data.actions}
    expected_name = options.get("expect-action")
    assignments = assigned_action_names()
    if expected_name:
        action = bpy.data.actions.get(expected_name)
        exists = action is not None
        assigned = any(name == expected_name for _, name in assignments)
        report = all_actions.get(expected_name, {})
        status = "ok" if exists and assigned and report.get("keyframes", 0) > 0 else "failed"
        checks["animation_action_existence"] = {
            "status": status,
            "expected": expected_name,
            "exists": exists,
            "assigned": assigned,
            "assignments": assignments,
            "action": report,
        }
        if not exists:
            problems.append(f"action {expected_name} not found")
        elif not assigned:
            problems.append(f"action {expected_name} is not assigned to any object")
    else:
        checks["animation_action_existence"] = {
            "status": "ok" if all_actions else "warning",
            "count": len(all_actions),
            "assignments": assignments,
        }

    checked_actions = [expected_name] if expected_name else list(all_actions)
    keyframe_problems = []
    for name in checked_actions:
        report = all_actions.get(name, {})
        if report.get("keyframes", 0) == 0:
            keyframe_problems.append(f"action {name} has no keyframes")
        if report.get("badKeyframes", 0):
            keyframe_problems.append(f"action {name} has non-finite keyframe values")
    checks["keyframe_validation"] = {
        "status": "failed" if keyframe_problems else ("ok" if all_actions else "warning"),
        "actions": all_actions,
        "problems": keyframe_problems,
    }
    problems.extend(keyframe_problems)

    start = numeric_option(options, "start-frame")
    end = numeric_option(options, "end-frame")
    range_problems = []
    if start is not None and end is not None and start > end:
        range_problems.append("start frame is after end frame")
    for name in checked_actions:
        report = all_actions.get(name, {})
        first = report.get("firstKeyFrame")
        last = report.get("lastKeyFrame")
        if first is None or last is None:
            continue
        if start is not None and first > start + 0.5:
            range_problems.append(f"action {name} starts at {first}, after expected {start}")
        if end is not None and last < end - 0.5:
            range_problems.append(f"action {name} ends at {last}, before expected {end}")
    if scene_ok and start is not None and end is not None:
        scene_start = float(scene.frame_start)
        scene_end = float(scene.frame_end)
        if scene_start > start or scene_end < end:
            range_problems.append(
                f"scene frame range [{scene_start}, {scene_end}] does not cover [{start}, {end}]"
            )
    checks["frame_range_validation"] = {
        "status": "failed" if range_problems else "ok",
        "expected": {"start": start, "end": end},
        "problems": range_problems,
    }
    problems.extend(range_problems)

    payload = {
        "script": "blender_inspect.py",
        "blenderVersion": bpy.app.version_string,
        "blend": bpy.data.filepath,
        "status": "failed" if problems else "ok",
        "checks": checks,
        "problems": problems,
    }
    print(BEGIN)
    print(json.dumps(payload, indent=2))
    print(END)
    raise SystemExit(1 if problems else 0)


if __name__ == "__main__":
    main()
