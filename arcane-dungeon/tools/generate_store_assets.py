"""Generate Google Play Store graphic assets for Arcane Dungeon (Wear OS).

Outputs opaque RGB PNGs into docs/store/:
- icon-512.png (512x512)
- feature-graphic-1024x500.png (1024x500)
"""

from __future__ import annotations

from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent.parent
RAW_ICON = ROOT / "art" / "raw" / "ic_launcher_source.png"
SPRITES_DIR = ROOT / "app" / "src" / "main" / "assets" / "sprites"
ICONS_DIR = ROOT / "app" / "src" / "main" / "assets" / "icons"
STORE_DIR = ROOT / "docs" / "store"

BG_DARK = (10, 8, 18)
BG_MID = (24, 16, 44)
GOLD = (255, 213, 79)
GOLD_DIM = (158, 118, 42)
VIOLET = (155, 81, 224)
TEXT_LIGHT = (245, 242, 255)
TEXT_MUTED = (196, 188, 224)


def load_font(size: int, mono: bool = False) -> ImageFont.FreeTypeFont | ImageFont.ImageFont:
    candidates = (
        [
            ("/System/Library/Fonts/Menlo.ttc", 1),
            ("/System/Library/Fonts/Supplemental/Arial Bold.ttf", 0),
        ]
        if mono
        else [
            ("/System/Library/Fonts/Supplemental/Arial Bold.ttf", 0),
            ("/System/Library/Fonts/Helvetica.ttc", 1),
            ("/System/Library/Fonts/Menlo.ttc", 1),
        ]
    )
    for path, index in candidates:
        if Path(path).is_file():
            return ImageFont.truetype(path, size=size, index=index)
    return ImageFont.load_default()


def generate_store_icon() -> Path:
    src = Image.open(RAW_ICON).convert("RGBA")
    if src.size != (512, 512):
        src = src.resize((512, 512), Image.Resampling.NEAREST)
    canvas = Image.new("RGBA", (512, 512), (*BG_DARK, 255))
    canvas.alpha_composite(src)
    out_path = STORE_DIR / "icon-512.png"
    canvas.convert("RGB").save(out_path, format="PNG", optimize=True)
    return out_path


