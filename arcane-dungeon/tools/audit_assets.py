"""Audit all 33 Arcane Dungeon art manifest assets, dimensions, transparency, and mipmaps."""

from __future__ import annotations

import json
import sys
from pathlib import Path
from PIL import Image

EXPECTED_ICONS = [
    "school_flame.png",
    "school_frost.png",
    "school_nature.png",
    "school_storm.png",
    "school_shadow.png",
    "action_attack.png",
    "action_special.png",
    "action_seal.png",
    "action_party.png",
    "icon_rune.png",
    "icon_elixir.png",
]

LAUNCHER_DENSITIES = {
    "mipmap-mdpi": 48,
    "mipmap-hdpi": 72,
    "mipmap-xhdpi": 96,
    "mipmap-xxhdpi": 144,
    "mipmap-xxxhdpi": 192,
}
ADAPTIVE_FOREGROUND_DENSITIES = {
    "mipmap-mdpi": 108,
    "mipmap-hdpi": 162,
    "mipmap-xhdpi": 216,
    "mipmap-xxhdpi": 324,
    "mipmap-xxxhdpi": 432,
}


def _check_pixel_asset(path: Path, expected_size: int) -> list[str]:
    errors: list[str] = []
    if not path.exists():
        return [f"Missing file: {path}"]

    with Image.open(path) as img:
        if img.mode != "RGBA":
            errors.append(f"{path}: expected RGBA mode, got {img.mode}")
        if img.size != (expected_size, expected_size):
            errors.append(f"{path}: expected size {(expected_size, expected_size)}, got {img.size}")
            return errors

        alphas = set(img.tobytes()[3::4])
        if not alphas <= {0, 255}:
            errors.append(f"{path}: non-binary alpha values detected: {sorted(alphas - {0, 255})[:8]}")
        if 255 not in alphas:
            errors.append(f"{path}: empty image (no opaque pixels)")

        for cx, cy in (
            (0, 0),
            (expected_size - 1, 0),
            (0, expected_size - 1),
            (expected_size - 1, expected_size - 1),
        ):
            if img.getpixel((cx, cy))[3] != 0:
                errors.append(f"{path}: corner ({cx}, {cy}) is not transparent")

    return errors


def audit_project(project_root: Path) -> list[str]:
    errors: list[str] = []
    assets_dir = project_root / "app" / "src" / "main" / "assets"
    sprites_dir = assets_dir / "sprites"
    icons_dir = assets_dir / "icons"
    res_dir = project_root / "app" / "src" / "main" / "res"
    catalog_path = assets_dir / "catalog.json"

    catalog = json.loads(catalog_path.read_text(encoding="utf-8"))
    expected_sprites: dict[str, int] = {}
    for char in catalog["characters"]:
        size = 48 if char.get("isBoss", False) else 32
        base = char["spriteBase"]
        expected_sprites[f"{base}.png"] = size
        if char.get("rarity") == "STARTER":
            expected_sprites[f"{base}_r2.png"] = size
            expected_sprites[f"{base}_r3.png"] = size

    if len(expected_sprites) != 21:
        errors.append(f"Expected 21 sprites in catalog, computed {len(expected_sprites)}")

    for filename, size in sorted(expected_sprites.items()):
        errors.extend(_check_pixel_asset(sprites_dir / filename, size))

    if sprites_dir.exists():
        actual_sprites = {p.name for p in sprites_dir.iterdir() if p.is_file()}
        orphans = sorted(actual_sprites - set(expected_sprites.keys()))
        if orphans:
            errors.append(f"Orphan sprite files found: {orphans}")

    for filename in EXPECTED_ICONS:
        errors.extend(_check_pixel_asset(icons_dir / filename, 16))

    if icons_dir.exists():
        actual_icons = {p.name for p in icons_dir.iterdir() if p.is_file()}
        orphans = sorted(actual_icons - set(EXPECTED_ICONS))
        if orphans:
            errors.append(f"Orphan icon files found: {orphans}")

    launcher_src = project_root / "art" / "raw" / "ic_launcher_source.png"
    if not launcher_src.exists():
        errors.append(f"Missing launcher source: {launcher_src}")
    else:
        with Image.open(launcher_src) as lsrc:
            if lsrc.size != (512, 512):
                errors.append(f"{launcher_src}: expected (512, 512), got {lsrc.size}")

    for folder, size in LAUNCHER_DENSITIES.items():
        sq = res_dir / folder / "ic_launcher.png"
        rd = res_dir / folder / "ic_launcher_round.png"
        fg = res_dir / folder / "ic_launcher_foreground.png"
        fg_size = ADAPTIVE_FOREGROUND_DENSITIES[folder]
        for p, expected in ((sq, size), (rd, size), (fg, fg_size)):
            if not p.exists():
                errors.append(f"Missing mipmap: {p}")
            else:
                with Image.open(p) as im:
                    if im.size != (expected, expected):
                        errors.append(f"{p}: expected {(expected, expected)}, got {im.size}")
        for transparent_corner_icon in (rd, fg):
            if transparent_corner_icon.exists():
                with Image.open(transparent_corner_icon) as im:
                    rgba = im.convert("RGBA")
                    if rgba.getpixel((0, 0))[3] != 0:
                        errors.append(f"{transparent_corner_icon}: corner (0, 0) must be transparent")

    for required_adaptive in (
        res_dir / "values" / "colors.xml",
        res_dir / "mipmap-anydpi-v26" / "ic_launcher.xml",
        res_dir / "mipmap-anydpi-v26" / "ic_launcher_round.xml",
    ):
        if not required_adaptive.exists():
            errors.append(f"Missing adaptive launcher resource: {required_adaptive}")

    for placeholder in sorted((res_dir / "drawable").glob("ic_launcher*.xml")):
        errors.append(f"Leftover launcher placeholder resource found: {placeholder}")

    return errors


def main() -> int:
    root = Path(__file__).resolve().parent.parent
    errors = audit_project(root)
    if errors:
        print("AUDIT FAILED:")
        for err in errors:
            print(f"  - {err}")
        return 1
    print("AUDIT PASSED: 33/33 manifest assets verified (21 sprites, 11 icons, launcher mipmaps)")
    return 0


if __name__ == "__main__":
    sys.exit(main())
