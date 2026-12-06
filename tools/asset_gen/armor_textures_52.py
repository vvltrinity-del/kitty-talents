"""5.2 cat armor textures. Run from the repo root:  python tools/asset_gen/armor_textures_52.py

1. Helmet chin strap (every cat_armor_*.png). The strap was painted only on the helmet's underside (head box bottom
   face u10..14, row v4 = the front edge), while the side plates stop one row above the jaw (side faces' bottom row v8
   is transparent), so in game the strap floated under the chin. Each side now gets the strap's front-bottom pixel
   (right side u4 v8, left side u10 v8: the front column of each side face), joining the side plates to the strap.
2. Advanced Netherite (cat_armor_netherite_{iron,gold,emerald,diamond}.png). Made from Kitty Talents' own netherite cat
   armor; no art from that mod is copied, only its gem colours are matched. Studs and buckles take the bright colour,
   the dark trim bands the deep colour, and the dark seams across the plates the middle colour, like that mod's
   gem-inlaid netherite. The chin strap stays dark leather.
Idempotent: re-running gives identical files.
"""
import os

from PIL import Image

ROOT = os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", ".."))
ARMOR = os.path.join(ROOT, "src", "main", "resources", "assets", "kittytalents", "textures", "models", "armor")

# Head box (texOffs 0,0; 5x4x5): bottom face u10..15 v0..5 (v4 = front edge), right side u0..5 / left side u10..15
# v5..9 (u4 / u10 = front column, v8 = bottom row).
STRAP_SOURCE = (10, 4)
STRAP_NEW = [(4, 8), (10, 8)]
STRAP_ROW = [(x, 4) for x in range(10, 15)]

# Netherite cat armor palette (cat_armor_netherite.png).
STUD = {(210, 170, 75), (255, 193, 7)}
BAND = {(38, 28, 30), (20, 14, 16)}
SEAM = (27, 22, 23)

# (bright, middle, deep) per Advanced Netherite material.
GEMS = {
    "iron": ((255, 255, 255), (216, 216, 216), (140, 140, 146)),
    "gold": ((253, 245, 95), (233, 177, 21), (150, 85, 14)),
    "emerald": ((130, 246, 173), (24, 196, 84), (0, 96, 30)),
    "diamond": ((161, 251, 232), (40, 214, 195), (17, 114, 122)),
}


def chin_straps():
    for name in sorted(os.listdir(ARMOR)):
        if not name.startswith("cat_armor_") or not name.endswith(".png"):
            continue
        path = os.path.join(ARMOR, name)
        img = Image.open(path).convert("RGBA")
        px = img.load()
        strap = px[STRAP_SOURCE]
        if strap[3] == 0:
            print(f"  {name}: no strap on the helmet's underside, left as is")
            continue
        added = 0
        for xy in STRAP_NEW:
            if px[xy][3] == 0:
                px[xy] = strap
                added += 1
        if added:
            img.save(path)
        print(f"  {name}: {added} strap pixel(s) added")


def advanced_netherite():
    src = Image.open(os.path.join(ARMOR, "cat_armor_netherite.png")).convert("RGBA")
    w, h = src.size
    for gem, (bright, middle, deep) in GEMS.items():
        img = src.copy()
        px = img.load()
        sp = src.load()
        keep = set(STRAP_ROW) | set(STRAP_NEW)
        for y in range(h):
            for x in range(w):
                r, g, b, a = sp[x, y]
                if a == 0:
                    continue
                rgb = (r, g, b)
                if rgb in STUD:
                    px[x, y] = (*bright, a)
                elif rgb in BAND and (x, y) not in keep:
                    px[x, y] = (*deep, a)
                elif rgb == SEAM and is_horizontal_seam(sp, x, y, w):
                    px[x, y] = (*middle, a)
        out = os.path.join(ARMOR, f"cat_armor_netherite_{gem}.png")
        img.save(out)
        print(f"  wrote {os.path.basename(out)}")


def is_horizontal_seam(px, x, y, w):
    """A dark seam pixel that is part of a horizontal run (a plate edge or seam), not a vertical divider."""
    left = x > 0 and px[x - 1, y][:3] == SEAM and px[x - 1, y][3] > 0
    right = x < w - 1 and px[x + 1, y][:3] == SEAM and px[x + 1, y][3] > 0
    return left or right


if __name__ == "__main__":
    print("chin straps:")
    chin_straps()
    print("advanced netherite:")
    advanced_netherite()
