"""Headless Blender execution controller for the RASHVOLT animation studio.

Detects a local Blender binary, verifies its version, runs Python scripts in
background mode, and stores machine-readable logs under logs/. Stdlib only.
"""

from __future__ import annotations

import argparse
import json
import os
import re
import shutil
import subprocess
import sys
import time
import uuid
from datetime import datetime, timezone
from pathlib import Path

STUDIO_ROOT = Path(__file__).resolve().parents[1]
CONFIG_PATH = STUDIO_ROOT / "config" / "studio.json"
DEFAULT_MIN_VERSION = (4, 0, 0)
VERSION_RE = re.compile(r"Blender\s+(\d+)\.(\d+)(?:\.(\d+))?")


def utc_now() -> str:
    return datetime.now(timezone.utc).isoformat(timespec="seconds")


def load_config(path: Path | None = None) -> dict:
    config_path = Path(path) if path is not None else CONFIG_PATH
    try:
        return json.loads(config_path.read_text(encoding="utf-8"))
    except (OSError, ValueError):
        return {}


def config_value(config: dict, dotted_key: str, default=None):
    node = config
    for key in dotted_key.split("."):
        if not isinstance(node, dict) or key not in node:
            return default
        node = node[key]
    return node


def parse_version(text: str) -> tuple[int, int, int] | None:
    match = VERSION_RE.search(text or "")
    if not match:
        return None
    return (int(match.group(1)), int(match.group(2)), int(match.group(3) or 0))


def version_at_least(version: tuple[int, ...] | None, minimum: tuple[int, ...]) -> bool:
    if not version:
        return False
    padded = tuple(version) + (0,) * (3 - len(version))
    return padded >= tuple(minimum) + (0,) * (3 - len(minimum))


def version_status(version: tuple[int, ...] | None, minimum: tuple[int, ...]) -> str:
    if not version:
        return "version_unverified"
    return "ok" if version_at_least(version, minimum) else "version_too_old"


def _platform_paths():
    if os.name == "nt":
        roots = [
            os.environ.get("ProgramFiles"),
            os.environ.get("ProgramFiles(x86)"),
            r"D:\Program Files",
            os.environ.get("LOCALAPPDATA"),
        ]
        for root in roots:
            if not root:
                continue
            base = Path(root)
            parents = [base / "Blender Foundation", base / "Programs" / "Blender Foundation"]
            for parent in parents:
                if parent.is_dir():
                    yield from sorted(parent.glob("Blender*/blender.exe"), reverse=True)
    elif sys.platform == "darwin":
        yield Path("/Applications/Blender.app/Contents/MacOS/Blender")
    else:
        for candidate in (
            "/usr/bin/blender",
            "/usr/local/bin/blender",
            "/snap/bin/blender",
            "/var/lib/flatpak/exports/bin/org.blender.Blender",
        ):
            yield Path(candidate)


def blender_candidates(
    explicit: str | Path | None = None,
    *,
    search_path: bool = True,
    platform_search: bool = True,
    config: dict | None = None,
) -> list[Path]:
    config = load_config() if config is None else config
    ordered: list[Path] = []
    seen: set[str] = set()

    def push(value) -> None:
        if not value:
            return
        candidate = Path(os.path.expandvars(str(value))).expanduser()
        key = str(candidate).lower() if os.name == "nt" else str(candidate)
        if key not in seen:
            seen.add(key)
            ordered.append(candidate)

    push(explicit)
    push(os.environ.get("RASHVOLT_BLENDER"))
    push(config_value(config, "blender.path"))
    if search_path:
        push(shutil.which("blender"))
    if platform_search:
        for candidate in _platform_paths():
            push(candidate)
    return ordered


def find_blender(
    explicit: str | Path | None = None,
    *,
    search_path: bool = True,
    platform_search: bool = True,
    config: dict | None = None,
) -> Path | None:
    for candidate in blender_candidates(
        explicit,
        search_path=search_path,
        platform_search=platform_search,
        config=config,
    ):
        if candidate.is_file():
            return candidate
    return None


def default_log_dir(config: dict | None = None) -> Path:
    config = load_config() if config is None else config
    configured = config_value(config, "paths.logs")
    return STUDIO_ROOT / configured if configured else STUDIO_ROOT / "logs"


def minimum_version(config: dict | None = None) -> tuple[int, int, int]:
    config = load_config() if config is None else config
    text = config_value(config, "blender.minimumVersion", "4.0.0")
    return parse_version(str(text)) or DEFAULT_MIN_VERSION


