"""Sequential, single-writer task queue for the animation studio.

State lives in ``queue/tasks.json``. Only one task may run at a time, so a
Blender scene can never be modified by two agents at once. Stdlib only.

shortcut: single-process scheduler; add file locking before running parallel
director processes against the same queue file.
"""

from __future__ import annotations

import argparse
import json
import os
import sys
from datetime import datetime, timezone
from pathlib import Path
from uuid import uuid4

STUDIO_ROOT = Path(__file__).resolve().parents[1]
DEFAULT_STATE = STUDIO_ROOT / "queue" / "tasks.json"

KINDS = ("audit", "analysis", "animation_design", "blender", "qa", "export")
OWNERS = (
    "director",
    "technical_architect",
    "blender_developer",
    "animation_specialist",
    "visual_qa",
)
RUNNING = "running"
PENDING = "pending"
DONE = "done"
FAILED = "failed"


class QueueError(RuntimeError):
    pass


def _now() -> str:
    return datetime.now(timezone.utc).isoformat(timespec="seconds")


class TaskQueue:
    def __init__(self, state_path=DEFAULT_STATE):
        self.state_path = Path(state_path)

    def _load(self) -> dict:
        if not self.state_path.is_file():
            return {"tasks": []}
        state = json.loads(self.state_path.read_text(encoding="utf-8"))
        state.setdefault("tasks", [])
        return state

    def _save(self, state: dict) -> None:
        self.state_path.parent.mkdir(parents=True, exist_ok=True)
        temp_path = self.state_path.with_suffix(self.state_path.suffix + ".tmp")
        temp_path.write_text(json.dumps(state, indent=2), encoding="utf-8")
        os.replace(temp_path, self.state_path)

    def tasks(self) -> list[dict]:
        return self._load()["tasks"]

    def add(self, title: str, kind: str, owner: str, depends_on=None, details=None) -> dict:
        if kind not in KINDS:
            raise QueueError(f"unknown kind '{kind}', expected one of {KINDS}")
        if owner not in OWNERS:
            raise QueueError(f"unknown owner '{owner}', expected one of {OWNERS}")
        if kind == "blender" and owner != "blender_developer":
            raise QueueError("blender kind must be owned by blender_developer (single scene writer)")
        state = self._load()
        known = {task["id"] for task in state["tasks"]}
        dependencies = list(depends_on or [])
        missing = [dep for dep in dependencies if dep not in known]
        if missing:
            raise QueueError(f"unknown dependency ids: {missing}")
        timestamp = _now()
        task = {
            "id": "task-" + uuid4().hex[:8],
            "title": title,
            "kind": kind,
            "owner": owner,
            "status": PENDING,
            "dependsOn": dependencies,
            "details": details or {},
            "createdAt": timestamp,
            "updatedAt": timestamp,
            "result": None,
            "error": None,
        }
        state["tasks"].append(task)
        self._save(state)
        return task

    def claim(self) -> dict | None:
        state = self._load()
        running = next((task for task in state["tasks"] if task["status"] == RUNNING), None)
        if running is not None:
            raise QueueError(f"{running['id']} is still running; one task at a time")
        done_ids = {task["id"] for task in state["tasks"] if task["status"] == DONE}
        for task in state["tasks"]:
            if task["status"] != PENDING:
                continue
            if any(dep not in done_ids for dep in task["dependsOn"]):
                continue
            task["status"] = RUNNING
            task["updatedAt"] = _now()
            self._save(state)
            return task
        return None

    def _finish(self, task_id: str, status: str, result=None, error=None) -> dict:
        state = self._load()
        task = next((item for item in state["tasks"] if item["id"] == task_id), None)
        if task is None:
            raise QueueError(f"unknown task id '{task_id}'")
        if task["status"] != RUNNING:
            raise QueueError(f"{task_id} is {task['status']}, not running")
        task["status"] = status
        task["result"] = result
        task["error"] = error
        task["updatedAt"] = _now()
        self._save(state)
        return task

    def complete(self, task_id: str, result=None) -> dict:
        return self._finish(task_id, DONE, result=result)

    def fail(self, task_id: str, error: str) -> dict:
        return self._finish(task_id, FAILED, error=error)


def _print_json(payload) -> None:
    print(json.dumps(payload, indent=2, ensure_ascii=False))


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="RASHVOLT animation studio task queue")
    parser.add_argument("--state", default=str(DEFAULT_STATE))
    subparsers = parser.add_subparsers(dest="command", required=True)

    add_parser = subparsers.add_parser("add", help="enqueue a task")
    add_parser.add_argument("--title", required=True)
    add_parser.add_argument("--kind", required=True, choices=KINDS)
    add_parser.add_argument("--owner", required=True, choices=OWNERS)
    add_parser.add_argument("--depends-on", default="", help="comma-separated task ids")
    add_parser.add_argument("--details", default=None, help="JSON object with task details")

    subparsers.add_parser("list", help="list all tasks")
    subparsers.add_parser("claim", help="claim the next runnable task")

    complete_parser = subparsers.add_parser("complete", help="mark a running task done")
    complete_parser.add_argument("task_id")
    complete_parser.add_argument("--result", default=None, help="JSON result payload")

    fail_parser = subparsers.add_parser("fail", help="mark a running task failed")
    fail_parser.add_argument("task_id")
    fail_parser.add_argument("--error", required=True)

    args = parser.parse_args(argv)
    queue = TaskQueue(args.state)
    try:
        if args.command == "add":
            dependencies = [part.strip() for part in args.depends_on.split(",") if part.strip()]
            details = json.loads(args.details) if args.details else {}
            _print_json(queue.add(args.title, args.kind, args.owner, dependencies, details))
        elif args.command == "list":
            _print_json(queue.tasks())
        elif args.command == "claim":
            _print_json(queue.claim())
        elif args.command == "complete":
            result = json.loads(args.result) if args.result else None
            _print_json(queue.complete(args.task_id, result))
        elif args.command == "fail":
            _print_json(queue.fail(args.task_id, args.error))
    except (QueueError, ValueError) as exc:
        print(str(exc), file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
