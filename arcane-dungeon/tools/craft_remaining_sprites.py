"""High-craft 16-bit pixel art generator for the 8 remaining sprites and Wear OS app icon."""

from __future__ import annotations

from pathlib import Path
from PIL import Image

MAGENTA = (255, 0, 255, 255)
OUTLINE = (18, 11, 24, 255)  # #120B18


def _hex(code: str) -> tuple[int, int, int, int]:
    code = code.lstrip("#")
    return (int(code[0:2], 16), int(code[2:4], 16), int(code[4:6], 16), 255)


def _render_grid(
    rows: list[str],
    palette: dict[str, tuple[int, int, int, int]],
    bg: tuple[int, int, int, int] = MAGENTA,
    scale: int = 16,
    pad: int = 1,
) -> Image.Image:
    height = len(rows)
    width = len(rows[0])
    for idx, row in enumerate(rows):
        if len(row) != width:
            raise ValueError(f"Row {idx} has length {len(row)}, expected {width}")
    img = Image.new("RGBA", (width + 2 * pad, height + 2 * pad), bg)
    px = img.load()
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch == ".":
                continue
            if ch not in palette:
                raise KeyError(f"Unknown palette key '{ch}' at ({x}, {y})")
            px[x + pad, y + pad] = palette[ch]
    if scale > 1:
        return img.resize((img.width * scale, img.height * scale), Image.Resampling.NEAREST)
    return img


def craft_living_tome() -> Image.Image:
    palette = {
        "O": OUTLINE,
        "1": _hex("#2E1647"),  # deep leather
        "2": _hex("#4B2675"),  # mid leather
        "3": _hex("#6E3BA8"),  # bright leather
        "g": _hex("#B45309"),  # dark gold
        "G": _hex("#FACC15"),  # bright gold
        "Y": _hex("#FEF08A"),  # gold highlight
        "p": _hex("#A89882"),  # parchment shadow
        "P": _hex("#DFD2BC"),  # parchment mid
        "W": _hex("#FAF3E6"),  # parchment bright
        "i": _hex("#5B4D42"),  # ink line
        "m": _hex("#A21CAF"),  # rune magenta-violet
        "M": _hex("#E879F9"),  # rune glow
        "C": _hex("#FDF4FF"),  # rune white core
    }
    rows = [
        "..............................",
        ".............OOOO.............",
        "............OMCCMO............",
        "...........OMCCCCMO...........",
        "............OMCCMO............",
        "....OOOO.....OOOO.....OOOO....",
        "...OYYYYO............OYYYYO...",
        "..OG12332O..OOOOOO..O23321GO..",
        "..O123WWP1OO123321OO1PWW321O..",
        "..O12WPPPW12PWppWP21WPPPW21O..",
        "..O12WPiiWPWWpMMpWWPWiiPW21O..",
        "..O12WPPPPWWWWMMWWWWPPPPW21O..",
        "..O12WPiiiWPWmCCmWPWiiiPW21O..",
        "..O12WPPPPWWmCCCCmWWPPPPW21O..",
        "..O12WPiiWPWWmCCmWWPWiiPW21O..",
        "..O12WPPPPWWpMMMMpWWPPPPW21O..",
        "..O12WPiiiWPppMMppWPiiiPW21O..",
        "..O12WPPPPWWWWppWWWWPPPPW21O..",
        "..O12WPPPPWWPPPPPPWWPPPPW21O..",
        "..OG12PPPWWP122221PWWPPP21GO..",
        "...O1222221O1gGGg1O1222221O...",
        "....OOOOOOO.O1GG1O.OOOOOOO....",
        "............O1221O............",
        "...........OmO..OmO...........",
        "..........OMMO..OMMO..........",
        "..........OmO....OmO..........",
        "...........O......O...........",
        "........OO..........OO........",
        ".......OMMO........OMMO.......",
        "........OO..........OO........",
    ]
    return _render_grid(rows, palette, scale=16, pad=1)


