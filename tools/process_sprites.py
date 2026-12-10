"""Pixel-art sprite post-processing and Wear OS launcher icon exporter."""

from __future__ import annotations

import argparse
import json
import math
from collections import deque
from pathlib import Path
from PIL import Image, ImageDraw

DEFAULT_COLOR_TOLERANCE = 65.0
LAUNCHER_DENSITIES: dict[str, int] = {
    "mipmap-mdpi": 48,
    "mipmap-hdpi": 72,
    "mipmap-xhdpi": 96,
    "mipmap-xxhdpi": 144,
    "mipmap-xxxhdpi": 192,
}
ADAPTIVE_FOREGROUND_DENSITIES: dict[str, int] = {
    "mipmap-mdpi": 108,
    "mipmap-hdpi": 162,
    "mipmap-xhdpi": 216,
    "mipmap-xxhdpi": 324,
    "mipmap-xxxhdpi": 432,
}
LAUNCHER_BG_HEX = "#0A0812"


def _color_distance(c1: tuple[int, int, int], c2: tuple[int, int, int]) -> float:
    dr = c1[0] - c2[0]
    dg = c1[1] - c2[1]
    db = c1[2] - c2[2]
    return math.sqrt(dr * dr + dg * dg + db * db)


def _is_magenta_haze(r: int, g: int, b: int) -> bool:
    return r > 145 and b > 145 and g < 115


def _flood_fill_corners(
    rgba: Image.Image,
    color_tolerance: float = DEFAULT_COLOR_TOLERANCE,
) -> tuple[Image.Image, bool]:
    """Flood-fill background starting from image corners, returning (image, has_magenta_bg)."""
    w, h = rgba.size
    out = rgba.copy()
    px = out.load()

    corners = [(0, 0), (w - 1, 0), (0, h - 1), (w - 1, h - 1)]
    visited = [[False] * w for _ in range(h)]
    queue: deque[tuple[int, int, tuple[int, int, int]]] = deque()
    has_magenta_bg = False

    for cx, cy in corners:
        r, g, b, a = px[cx, cy]
        if a == 0:
            visited[cy][cx] = True
            continue
        if _is_magenta_haze(r, g, b):
            has_magenta_bg = True
        visited[cy][cx] = True
        queue.append((cx, cy, (r, g, b)))
        px[cx, cy] = (0, 0, 0, 0)

    while queue:
        x, y, ref_rgb = queue.popleft()
        for nx, ny in ((x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1)):
            if 0 <= nx < w and 0 <= ny < h and not visited[ny][nx]:
                r, g, b, a = px[nx, ny]
                if a == 0:
                    visited[ny][nx] = True
                    continue
                if _color_distance((r, g, b), ref_rgb) <= color_tolerance:
                    visited[ny][nx] = True
                    px[nx, ny] = (0, 0, 0, 0)
                    queue.append((nx, ny, ref_rgb))

    return out, has_magenta_bg


def _defringe_magenta_edges(rgba: Image.Image, passes: int = 1) -> Image.Image:
    """Remove edge magenta-haze pixels touching transparency."""
    w, h = rgba.size
    out = rgba.copy()
    px = out.load()

    for _ in range(passes):
        to_clear: list[tuple[int, int]] = []
        for y in range(h):
            for x in range(w):
                r, g, b, a = px[x, y]
                if a == 0 or not _is_magenta_haze(r, g, b):
                    continue
                touches_transparent = False
                for dy in (-1, 0, 1):
                    for dx in (-1, 0, 1):
                        if dx == 0 and dy == 0:
                            continue
                        nx, ny = x + dx, y + dy
                        if 0 <= nx < w and 0 <= ny < h and px[nx, ny][3] == 0:
                            touches_transparent = True
                            break
                    if touches_transparent:
                        break
                if touches_transparent:
                    to_clear.append((x, y))
        if not to_clear:
            break
        for x, y in to_clear:
            px[x, y] = (0, 0, 0, 0)

    return out


def _enforce_binary_alpha(rgba: Image.Image) -> Image.Image:
    out = rgba.copy()
    px = out.load()
    w, h = out.size
    for y in range(h):
        for x in range(w):
            r, g, b, a = px[x, y]
            if a >= 128:
                px[x, y] = (r, g, b, 255)
            else:
                px[x, y] = (0, 0, 0, 0)
    return out


