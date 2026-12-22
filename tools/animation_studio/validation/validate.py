"""Host-side validation for RASHVOLT animation studio assets.

Runs with the system Python and never imports bpy. Checks that need a real
Blender session live in ``validation/blender_inspect.py``. ``CHECK_MATRIX``
records what is implemented, implemented-but-unexecuted (no Blender here),
and not implemented at all.
"""

from __future__ import annotations

import argparse
import gzip
import json
import struct
import sys
from pathlib import Path

STUDIO_ROOT = Path(__file__).resolve().parents[1]
REPO_ROOT = STUDIO_ROOT.parents[1]
DRAWABLE_DIR = REPO_ROOT / "app" / "src" / "main" / "res" / "drawable"

# Existing game sheets use 13 different pixel layouts, so a sheet is only
# dimension-checked when the caller supplies the export spec (frame size).
CHECK_MATRIX = {
    "export_file": {"where": "host", "status": "implemented"},
    "sprite_sheet_dimensions": {"where": "host", "status": "implemented"},
    "blend_header": {"where": "host", "status": "implemented"},
    "scene_availability": {"where": "blender", "status": "implemented_unexecuted"},
    "character_mesh_integrity": {"where": "blender", "status": "implemented_unexecuted"},
    "armature_availability": {"where": "blender", "status": "implemented_unexecuted"},
    "animation_action_existence": {"where": "blender", "status": "implemented_unexecuted"},
    "keyframe_validation": {"where": "blender", "status": "implemented_unexecuted"},
    "frame_range_validation": {"where": "blender", "status": "implemented_unexecuted"},
    "motion_playback": {"where": "render + visual_qa", "status": "not_implemented"},
}


def _result(check: str, path: Path, status: str, problems=None, **extra) -> dict:
    payload = {"check": check, "path": str(path), "status": status}
    if problems:
        payload["problems"] = problems
    payload.update(extra)
    return payload


def png_dimensions(path) -> tuple[int, int]:
    with open(path, "rb") as handle:
        head = handle.read(24)
    if len(head) < 24 or head[:8] != b"\x89PNG\r\n\x1a\n" or head[12:16] != b"IHDR":
        raise ValueError("not a valid PNG header")
    return struct.unpack(">II", head[16:24])


def check_sprite_sheet(
    path,
    frame_width: int | None = None,
    frame_height: int | None = None,
    expected_frames: int | None = None,
) -> dict:
    """Report PNG size; with a frame spec, also enforce cell alignment/count."""
    path = Path(path)
    if not path.is_file():
        return _result("sprite_sheet", path, "failed", ["file does not exist"])
    if (frame_width is None) != (frame_height is None):
        return _result("sprite_sheet", path, "failed", ["frame width and height are both required"])
    if frame_width is not None and (frame_width <= 0 or frame_height <= 0):
        return _result("sprite_sheet", path, "failed", ["frame size must be positive"])
    try:
        width, height = png_dimensions(path)
    except (OSError, ValueError) as exc:
        return _result("sprite_sheet", path, "failed", [str(exc)])

    if frame_width is None:
        return _result("sprite_sheet", path, "ok", width=width, height=height)

    problems = []
    if width % frame_width:
        problems.append(f"width {width} is not a multiple of frame width {frame_width}")
    if height % frame_height:
        problems.append(f"height {height} is not a multiple of frame height {frame_height}")
    columns = width // frame_width
    rows = height // frame_height
    frame_count = columns * rows
    if expected_frames is not None and frame_count != expected_frames:
        problems.append(f"frame count {frame_count} does not match expected {expected_frames}")
    return _result(
        "sprite_sheet",
        path,
        "failed" if problems else "ok",
        problems,
        width=width,
        height=height,
        frameWidth=frame_width,
        frameHeight=frame_height,
        columns=columns,
        rows=rows,
        frameCount=frame_count,
    )


def dimension_census(results: list[dict]) -> dict:
    census = {}
    for item in results:
        key = f"{item.get('width')}x{item.get('height')}"
        census[key] = census.get(key, 0) + 1
    return dict(sorted(census.items()))


def check_glb(path) -> dict:
    path = Path(path)
    if not path.is_file():
        return _result("export_file", path, "failed", ["file does not exist"])
    data = path.read_bytes()
    if len(data) < 20:
        return _result("export_file", path, "failed", ["file too small to be GLB"])
    magic, version, declared_length = struct.unpack_from("<4sII", data, 0)
    problems = []
    if magic != b"glTF":
        problems.append("bad GLB magic")
    if version != 2:
        problems.append(f"unsupported GLB version {version}")
    if declared_length != len(data):
        problems.append(f"declared length {declared_length} != file size {len(data)}")

    chunk_length, chunk_type = struct.unpack_from("<I4s", data, 12)
    if chunk_type != b"JSON":
        problems.append("first chunk is not JSON")
    json_end = 20 + chunk_length
    if json_end > len(data):
        return _result("export_file", path, "failed", problems + ["JSON chunk truncated"])

    doc = {}
    if chunk_type == b"JSON":
        try:
            doc = json.loads(data[20:json_end].decode("utf-8").rstrip("\x00 "))
        except (UnicodeDecodeError, ValueError) as exc:
            problems.append(f"invalid JSON chunk: {exc}")

    counts = {
        key: len(doc.get(key, []))
        for key in ("nodes", "meshes", "skins", "animations", "materials")
    }
    return _result(
        "export_file",
        path,
        "failed" if problems else "ok",
        problems,
        format="glb",
        glbVersion=version,
        fileSize=len(data),
        **counts,
    )