def craft_rune_wolf() -> Image.Image:
    palette = {
        "O": OUTLINE,
        "1": _hex("#162040"),  # midnight shadow fur
        "2": _hex("#243466"),  # dark navy fur
        "3": _hex("#384E8F"),  # mid blue fur
        "4": _hex("#5A78C7"),  # fur highlight
        "g": _hex("#CA8A04"),  # amber gold
        "Y": _hex("#FACC15"),  # bright lightning rune
        "W": _hex("#FEF9C3"),  # electric core
        "e": _hex("#94A3B8"),  # claw/fang
    }
    rows = [
        "..............................",
        ".......OO....OO...............",
        "......O34O..O43O..............",
        "......O23O..O32O..............",
        ".....O233OOOO332O.............",
        "....O234322223432O............",
        "...O23322YWWY22332O...........",
        "..O2322222YY2222332O..........",
        ".O122WW2222222223432O.........",
        "O12222223443322223432O....OO..",
        "O12e2e2O34443222223322O..OYYO.",
        ".OOOOOO.O23322YY2223322OOYWWYO",
        "........O1222YWWY222333222YYO.",
        "........O12222YY22222343322O..",
        ".......O123322222YY2223432O...",
        ".......O12322222YWWY22232O....",
        "......O1232211122YY222232O....",
        "......O1221O.O1111222232O.....",
        ".....O1221O...OOOOO12222O.....",
        ".....O121O........O122121O....",
        "....O121O.........O121O121O...",
        "....O12O..........O12O.O12O...",
        "....O22O..........O22O..O22O..",
        "...O2e2O.........O2e2O..O2e2O.",
        "...OOOOO.........OOOOO..OOOOO.",
        "..............................",
        "..............................",
        "..............................",
        "..............................",
        "..............................",
    ]
    return _render_grid(rows, palette, scale=16, pad=1)


def craft_thorn_sentinel() -> Image.Image:
    palette = {
        "O": OUTLINE,
        "1": _hex("#2D1C14"),  # deep bark
        "2": _hex("#4A2F21"),  # dark bark
        "3": _hex("#6B4530"),  # mid bark
        "4": _hex("#8C5E42"),  # bark highlight
        "d": _hex("#14532D"),  # dark emerald
        "G": _hex("#16A34A"),  # mid emerald leaf
        "L": _hex("#4ADE80"),  # bright leaf
        "C": _hex("#DCFCE7"),  # leaf highlight/eye
        "t": _hex("#78350F"),  # thorn spine
    }
    rows = [
        "..............................",
        ".......OO............OO....OO.",
        "......O32O...OOOO...O23O..Ot4O",
        ".......O23O.O3443O.O32O...O32O",
        "......OO123O234432O321O...O21O",
        ".....O12322211111122321O..O32O",
        "....O123211OCC11CCO11231O.O21O",
        "....O1221111112211111221O.O32O",
        "...Ot1222111234432111222tOO21O",
        "..O12343222234443222223432232O",
        ".O123322Oddd23332222223322O21O",
        ".O1221OdGGLLd2322dGd22211OO21O",
        "O1221OdGLCCLGd22dGLGd2221O.OOO",
        "O121OdGLLLLLGdd22dGd22221O....",
        ".OOO.OdGGLLGGdd222222221O.....",
        ".....OdGLLLLGdd22222221O......",
        ".....OdGGLGGGd22233221O.......",
        "......OdGGGGd222344321O.......",
        "......OdGGGd22111112321O......",
        ".......Oddd221O...O12321O.....",
        "........OOO21O.....O1221O.....",
        ".......O12321O.....O12321O....",
        "......O123321O.....O123321O...",
        "......O12221O.......O12221O...",
        ".....O12321O........O12321O...",
        ".....O12221O........O12221O...",
        "....O112211O........O112211O..",
        "....OOOOOOOO........OOOOOOOO..",
        "..............................",
        "..............................",
    ]
    return _render_grid(rows, palette, scale=16, pad=1)


