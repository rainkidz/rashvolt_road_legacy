import gzip
import io
import json
import os
import struct
import sys
import tempfile
import unittest
from pathlib import Path
from unittest import mock

STUDIO_ROOT = Path(__file__).resolve().parents[1]
REPO_ROOT = STUDIO_ROOT.parents[1]
sys.path.insert(0, str(STUDIO_ROOT))

from blender import controller  # noqa: E402
from pipeline import task_queue  # noqa: E402
from validation import validate  # noqa: E402

SHEET = REPO_ROOT / "app" / "src" / "main" / "res" / "drawable" / "img_sheet_deer_cross.png"


def _glb_bytes(document: dict) -> bytes:
    chunk = json.dumps(document).encode("utf-8")
    chunk += b" " * ((4 - len(chunk) % 4) % 4)
    body = struct.pack("<I4s", len(chunk), b"JSON") + chunk
    return struct.pack("<4sII", b"glTF", 2, 12 + len(body)) + body


class ValidationTest(unittest.TestCase):
    def test_real_sprite_sheet_with_explicit_224_spec(self):
        result = validate.check_sprite_sheet(SHEET, 224, 224, expected_frames=8)
        self.assertEqual(result["status"], "ok", result)
        self.assertEqual(result["width"], 1792)
        self.assertEqual(result["height"], 224)
        self.assertEqual(result["frameCount"], 8)

        mismatch = validate.check_sprite_sheet(SHEET, 224, 224, expected_frames=6)
        self.assertEqual(mismatch["status"], "failed")
        self.assertIn("frame count", mismatch["problems"][0])

    def test_sheet_without_spec_reports_dimensions_only(self):
        result = validate.check_sprite_sheet(SHEET)
        self.assertEqual(result["status"], "ok", result)
        self.assertNotIn("frameCount", result)

    def test_missing_and_unaligned_sheets_fail(self):
        with tempfile.TemporaryDirectory() as tmp:
            missing = validate.check_sprite_sheet(Path(tmp) / "missing.png")
            self.assertEqual(missing["status"], "failed")

            png = Path(tmp) / "odd.png"
            png.write_bytes(b"\x89PNG\r\n\x1a\n" + struct.pack(">I", 13) + b"IHDR" + struct.pack(">II", 300, 224))
            result = validate.check_sprite_sheet(png, 224, 224)
            self.assertEqual(result["status"], "failed")
            self.assertIn("multiple", result["problems"][0])

    def test_glb_header_and_animation_count(self):
        with tempfile.TemporaryDirectory() as tmp:
            glb = Path(tmp) / "clip.glb"
            glb.write_bytes(_glb_bytes({"asset": {"version": "2.0"}, "animations": [{"name": "idle"}]}))
            result = validate.check_glb(glb)
            self.assertEqual(result["status"], "ok", result)
            self.assertEqual(result["animations"], 1)

            glb.write_bytes(_glb_bytes({"asset": {"version": "2.0"}})[:-4])
            self.assertEqual(validate.check_glb(glb)["status"], "failed")

    def test_fbx_blend_and_gltf_headers(self):
        with tempfile.TemporaryDirectory() as tmp:
            fbx = Path(tmp) / "clip.fbx"
            fbx.write_bytes(b"; FBX 7.4.0 project file\n")
            self.assertEqual(validate.check_fbx(fbx)["status"], "ok")

            blend = Path(tmp) / "scene.blend"
            blend.write_bytes(b"BLENDER-v404")
            result = validate.check_blend(blend)
            self.assertEqual(result["status"], "ok", result)
            self.assertEqual(result["blenderVersion"], "404")

            blend.write_bytes(b"NOTBLEND")
            self.assertEqual(validate.check_blend(blend)["status"], "failed")

            gz_blend = Path(tmp) / "compressed_gzip.blend"
            gz_blend.write_bytes(gzip.compress(b"BLENDER-v404"))
            gz_result = validate.check_blend(gz_blend)
            self.assertEqual(gz_result["status"], "ok", gz_result)
            self.assertEqual(gz_result["compressed"], "gzip")
            self.assertEqual(gz_result["blenderVersion"], "404")

            zstd_blend = Path(tmp) / "compressed_zstd.blend"
            zstd_blend.write_bytes(b"\x28\xb5\x2f\xfd" + b"\x00" * 8)
            zstd_result = validate.check_blend(zstd_blend)
            self.assertEqual(zstd_result["status"], "ok", zstd_result)
            self.assertEqual(zstd_result["compressed"], "zstd")
            self.assertFalse(zstd_result["headerVerified"])

            gltf = Path(tmp) / "clip.gltf"
            gltf.write_text(json.dumps({"asset": {"version": "2.0"}, "nodes": [{}, {}]}), encoding="utf-8")
            result = validate.validate_export(gltf)
            self.assertEqual(result["status"], "ok", result)
            self.assertEqual(result["nodes"], 2)

    def test_unsupported_extension_fails(self):
        with tempfile.TemporaryDirectory() as tmp:
            file_path = Path(tmp) / "clip.obj"
            file_path.write_text("o cube", encoding="utf-8")
            self.assertEqual(validate.validate_export(file_path)["status"], "failed")

    def test_manifest_marks_placeholders_honestly(self):
        self.assertEqual(validate.CHECK_MATRIX["motion_playback"]["status"], "not_implemented")
        self.assertEqual(validate.CHECK_MATRIX["export_file"]["status"], "implemented")
        blender_only = [name for name, entry in validate.CHECK_MATRIX.items() if entry["where"] == "blender"]
        self.assertIn("keyframe_validation", blender_only)
        self.assertIn("frame_range_validation", blender_only)

    def test_existing_game_sheets_are_readable_pngs(self):
        results = validate.scan_sprite_sheets()
        self.assertGreater(len(results), 100)
        failed = [item for item in results if item["status"] != "ok"]
        self.assertEqual(failed, [])
        census = validate.dimension_census(results)
        self.assertEqual(sum(census.values()), len(results))
        self.assertGreater(len(census), 1)


