"""Render front, side, and three-quarter transparent sprite views of the test scene.

Fixed setup for all views: 512x512, orthographic scale 2.6, same target, same
distance, same frame and engine. Only the camera azimuth changes.

Run:
  controller.py run --blend scenes/character_pipeline_test.blend \
      blender/scripts/render_sprite_views.py -- --out-dir exports/phase1_5
"""

import json
import math
import sys
from pathlib import Path

import bpy
from mathutils import Vector

BEGIN = "RASHVOLT_JSON_BEGIN"
END = "RASHVOLT_JSON_END"
WIDTH = 512
HEIGHT = 512
SAMPLES = 24
FRAME = 24
ORTHO_SCALE = 2.6
DISTANCE = 8.0
TARGET = Vector((0.5, 0.0, 0.9))
VIEWS = {
    "front": (0.5, -8.0, 1.0),
    "side": (8.5, 0.0, 1.0),
    "three_quarter": (0.5 + DISTANCE * math.cos(math.radians(45.0)), -DISTANCE * math.sin(math.radians(45.0)), 1.0),
}


def parse_out_dir():
    args = sys.argv[sys.argv.index("--") + 1 :] if "--" in sys.argv else []
    if "--out-dir" not in args:
        raise SystemExit("missing --out-dir <directory>")
    return Path(args[args.index("--out-dir") + 1]).expanduser()


def inspect_png(path):
    image = bpy.data.images.load(str(path), check_existing=False)
    width, height = image.size
    pixels = image.pixels
    corner_alpha = float(pixels[3])
    center_index = ((height // 2) * width + width // 2) * 4
    center_alpha = float(pixels[center_index + 3])
    max_alpha = float(max(pixels[3::4]))
    channels = image.channels
    bpy.data.images.remove(image)
    return {
        "width": int(width),
        "height": int(height),
        "channels": channels,
        "cornerAlpha": round(corner_alpha, 4),
        "centerAlpha": round(center_alpha, 4),
        "maxAlpha": round(max_alpha, 4),
    }


def main():
    out_dir = parse_out_dir()
    out_dir.mkdir(parents=True, exist_ok=True)
    scene = bpy.context.scene
    camera = scene.camera
    if camera is None or camera.name != "SpriteCamera":
        raise SystemExit("scene has no SpriteCamera")
    if camera.data.type != "ORTHO":
        raise SystemExit("SpriteCamera must be orthographic")
    if not any(constraint.type == "TRACK_TO" for constraint in camera.constraints):
        raise SystemExit("SpriteCamera is missing its Track To constraint")

    scene.render.engine = "CYCLES"
    scene.cycles.device = "CPU"
    scene.cycles.samples = SAMPLES
    scene.cycles.use_denoising = False
    scene.render.resolution_x = WIDTH
    scene.render.resolution_y = HEIGHT
    scene.render.resolution_percentage = 100
    scene.render.film_transparent = True
    scene.render.image_settings.file_format = "PNG"
    scene.render.image_settings.color_mode = "RGBA"
    camera.data.ortho_scale = ORTHO_SCALE
    scene.frame_set(FRAME)

    views = []
    problems = []
    for name, location in VIEWS.items():
        camera.location = location
        bpy.context.view_layer.update()
        out_path = out_dir / f"character_{name}.png"
        scene.render.filepath = str(out_path)
        bpy.ops.render.render(write_still=True)
        if not out_path.is_file() or out_path.stat().st_size == 0:
            problems.append(f"{name}: render missing")
            continue
        info = inspect_png(out_path)
        info.update(
            {
                "view": name,
                "path": str(out_path),
                "fileSize": out_path.stat().st_size,
                "cameraLocation": [round(value, 3) for value in location],
            }
        )
        if info["width"] != WIDTH or info["height"] != HEIGHT:
            problems.append(f"{name}: expected {WIDTH}x{HEIGHT}, got {info['width']}x{info['height']}")
        if info["channels"] != 4:
            problems.append(f"{name}: expected RGBA, got {info['channels']} channels")
        if info["cornerAlpha"] != 0.0:
            problems.append(f"{name}: background corner is not transparent")
        if info["maxAlpha"] <= 0.5:
            problems.append(f"{name}: no visible opaque pixels in render")
        views.append(info)

    # Leave the saved-in-memory camera on a neutral view for inspection.
    camera.location = VIEWS["three_quarter"]
    bpy.context.view_layer.update()

    payload = {
        "script": "render_sprite_views.py",
        "status": "failed" if problems else "ok",
        "blenderVersion": bpy.app.version_string,
        "renderEngine": scene.render.engine,
        "resolution": [WIDTH, HEIGHT],
        "frame": FRAME,
        "orthoScale": ORTHO_SCALE,
        "cameraName": camera.name,
        "views": views,
        "problems": problems,
    }
    print(BEGIN)
    print(json.dumps(payload, indent=2))
    print(END)
    raise SystemExit(1 if problems else 0)


if __name__ == "__main__":
    main()
