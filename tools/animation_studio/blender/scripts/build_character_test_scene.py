"""Build the Phase 1.5 placeholder character/motorcycle test scene.

Not final character art. Produces a humanoid mesh skinned to a simple
armature, a separate motorcycle placeholder, a test Action, and a fixed
orthographic sprite camera. Run through blender/controller.py.
"""

import json
import math
import sys
from pathlib import Path

import bpy
from mathutils import Vector

BEGIN = "RASHVOLT_JSON_BEGIN"
END = "RASHVOLT_JSON_END"
CLIP_NAME = "ACT_test_idle"


def parse_args():
    args = sys.argv[sys.argv.index("--") + 1 :] if "--" in sys.argv else []
    if "--out-blend" not in args:
        raise SystemExit("missing --out-blend <path>")
    return Path(args[args.index("--out-blend") + 1]).expanduser()


def make_material(name, color):
    material = bpy.data.materials.new(name)
    if material.node_tree is None:
        material.use_nodes = True
    material.node_tree.nodes["Principled BSDF"].inputs["Base Color"].default_value = color
    return material


def bind_group(obj, bone_name):
    group = obj.vertex_groups.new(name=bone_name)
    group.add(list(range(len(obj.data.vertices))), 1.0, "REPLACE")


def add_box(name, location, scale, group, material):
    bpy.ops.mesh.primitive_cube_add(size=1.0, location=location)
    obj = bpy.context.active_object
    obj.name = name
    obj.scale = scale
    bpy.ops.object.transform_apply(location=False, rotation=False, scale=True)
    bind_group(obj, group)
    obj.data.materials.append(material)
    return obj


def add_limb(name, start, end, radius, group, material):
    start_v = Vector(start)
    end_v = Vector(end)
    direction = end_v - start_v
    bpy.ops.mesh.primitive_cylinder_add(
        vertices=12,
        radius=radius,
        depth=direction.length,
        location=(start_v + end_v) / 2.0,
    )
    obj = bpy.context.active_object
    obj.name = name
    obj.rotation_mode = "QUATERNION"
    obj.rotation_quaternion = direction.to_track_quat("Z", "Y")
    bpy.ops.object.transform_apply(location=False, rotation=True, scale=True)
    bind_group(obj, group)
    obj.data.materials.append(material)
    return obj


def add_sphere(name, location, radius, group, material):
    bpy.ops.mesh.primitive_uv_sphere_add(
        segments=16, ring_count=8, radius=radius, location=location
    )
    obj = bpy.context.active_object
    obj.name = name
    bind_group(obj, group)
    obj.data.materials.append(material)
    return obj


def build_armature():
    bpy.ops.object.armature_add(enter_editmode=True, location=(0.0, 0.0, 0.0))
    rig = bpy.context.object
    rig.name = "CharacterRig"
    rig.data.name = "CharacterRigData"
    edit_bones = rig.data.edit_bones
    for bone in list(edit_bones):
        edit_bones.remove(bone)

    spec = {
        "root": ((0.0, 0.0, 0.0), (0.0, 0.0, 0.15), None),
        "hips": ((0.0, 0.0, 0.85), (0.0, 0.0, 1.0), "root"),
        "spine": ((0.0, 0.0, 1.0), (0.0, 0.0, 1.3), "hips"),
        "chest": ((0.0, 0.0, 1.3), (0.0, 0.0, 1.5), "spine"),
        "head": ((0.0, 0.0, 1.5), (0.0, 0.0, 1.72), "chest"),
        "upper_arm.L": ((0.18, 0.0, 1.45), (0.45, 0.0, 1.3), "chest"),
        "forearm.L": ((0.45, 0.0, 1.3), (0.68, 0.0, 1.16), "upper_arm.L"),
        "upper_arm.R": ((-0.18, 0.0, 1.45), (-0.45, 0.0, 1.3), "chest"),
        "forearm.R": ((-0.45, 0.0, 1.3), (-0.68, 0.0, 1.16), "upper_arm.R"),
        "thigh.L": ((0.12, 0.0, 0.85), (0.14, 0.0, 0.48), "hips"),
        "shin.L": ((0.14, 0.0, 0.48), (0.14, 0.0, 0.08), "thigh.L"),
        "thigh.R": ((-0.12, 0.0, 0.85), (-0.14, 0.0, 0.48), "hips"),
        "shin.R": ((-0.14, 0.0, 0.48), (-0.14, 0.0, 0.08), "thigh.R"),
    }
    for name, (head, tail, parent) in spec.items():
        bone = edit_bones.new(name)
        bone.head = head
        bone.tail = tail
        if parent is not None:
            bone.parent = edit_bones[parent]
            bone.use_connect = False

    bpy.ops.object.mode_set(mode="OBJECT")
    return rig