def check_gltf(path) -> dict:
    path = Path(path)
    if not path.is_file():
        return _result("export_file", path, "failed", ["file does not exist"])
    try:
        doc = json.loads(path.read_text(encoding="utf-8"))
        if not isinstance(doc, dict) or "asset" not in doc:
            raise ValueError("missing asset block")
    except (OSError, ValueError) as exc:
        return _result("export_file", path, "failed", [str(exc)])
    counts = {
        key: len(doc.get(key, []))
        for key in ("nodes", "meshes", "skins", "animations", "materials")
    }
    return _result("export_file", path, "ok", format="gltf", **counts)


def check_fbx(path) -> dict:
    path = Path(path)
    if not path.is_file():
        return _result("export_file", path, "failed", ["file does not exist"])
    with open(path, "rb") as handle:
        head = handle.read(64)
    if head.startswith(b"Kaydara FBX Binary"):
        return _result("export_file", path, "ok", format="fbx-binary")
    if head.startswith(b"; FBX"):
        return _result("export_file", path, "ok", format="fbx-ascii")
    return _result("export_file", path, "failed", ["unrecognized FBX header"])


def check_blend(path) -> dict:
    path = Path(path)
    if not path.is_file():
        return _result("blend_header", path, "failed", ["file does not exist"])
    with open(path, "rb") as handle:
        head = handle.read(12)
    compressed = None
    if head[:2] == b"\x1f\x8b":
        compressed = "gzip"
        try:
            with gzip.open(path, "rb") as handle:
                head = handle.read(12)
        except OSError as exc:
            return _result("blend_header", path, "failed", [f"invalid gzip stream: {exc}"])
    elif head[:4] == b"\x28\xb5\x2f\xfd":
        # Blender 5.x saves zstd by default. Python 3.13 has no stdlib zstd
        # decoder, so the container is recognized and the scene is verified by
        # blender_inspect.py instead of the inner header.
        return _result(
            "blend_header",
            path,
            "ok",
            compressed="zstd",
            headerVerified=False,
            note="zstd container; run blender_inspect.py to verify scene contents",
        )
    if len(head) < 12 or head[:7] != b"BLENDER":
        return _result("blend_header", path, "failed", ["missing BLENDER magic"])
    pointer = "-" if head[7:8] == b"-" else "_" if head[7:8] == b"_" else None
    endian = "little" if head[8:9] == b"v" else "big" if head[8:9] == b"V" else None
    problems = []
    if pointer is None:
        problems.append("invalid pointer-size marker")
    if endian is None:
        problems.append("invalid endianness marker")
    version = head[9:12].decode("ascii", errors="replace")
    if not version.isdigit():
        problems.append("invalid version digits")
        version = None
    return _result(
        "blend_header",
        path,
        "failed" if problems else "ok",
        problems,
        compressed=compressed,
        headerVerified=True,
        blenderVersion=version,
        pointerBits=64 if pointer == "-" else 32 if pointer == "_" else None,
        endianness=endian,
    )


def validate_export(
    path,
    frame_width: int | None = None,
    frame_height: int | None = None,
    expected_frames: int | None = None,
) -> dict:
    path = Path(path)
    suffix = path.suffix.lower()
    if suffix == ".glb":
        return check_glb(path)
    if suffix == ".gltf":
        return check_gltf(path)
    if suffix == ".fbx":
        return check_fbx(path)
    if suffix == ".blend":
        return check_blend(path)
    if suffix == ".png":
        return check_sprite_sheet(path, frame_width, frame_height, expected_frames)
    return _result("export_file", path, "failed", [f"unsupported extension '{suffix}'"])


def scan_sprite_sheets(
    directory=DRAWABLE_DIR,
    frame_width: int | None = None,
    frame_height: int | None = None,
    expected_frames: int | None = None,
) -> list[dict]:
    directory = Path(directory)
    if not directory.is_dir():
        return [_result("sprite_sheet", directory, "failed", ["directory does not exist"])]
    return [
        check_sprite_sheet(sheet, frame_width, frame_height, expected_frames)
        for sheet in sorted(directory.glob("img_sheet_*.png"))
    ]


def _print_json(payload) -> None:
    print(json.dumps(payload, indent=2, ensure_ascii=False))


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="RASHVOLT host-side asset validation")
    subparsers = parser.add_subparsers(dest="command", required=True)
    subparsers.add_parser("manifest", help="list every check and its implementation status")

    export_parser = subparsers.add_parser("export", help="validate one exported asset or sheet")
    export_parser.add_argument("path")
    export_parser.add_argument("--frame-width", type=int, default=None)
    export_parser.add_argument("--frame-height", type=int, default=None)
    export_parser.add_argument("--frames", type=int, default=None, dest="expected_frames")

    sprites_parser = subparsers.add_parser("sprites", help="validate all img_sheet_*.png assets")
    sprites_parser.add_argument("directory", nargs="?", default=str(DRAWABLE_DIR))
    sprites_parser.add_argument("--frame-width", type=int, default=None)
    sprites_parser.add_argument("--frame-height", type=int, default=None)
    sprites_parser.add_argument("--frames", type=int, default=None, dest="expected_frames")

    args = parser.parse_args(argv)

    if args.command == "manifest":
        _print_json(CHECK_MATRIX)
        return 0

    if args.command == "export":
        result = validate_export(
            args.path, args.frame_width, args.frame_height, args.expected_frames
        )
        _print_json(result)
        return 0 if result["status"] == "ok" else 1

    results = scan_sprite_sheets(
        args.directory, args.frame_width, args.frame_height, args.expected_frames
    )
    failures = [item for item in results if item["status"] != "ok"]
    _print_json(
        {
            "directory": args.directory,
            "sheets": len(results),
            "failures": len(failures),
            "failed": failures,
            "census": dimension_census(results),
        }
    )
    return 1 if failures else 0


if __name__ == "__main__":
    raise SystemExit(main())
