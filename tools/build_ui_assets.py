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


def three_slice(src, side, w):
    sw, sh = src.size
    out = Image.new("RGBA", (w, sh), (0, 0, 0, 0))
    out.paste(mirror_tile(src.crop((side, 0, sw - side, sh)), w - 2 * side, sh), (side, 0))
    out.paste(src.crop((0, 0, side, sh)), (0, 0))
    out.paste(src.crop((sw - side, 0, sw, sh)), (w - side, 0))
    return out


def shade(img, factor):
    r, g, b, a = img.split()
    rgb = ImageEnhance.Brightness(Image.merge("RGB", (r, g, b))).enhance(factor)
    return Image.merge("RGBA", (*rgb.split(), a))


def gray(img):
    r, g, b, a = img.split()
    rgb = ImageOps.grayscale(Image.merge("RGB", (r, g, b)))
    rgb = ImageEnhance.Brightness(rgb).enhance(0.8).convert("RGB")
    return Image.merge("RGBA", (*rgb.split(), a))


def save(img, name, scale=SCALE):
    img.resize((img.width * scale, img.height * scale), Image.NEAREST).save(OUT / name)


OUT.mkdir(parents=True, exist_ok=True)

# Panneaux (tailles natives = pixels écran / 3).
parchment = crop(0, 0, 64, 64)
save(nine_slice(parchment, 5, 130, 150), "panel_home.png")
save(nine_slice(parchment, 5, 130, 130), "panel_pause.png")
save(nine_slice(parchment, 5, 140, 144), "panel_end.png")
save(nine_slice(crop(16, 224, 48, 48), 6, 140, 36), "plank_title.png")
save(nine_slice(crop(323, 203, 26, 26), 5, 110, 16), "field.png")

# Boutons 90 x 26 : vert (principal), marron (secondaire), rouge (quitter).
for name, y in (("red", 11), ("green", 107), ("brown", 203)):
    base = three_slice(crop(243, y, 58, 26), 6, 90)
    save(base, f"btn_{name}.png")
    save(shade(base, 1.18), f"btn_{name}_hover.png")
    save(shade(base, 0.8), f"btn_{name}_pressed.png")
save(gray(three_slice(crop(243, 203, 58, 26), 6, 90)), "btn_disabled.png")

# Icônes.
save(crop(50, 194, 12, 11), "icon_trophy.png", 4)
save(crop(4, 259, 8, 10), "icon_skull.png", 4)
save(crop(35, 210, 10, 11), "icon_player.png")
print("Images écrites dans", OUT)