class TaskQueueTest(unittest.TestCase):
    def test_sequential_claim_and_dependencies(self):
        with tempfile.TemporaryDirectory() as tmp:
            queue = task_queue.TaskQueue(Path(tmp) / "tasks.json")
            first = queue.add("Analyze rig", "analysis", "technical_architect")
            second = queue.add("Block idle", "blender", "blender_developer", depends_on=[first["id"]])

            claimed = queue.claim()
            self.assertEqual(claimed["id"], first["id"])
            with self.assertRaises(task_queue.QueueError):
                queue.claim()
            queue.complete(first["id"], {"report": "analysis.md"})
            self.assertEqual(queue.claim()["id"], second["id"])
            queue.fail(second["id"], "blender_missing")
            self.assertIsNone(queue.claim())

    def test_only_blender_developer_owns_blender_tasks(self):
        with tempfile.TemporaryDirectory() as tmp:
            queue = task_queue.TaskQueue(Path(tmp) / "tasks.json")
            with self.assertRaises(task_queue.QueueError):
                queue.add("Edit scene", "blender", "animation_specialist")
            with self.assertRaises(task_queue.QueueError):
                queue.add("Bad kind", "render", "director")
            with self.assertRaises(task_queue.QueueError):
                queue.add("Orphan", "qa", "visual_qa", depends_on=["task-missing"])

    def test_dependency_blocks_claim_until_done(self):
        with tempfile.TemporaryDirectory() as tmp:
            queue = task_queue.TaskQueue(Path(tmp) / "tasks.json")
            first = queue.add("Audit", "audit", "technical_architect")
            queue.add("QA", "qa", "visual_qa", depends_on=[first["id"]])
            claimed = queue.claim()
            self.assertEqual(claimed["id"], first["id"])
            queue.complete(first["id"])
            self.assertEqual(queue.claim()["owner"], "visual_qa")

    def test_complete_requires_running_task(self):
        with tempfile.TemporaryDirectory() as tmp:
            queue = task_queue.TaskQueue(Path(tmp) / "tasks.json")
            task = queue.add("Audit", "audit", "director")
            with self.assertRaises(task_queue.QueueError):
                queue.complete(task["id"])
            with self.assertRaises(task_queue.QueueError):
                queue.complete("task-nope")


