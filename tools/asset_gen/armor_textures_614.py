"""6.1.4 cat armor textures. Run from the repo root:  python tools/asset_gen/armor_textures_614.py

1. Back of the helmet (every cat_armor_*.png). The head box is 5x4x5 at texOffs 0,0, so its back face is u15..19 v5..8.
   It was empty in all twelve files, and fur showed through from behind. It gets the colours of the helmet's own top and
   side plates: a light rim, two rows of plate with a stud, and a dark lower edge. The leather overlay only holds the
   parts that are not dyed, so it gets the lower band and the stud.
2. Diamond front guards (cat_armor_diamond.png u40..47 v0..5, the front leg box). The upper half still had the blues of
   an older palette (#0284c7, #38bdf8), the lower plate has the armor's own cyan.
Idempotent: re-running gives identical files.
"""
import os
from collections import Counter

from PIL import Image

ROOT = os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", ".."))
ARMOR = os.path.join(ROOT, "src", "main", "resources", "assets", "kittytalents", "textures", "models", "armor")

BACK_X, BACK_Y = range(15, 20), range(5, 9)
STUD = (17, 6)
DIAMOND_GUARD = {(0x02, 0x84, 0xC7): (0x24, 0x9C, 0xA8), (0x38, 0xBD, 0xF8): (0x4D, 0xEE, 0xEA)}


def common(px, xs, ys, but=()):
    """The most used opaque colour in an area, or None."""
    seen = Counter(px[x, y] for x in xs for y in ys if px[x, y][3] and px[x, y] not in but)
    return seen.most_common(1)[0][0] if seen else None


def light(c):
    return 0.3 * c[0] + 0.59 * c[1] + 0.11 * c[2]


def helmet_back(name, img):
    px = img.load()
    if name == "cat_armor_leather_overlay.png":
        band = px[4, 8]
        stud = common(px, range(0, 15), range(5, 8), but=(band,))
        for x in BACK_X:
            px[x, 8] = band
        px[STUD] = stud
        return
    top = sorted({px[x, y] for x in range(5, 10) for y in range(0, 5) if px[x, y][3]}, key=light)
    dark, rim = top[0], top[-1]
    plate = common(px, range(5, 10), range(0, 5), but=(dark, rim)) or rim
    stud = px[2, 6] if px[2, 6][3] else rim
    for x in BACK_X:
        px[x, 5] = rim
        px[x, 6] = px[x, 7] = plate
        px[x, 8] = dark
    px[STUD] = stud


def diamond_guard(img):
    px = img.load()
    for x in range(40, 48):
        for y in range(0, 6):
            new = DIAMOND_GUARD.get(px[x, y][:3])
            if new and px[x, y][3]:
                px[x, y] = (*new, px[x, y][3])


for name in sorted(os.listdir(ARMOR)):
    if name.startswith("cat_armor_") and name.endswith(".png"):
        path = os.path.join(ARMOR, name)
        img = Image.open(path).convert("RGBA")
        helmet_back(name, img)
        if name == "cat_armor_diamond.png":
            diamond_guard(img)
        img.save(path)
        print("  wrote", name)
