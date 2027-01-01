#!/usr/bin/env python3
"""Automated asset, prebaked metrics, livery wiring, and durability invariant audit."""

import os
import re
import sys
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
CACHE_FILE = ROOT / "app/src/main/java/com/example/ui/renderer/SpriteAssetCache.kt"
METRICS_FILE = ROOT / "app/src/main/java/com/example/ui/renderer/PrebakedSpriteMetrics.kt"
ENGINE_FILE = ROOT / "app/src/main/java/com/example/game/RoadRashGameEngine.kt"
NODPI_DIR = ROOT / "app/src/main/res/drawable-nodpi"
DRAWABLE_DIR = ROOT / "app/src/main/res/drawable"


def resolve_drawable(name: str) -> Path | None:
    for d, ext in ((NODPI_DIR, ".webp"), (NODPI_DIR, ".png"), (DRAWABLE_DIR, ".png"), (DRAWABLE_DIR, ".webp")):
        p = d / f"{name}{ext}"
        if p.exists():
            return p
    return None


def main() -> int:
    errors: list[str] = []

    cache_src = CACHE_FILE.read_text(encoding="utf-8")
    metrics_src = METRICS_FILE.read_text(encoding="utf-8")
    engine_src = ENGINE_FILE.read_text(encoding="utf-8")

    # 1. Audit all loadStrip calls: file exists, divisibility, 0 horizontal row-seam hits
    strip_pattern = re.compile(
        r"loadStrip\(\s*res,\s*R\.drawable\.(\w+),\s*(\d+),\s*(\d+),\s*([\d.]+)f,\s*(true|false)\s*\)"
    )
    matches = strip_pattern.findall(cache_src)
    if not matches:
        errors.append("No loadStrip(...) calls parsed from SpriteAssetCache.kt")

    # Parse PrebakedSpriteMetrics bottomMargins length per drawable
    metrics_map: dict[str, int] = {}
    metric_block_pattern = re.compile(
        r"R\.drawable\.(\w+)\s*->\s*PrebakedSheetMetrics\(\s*bottomMargins\s*=\s*floatArrayOf\(([^)]*)\)",
        re.DOTALL,
    )
    for m_name, m_vals in metric_block_pattern.findall(metrics_src):
        vals = [v.strip() for v in m_vals.split(",") if v.strip()]
        metrics_map[m_name] = len(vals)

    missing_files = 0
    seam_failures = 0
    metrics_failures = 0

    for name, cols_s, rows_s, _ang, _shad in matches:
        cols, rows = int(cols_s), int(rows_s)
        path = resolve_drawable(name)
        if path is None:
            missing_files += 1
            errors.append(f"MISSING drawable: {name}")
            continue

        with Image.open(path) as im:
            rgba = im.convert("RGBA")
            w, h = rgba.size
            if w % cols != 0 or h % rows != 0:
                seam_failures += 1
                errors.append(f"NON-DIVISIBLE grid: {name} ({w}x{h}) for {cols}x{rows}")
                continue
            if rows > 1:
                alpha = rgba.getchannel("A").tobytes()
                fh = h // rows
                bad_rows = []
                for r in range(1, rows):
                    y = r * fh
                    if any(alpha[y * w + x] > 20 for x in range(0, w, 2)):
                        bad_rows.append(r)
                if bad_rows:
                    seam_failures += 1
                    errors.append(f"ROW SEAM HIT: {name} ({w}x{h}, {cols}x{rows}) opaque at row boundary {bad_rows}")

        if name not in metrics_map:
            metrics_failures += 1
            errors.append(f"MISSING PrebakedSheetMetrics entry: {name}")
        elif metrics_map[name] != cols:
            metrics_failures += 1
            errors.append(f"METRIC LENGTH MISMATCH: {name} bottomMargins={metrics_map[name]} != cols={cols}")

    # 2. Verify applyPlayerBikeLivery covers all player-owned SpriteSheetStrip fields in WorldSpriteBundle
    bundle_match = re.search(r"data class WorldSpriteBundle\((.*?)\n\)", cache_src, re.DOTALL)
    livery_match = re.search(r"private fun applyPlayerBikeLivery\(.*?\n    \}", cache_src, re.DOTALL)
    livery_missing: list[str] = []
    if not bundle_match or not livery_match:
        errors.append("Could not parse WorldSpriteBundle or applyPlayerBikeLivery in SpriteAssetCache.kt")
    else:
        bundle_body = bundle_match.group(1)
        livery_body = livery_match.group(0)
        field_pat = re.compile(r"val\s+(\w+)\s*:\s*SpriteSheetStrip\??")
        for prop in field_pat.findall(bundle_body):
            is_player_prop = (
                prop.startswith("player")
                or prop.endswith("Player")
                or prop == "riderVictorySheet"
            )
            if is_player_prop and f"{prop} =" not in livery_body:
                livery_missing.append(prop)
                errors.append(f"LIVERY MISSING: {prop} not recolored in applyPlayerBikeLivery()")

    # 3. Verify RoadRashGameEngine.kt bike durability invariants
    if "applyWipeoutBikeDamage: Boolean = true" not in engine_src:
        errors.append("DURABILITY REGRESSION: triggerWipeout missing applyWipeoutBikeDamage: Boolean = true")
    if re.search(r"biker\.bikeHealth\s*=\s*max\(0f,\s*biker\.bikeHealth\s*-\s*28f\)", engine_src):
        errors.append("DURABILITY REGRESSION: unconditional -28f bikeHealth double-damage found in triggerWipeout")
    if re.search(r"b\.bikeHealth\s*=\s*max\(b\.bikeHealth,\s*b\.maxBikeHealth\s*\*\s*\(if\s*\(isPlayer\)\s*0\.50f", engine_src):
        errors.append("DURABILITY REGRESSION: player bikeHealth auto-heal to 0.50f on remount detected")
    if "wipeoutTimer <= 1.65f" not in engine_src:
        errors.append("DURABILITY REGRESSION: BIKE WRECKED DNF settle window (wipeoutTimer <= 1.65f) missing")

    print("=== RashVolt Asset & Balance Audit ===")
    print(f"Sprite sheets checked : {len(matches)}")
    print(f"Missing drawables     : {missing_files}")
    print(f"Row/grid seam failures: {seam_failures}")
    print(f"Metrics failures      : {metrics_failures}")
    print(f"Livery gaps           : {len(livery_missing)}")

    if errors:
        print(f"\nFAIL ({len(errors)} issue(s)):")
        for e in errors:
            print(f"  - {e}")
        return 1

    print("\nPASS: All sprite sheets, prebaked metrics, player liveries, and durability invariants verified.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
