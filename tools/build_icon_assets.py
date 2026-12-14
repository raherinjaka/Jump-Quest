#!/usr/bin/env python3
"""Fabrique les boutons-icônes à partir du kit art/Separately (16x16) aux couleurs du pack.

Usage (optionnel, les PNG générés sont déjà dans le dépôt) :
    pip install pillow
    python tools/build_icon_assets.py
Le kit n'a que 4 couleurs : contour/icône, corps, reflet et ombre. On les remplace par la
palette de « Legacy Fantasy - High Forest ». Deux icônes absentes du kit (lecture et
engrenage) sont dessinées pixel par pixel dans le même gabarit. Sortie : agrandi x3.
"""
from pathlib import Path

from PIL import Image, ImageEnhance

ROOT = Path(__file__).resolve().parent.parent
KIT = ROOT / "art/Separately"
OUT = ROOT / "src/main/resources/ui"
SCALE = 3

LINE = (0x0C, 0x0B, 0x09)
KIT_LINE = (0x11, 0x1D, 0x29)  # couleur du trait dans le kit d'origine
# couleur du kit -> rôle
ROLES = {(0x11, 0x1D, 0x29): "line", (0x62, 0x55, 0x65): "body",
         (0x3E, 0x35, 0x46): "plate", (0x96, 0x6C, 0x6C): "high"}
# corps repris du pack : bois (panneau), vert et rouge (boutons)
BODIES = {"wood": (0xAF, 0x82, 0x53), "green": (0x46, 0xAD, 0x40), "red": (0xAC, 0x3F, 0x3C)}


def palette(body):
    high = tuple(int(c + (255 - c) * 0.38) for c in body)
    plate = tuple(int(c * 0.55) for c in body)
    return {"line": LINE, "body": body, "high": high, "plate": plate}


def recolor(src, body):
    pal = palette(body)
    out = src.convert("RGBA")
    px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            r, g, b, a = px[x, y]
            if a:
                px[x, y] = (*pal[ROLES[(r, g, b)]], a)
    return out


def paint(base, rows, left, top):
    """Dessine un glyphe ('#' = trait) sur un bouton vierge, à (left, top)."""
    out = base.copy()
    for dy, row in enumerate(rows):
        for dx, ch in enumerate(row):
            if ch == "#":
                out.putpixel((left + dx, top + dy), (*KIT_LINE, 255))
    return out


GEAR = ["....##....", ".#.####.#.", "..######..", ".########.", "####..####",
        "####..####", ".########.", "..######..", ".#.####.#.", "....##...."]
# Triangle de lecture : bord gauche vertical, pointe à droite.
PLAY = ["..#.......", "..###.....", "..#####...", "..#######.", "..########",
        "..########", "..#######.", "..#####...", "..###.....", "..#......."]


def kit(name):
    return Image.open(KIT / f"{name}_16x16.png").convert("RGBA")


def widen(img, width):
    """Étire le bouton en répétant la colonne 8 (le motif est uniforme sur cette zone)."""
    out = Image.new("RGBA", (width, img.height), (0, 0, 0, 0))
    out.paste(img.crop((0, 0, 8, img.height)), (0, 0))
    for x in range(8, 8 + width - img.width + 1):
        out.paste(img.crop((8, 0, 9, img.height)), (x, 0))
    out.paste(img.crop((9, 0, img.width, img.height)), (8 + width - img.width + 1, 0))
    return out


def shade(img, factor):
    r, g, b, a = img.split()
    rgb = ImageEnhance.Brightness(Image.merge("RGB", (r, g, b))).enhance(factor)
    return Image.merge("RGBA", (*rgb.split(), a))


def save_states(img, name):
    for suffix, factor in (("", 1.0), ("_hover", 1.16), ("_pressed", 0.8)):
        out = shade(img, factor) if factor != 1.0 else img
        out.resize((out.width * SCALE, out.height * SCALE), Image.NEAREST).save(OUT / f"{name}{suffix}.png")


OUT.mkdir(parents=True, exist_ok=True)
blank = kit("b1")
glyph_from_kit = {"restart": "b2", "home": "b11", "close": "b7", "back": "b6",
                  "speaker": "b13", "headphones": "b14"}
colors = {"play": "green", "close": "red"}

for name, kit_name in glyph_from_kit.items():
    save_states(recolor(kit(kit_name), BODIES[colors.get(name, "wood")]), f"ib_{name}")
save_states(recolor(paint(blank, PLAY, 4, 4), BODIES["green"]), "ib_play")
save_states(recolor(paint(blank, GEAR, 4, 4), BODIES["wood"]), "ib_gear")
save_states(widen(recolor(blank, BODIES["wood"]), 28), "lang")
print("Boutons-icônes écrits dans", OUT)