def _as_text(value) -> str:
    if value is None:
        return ""
    if isinstance(value, bytes):
        return value.decode("utf-8", errors="replace")
    return str(value)


def run_command(
    command: list[str | Path],
    *,
    kind: str = "command",
    timeout: float = 900,
    log_dir: str | Path | None = None,
    metadata: dict | None = None,
) -> dict:
    """Run a command, capture output, and persist JSON/stdout/stderr logs."""
    log_path = Path(log_dir) if log_dir is not None else default_log_dir()
    log_path.mkdir(parents=True, exist_ok=True)
    command = [str(part) for part in command]
    started_at = utc_now()
    started_monotonic = time.monotonic()
    status = "success"
    exit_code: int | None = 0
    stdout = ""
    stderr = ""
    try:
        completed = subprocess.run(
            command,
            capture_output=True,
            text=True,
            encoding="utf-8",
            errors="replace",
            timeout=timeout,
        )
        stdout = completed.stdout or ""
        stderr = completed.stderr or ""
        exit_code = completed.returncode
        status = "success" if exit_code == 0 else "failed"
    except subprocess.TimeoutExpired as exc:
        status = "timeout"
        exit_code = None
        stdout = _as_text(exc.stdout)
        stderr = _as_text(exc.stderr)
    except OSError as exc:
        status = "launch_error"
        exit_code = None
        stderr = str(exc)

    duration = round(time.monotonic() - started_monotonic, 3)
    stamp = datetime.now(timezone.utc).strftime("%Y%m%dT%H%M%SZ")
    stem = f"{kind}-{stamp}-{uuid.uuid4().hex[:8]}"
    stdout_file = log_path / f"{stem}.stdout.log"
    stderr_file = log_path / f"{stem}.stderr.log"
    json_file = log_path / f"{stem}.json"
    stdout_file.write_text(stdout, encoding="utf-8")
    stderr_file.write_text(stderr, encoding="utf-8")

    record = {
        "kind": kind,
        "status": status,
        "command": command,
        "startedAt": started_at,
        "finishedAt": utc_now(),
        "durationSec": duration,
        "timeoutSec": timeout,
        "exitCode": exit_code,
        "stdoutBytes": len(stdout.encode("utf-8")),
        "stderrBytes": len(stderr.encode("utf-8")),
        "stdoutPath": str(stdout_file),
        "stderrPath": str(stderr_file),
        "logPath": str(json_file),
        "metadata": metadata or {},
    }
    json_file.write_text(json.dumps(record, indent=2), encoding="utf-8")
    result = dict(record)
    result["stdout"] = stdout
    result["stderr"] = stderr
    return result


def detect_blender(
    explicit: str | Path | None = None,
    *,
    search_path: bool = True,
    platform_search: bool = True,
) -> dict:
    config = load_config()
    executable = find_blender(
        explicit,
        search_path=search_path,
        platform_search=platform_search,
        config=config,
    )
    return {
        "found": executable is not None,
        "executable": str(executable) if executable else None,
        "configuredPath": config_value(config, "blender.path"),
        "configPath": str(CONFIG_PATH),
        "candidatesChecked": [
            str(candidate)
            for candidate in blender_candidates(
                explicit,
                search_path=search_path,
                platform_search=platform_search,
                config=config,
            )
        ],
    }


def probe_version(
    executable: Path,
    *,
    timeout: float = 30,
    log_dir: str | Path | None = None,
    minimum: tuple[int, int, int] | None = None,
) -> dict:
    minimum = minimum or minimum_version()
    record = run_command(
        [executable, "--version"],
        kind="version",
        timeout=timeout,
        log_dir=log_dir,
        metadata={"executable": str(executable)},
    )
    parsed = parse_version(record["stdout"] + "\n" + record["stderr"])
    record["executable"] = str(executable)
    record["version"] = ".".join(str(part) for part in parsed) if parsed else None
    record["versionTuple"] = list(parsed) if parsed else None
    record["minimumVersion"] = ".".join(str(part) for part in minimum)
    record["versionStatus"] = version_status(parsed, minimum)
    return record