def _clear_enclosed_magenta(
    rgba: Image.Image,
    color_tolerance: float = DEFAULT_COLOR_TOLERANCE,
) -> Image.Image:
    """Clear enclosed chroma-magenta background pockets inside closed sprite outlines."""
    out = rgba.copy()
    px = out.load()
    w, h = out.size
    chroma = (255, 0, 255)
    for y in range(h):
        for x in range(w):
            r, g, b, a = px[x, y]
            if a != 0 and _color_distance((r, g, b), chroma) <= color_tolerance:
                px[x, y] = (0, 0, 0, 0)
    return out


def process_sprite(
    img: Image.Image,
    target_size: int,
    margin: int = 1,
    color_tolerance: float = DEFAULT_COLOR_TOLERANCE,
    clear_enclosed_chroma: bool = False,
) -> Image.Image:
    """Remove corner background, defringe magenta haze, auto-crop, center, and nearest-scale."""
    if target_size <= 2 * margin:
        raise ValueError(f"target_size ({target_size}) must exceed 2 * margin ({2 * margin})")

    rgba = img.convert("RGBA")
    cleared, has_magenta_bg = _flood_fill_corners(rgba, color_tolerance=color_tolerance)
    if has_magenta_bg and clear_enclosed_chroma:
        cleared = _clear_enclosed_magenta(cleared, color_tolerance=color_tolerance)
    cleared = _enforce_binary_alpha(cleared)

    if has_magenta_bg:
        defringe_passes = 3 if max(cleared.size) >= 256 else 1
        cleared = _defringe_magenta_edges(cleared, passes=defringe_passes)

    bbox = cleared.getbbox()
    if bbox is None:
        return Image.new("RGBA", (target_size, target_size), (0, 0, 0, 0))

    cropped = cleared.crop(bbox)
    cw, ch = cropped.size
    inner = target_size - 2 * margin

    if cw >= ch:
        new_w = inner
        new_h = max(1, min(inner, round(ch * inner / cw)))
    else:
        new_h = inner
        new_w = max(1, min(inner, round(cw * inner / ch)))

    scaled = cropped.resize((new_w, new_h), Image.Resampling.NEAREST)
    scaled = _enforce_binary_alpha(scaled)

    # Second quick defringe pass at target resolution if scaled down from high-res magenta source
    if has_magenta_bg and max(img.size) >= 256:
        scaled = _defringe_magenta_edges(scaled, passes=1)

    canvas = Image.new("RGBA", (target_size, target_size), (0, 0, 0, 0))
    ox = (target_size - new_w) // 2
    oy = (target_size - new_h) // 2
    canvas.paste(scaled, (ox, oy), scaled)
    return canvas


