"""Minimal Blender background test: cube, camera, light, transparent PNG.

Run through the studio controller:
  controller.py run blender/scripts/basic_render_test.py -- --out exports/phase1_5/basic_cube.png
"""

import json
import sys
from pathlib import Path

import bpy
from mathutils import Vector

BEGIN = "RASHVOLT_JSON_BEGIN"
END = "RASHVOLT_JSON_END"
WIDTH = 320
HEIGHT = 240


def parse_out_path():
    args = sys.argv[sys.argv.index("--") + 1 :] if "--" in sys.argv else []
    if "--out" not in args:
        raise SystemExit("missing --out <png path>")
    return Path(args[args.index("--out") + 1]).expanduser()


def main():
    out_path = parse_out_path()
    out_path.parent.mkdir(parents=True, exist_ok=True)

    bpy.ops.wm.read_factory_settings(use_empty=True)
    scene = bpy.context.scene

    bpy.ops.mesh.primitive_cube_add(size=2.0, location=(0.0, 0.0, 1.0))
    cube = bpy.context.active_object
    cube.name = "TestCube"
    material = bpy.data.materials.new("TestCubeMaterial")
    if material.node_tree is None:
        material.use_nodes = True
    material.node_tree.nodes["Principled BSDF"].inputs["Base Color"].default_value = (
        0.2,
        0.55,
        0.9,
        1.0,
    )
    cube.data.materials.append(material)

    bpy.ops.object.camera_add(location=(4.0, -6.0, 4.0))
    camera = bpy.context.active_object
    camera.name = "TestCamera"
    target = Vector((0.0, 0.0, 1.0))
    camera.rotation_euler = (target - camera.location).to_track_quat("-Z", "Y").to_euler()
    camera.data.lens = 50
    scene.camera = camera

    bpy.ops.object.light_add(type="AREA", location=(3.0, -3.0, 6.0))
    key_light = bpy.context.active_object
    key_light.name = "TestKeyLight"
    key_light.data.energy = 900
    key_light.data.size = 4.0

    scene.render.engine = "CYCLES"
    scene.cycles.device = "CPU"
    scene.cycles.samples = 16
    scene.cycles.use_denoising = False
    scene.render.resolution_x = WIDTH
    scene.render.resolution_y = HEIGHT
    scene.render.resolution_percentage = 100
    scene.render.film_transparent = True
    scene.render.image_settings.file_format = "PNG"
    scene.render.image_settings.color_mode = "RGBA"
    scene.render.filepath = str(out_path)

    bpy.ops.render.render(write_still=True)

    if not out_path.is_file() or out_path.stat().st_size == 0:
        raise SystemExit(f"render did not produce {out_path}")
    image = bpy.data.images.load(str(out_path), check_existing=False)
    width, height = image.size
    pixels = image.pixels
    corner_alpha = float(pixels[3])
    center_index = ((height // 2) * width + width // 2) * 4
    center_alpha = float(pixels[center_index + 3])
    payload = {
        "script": "basic_render_test.py",
        "status": "ok",
        "blenderVersion": bpy.app.version_string,
        "renderEngine": scene.render.engine,
        "output": str(out_path),
        "fileSize": out_path.stat().st_size,
        "width": int(width),
        "height": int(height),
        "cornerAlpha": round(corner_alpha, 4),
        "centerAlpha": round(center_alpha, 4),
        "camera": camera.name,
        "cube": cube.name,
        "light": key_light.name,
    }
    if width != WIDTH or height != HEIGHT:
        payload["status"] = "failed"
        payload["error"] = f"expected {WIDTH}x{HEIGHT}, got {width}x{height}"
    elif corner_alpha != 0.0:
        payload["status"] = "failed"
        payload["error"] = "background corner is not transparent"
    elif center_alpha <= 0.0:
        payload["status"] = "failed"
        payload["error"] = "center pixel alpha is zero; cube did not render"

    print(BEGIN)
    print(json.dumps(payload, indent=2))
    print(END)
    raise SystemExit(0 if payload["status"] == "ok" else 1)


if __name__ == "__main__":
    main()
