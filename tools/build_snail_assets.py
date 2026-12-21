#!/usr/bin/env python3
"""Assemble la planche de l'escargot : src/main/resources/sprites/snail.png.

Usage (optionnel, le PNG généré est déjà dans le dépôt) :
    pip install pillow
    python3 tools/build_snail_assets.py          # depuis la racine du dépôt

Source : art/legacy-fantasy-high-forest/Mob/Snail/ (Anokolisa, CC0). Chaque feuille source fait
384x32 px, soit 8 images de 48x32 px (et non 12 images de 32x32 : à 32 px de large les images
débordent de leur case, alors qu'à 48 px chaque image tient entièrement dans la sienne). L'escargot
regarde vers la GAUCHE. La planche de sortie fait 8 colonnes x 3 lignes de cases 48x32
(384x96 px), à la taille d'origine (l'échelle x3 est faite au rendu) :

    ligne 0 : marche (8 images)
    ligne 1 : coquille (8 images) : 0 à 3 il rentre, 4 à 7 il est rentré (boucle) ; à l'envers
              (3 à 0) il ressort
    ligne 2 : mort (8 images, éclat blanc sur les images 4 et 6)
"""
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
SNAIL = ROOT / "art/legacy-fantasy-high-forest/Mob/Snail"
OUT = ROOT / "src/main/resources/sprites/snail.png"

CELL_W, CELL_H = 48, 32
COLUMNS = 8

# Fichiers sources, dans l'ordre des lignes de la planche.
ROWS = ["walk-Sheet.png", "Hide-Sheet.png", "Dead-Sheet.png"]


def load_strip(name: str) -> Image.Image:
    path = SNAIL / name
    if not path.is_file():
        raise SystemExit(f"Fichier source introuvable : {path}")
    strip = Image.open(path).convert("RGBA")
    expected = (COLUMNS * CELL_W, CELL_H)
    if strip.size != expected:
        raise SystemExit(f"{name} : taille {strip.size}, attendu {expected}")
    return strip


def main() -> None:
    sheet = Image.new("RGBA", (COLUMNS * CELL_W, len(ROWS) * CELL_H), (0, 0, 0, 0))
    for row, name in enumerate(ROWS):
        sheet.paste(load_strip(name), (0, row * CELL_H))
    OUT.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(OUT)
    print(f"{OUT.relative_to(ROOT)} : {sheet.size[0]}x{sheet.size[1]}")


if __name__ == "__main__":
    main()