def export_launcher_icons(source_img: Image.Image, res_dir: Path) -> list[Path]:
    """Export legacy mipmaps plus Wear OS adaptive icon foregrounds and XML descriptors."""
    src_rgba = source_img.convert("RGBA")
    written: list[Path] = []

    # Strip only the outer background color from corners so the emblem sits on transparent foreground.
    cleared_fg, _ = _flood_fill_corners(src_rgba, color_tolerance=12.0)
    fg_bbox = cleared_fg.getbbox()
    cropped_fg = cleared_fg.crop(fg_bbox) if fg_bbox is not None else cleared_fg

    for folder, size in LAUNCHER_DENSITIES.items():
        out_dir = res_dir / folder
        out_dir.mkdir(parents=True, exist_ok=True)

        resample = (
            Image.Resampling.NEAREST
            if src_rgba.width % size == 0 and src_rgba.height % size == 0
            else Image.Resampling.LANCZOS
        )
        square = src_rgba.resize((size, size), resample)
        square_path = out_dir / "ic_launcher.png"
        square.save(square_path, format="PNG")
        written.append(square_path)

        mask = Image.new("L", (size, size), 0)
        draw = ImageDraw.Draw(mask)
        draw.ellipse((0, 0, size - 1, size - 1), fill=255)
        round_icon = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        round_icon.paste(square, (0, 0), mask)
        round_path = out_dir / "ic_launcher_round.png"
        round_icon.save(round_path, format="PNG")
        written.append(round_path)

        # Adaptive foreground (108dp canvas; ~64% inner scale fits safely inside the 72dp circular mask).
        fg_size = ADAPTIVE_FOREGROUND_DENSITIES[folder]
        target_inner = max(1, round(fg_size * 0.64))
        cw, ch = cropped_fg.size
        if cw >= ch:
            new_w = target_inner
            new_h = max(1, round(ch * target_inner / cw))
        else:
            new_h = target_inner
            new_w = max(1, round(cw * target_inner / ch))
        scaled_fg = cropped_fg.resize((new_w, new_h), Image.Resampling.NEAREST)
        fg_canvas = Image.new("RGBA", (fg_size, fg_size), (0, 0, 0, 0))
        fg_canvas.paste(scaled_fg, ((fg_size - new_w) // 2, (fg_size - new_h) // 2), scaled_fg)
        fg_path = out_dir / "ic_launcher_foreground.png"
        fg_canvas.save(fg_path, format="PNG")
        written.append(fg_path)

    values_dir = res_dir / "values"
    values_dir.mkdir(parents=True, exist_ok=True)
    colors_path = values_dir / "colors.xml"
    colors_path.write_text(
        f'<?xml version="1.0" encoding="utf-8"?>\n'
        f"<resources>\n"
        f'    <color name="ic_launcher_background">{LAUNCHER_BG_HEX}</color>\n'
        f"</resources>\n",
        encoding="utf-8",
    )
    written.append(colors_path)

    anydpi_dir = res_dir / "mipmap-anydpi-v26"
    anydpi_dir.mkdir(parents=True, exist_ok=True)
    adaptive_xml = (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
        '    <background android:drawable="@color/ic_launcher_background" />\n'
        '    <foreground android:drawable="@mipmap/ic_launcher_foreground" />\n'
        "</adaptive-icon>\n"
    )
    for xml_name in ("ic_launcher.xml", "ic_launcher_round.xml"):
        xml_path = anydpi_dir / xml_name
        xml_path.write_text(adaptive_xml, encoding="utf-8")
        written.append(xml_path)

    return written


def process_catalog_sprites(
    raw_dir: Path,
    sprites_dir: Path,
    catalog_path: Path,
) -> list[Path]:
    """Process all 21 character/evolution/boss sprites declared in catalog.json."""
    catalog = json.loads(catalog_path.read_text(encoding="utf-8"))
    sprites_dir.mkdir(parents=True, exist_ok=True)
    outputs: list[Path] = []

    for char in catalog["characters"]:
        sprite_base = char["spriteBase"]
        target_size = 48 if char.get("isBoss", False) else 32
        rarity = char.get("rarity", "")

        variants = [sprite_base]
        if rarity == "STARTER":
            variants.extend([f"{sprite_base}_r2", f"{sprite_base}_r3"])

        for name in variants:
            src_path = raw_dir / f"{name}.png"
            if not src_path.exists():
                raise FileNotFoundError(f"Missing raw sprite: {src_path}")
            with Image.open(src_path) as raw_img:
                processed = process_sprite(
                    raw_img,
                    target_size=target_size,
                    clear_enclosed_chroma=True,
                )
            dst_path = sprites_dir / f"{name}.png"
            processed.save(dst_path, format="PNG")
            outputs.append(dst_path)

    return outputs


def main() -> None:
    parser = argparse.ArgumentParser(description="Process Arcane Dungeon raw sprites & launcher icon.")
    parser.add_argument("--project-root", type=Path, default=Path(__file__).resolve().parent.parent)
    args = parser.parse_args()

    root = args.project_root
    raw_dir = root / "art" / "raw"
    sprites_dir = root / "app" / "src" / "main" / "assets" / "sprites"
    catalog_path = root / "app" / "src" / "main" / "assets" / "catalog.json"
    res_dir = root / "app" / "src" / "main" / "res"

    sprite_outputs = process_catalog_sprites(raw_dir, sprites_dir, catalog_path)
    print(f"Processed {len(sprite_outputs)} character/boss sprites into {sprites_dir}")

    launcher_src = raw_dir / "ic_launcher_source.png"
    if launcher_src.exists():
        with Image.open(launcher_src) as src_img:
            launcher_outputs = export_launcher_icons(src_img, res_dir)
        print(f"Exported {len(launcher_outputs)} launcher mipmaps into {res_dir}")
    else:
        print(f"Skipped launcher mipmaps ({launcher_src} not found)")


if __name__ == "__main__":
    main()