class ControllerTest(unittest.TestCase):
    def test_version_parsing_and_comparison(self):
        self.assertEqual(controller.parse_version("Blender 4.2.3 LTS"), (4, 2, 3))
        self.assertEqual(controller.parse_version("Blender 4.1"), (4, 1, 0))
        self.assertIsNone(controller.parse_version("no version here"))
        self.assertTrue(controller.version_at_least((4, 0, 0), (4, 0, 0)))
        self.assertFalse(controller.version_at_least((3, 6, 0), (4, 0, 0)))
        self.assertEqual(controller.version_status(None, (4, 0, 0)), "version_unverified")
        self.assertEqual(controller.version_status((3, 6, 0), (4, 0, 0)), "version_too_old")
        self.assertEqual(controller.version_status((4, 2, 0), (4, 0, 0)), "ok")

    def test_missing_blender_and_missing_script_are_reported(self):
        with tempfile.TemporaryDirectory() as tmp:
            env = {key: value for key, value in os.environ.items() if key != "RASHVOLT_BLENDER"}
            with mock.patch.dict(os.environ, env, clear=True):
                found = controller.find_blender(
                    explicit=Path(tmp) / "nope.exe",
                    search_path=False,
                    platform_search=False,
                    config={},
                )
                self.assertIsNone(found)
            result = controller.run_script(
                Path(tmp) / "missing.py",
                search_path=False,
                platform_search=False,
            )
            self.assertEqual(result["status"], "script_missing")

    def test_cli_run_accepts_blend_after_script_and_double_dash_args(self):
        with mock.patch.object(
            controller, "run_script", return_value={"status": "success"}
        ) as run_script, mock.patch("sys.stdout", new_callable=io.StringIO):
            code = controller.main(
                ["run", "scene.py", "--blend", "scene.blend", "--", "--require-mesh"]
            )
        self.assertEqual(code, 0)
        args, kwargs = run_script.call_args
        self.assertEqual(args[0], "scene.py")
        self.assertEqual(args[1], ["--require-mesh"])
        self.assertEqual(kwargs["blend"], "scene.blend")

    def test_run_command_captures_output_and_writes_logs(self):
        with tempfile.TemporaryDirectory() as tmp:
            ok = controller.run_command(
                [sys.executable, "-c", "print('studio-ok')"],
                kind="test",
                timeout=30,
                log_dir=tmp,
            )
            self.assertEqual(ok["status"], "success", ok)
            self.assertIn("studio-ok", ok["stdout"])
            record = json.loads(Path(ok["logPath"]).read_text(encoding="utf-8"))
            self.assertEqual(record["exitCode"], 0)
            self.assertTrue(Path(record["stdoutPath"]).is_file())

            bad = controller.run_command(
                [sys.executable, "-c", "import sys; sys.exit(3)"],
                kind="test",
                timeout=30,
                log_dir=tmp,
            )
            self.assertEqual(bad["status"], "failed")
            self.assertEqual(bad["exitCode"], 3)

            slow = controller.run_command(
                [sys.executable, "-c", "import time; time.sleep(5)"],
                kind="test",
                timeout=0.5,
                log_dir=tmp,
            )
            self.assertEqual(slow["status"], "timeout")
            self.assertIsNone(slow["exitCode"])

    def test_studio_config_is_valid_json(self):
        config = json.loads((STUDIO_ROOT / "config" / "studio.json").read_text(encoding="utf-8"))
        self.assertIn("minimumVersion", config["blender"])
        self.assertEqual(config["blender"]["path"], None)

    def test_roles_define_single_blender_writer(self):
        roles = json.loads((STUDIO_ROOT / "agents" / "roles.json").read_text(encoding="utf-8"))
        writers = [role["id"] for role in roles["roles"] if role["writesBlender"]]
        self.assertEqual(writers, ["blender_developer"])


if __name__ == "__main__":
    unittest.main()