def build_character(material):
    parts = [
        add_box("Pelvis", (0.0, 0.0, 0.92), (0.34, 0.24, 0.2), "hips", material),
        add_box("Torso", (0.0, 0.0, 1.18), (0.4, 0.26, 0.48), "spine", material),
        add_box("Chest", (0.0, 0.0, 1.4), (0.38, 0.24, 0.2), "chest", material),
        add_sphere("Head", (0.0, 0.0, 1.63), 0.14, "head", material),
        add_limb("UpperArmL", (0.18, 0.0, 1.45), (0.45, 0.0, 1.3), 0.065, "upper_arm.L", material),
        add_limb("ForearmL", (0.45, 0.0, 1.3), (0.68, 0.0, 1.16), 0.055, "forearm.L", material),
        add_limb("UpperArmR", (-0.18, 0.0, 1.45), (-0.45, 0.0, 1.3), 0.065, "upper_arm.R", material),
        add_limb("ForearmR", (-0.45, 0.0, 1.3), (-0.68, 0.0, 1.16), 0.055, "forearm.R", material),
        add_limb("ThighL", (0.12, 0.0, 0.85), (0.14, 0.0, 0.48), 0.08, "thigh.L", material),
        add_limb("ShinL", (0.14, 0.0, 0.48), (0.14, 0.0, 0.08), 0.065, "shin.L", material),
        add_limb("ThighR", (-0.12, 0.0, 0.85), (-0.14, 0.0, 0.48), 0.08, "thigh.R", material),
        add_limb("ShinR", (-0.14, 0.0, 0.48), (-0.14, 0.0, 0.08), 0.065, "shin.R", material),
        add_box("FootL", (0.14, -0.06, 0.05), (0.12, 0.22, 0.08), "shin.L", material),
        add_box("FootR", (-0.14, -0.06, 0.05), (0.12, 0.22, 0.08), "shin.R", material),
    ]
    bpy.ops.object.select_all(action="DESELECT")
    for part in parts:
        part.select_set(True)
    bpy.context.view_layer.objects.active = parts[0]
    bpy.ops.object.join()
    mesh = bpy.context.active_object
    mesh.name = "CharacterMesh"
    mesh.data.name = "CharacterMeshData"
    return mesh


