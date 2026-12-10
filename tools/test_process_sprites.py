import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))

from process_sprites import export_launcher_icons, process_sprite


def _alpha_values(img: Image.Image) -> set[int]:
    return set(img.convert("RGBA").tobytes()[3::4])


def test_process_sprite_flood_fills_magenta_and_preserves_enclosed_pixels():
    img = Image.new("RGB", (20, 20), (255, 0, 255))
    px = img.load()
    # Dark #1A1020 hollow square from (4,4) to (15,15)
    for y in range(4, 16):
        for x in range(4, 16):
            if x in (4, 15) or y in (4, 15):
                px[x, y] = (26, 16, 32)
            else:
                px[x, y] = (230, 90, 40)
    # Enclosed magenta gem inside the outline must NOT be removed by corner flood-fill
    px[10, 10] = (255, 0, 255)

    out = process_sprite(img, 32)

    assert out.mode == "RGBA"
    assert out.size == (32, 32)
    assert _alpha_values(out) <= {0, 255}
    assert 255 in _alpha_values(out)
    # Corners transparent
    for cx, cy in ((0, 0), (31, 0), (0, 31), (31, 31)):
        assert out.getpixel((cx, cy))[3] == 0
    # Center enclosed magenta pixel preserved
    center_px = out.getpixel((16, 16))
    assert center_px[3] == 255
    assert center_px[:3] == (255, 0, 255)
    # Dark outline pixels preserved
    has_outline = any(
        out.getpixel((x, y)) == (26, 16, 32, 255)
        for y in range(32)
        for x in range(32)
    )
    assert has_outline

    # With clear_enclosed_chroma=True, enclosed chroma pocket is also cleared
    out_cleared = process_sprite(img, 32, clear_enclosed_chroma=True)
    assert out_cleared.getpixel((16, 16))[3] == 0


def test_process_sprite_removes_jpeg_chroma_noise_and_magenta_fringe():
    img = Image.new("RGB", (32, 32), (253, 3, 252))
    px = img.load()
    # Simulate noisy JPEG chroma around the background
    for y in range(32):
        for x in range(32):
            if (x + y) % 2 == 0:
                px[x, y] = (235, 25, 240)
    # 1px magenta fringe haze just outside dark outline
    for y in range(7, 25):
        for x in range(7, 25):
            if x in (7, 24) or y in (7, 24):
                px[x, y] = (190, 65, 185)
    # Dark outline + bright interior
    for y in range(8, 24):
        for x in range(8, 24):
            if x in (8, 23) or y in (8, 23):
                px[x, y] = (18, 11, 24)
            else:
                px[x, y] = (220, 60, 40)

    out = process_sprite(img, 32)

    assert out.mode == "RGBA"
    assert out.size == (32, 32)
    assert _alpha_values(out) == {0, 255}
    # No opaque magenta haze should remain anywhere in this sprite
    for y in range(32):
        for x in range(32):
            r, g, b, a = out.getpixel((x, y))
            if a == 255:
                assert not (r > 145 and b > 145 and g < 115), f"Fringe leaked at {(x, y)}: {(r, g, b, a)}"


def test_process_sprite_autocrops_centers_with_margin_and_nearest_scales():
    img = Image.new("RGB", (64, 64), (10, 210, 210))
    px = img.load()
    # Off-center 10x20 sprite at top-left (2..11, 2..21)
    for y in range(2, 22):
        for x in range(2, 12):
            if x in (2, 11) or y in (2, 21):
                px[x, y] = (18, 11, 24)
            else:
                px[x, y] = (60, 180, 90)

    for target in (32, 48):
        out = process_sprite(img, target)
        assert out.size == (target, target)
        assert _alpha_values(out) == {0, 255}
        # Uniform 1-px minimum margin around all four outer edges
        for i in range(target):
            assert out.getpixel((i, 0))[3] == 0
            assert out.getpixel((i, target - 1))[3] == 0
            assert out.getpixel((0, i))[3] == 0
            assert out.getpixel((target - 1, i))[3] == 0
        # Centered bounding box
        bbox = out.getbbox()
        assert bbox is not None
        left, top, right, bottom = bbox
        assert abs((left) - (target - right)) <= 1
        assert abs((top) - (target - bottom)) <= 1
        # Nearest-neighbor means only exact source colors appear
        opaque_colors = {
            out.getpixel((x, y))[:3]
            for y in range(target)
            for x in range(target)
            if out.getpixel((x, y))[3] == 255
        }
        assert opaque_colors == {(18, 11, 24), (60, 180, 90)}


def test_export_launcher_icons_creates_all_densities_and_round_mask(tmp_path: Path):
    src = Image.new("RGBA", (512, 512), (10, 8, 18, 255))
    # Bright center sigil
    for y in range(200, 312):
        for x in range(200, 312):
            src.putpixel((x, y), (255, 210, 80, 255))

    export_launcher_icons(src, tmp_path)

    expected = {
        "mipmap-mdpi": (48, 108),
        "mipmap-hdpi": (72, 162),
        "mipmap-xhdpi": (96, 216),
        "mipmap-xxhdpi": (144, 324),
        "mipmap-xxxhdpi": (192, 432),
    }
    for folder, (size, fg_size) in expected.items():
        square_path = tmp_path / folder / "ic_launcher.png"
        round_path = tmp_path / folder / "ic_launcher_round.png"
        fg_path = tmp_path / folder / "ic_launcher_foreground.png"
        assert square_path.exists()
        assert round_path.exists()
        assert fg_path.exists()

        sq = Image.open(square_path)
        rd = Image.open(round_path)
        fg = Image.open(fg_path)
        assert sq.size == (size, size)
        assert rd.size == (size, size)
        assert fg.size == (fg_size, fg_size)
        assert rd.mode == "RGBA"
        assert fg.mode == "RGBA"
        # Square keeps corners opaque from source; round and adaptive foreground mask corners to transparent
        assert sq.getpixel((0, 0))[3] == 255
        assert rd.getpixel((0, 0))[3] == 0
        assert rd.getpixel((size // 2, size // 2))[3] == 255
        assert fg.getpixel((0, 0))[3] == 0
        assert fg.getpixel((fg_size // 2, fg_size // 2))[3] == 255

    assert (tmp_path / "values" / "colors.xml").exists()
    assert (tmp_path / "mipmap-anydpi-v26" / "ic_launcher.xml").exists()
    assert (tmp_path / "mipmap-anydpi-v26" / "ic_launcher_round.xml").exists()