def draw_pixel_glow(canvas: Image.Image, cx: int, cy: int, rx: int, ry: int, color: tuple[int, int, int], alpha: int) -> None:
    overlay = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    draw = ImageDraw.Draw(overlay)
    steps = 24
    per_step = max(1, alpha // steps)
    for step in range(steps, 0, -1):
        scale = step / float(steps)
        draw.ellipse(
            [
                cx - int(rx * scale),
                cy - int(ry * scale),
                cx + int(rx * scale),
                cy + int(ry * scale),
            ],
            fill=(*color, per_step),
        )
    canvas.alpha_composite(overlay)


def draw_centered_text(
    draw: ImageDraw.ImageDraw,
    center_x: int,
    y: int,
    text: str,
    font: ImageFont.FreeTypeFont | ImageFont.ImageFont,
    fill: tuple[int, int, int],
    shadow: tuple[int, int, int] = (4, 3, 10),
    shadow_offset: int = 3,
) -> None:
    bbox = draw.textbbox((0, 0), text, font=font)
    w = bbox[2] - bbox[0]
    x = center_x - w // 2 - bbox[0]
    draw.text((x + shadow_offset, y + shadow_offset), text, font=font, fill=shadow)
    draw.text((x, y), text, font=font, fill=fill)


def generate_feature_graphic() -> Path:
    w, h = 1024, 500
    canvas = Image.new("RGBA", (w, h), (*BG_DARK, 255))
    draw = ImageDraw.Draw(canvas)

    # Vertical OLED arcane sky gradient
    for y in range(h):
        t = 1.0 - abs((y / (h - 1)) * 2.0 - 1.0)
        r = int(BG_DARK[0] + (BG_MID[0] - BG_DARK[0]) * (t ** 1.4))
        g = int(BG_DARK[1] + (BG_MID[1] - BG_DARK[1]) * (t ** 1.4))
        b = int(BG_DARK[2] + (BG_MID[2] - BG_DARK[2]) * (t ** 1.4))
        draw.line([(0, y), (w, y)], fill=(r, g, b, 255))

    # Ambient glowing auras behind heroes (left) and bosses (right)
    draw_pixel_glow(canvas, 215, 295, 195, 145, (255, 130, 45), 72)
    draw_pixel_glow(canvas, 815, 285, 200, 145, VIOLET, 85)
    draw_pixel_glow(canvas, 512, 125, 270, 95, GOLD, 48)

    draw = ImageDraw.Draw(canvas)

    # Pixel stars (sky corners only, away from UI text)
    star_coords = [
        (74, 58, 3, TEXT_MUTED), (144, 108, 2, GOLD), (222, 54, 2, TEXT_MUTED),
        (110, 152, 2, VIOLET), (914, 150, 2, VIOLET), (792, 56, 2, GOLD),
        (884, 104, 2, TEXT_MUTED), (944, 66, 3, TEXT_MUTED),
    ]
    for sx, sy, sz, scol in star_coords:
        draw.rectangle([sx, sy, sx + sz, sy + sz], fill=(*scol, 200))

    # Dungeon stone floor strip at bottom
    floor_y = 406
    draw.rectangle([22, floor_y, w - 22, h - 22], fill=(16, 12, 28, 255))
    draw.line([(22, floor_y), (w - 22, floor_y)], fill=(*GOLD_DIM, 220), width=2)
    for bx in range(36, w - 36, 48):
        draw.line([(bx, floor_y + 2), (bx, h - 24)], fill=(32, 24, 52, 255), width=2)
    draw.line([(22, floor_y + 36), (w - 22, floor_y + 36)], fill=(32, 24, 52, 255), width=2)

    # Outer double arcane frame
    draw.rectangle([16, 16, w - 17, h - 17], outline=(*GOLD_DIM, 255), width=2)
    draw.rectangle([22, 22, w - 23, h - 23], outline=(*GOLD, 255), width=2)

    # Load and place crisp nearest-neighbor sprites
    def paste_sprite(name: str, scale: int, cx: int, bottom_y: int, flip_x: bool = False) -> None:
        img = Image.open(SPRITES_DIR / f"{name}.png").convert("RGBA")
        if flip_x:
            img = img.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
        sw, sh = img.size
        scaled = img.resize((sw * scale, sh * scale), Image.Resampling.NEAREST)
        canvas.alpha_composite(scaled, (cx - scaled.width // 2, bottom_y - scaled.height))

    # Floor shadows under characters
    shadow_overlay = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    sdraw = ImageDraw.Draw(shadow_overlay)
    for cx, rx in [(112, 46), (222, 52), (326, 46), (710, 56), (866, 62)]:
        sdraw.ellipse([cx - rx, floor_y - 10, cx + rx, floor_y + 12], fill=(0, 0, 0, 165))
    canvas.alpha_composite(shadow_overlay)

    # Left trio: evolved starters (32x32 * 4 = 128x128)
    paste_sprite("frost_apprentice_r3", 4, 112, floor_y + 4)
    paste_sprite("grove_apprentice_r3", 4, 324, floor_y + 4)
    paste_sprite("ember_apprentice_r3", 4, 218, floor_y + 14)

    # Right bosses (48x48 * 3 = 144x144)
    paste_sprite("cellar_alchemist_boss", 3, 712, floor_y + 4, flip_x=True)
    paste_sprite("astral_archmage_boss", 3, 868, floor_y + 10, flip_x=True)

    # Center typography & school emblems
    draw = ImageDraw.Draw(canvas)
    title_font = load_font(52, mono=False)
    subtitle_font = load_font(20, mono=True)
    badge_font = load_font(17, mono=True)

    draw_centered_text(draw, w // 2, 48, "ARCANE DUNGEON", title_font, GOLD, shadow_offset=4)
    draw_centered_text(draw, w // 2, 114, "WEAR OS PIXEL RPG • 100% OFFLINE", subtitle_font, TEXT_LIGHT, shadow_offset=2)

    # 5 Magic School icons in a crisp pill container centered at y=168
    schools = ["school_flame", "school_nature", "school_storm", "school_frost", "school_shadow"]
    pill_w, pill_h = 264, 52
    pill_x0 = w // 2 - pill_w // 2
    pill_y0 = 168
    draw.rounded_rectangle(
        [pill_x0, pill_y0, pill_x0 + pill_w, pill_y0 + pill_h],
        radius=26,
        fill=(22, 16, 38, 235),
        outline=(*GOLD_DIM, 255),
        width=2,
    )
    for idx, sname in enumerate(schools):
        icon = Image.open(ICONS_DIR / f"{sname}.png").convert("RGBA").resize((32, 32), Image.Resampling.NEAREST)
        ix = pill_x0 + 22 + idx * 46
        iy = pill_y0 + (pill_h - 32) // 2
        canvas.alpha_composite(icon, (ix, iy))

    draw = ImageDraw.Draw(canvas)
    # Center rune highlight between teams
    rune_icon = Image.open(ICONS_DIR / "icon_rune.png").convert("RGBA").resize((48, 48), Image.Resampling.NEAREST)
    canvas.alpha_composite(rune_icon, (w // 2 - 24, 278))
    draw_centered_text(draw, w // 2, 338, "15 EROI  •  5 SCUOLE", badge_font, TEXT_MUTED, shadow_offset=2)

    # Bottom footer strip
    draw_centered_text(
        draw,
        w // 2,
        438,
        "COMBATTIMENTI A TURNI  •  CORONA APTICA  •  ABISSO INFINITO",
        badge_font,
        GOLD,
        shadow_offset=2,
    )

    out_path = STORE_DIR / "feature-graphic-1024x500.png"
    canvas.convert("RGB").save(out_path, format="PNG", optimize=True)
    return out_path


def main() -> None:
    STORE_DIR.mkdir(parents=True, exist_ok=True)
    icon_path = generate_store_icon()
    feature_path = generate_feature_graphic()
    print(f"Generated: {icon_path}")
    print(f"Generated: {feature_path}")


if __name__ == "__main__":
    main()