def build_motorcycle(material):
    bpy.ops.mesh.primitive_cube_add(size=1.0, location=(1.05, 0.0, 0.55))
    body = bpy.context.active_object
    body.name = "BikeBody"
    body.scale = (0.24, 0.85, 0.22)
    bpy.ops.object.transform_apply(location=False, rotation=False, scale=True)
    body.data.materials.append(material)

    bpy.ops.mesh.primitive_cube_add(size=1.0, location=(1.05, 0.26, 0.72))
    seat = bpy.context.active_object
    seat.name = "BikeSeat"
    seat.scale = (0.28, 0.32, 0.1)
    bpy.ops.object.transform_apply(location=False, rotation=False, scale=True)
    seat.data.materials.append(material)

    bpy.ops.mesh.primitive_cube_add(size=1.0, location=(1.05, -0.42, 0.92))
    bar = bpy.context.active_object
    bar.name = "BikeHandlebar"
    bar.scale = (0.5, 0.05, 0.05)
    bpy.ops.object.transform_apply(location=False, rotation=False, scale=True)
    bar.data.materials.append(material)

    wheels = []
    for name, y in (("BikeWheelFront", -0.6), ("BikeWheelRear", 0.55)):
        bpy.ops.mesh.primitive_cylinder_add(
            vertices=20,
            radius=0.27,
            depth=0.12,
            location=(1.05, y, 0.28),
            rotation=(0.0, math.radians(90.0), 0.0),
        )
        wheel = bpy.context.active_object
        wheel.name = name
        bpy.ops.object.transform_apply(location=False, rotation=True, scale=True)
        wheel.data.materials.append(material)
        wheels.append(wheel)

    bpy.ops.object.select_all(action="DESELECT")
    for part in [body, seat, bar, *wheels]:
        part.select_set(True)
    bpy.context.view_layer.objects.active = body
    bpy.ops.object.join()
    bike = bpy.context.active_object
    bike.name = "MotorcyclePlaceholder"
    bike.data.name = "MotorcyclePlaceholderData"
    return bike


def build_test_action(rig):
    scene = bpy.context.scene
    scene.render.fps = 24
    scene.frame_start = 1
    scene.frame_end = 48

    rig.animation_data_create()
    action = bpy.data.actions.new(CLIP_NAME)
    action.use_fake_user = True
    rig.animation_data.action = action

    keys = {
        "spine": {
            "rotation_euler": [(1, (0.0, 0.0, 0.0)), (12, (0.06, 0.0, 0.05)), (24, (0.0, 0.0, 0.0)), (36, (-0.06, 0.0, -0.05)), (48, (0.0, 0.0, 0.0))]
        },
        "chest": {
            "rotation_euler": [(1, (0.0, 0.0, 0.0)), (24, (0.0, 0.0, 0.12)), (48, (0.0, 0.0, 0.0))]
        },
        "head": {
            "rotation_euler": [(1, (0.0, 0.0, 0.0)), (12, (0.0, 0.0, -0.18)), (24, (0.0, 0.0, 0.0)), (36, (0.0, 0.0, 0.18)), (48, (0.0, 0.0, 0.0))]
        },
        "upper_arm.L": {
            "rotation_euler": [(1, (0.0, 0.0, 0.0)), (12, (0.0, 0.0, -0.9)), (24, (0.0, 0.0, -0.2)), (36, (0.0, 0.0, -0.9)), (48, (0.0, 0.0, 0.0))]
        },
        "forearm.L": {
            "rotation_euler": [(1, (0.0, 0.0, 0.0)), (12, (0.0, 0.0, 0.7)), (24, (0.0, 0.0, 0.2)), (36, (0.0, 0.0, 0.7)), (48, (0.0, 0.0, 0.0))]
        },
        "thigh.L": {
            "rotation_euler": [(1, (0.0, 0.0, 0.0)), (24, (0.12, 0.0, 0.0)), (48, (0.0, 0.0, 0.0))]
        },
        "thigh.R": {
            "rotation_euler": [(1, (0.0, 0.0, 0.0)), (24, (-0.12, 0.0, 0.0)), (48, (0.0, 0.0, 0.0))]
        },
    }
    for bone_name, channels in keys.items():
        pose_bone = rig.pose.bones[bone_name]
        pose_bone.rotation_mode = "XYZ"
        for channel, frames in channels.items():
            for frame, value in frames:
                setattr(pose_bone, channel, value)
                pose_bone.keyframe_insert(data_path=channel, frame=frame)

    scene.frame_set(24)
    return action


