#!/usr/bin/env python3
"""Découpe art/legacy-fantasy-high-forest/HUD/Base-01.png et produit les images de l'interface.

Usage (optionnel, les PNG générés sont déjà dans le dépôt) :
    pip install pillow
    python tools/build_ui_assets.py
Toutes les images sortent agrandies avec le plus proche voisin (pixels nets), dans
src/main/resources/ui/. Les tailles finales sont des multiples de SCALE = 3.
"""
from pathlib import Path

from PIL import Image, ImageEnhance, ImageOps

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "art/legacy-fantasy-high-forest/HUD/Base-01.png"
SPRITES = ROOT / "src/main/resources/sprites"
OUT = ROOT / "src/main/resources/ui"
SCALE = 3

sheet = Image.open(SRC).convert("RGBA")


def crop(x, y, w, h):
    return sheet.crop((x, y, x + w, y + h))


def mirror_tile(region, w, h):
    """Remplit w x h en répétant la région, une fois sur deux retournée (sans raccord visible)."""
    out = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    for j, y in enumerate(range(0, h, region.height)):
        for i, x in enumerate(range(0, w, region.width)):
            tile = region
            if i % 2:
                tile = ImageOps.mirror(tile)
            if j % 2:
                tile = ImageOps.flip(tile)
            out.paste(tile, (x, y))
    return out


def nine_slice(src, corner, w, h):
    sw, sh = src.size
    out = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    c = corner
    out.paste(mirror_tile(src.crop((c, c, sw - c, sh - c)), w - 2 * c, h - 2 * c), (c, c))
    out.paste(mirror_tile(src.crop((c, 0, sw - c, c)), w - 2 * c, c), (c, 0))
    out.paste(mirror_tile(src.crop((c, sh - c, sw - c, sh)), w - 2 * c, c), (c, h - c))
    out.paste(mirror_tile(src.crop((0, c, c, sh - c)), c, h - 2 * c), (0, c))
    out.paste(mirror_tile(src.crop((sw - c, c, sw, sh - c)), c, h - 2 * c), (w - c, c))
    out.paste(src.crop((0, 0, c, c)), (0, 0))
    out.paste(src.crop((sw - c, 0, sw, c)), (w - c, 0))
    out.paste(src.crop((0, sh - c, c, sh)), (0, h - c))
    out.paste(src.crop((sw - c, sh - c, sw, sh)), (w - c, h - c))
    return out


def save(img, name, scale=SCALE):
    img.resize((img.width * scale, img.height * scale), Image.NEAREST).save(OUT / name)


def build_flag_icon():
    """Petit drapeau d'arrivée 12x12 pixel art pour l'écran des résultats."""
    pattern = [
        "..##........",
        "..##RRRRRR..",
        "..##RRYYRR..",
        "..##RRRRRR..",
        "..##RRYYRR..",
        "..##RRRRRR..",
        "..##........",
        "..##........",
        "..##........",
        "..##........",
        ".####.......",
        "######......",
    ]
    colors = {
        "#": (0xEC, 0xE6, 0xD8, 255),
        "R": (0xD9, 0x38, 0x3A, 255),
        "Y": (0xFA, 0xCC, 0x15, 255),
    }
    img = Image.new("RGBA", (12, 12), (0, 0, 0, 0))
    for y, row in enumerate(pattern):
        for x, ch in enumerate(row):
            if ch in colors:
                img.putpixel((x, y), colors[ch])
    return img


OUT.mkdir(parents=True, exist_ok=True)

# Panneaux (tailles natives = pixels écran / 3).
parchment = crop(0, 0, 64, 64)
save(nine_slice(parchment, 5, 160, 82), "panel_home.png")     # 480 x 246
save(nine_slice(parchment, 5, 112, 62), "panel_pause.png")     # 336 x 186
save(nine_slice(parchment, 5, 180, 128), "panel_end.png")      # 540 x 384
save(nine_slice(parchment, 5, 300, 170), "panel_options.png")  # 900 x 510
save(nine_slice(crop(16, 224, 48, 48), 6, 164, 38), "plank_title.png")  # 492 x 114
save(nine_slice(crop(323, 203, 26, 26), 5, 134, 16), "field.png")       # 402 x 48

# Icônes agrandies x3 ou x4 pour rester nettes.
save(crop(50, 194, 12, 11), "icon_trophy.png", 4)
save(crop(4, 259, 8, 10), "icon_skull.png", 4)

coin_sheet = Image.open(SPRITES / "coin.png").convert("RGBA")
save(coin_sheet.crop((0, 0, 16, 16)), "icon_coin.png", 2)
diamond_img = Image.open(SPRITES / "diamond.png").convert("RGBA")
save(diamond_img, "icon_diamond.png", 2)
save(build_flag_icon(), "icon_distance.png", 2)
print("Images écrites dans", OUT)