def run_script(
    script: str | Path,
    script_args: list[str] | None = None,
    *,
    executable: str | Path | None = None,
    blend: str | Path | None = None,
    timeout: float | None = None,
    log_dir: str | Path | None = None,
    search_path: bool = True,
    platform_search: bool = True,
) -> dict:
    """Execute a Python script inside Blender in background mode."""
    config = load_config()
    script_path = Path(script)
    if not script_path.is_absolute():
        candidate = STUDIO_ROOT / script_path
        script_path = candidate if candidate.is_file() else script_path
    if not script_path.is_file():
        return {"status": "script_missing", "script": str(script_path)}

    blender = find_blender(
        executable,
        search_path=search_path,
        platform_search=platform_search,
        config=config,
    )
    if blender is None:
        return {
            "status": "blender_missing",
            "script": str(script_path),
            "configPath": str(CONFIG_PATH),
        }

    if timeout is None:
        timeout = float(config_value(config, "blender.scriptTimeoutSec", 900))
    logs = Path(log_dir) if log_dir is not None else default_log_dir(config)
    minimum = minimum_version(config)
    version = probe_version(blender, timeout=30, log_dir=logs, minimum=minimum)
    if version["versionStatus"] == "version_too_old":
        return {
            "status": "version_too_old",
            "executable": str(blender),
            "version": version["version"],
            "minimumVersion": version["minimumVersion"],
            "versionLogPath": version.get("logPath"),
        }

    command: list[str | Path] = [blender, "--background", "--factory-startup"]
    if blend is not None:
        command.append(Path(blend))
    command.extend(["--python-exit-code", "1", "--python", script_path, "--"])
    command.extend(script_args or [])

    record = run_command(
        command,
        kind="run",
        timeout=timeout,
        log_dir=logs,
        metadata={
            "script": str(script_path),
            "blend": str(blend) if blend is not None else None,
            "version": version["version"],
            "versionStatus": version["versionStatus"],
            "versionLogPath": version.get("logPath"),
        },
    )
    record["script"] = str(script_path)
    record["blend"] = str(blend) if blend is not None else None
    record["version"] = version["version"]
    record["versionStatus"] = version["versionStatus"]
    return record


def _print_json(payload: dict) -> None:
    print(json.dumps(payload, indent=2, ensure_ascii=False))


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="RASHVOLT headless Blender controller")
    subparsers = parser.add_subparsers(dest="command", required=True)

    detect_parser = subparsers.add_parser("detect", help="locate a Blender executable")
    detect_parser.add_argument("--explicit", default=None, help="explicit Blender path")

    version_parser = subparsers.add_parser("version", help="detect and verify Blender version")
    version_parser.add_argument("--explicit", default=None, help="explicit Blender path")

    run_parser = subparsers.add_parser("run", help="run a Python script in Blender background mode")
    run_parser.add_argument("script", help="path to the Python script")
    run_parser.add_argument("--blend", default=None, help="optional .blend file to open")
    run_parser.add_argument("--explicit", default=None, help="explicit Blender path")
    run_parser.add_argument("--timeout", type=float, default=None, help="timeout in seconds")
    # nargs="*" (not REMAINDER) keeps --blend/--explicit/--timeout parsed after the script path.
    run_parser.add_argument("script_args", nargs="*", help="script arguments after --")

    args = parser.parse_args(argv)

    if args.command == "detect":
        payload = detect_blender(args.explicit)
        _print_json(payload)
        return 0 if payload["found"] else 1

    if args.command == "version":
        config = load_config()
        blender = find_blender(args.explicit, config=config)
        if blender is None:
            _print_json({"status": "blender_missing", "configPath": str(CONFIG_PATH)})
            return 2
        payload = probe_version(blender, log_dir=default_log_dir(config))
        _print_json(payload)
        if payload["versionStatus"] == "ok":
            return 0
        if payload["versionStatus"] == "version_too_old":
            return 3
        return 1

    script_args = list(args.script_args)
    if script_args[:1] == ["--"]:
        script_args = script_args[1:]
    payload = run_script(
        args.script,
        script_args,
        executable=args.explicit,
        blend=args.blend,
        timeout=args.timeout,
    )
    _print_json({key: value for key, value in payload.items() if key not in {"stdout", "stderr"}})
    if payload.get("stdout"):
        sys.stdout.write(payload["stdout"])
    if payload.get("stderr"):
        sys.stderr.write(payload["stderr"])
    exit_map = {
        "success": 0,
        "failed": 1,
        "blender_missing": 2,
        "version_too_old": 3,
        "timeout": 4,
        "script_missing": 5,
        "launch_error": 6,
    }
    return exit_map.get(payload.get("status"), 1)


if __name__ == "__main__":
    raise SystemExit(main())