def add_camera_and_lights():
    bpy.ops.object.empty_add(type="PLAIN_AXES", location=(0.5, 0.0, 0.9))
    target = bpy.context.active_object
    target.name = "CameraTarget"

    bpy.ops.object.camera_add(location=(0.5, -8.0, 1.0))
    camera = bpy.context.active_object
    camera.name = "SpriteCamera"
    camera.data.type = "ORTHO"
    camera.data.ortho_scale = 2.6
    constraint = camera.constraints.new(type="TRACK_TO")
    constraint.target = target
    constraint.track_axis = "TRACK_NEGATIVE_Z"
    constraint.up_axis = "UP_Y"
    bpy.context.scene.camera = camera

    lights = [
        ("KeyLight", "AREA", (3.0, -4.0, 5.0), 1200.0, 3.0),
        ("FillLight", "AREA", (-3.0, -2.0, 3.0), 500.0, 3.0),
        ("RimLight", "AREA", (0.0, 4.0, 4.0), 900.0, 2.5),
    ]
    for name, light_type, location, energy, size in lights:
        bpy.ops.object.light_add(type=light_type, location=location)
        light = bpy.context.active_object
        light.name = name
        light.data.energy = energy
        light.data.size = size
        light.rotation_euler = (Vector((0.5, 0.0, 0.9)) - light.location).to_track_quat(
            "-Z", "Y"
        ).to_euler()

    world = bpy.context.scene.world
    if world is None:
        world = bpy.data.worlds.new("StudioWorld")
        bpy.context.scene.world = world
    if world.node_tree is None:
        world.use_nodes = True
    background = world.node_tree.nodes.get("Background")
    if background is not None:
        background.inputs["Color"].default_value = (0.05, 0.05, 0.05, 1.0)
        background.inputs["Strength"].default_value = 0.6
    return camera, target


def configure_render(scene):
    scene.render.engine = "CYCLES"
    scene.cycles.device = "CPU"
    scene.cycles.samples = 24
    scene.cycles.use_denoising = False
    scene.render.resolution_x = 512
    scene.render.resolution_y = 512
    scene.render.resolution_percentage = 100
    scene.render.film_transparent = True
    scene.render.image_settings.file_format = "PNG"
    scene.render.image_settings.color_mode = "RGBA"


def main():
    out_blend = parse_args()
    out_blend.parent.mkdir(parents=True, exist_ok=True)
    bpy.ops.wm.read_factory_settings(use_empty=True)
    scene = bpy.context.scene

    character_material = make_material("PlaceholderCharacterMaterial", (0.35, 0.45, 0.75, 1.0))
    bike_material = make_material("PlaceholderBikeMaterial", (0.75, 0.2, 0.15, 1.0))

    rig = build_armature()
    mesh = build_character(character_material)
    mesh.parent = rig
    modifier = mesh.modifiers.new("Armature", "ARMATURE")
    modifier.object = rig
    bike = build_motorcycle(bike_material)
    action = build_test_action(rig)
    camera, target = add_camera_and_lights()
    configure_render(scene)
    scene.frame_set(24)

    bpy.ops.wm.save_as_mainfile(filepath=str(out_blend))

    payload = {
        "script": "build_character_test_scene.py",
        "status": "ok",
        "blenderVersion": bpy.app.version_string,
        "blend": str(out_blend),
        "fileSize": out_blend.stat().st_size if out_blend.is_file() else 0,
        "armature": rig.name,
        "bones": len(rig.data.bones),
        "characterMesh": mesh.name,
        "motorcycle": bike.name,
        "action": action.name,
        "frameRange": [float(value) for value in action.frame_range],
        "camera": camera.name,
        "cameraType": camera.data.type,
        "orthoScale": camera.data.ortho_scale,
        "resolution": [scene.render.resolution_x, scene.render.resolution_y],
        "fps": scene.render.fps,
        "frameCurrent": scene.frame_current,
    }
    print(BEGIN)
    print(json.dumps(payload, indent=2))
    print(END)
    raise SystemExit(0)


if __name__ == "__main__":
    main()