def craft_amber_golem() -> Image.Image:
    palette = {
        "O": OUTLINE,
        "1": _hex("#1F2937"),  # deep slate
        "2": _hex("#374151"),  # dark stone
        "3": _hex("#4B5563"),  # mid stone
        "4": _hex("#6B7280"),  # light stone
        "5": _hex("#9CA3AF"),  # stone highlight
        "a": _hex("#B45309"),  # deep amber
        "A": _hex("#F59E0B"),  # glowing amber
        "Y": _hex("#FCD34D"),  # bright amber
        "W": _hex("#FEF3C7"),  # molten core
    }
    rows = [
        "..............................",
        "..........OOOOOOOOOO..........",
        ".........O3455555543O.........",
        "........O344333333443O........",
        ".......O23321111112332O.......",
        ".......O2321aAAYYAA1232O......",
        ".......O23211AWWWWA1232O......",
        "....OOOO233211aaaa12332OOOO...",
        "...O34543222222222222234543O..",
        "..O3454332aAA222222AAa233453O.",
        ".O2344322aYWWa2222aWWYa223442O",
        ".O23322222aAA2aAAa2AAa2222332O",
        "O2343211O2222aAWWAa2222O11234O",
        "O234321O.O22aYWWWWYa22O.O1234O",
        "O233211O.O22aYWWWWYa22O.O1123O",
        "O2aAY21O.O222aAWWAa222O.O1YAaO",
        "O2AYW21O.O2222aAAa2222O.O1WYAO",
        "O23aA21O..O2332222332O..O1Aa3O",
        ".O23321O..O2343223432O..O1233O",
        ".O12211O..O2332112332O..O1122O",
        "..OOOOO..O23321OO12332O..OOOO.",
        ".........O2321O..O1232O.......",
        "........O23321O..O12332O......",
        "........O2321O....O1232O......",
        ".......O23432O....O23432O.....",
        ".......O23332O....O23332O.....",
        "......O122221O....O122221O....",
        "......OOOOOOOO....OOOOOOOO....",
        "..............................",
        "..............................",
    ]
    return _render_grid(rows, palette, scale=16, pad=1)


def craft_storm_conjurer() -> Image.Image:
    palette = {
        "O": OUTLINE,
        "1": _hex("#1E1B4B"),  # midnight indigo
        "2": _hex("#312E81"),  # deep indigo
        "3": _hex("#4338CA"),  # bright indigo
        "4": _hex("#6366F1"),  # highlight indigo
        "g": _hex("#B45309"),  # dark gold trim
        "G": _hex("#FBBF24"),  # gold trim
        "s": _hex("#0E7490"),  # cyan shadow
        "C": _hex("#67E8F9"),  # cyan eye / spark
        "Y": _hex("#FDE047"),  # lightning yellow
        "W": _hex("#FFFFFF"),  # lightning core
    }
    rows = [
        "..............OO..............",
        ".............O34O.............",
        "............O234O.............",
        "...........O23432O............",
        "..........O234322O............",
        ".........O23332221O...........",
        "........O234322221O...........",
        ".....OOOOgGGGGGGgOOOO.........",
        "....O2343222222223432O........",
        ".....OOOO11111111OOOO.........",
        "........O11CC11CC11O..........",
        "........O1111111111O..........",
        ".......O23gGGGGGGg32O.........",
        "......O23432222223432O....OO..",
        ".....O2343221111223432O..OYYO.",
        "....O233221O2332O122332OOYWWYO",
        "...O232211O234432O1122YYWWCCWO",
        "...O1gGG1O.O2332O.OGGYYWWCCWYO",
        "....OOOO...O2332O..OOOYWWCCYO.",
        "..........O234432O....OYYWYO..",
        ".........O23433432O....OOOO...",
        ".........O23322332O...........",
        "........O2343223432O..........",
        "........O2332222332O..........",
        ".......O234322223432O.........",
        ".......O2332gGGg2332O.........",
        "......O12221gGGg12221O........",
        "......O11111OOOO11111O........",
        ".......OOOOO....OOOOO.........",
        "..............................",
    ]
    return _render_grid(rows, palette, scale=16, pad=1)


