#!/usr/bin/env python3
"""Assemble la planche du sanglier : src/main/resources/sprites/boar.png.

Usage (optionnel, le PNG généré est déjà dans le dépôt) :
    pip install pillow
    python3 tools/build_boar_assets.py          # depuis la racine du dépôt

Source : art/legacy-fantasy-high-forest/Mob/Boar/ (Anokolisa, CC0). Les images font 48x32 px
(et non 32x32) ; le sanglier regarde vers la GAUCHE. La planche de sortie fait 6 colonnes x
4 lignes de cases 48x32 (288x128 px), à la taille d'origine (l'échelle x3 est faite au rendu) :

    ligne 0 : marche (6 images)       ligne 2 : repos / alerte (4 images)
    ligne 1 : course, charge (6)      ligne 3 : coup reçu et disparition (4 : sanglier, éclat blanc, ...)

Variantes White / Black du pack : non utilisées.
"""
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
BOAR = ROOT / "art/legacy-fantasy-high-forest/Mob/Boar"
OUT = ROOT / "src/main/resources/sprites/boar.png"

CELL_W, CELL_H = 48, 32
COLUMNS = 6

# (fichier source, nombre d'images attendu), dans l'ordre des lignes de la planche.
ROWS = [
    ("Walk/Walk-Base-Sheet.png", 6),
    ("Run/Run-Sheet.png", 6),
    ("Idle/Idle-Sheet.png", 4),
    ("Hit-Vanish/Hit-Sheet.png", 4),
]


def load_strip(relative: str, frames: int) -> Image.Image:
    path = BOAR / relative
    if not path.is_file():
        raise SystemExit(f"Fichier source introuvable : {path}")
    strip = Image.open(path).convert("RGBA")
    expected = (frames * CELL_W, CELL_H)
    if strip.size != expected:
        raise SystemExit(f"{relative} : taille {strip.size}, attendu {expected}")
    return strip


def main() -> None:
    sheet = Image.new("RGBA", (COLUMNS * CELL_W, len(ROWS) * CELL_H), (0, 0, 0, 0))
    for row, (relative, frames) in enumerate(ROWS):
        sheet.paste(load_strip(relative, frames), (0, row * CELL_H))
    OUT.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(OUT)
    print(f"{OUT.relative_to(ROOT)} : {sheet.size[0]}x{sheet.size[1]}")


if __name__ == "__main__":
    main()
