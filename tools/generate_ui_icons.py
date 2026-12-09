"""Generate all 11 crisp 16x16 pixel-art UI icons for Arcane Dungeon."""

from __future__ import annotations

from pathlib import Path
from PIL import Image

OUTLINE = (18, 11, 24, 255)  # #120B18


def _hex(code: str) -> tuple[int, int, int, int]:
    code = code.lstrip("#")
    return (int(code[0:2], 16), int(code[2:4], 16), int(code[4:6], 16), 255)


def _render_16(rows: list[str], palette: dict[str, tuple[int, int, int, int]]) -> Image.Image:
    if len(rows) != 16 or any(len(r) != 16 for r in rows):
        raise ValueError("All UI icons must be strictly 16x16")
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch == ".":
                continue
            px[x, y] = palette[ch]
    return img


def generate_all_icons(icons_dir: Path) -> list[Path]:
    icons_dir.mkdir(parents=True, exist_ok=True)

    specs: dict[str, tuple[list[str], dict[str, tuple[int, int, int, int]]]] = {
        "school_flame.png": (
            [
                ".......OO.......",
                "......OYYO......",
                ".....ORWYO......",
                ".....ORRYO..OO..",
                "....ORWWYO.ORYO.",
                "...OORWWYOORRYO.",
                "...ORYWWYYRRYO..",
                "..ORRYWWWWYYRO..",
                "..ORRYWWWWYYRO..",
                "..ORRYWWWWWWRO..",
                "..ORRYYWWWWYRO..",
                "...ORRRYYYYRO...",
                "...OORRRRRROO...",
                "....OORRRROO....",
                ".....OOOOOO.....",
                "................",
            ],
            {
                "O": OUTLINE,
                "R": _hex("#EA580C"),
                "Y": _hex("#FACC15"),
                "W": _hex("#FEF08A"),
            },
        ),
        "school_frost.png": (
            [
                ".......OO.......",
                "......OCCO......",
                "...OO.OCWO.OO...",
                "..OBCOOCWOOCBO..",
                "...OBCCWWCCBO...",
                "..OOOBCWWCBOOO..",
                ".OCCBCWWWWCBCCO.",
                "..OOOWWWWWWO.OO.",
                ".OCCBCWWWWCBCCO.",
                "..OOOBCWWCBOOO..",
                "...OBCCWWCCBO...",
                "..OBCOOCWOOCBO..",
                "...OO.OCWO.OO...",
                "......OCCO......",
                ".......OO.......",
                "................",
            ],
            {
                "O": OUTLINE,
                "B": _hex("#0284C7"),
                "C": _hex("#38BDF8"),
                "W": _hex("#E0F2FE"),
            },
        ),
        "school_nature.png": (
            [
                "..........OOOOO.",
                "........OOGLLGO.",
                "......OOGLLCCGO.",
                ".....OGGLLCGGO..",
                "....OGGLLCGGO...",
                "...OGGLLCGGO....",
                "...OGLLCCGO.....",
                "..OGGLLGGO......",
                "..OGGLGGO.......",
                "..OGDGGGO.......",
                "..OODDGO........",
                "...OODGO........",
                "..OODDO.........",
                ".OODDO..........",
                ".OOOO...........",
                "................",
            ],
            {
                "O": OUTLINE,
                "D": _hex("#15803D"),
                "G": _hex("#22C55E"),
                "L": _hex("#4ADE80"),
                "C": _hex("#DCFCE7"),
            },
        ),
        "school_storm.png": (
            [
                "........OOOOO...",
                ".......OYYYYO...",
                "......OYYWWYO...",
                ".....OYYWWYO....",
                "....OYYWWYO.....",
                "...OYYWWYYOOOO..",
                "..OYYWWWWWWWWYO.",
                "..OOGGYYWWWWYO..",
                ".....OYYWWYYO...",
                "....OYYWWYO.....",
                "....OYYWYO......",
                "...OYYWYO.......",
                "...OYYYO........",
                "..OYYYO.........",
                "..OOOO..........",
                "................",
            ],
            {
                "O": OUTLINE,
                "G": _hex("#D97706"),
                "Y": _hex("#FACC15"),
                "W": _hex("#FEF9C3"),
            },
        ),
        "school_shadow.png": (
            [
                ".....OOOOOO.....",
                "...OOPPPPPPOO...",
                "..OPLLWWWWLLPO..",
                ".OPLWPPPPPPWLPO.",
                ".OPLPPLLLLPPLPO.",
                ".OPLPLCCCCLPLPO.",
                ".OPLPLCWWCLPLPO.",
                ".OPLPLCCCCLPLPO.",
                ".OPLPPLLLLPPLPO.",
                "..OPLWPPPPWLPO..",
                "..OOPLLWWLLPOO..",
                "....OOPPPPOO....",
                "...OPLOOOOPLO...",
                "....OO....OO....",
                "................",
                "................",
            ],
            {
                "O": OUTLINE,
                "P": _hex("#6B21A8"),
                "L": _hex("#A855F7"),
                "W": _hex("#E9D5FF"),
                "C": _hex("#F0ABFC"),
            },
        ),
        "action_attack.png": (
            [
                "............OOO.",
                "...........OWWCO",
                "..........OWWCCO",
                ".........OWWCCOO",
                "........OWWCCOO.",
                ".......OWWCCOO..",
                "..OO..OWWCCOO...",
                ".OGGOOWWCCOO....",
                "..OGGWWCCOO.....",
                "...OGGCOOO......",
                "..OGBGGO........",
                ".OGBGOOGGO......",
                ".OBBO..OO.......",
                ".OOO............",
                "................",
                "................",
            ],
            {
                "O": OUTLINE,
                "C": _hex("#94A3B8"),
                "W": _hex("#F8FAFC"),
                "G": _hex("#F59E0B"),
                "B": _hex("#78350F"),
            },
        ),
        "action_special.png": (
            [
                ".......OO.......",
                "......OYYO......",
                "......OWWO......",
                ".....OYWWYO.....",
                "..OOOOYWWYOOOO..",
                ".OYYYYWWWWYYYYO.",
                "..OYYWWWWWWYYO..",
                "...OYWWCCWWYO...",
                "...OYWWCCWWYO...",
                "..OYYWWWWWWYYO..",
                ".OYYYYWWWWYYYYO.",
                "..OOOOYWWYOOOO..",
                ".....OYWWYO.....",
                "......OWWO......",
                "......OYYO......",
                ".......OO.......",
            ],
            {
                "O": OUTLINE,
                "Y": _hex("#F59E0B"),
                "W": _hex("#FEF08A"),
                "C": _hex("#FFFFFF"),
            },
        ),
        "action_seal.png": (
            [
                ".....OOOOOO.....",
                "...OOPPPPPPOO...",
                "..OPPLLLLLLPPO..",
                ".OPPLCCCCCCLPPO.",
                ".OPLCWWWWWWCLPO.",
                ".OPLCWGGGGWCLPO.",
                ".OPLCWGGGGWCLPO.",
                ".OPLCWWWWWWCLPO.",
                ".OPPLCCCCCCLPPO.",
                "..OPPLLLLLLPPO..",
                "..OOGGGGGGGGOO..",
                "...OOGGGGGGOO...",
                "....OOGGGGOO....",
                ".....OOOOOO.....",
                "................",
                "................",
            ],
            {
                "O": OUTLINE,
                "P": _hex("#6D28D9"),
                "L": _hex("#A78BFA"),
                "C": _hex("#38BDF8"),
                "W": _hex("#E0F2FE"),
                "G": _hex("#FACC15"),
            },
        ),
        "action_party.png": (
            [
                ".......OO.......",
                "......OCCO......",
                ".....OCCWCO.....",
                "..OOOOCCWCO.....",
                ".OCCCCCCWCCOOOO.",
                ".OCWWWWWWCCCCCO.",
                "..OOOOCCWCOOOO..",
                "......OCCO......",
                "......OGGO......",
                "..OOOOGYYGOOOO..",
                ".OGGGGGWWYYYYGO.",
                ".OGYYYYWWGGGGGO.",
                ".....OGYYGOOOO..",
                ".....OGYYGO.....",
                "......OGGO......",
                ".......OO.......",
            ],
            {
                "O": OUTLINE,
                "C": _hex("#0EA5E9"),
                "W": _hex("#E0F2FE"),
                "G": _hex("#16A34A"),
                "Y": _hex("#4ADE80"),
            },
        ),
        "icon_rune.png": (
            [
                "......OOOO......",
                ".....OSSSSO.....",
                "....OSLLLLSO....",
                "...OSLLCCLLSO...",
                "...OSLCWWCLSO...",
                "..OSLLCWWCLLSO..",
                "..OSLCCCCCCLSO..",
                "..OSLLCWWCLLSO..",
                "..OSLLCWWCLLSO..",
                "..OSLCWWWWCLSO..",
                "...OSLLCCLLSO...",
                "...OSSLLLLSSO...",
                "....OSSSSSSO....",
                ".....OOOOOO.....",
                "................",
                "................",
            ],
            {
                "O": OUTLINE,
                "S": _hex("#475569"),
                "L": _hex("#64748B"),
                "C": _hex("#38BDF8"),
                "W": _hex("#E0F2FE"),
            },
        ),
        "icon_elixir.png": (
            [
                "......OOOO......",
                "......OBBO......",
                "......OBBO......",
                ".....OCCCCO.....",
                "......OCCO......",
                ".....OCCWCO.....",
                "....OCCWWCCO....",
                "...OCRWWWWCCO...",
                "...ORRRRRRRRO...",
                "..ORRRRRRRRRRO..",
                "..ORRYRRRRRRRO..",
                "..ORRRRRRRRRRO..",
                "...ORRRRRRRRO...",
                "....OORRRROO....",
                ".....OOOOOO.....",
                "................",
            ],
            {
                "O": OUTLINE,
                "B": _hex("#B45309"),
                "C": _hex("#CBD5E1"),
                "W": _hex("#FFFFFF"),
                "R": _hex("#EF4444"),
                "Y": _hex("#FCA5A5"),
            },
        ),
    }

    written: list[Path] = []
    for filename, (rows, palette) in specs.items():
        out_path = icons_dir / filename
        _render_16(rows, palette).save(out_path, format="PNG")
        written.append(out_path)
    return written


def main() -> None:
    root = Path(__file__).resolve().parent.parent
    icons_dir = root / "app" / "src" / "main" / "assets" / "icons"
    written = generate_all_icons(icons_dir)
    print(f"Generated {len(written)} 16x16 UI icons into {icons_dir}")


if __name__ == "__main__":
    main()