def craft_shade_knight() -> Image.Image:
    palette = {
        "O": OUTLINE,
        "1": _hex("#16192B"),  # void shadow
        "2": _hex("#2A304D"),  # dark steel
        "3": _hex("#434C75"),  # mid steel
        "4": _hex("#6B77A8"),  # steel highlight
        "p": _hex("#581C87"),  # dark violet cape/blade
        "P": _hex("#9333EA"),  # glowing violet
        "L": _hex("#C084FC"),  # bright ether
        "W": _hex("#F5D0FE"),  # spectral core
    }
    rows = [
        ".......OO............OO.......",
        "......O43O..........O34O......",
        ".....O342O..OOOOOO..O243O.....",
        ".....O232OO23444432OO232O.....",
        "......O2322343223432232O......",
        ".......OO233211112332OO.......",
        "........O2321LWW11LWW1O.......",
        "........O2321111111111O.......",
        ".........OO2321111232OO.......",
        "......OOOOO2343223432OOOO.....",
        ".....O3443223443344322344O....",
        "....O234322123444432122343O...",
        "....O23321O.O233332O.O1232O...",
        "...O12211O..O234432O..O122O...",
        "...O221O...Op233332pO..O342O..",
        "...O32O...Opp234432ppO..O34O..",
        "....OO...Oppp233332pppO.OpLO..",
        "........Oppp23222232pppOOWLO..",
        "........Oppp12222221pppOOPLO..",
        ".........Opp11222211ppO.OPLO..",
        ".........Oppp111111pppO.OPLO..",
        "..........Opp1pp1pp1pO..OPLO..",
        "..........Op1O.Op1O.O...OPLO..",
        "...........OO...OO......OPLO..",
        ".........................OPLO.",
        "..........................OPLO",
        "..........................OPLO",
        "...........................OPO",
        "............................OO",
        "..............................",
    ]
    return _render_grid(rows, palette, scale=16, pad=1)


def craft_elder_stag_boss() -> Image.Image:
    """46x46 mystical spectral stag boss with glowing emerald crystal antlers."""
    palette = {
        "O": OUTLINE,
        "1": _hex("#0F3D38"),  # deep spectral teal
        "2": _hex("#16655B"),  # dark teal body
        "3": _hex("#229988"),  # mid teal
        "4": _hex("#5EEAD4"),  # bright spectral teal
        "b": _hex("#3B281B"),  # dark antler wood
        "B": _hex("#6B4C35"),  # mid antler wood
        "d": _hex("#14532D"),  # deep moss
        "G": _hex("#16A34A"),  # emerald moss/crystal
        "L": _hex("#4ADE80"),  # bright crystal
        "W": _hex("#ECFDF5"),  # luminous core
    }
    w, h = 46, 46
    grid = [["." for _ in range(w)] for _ in range(h)]

    def put(x: int, y: int, ch: str) -> None:
        if 0 <= x < w and 0 <= y < h:
            grid[y][x] = ch

    def fill_ellipse(cx: float, cy: float, rx: float, ry: float, ch: str) -> None:
        for y in range(h):
            for x in range(w):
                if ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2 <= 1.0:
                    grid[y][x] = ch

    def draw_line(x0: int, y0: int, x1: int, y1: int, ch: str, thick: int = 1) -> None:
        steps = max(abs(x1 - x0), abs(y1 - y0), 1) * 2
        for i in range(steps + 1):
            t = i / steps
            px = round(x0 + (x1 - x0) * t)
            py = round(y0 + (y1 - y0) * t)
            for dy in range(-(thick // 2), (thick + 1) // 2):
                for dx in range(-(thick // 2), (thick + 1) // 2):
                    put(px + dx, py + dy, ch)

    def draw_crystal(cx: int, cy: int) -> None:
        for dy, row in [(-2, "L"), (-1, "GLW"), (0, "GLWWL"), (1, "GLG"), (2, "d")]:
            off = len(row) // 2
            for dx, c in enumerate(row):
                put(cx + dx - off, cy + dy, c)

    # Rear legs & tail
    draw_line(29, 29, 32, 41, "1", thick=2)
    draw_line(30, 30, 32, 40, "2", thick=1)
    draw_line(34, 28, 37, 42, "1", thick=2)
    draw_line(34, 29, 37, 41, "3", thick=1)
    # Spectral tail
    fill_ellipse(39, 25, 3.2, 2.2, "3")
    fill_ellipse(40, 24, 2.0, 1.4, "4")

    # Torso & spectral rib highlights
    fill_ellipse(27, 27, 10.5, 6.2, "2")
    fill_ellipse(27, 25, 8.8, 4.0, "3")
    fill_ellipse(26, 23, 5.5, 2.2, "4")
    # Moss mantle over shoulders & back
    fill_ellipse(21, 22, 6.5, 4.2, "d")
    fill_ellipse(20, 21, 5.2, 3.0, "G")
    fill_ellipse(19, 20, 3.0, 1.8, "L")

    # Front legs (proud stance)
    draw_line(19, 29, 17, 42, "1", thick=2)
    draw_line(19, 30, 17, 41, "3", thick=1)
    draw_line(23, 30, 23, 42, "1", thick=2)
    draw_line(23, 30, 23, 41, "2", thick=1)
    # Glowing hooves
    for hx in (17, 23, 32, 37):
        put(hx, 42, "L")
        put(hx - 1, 42, "G")

    # Neck & chest tuft
    draw_line(18, 24, 15, 16, "2", thick=5)
    draw_line(17, 23, 15, 16, "3", thick=3)
    fill_ellipse(16, 25, 3.5, 3.0, "G")
    fill_ellipse(15, 24, 2.0, 1.8, "L")

    # Head & snout facing left
    fill_ellipse(13, 15, 4.5, 3.3, "3")
    fill_ellipse(10, 16, 2.8, 1.8, "2")
    put(8, 16, "1")  # nose
    put(14, 12, "3")  # ear
    put(15, 11, "4")
    # Spectral eye + forehead rune
    put(11, 14, "W")
    put(12, 14, "L")
    put(13, 13, "W")

    # Great branching antlers
    draw_line(14, 12, 9, 4, "b", thick=2)
    draw_line(14, 12, 10, 5, "B", thick=1)
    draw_line(11, 8, 5, 6, "B", thick=1)
    draw_line(12, 10, 14, 4, "B", thick=1)
    draw_line(16, 12, 24, 3, "b", thick=2)
    draw_line(16, 12, 23, 4, "B", thick=1)
    draw_line(20, 8, 22, 2, "B", thick=1)
    draw_line(22, 6, 28, 5, "B", thick=1)
    draw_line(18, 10, 27, 9, "B", thick=1)

    # Faceted emerald crystals hanging & blooming on antlers
    for cx, cy in ((5, 6), (9, 4), (14, 4), (22, 2), (28, 5), (27, 9)):
        draw_crystal(cx, cy)

    # Floating moss/mist wisps near hooves
    for wx, wy in ((12, 42), (14, 43), (27, 43), (41, 41)):
        put(wx, wy, "L")
        put(wx + 1, wy, "G")

    # Auto-add dark #120B18 outline around all non-empty pixels
    outlined = [row[:] for row in grid]
    for y in range(h):
        for x in range(w):
            if grid[y][x] == ".":
                has_neighbor = any(
                    0 <= x + dx < w and 0 <= y + dy < h and grid[y + dy][x + dx] != "."
                    for dy in (-1, 0, 1)
                    for dx in (-1, 0, 1)
                    if not (dx == 0 and dy == 0)
                )
                if has_neighbor:
                    outlined[y][x] = "O"

    rows = ["".join(r) for r in outlined]
    return _render_grid(rows, palette, scale=16, pad=1)


def craft_astral_archmage_boss() -> Image.Image:
    """46x46 Abyss Archmage sovereign boss with starry purple-gold cloak and rune ring."""
    palette = {
        "O": OUTLINE,
        "1": _hex("#170C2B"),  # abyss void
        "2": _hex("#2E1657"),  # deep astral purple
        "3": _hex("#4C1D95"),  # royal purple cloak
        "4": _hex("#7C3AED"),  # bright violet
        "5": _hex("#A78BFA"),  # lavender highlight
        "g": _hex("#B45309"),  # dark gold
        "G": _hex("#F59E0B"),  # bright gold
        "Y": _hex("#FDE047"),  # star gold
        "W": _hex("#FFFBEB"),  # astral white star
        "C": _hex("#E879F9"),  # arcane magenta-violet rune
    }
    w, h = 46, 46
    grid = [["." for _ in range(w)] for _ in range(h)]

    def put(x: int, y: int, ch: str) -> None:
        if 0 <= x < w and 0 <= y < h:
            grid[y][x] = ch

    def fill_ellipse(cx: float, cy: float, rx: float, ry: float, ch: str) -> None:
        for y in range(h):
            for x in range(w):
                if ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2 <= 1.0:
                    grid[y][x] = ch

    # Starry outer cloak silhouette (wide bottom, flowing)
    for y in range(16, 42):
        half_w = 5 + int((y - 16) * 0.45)
        for x in range(23 - half_w, 23 + half_w + 1):
            if abs(x - 23) >= half_w - 1:
                put(x, y, "g" if y % 3 == 0 else "2")
            elif abs(x - 23) <= 2:
                put(x, y, "1")
            else:
                put(x, y, "3" if (x + y) % 2 == 0 else "2")
    # Jagged cloak hem
    for x in range(8, 39):
        if x % 3 == 0:
            put(x, 42, "2")
            put(x, 43, "4")
        elif x % 3 == 1:
            put(x, 42, "G")

    # Starfield inside cloak
    for sx, sy in ((15, 25), (18, 31), (13, 36), (29, 24), (31, 33), (27, 38), (19, 39)):
        put(sx, sy, "Y")
    for sx, sy in ((16, 29), (28, 28), (14, 32), (32, 37)):
        put(sx, sy, "W")

    # Inner royal tabard & golden runes
    for y in range(18, 39):
        for x in range(20, 27):
            put(x, y, "2" if x in (20, 26) else "3")
        if y % 4 == 0:
            put(23, y, "Y")
            put(22, y, "G")
            put(24, y, "G")

    # Ornate golden pauldrons
    fill_ellipse(14, 19, 4.2, 3.0, "g")
    fill_ellipse(14, 18, 3.2, 2.0, "G")
    fill_ellipse(14, 17, 1.5, 1.0, "Y")
    fill_ellipse(32, 19, 4.2, 3.0, "g")
    fill_ellipse(32, 18, 3.2, 2.0, "G")
    fill_ellipse(32, 17, 1.5, 1.0, "Y")

    # Hooded head + horned sovereign crown
    fill_ellipse(23, 13, 4.8, 5.2, "2")
    fill_ellipse(23, 13, 3.5, 4.0, "1")
    # Crown horns & jewel
    for y in range(4, 10):
        put(19, y, "G" if y > 5 else "Y")
        put(27, y, "G" if y > 5 else "Y")
    put(23, 6, "Y")
    put(23, 7, "W")
    put(23, 8, "C")
    put(22, 8, "G")
    put(24, 8, "G")
    # Glowing astral eyes
    put(21, 13, "Y")
    put(21, 14, "W")
    put(25, 13, "Y")
    put(25, 14, "W")

    # Raised arms & arcane staff on left
    for y in range(10, 42):
        put(8, y, "g" if y % 2 == 0 else "2")
        put(9, y, "G" if y % 4 == 0 else "3")
    # Staff astral crescent & star
    fill_ellipse(8, 8, 3.0, 3.0, "G")
    fill_ellipse(8, 8, 1.8, 1.8, "C")
    put(8, 8, "W")
    # Right hand channeling sigil
    fill_ellipse(36, 17, 2.2, 2.2, "4")
    put(36, 17, "W")

    # Floating ring of glowing arcane runes around the boss
    rune_spots = [
        (23, 2, "Y"),
        (34, 5, "C"),
        (41, 13, "Y"),
        (42, 24, "C"),
        (39, 34, "Y"),
        (5, 22, "C"),
        (4, 32, "Y"),
        (13, 4, "C"),
    ]
    for rx, ry, col in rune_spots:
        put(rx, ry, "W")
        put(rx - 1, ry, col)
        put(rx + 1, ry, col)
        put(rx, ry - 1, col)
        put(rx, ry + 1, col)

    # Auto-add dark #120B18 outline around all non-empty pixels
    outlined = [row[:] for row in grid]
    for y in range(h):
        for x in range(w):
            if grid[y][x] == ".":
                has_neighbor = any(
                    0 <= x + dx < w and 0 <= y + dy < h and grid[y + dy][x + dx] != "."
                    for dy in (-1, 0, 1)
                    for dx in (-1, 0, 1)
                    if not (dx == 0 and dy == 0)
                )
                if has_neighbor:
                    outlined[y][x] = "O"

    rows = ["".join(r) for r in outlined]
    return _render_grid(rows, palette, scale=16, pad=1)


def craft_ic_launcher_source() -> Image.Image:
    """512x512 crisp pixel-art arcane grimoire & runic sigil emblem on #0A0812."""
    bg = _hex("#0A0812")
    palette = {
        ".": bg,
        "O": _hex("#120B18"),
        "a": _hex("#1A1330"),  # inner halo dark
        "b": _hex("#2E1B5B"),  # deep arcane ring
        "V": _hex("#6D28D9"),  # violet ring
        "v": _hex("#A855F7"),  # bright violet
        "g": _hex("#92400E"),  # dark gold
        "G": _hex("#F59E0B"),  # gold sigil
        "Y": _hex("#FDE047"),  # bright gold
        "W": _hex("#FFFBEB"),  # star white
        "l": _hex("#4C1D95"),  # book leather dark
        "L": _hex("#7C3AED"),  # book leather mid
        "p": _hex("#C7B8A1"),  # parchment shadow
        "P": _hex("#FAF3E6"),  # parchment light
        "c": _hex("#06B6D4"),  # arcane cyan crystal
        "C": _hex("#A5F3FC"),  # bright cyan crystal
    }
    size = 64
    grid = [["." for _ in range(size)] for _ in range(size)]
    cx, cy = 31.5, 31.5

    def put(x: int, y: int, ch: str) -> None:
        if 0 <= x < size and 0 <= y < size:
            grid[y][x] = ch

    # Circular arcane aura + double runic sigil ring well inside safe-zone (radius <= 22)
    for y in range(size):
        for x in range(size):
            d = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5
            if d <= 22.5:
                grid[y][x] = "a"
            if 20.5 <= d <= 22.2:
                grid[y][x] = "G" if (x + y) % 2 == 0 else "g"
            if 17.5 <= d <= 18.6:
                grid[y][x] = "V" if (x * y) % 3 != 0 else "v"

    # 8 cardinal/ordinal rune notches on the gold ring
    for rx, ry in (
        (31, 10), (32, 10), (31, 53), (32, 53),
        (10, 31), (10, 32), (53, 31), (53, 32),
        (16, 16), (47, 16), (16, 47), (47, 47),
    ):
        put(rx, ry, "Y")

    # Open pixel-art grimoire centered at (19..44, 24..40)
    for y in range(24, 41):
        for x in range(19, 45):
            if y in (24, 40) or x in (19, 44):
                put(x, y, "O")
            elif x in (20, 43) or y == 39:
                put(x, y, "l")
            elif x in (21, 42):
                put(x, y, "L")
            elif x in (31, 32):
                put(x, y, "p")
            else:
                put(x, y, "P" if y < 37 else "p")

    # Gold corner clasps on grimoire
    for gx, gy in ((19, 24), (20, 24), (43, 24), (44, 24), (19, 40), (44, 40)):
        put(gx, gy, "G")
    put(31, 41, "g")
    put(32, 41, "g")
    put(31, 42, "G")
    put(32, 42, "G")

    # Page runes
    for y in (28, 31, 34):
        for x in range(23, 29):
            put(x, y, "b")
        for x in range(35, 41):
            put(x, y, "b")

    # Levitating glowing cyan-gold arcane crystal diamond above the center spine
    crystal = [
        "..O..",
        ".OcO.",
        "OcCWO",
        "OcCCO",
        ".OcO.",
        "..O..",
    ]
    for dy, row in enumerate(crystal):
        for dx, ch in enumerate(row):
            if ch != ".":
                put(29 + dx, 17 + dy, ch)

    # Sparkle stars inside safe-zone
    for sx, sy in ((22, 16), (41, 16), (17, 29), (46, 29), (24, 46), (39, 46)):
        put(sx, sy, "W")
        put(sx - 1, sy, "Y")
        put(sx + 1, sy, "Y")

    rows = ["".join(r) for r in grid]
    return _render_grid(rows, palette, bg=bg, scale=8, pad=0)


def main() -> None:
    root = Path(__file__).resolve().parent.parent
    raw_dir = root / "art" / "raw"
    raw_dir.mkdir(parents=True, exist_ok=True)

    generators = {
        "living_tome.png": craft_living_tome,
        "rune_wolf.png": craft_rune_wolf,
        "thorn_sentinel.png": craft_thorn_sentinel,
        "amber_golem.png": craft_amber_golem,
        "storm_conjurer.png": craft_storm_conjurer,
        "shade_knight.png": craft_shade_knight,
        "elder_stag_boss.png": craft_elder_stag_boss,
        "astral_archmage_boss.png": craft_astral_archmage_boss,
        "ic_launcher_source.png": craft_ic_launcher_source,
    }

    for filename, fn in generators.items():
        out_path = raw_dir / filename
        img = fn()
        img.save(out_path, format="PNG")
        print(f"Crafted {out_path} ({img.size})")


if __name__ == "__main__":
    main()
