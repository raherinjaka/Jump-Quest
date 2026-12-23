#!/usr/bin/env python3
"""Génère src/main/resources/levels/level_02.txt (niveau 2 « Le Vol des Ruches »).

Usage (depuis la racine du dépôt) :  python3 tools/build_level_02.py

Ce script est la SOURCE du niveau : il contient le placement et l'équilibrage du LOT 6.
Pour changer le niveau, modifiez le script puis relancez-le. Si vous préférez retoucher le .txt à la
main, ne relancez plus le script (il écraserait vos changements) : choisissez UNE des deux sources.

Équilibrage (LOT 6) :
  - forêt : gobelins, vers et trois sangliers dans des couloirs dégagés ; un 4e sanglier à la sortie ;
  - au départ, puis après un étang, deux colonnes sûres puis un rocher séparent le joueur du couloir d'un sanglier ;
  - caverne : abeilles espacées (au plus 2 par écran, jamais au-dessus des trous ou piques) et piques dispersées ;
  - escargots espacés pour qu'une flèche n'en rentre qu'un ;
  - pièces en petits groupes : les recharges ne suffisent pas pour tout abattre à l'arc.

Structure (colonnes à partir de 0, 406 colonnes, 34 lignes, départ S colonne 3, arrivée F colonne 403) :
    0 - 150   forêt : herbe, étangs (eau piège), collines, piques, gobelins, vers, trois sangliers
  150 - 185   descente en escaliers de terre vers la ruche (ponts d'eau piège)
  185 - 372   caverne (ruche) : sol de miel, abeilles, escargots, piques, bassins et gouffres ; elle remonte
              de 14 lignes entre les colonnes 322 et 372
  372 - 403   sortie à l'air libre : environ 30 m de course (un gobelin, un sanglier) puis F
"""
import math
import os
import sys

WIDTH, HEIGHT = 406, 34
SPAWN_COL, FINISH_COL = 3, 403
FOREST_TOP = 14            # première ligne de terre de la forêt (le joueur marche sur la ligne 13)
CAVE_START, CAVE_END = 185, 372
CAVE_FLOOR = 28            # première ligne de miel du sol de la caverne (hors remontée)
CAVE_HEIGHT = 9            # lignes libres entre le sol et le plafond

grid = [['.'] * WIDTH for _ in range(HEIGHT)]
top = [FOREST_TOP] * WIDTH       # première ligne solide de chaque colonne (HEIGHT = aucun sol)
fill = ['#'] * WIDTH             # '#' terre, 'M' miel
ceil = [0] * WIDTH               # lignes [0, ceil) = plafond de miel
water = {}                       # colonne -> (ligne haute, ligne basse) d'eau piège


def rng(a, b):
    return range(a, b)


# ----------------------------------------------------------------------------- terrain : forêt
def hill(a, b, rows):
    for c in rng(a, b):
        top[c] = FOREST_TOP - rows


def pond(a, b, base=FOREST_TOP):
    """Étang : 2 lignes d'eau piège, fond de terre dessous."""
    for c in rng(a, b):
        top[c] = base + 2
        water[c] = (base, base + 1)


# collines (hauteur gagnée en lignes, marches de 1 puis 2)
for a, b, r in [(34, 36, 1), (36, 42, 2), (42, 44, 1), (74, 76, 1), (76, 80, 2), (80, 82, 1),
                (113, 115, 1), (115, 120, 2), (120, 122, 1)]:
    hill(a, b, r)
# étangs de 3 cases (saut jouable)
for a, b in [(21, 24), (60, 63), (89, 92), (105, 108), (127, 130), (143, 146)]:
    pond(a, b)

# ----------------------------------------------------------------------------- terrain : descente
# Marches de terre (début, fin, première ligne de terre) ; chaque marche descend de 2 lignes et deux
# bassins d'eau piège de 3 cases séparent des marches (on les saute vers le bas).
for a, b, row in [(150, 157, 16), (157, 162, 18), (162, 165, 20), (168, 174, 22), (174, 178, 24),
                  (181, 185, 26)]:
    for c in rng(a, b):
        top[c] = row
pond(165, 168, base=20)
pond(178, 181, base=24)

# ----------------------------------------------------------------------------- terrain : caverne
for c in rng(CAVE_START, CAVE_END):
    fill[c] = 'M'
    top[c] = CAVE_FLOOR
    ceil[c] = CAVE_FLOOR - CAVE_HEIGHT


def cave_pool(a, b):
    for c in rng(a, b):
        top[c] = CAVE_FLOOR + 2
        water[c] = (CAVE_FLOOR, CAVE_FLOOR + 1)


def cave_chasm(a, b):
    for c in rng(a, b):
        top[c] = HEIGHT


def cave_raise(a, b, rows):
    for c in rng(a, b):
        top[c] = CAVE_FLOOR - rows
        ceil[c] = max(0, CAVE_FLOOR - rows - CAVE_HEIGHT)


def stalactite(a, b, depth):
    """Plafond qui descend : bloc de miel suspendu."""
    for c in rng(a, b):
        ceil[c] = CAVE_FLOOR - CAVE_HEIGHT + depth


cave_pool(193, 196)
cave_raise(207, 210, 2)
cave_raise(215, 218, 2)
cave_raise(222, 225, 2)
cave_chasm(229, 232)
cave_pool(238, 241)
cave_raise(247, 257, 2)
cave_chasm(262, 265)
cave_pool(270, 273)
cave_chasm(278, 281)
cave_raise(286, 292, 2)
cave_pool(298, 301)
cave_chasm(306, 309)
cave_raise(313, 316, 2)
stalactite(213, 216, 2)
stalactite(236, 239, 2)
stalactite(268, 271, 2)
stalactite(296, 299, 2)

# remontée : 7 marches de 2 lignes, 7 colonnes chacune (colonnes 322 à 371)
STEP_FLOORS = [26, 24, 22, 20, 18, 16, 14]
for i, row in enumerate(STEP_FLOORS):
    last = i == len(STEP_FLOORS) - 1
    for c in rng(322 + 7 * i, CAVE_END if last else 329 + 7 * i):
        top[c] = row
        ceil[c] = max(0, row - CAVE_HEIGHT)

# ----------------------------------------------------------------------------- terrain : sortie
for c in rng(CAVE_END, WIDTH):
    top[c] = FOREST_TOP


def build_terrain():
    for c in range(WIDTH):
        for r in range(top[c], HEIGHT):
            grid[r][c] = fill[c]
        for r in range(0, ceil[c]):
            grid[r][c] = 'M'
        if c in water:
            for r in range(water[c][0], water[c][1] + 1):
                grid[r][c] = 'E'


build_terrain()


# ----------------------------------------------------------------------------- objets
def free(c, r):
    return 0 <= c < WIDTH and 0 <= r < HEIGHT and grid[r][c] == '.'


def put(c, r, ch):
    if not free(c, r):
        raise SystemExit(f"case occupée ({c},{r}) pour '{ch}' : '{grid[r][c]}'")
    grid[r][c] = ch


def on_ground(c):
    return top[c] < HEIGHT and (c not in water)


def spikes(a, b):
    for c in rng(a, b):
        assert on_ground(c), f"piques sans sol colonne {c}"
        put(c, top[c] - 1, '^')


def block(c, ch):
    assert on_ground(c)
    put(c, top[c] - 1, ch)


def enemy(sym, c, row=None):
    """Ennemi au sol (G, W, P, Z) sur le sol de sa colonne, ou ennemi volant (A) à une ligne donnée."""
    if sym == 'A':
        put(c, row, 'A')
        return
    assert on_ground(c), f"ennemi {sym} sans sol colonne {c}"
    # on ne place pas un marcheur dans le premier cran d'une marche ou au bord d'un trou
    for k in (-1, 1):
        assert 0 <= c + k < WIDTH and top[c + k] < HEIGHT and (c + k) not in water, \
            f"ennemi {sym} au bord d'un trou colonne {c}"
    put(c, top[c] - 1, sym)


def coin(c, r):
    if free(c, r):
        grid[r][c] = 'C'
        return True
    return False


def coin_run(a, b, up=1, group=3):
    """Groupes de `group` pièces séparés jusqu'au pas de 7 colonnes, à `up` lignes au-dessus du sol."""
    for c in rng(a, b):
        if (c - a) % 7 < group and on_ground(c):
            coin(c, top[c] - up)


def coin_arc(a, b, base_row, height):
    """Arc de pièces au-dessus d'un trou : `base_row` = ligne de départ aux extrémités."""
    n = b - a
    for i, c in enumerate(rng(a, b)):
        if i % 2:
            continue   # une case sur deux : l'arc guide le saut sans donner trop de pièces
        t = (i + 0.5) / n
        coin(c, base_row - round(height * 4 * t * (1 - t)))


def coin_over(c0, r0, cols):
    for c in cols:
        coin(c, r0)


# ---- forêt (0 - 150) : piques dispersées, rochers, jarres
for a, b in [(49, 51), (84, 86), (136, 138)]:
    spikes(a, b)
# rocher 9 : le premier sanglier ne peut pas venir au départ ; rochers 65 et 94 : zone sûre de
# 2 colonnes à la sortie des étangs
for c in (9, 29, 46, 65, 94, 118, 133):
    block(c, 'R')
for c in (55, 110):
    block(c, 'B')

# sangliers (P) : un par couloir dégagé (départ, entre les colonnes 66-73 et 95-104)
BOARS = [19, 72, 102]
for c in BOARS:
    enemy('P', c)

# gobelins (G) et vers (W) : sur terre ferme, hors des bords et hors des couloirs des sangliers
for c in (32, 47, 57, 83, 112, 125, 131, 140):
    enemy('G', c)
for c in (26, 38, 53, 78, 87, 117, 135):
    enemy('W', c)

# pièces de la forêt
coin_run(6, 14, 1, 2)
coin_arc(20, 25, 12, 1)
coin_run(27, 31, 1, 2)
coin_run(34, 44, 1, 2)
coin_run(44, 49, 2, 2)
coin_run(54, 59, 1, 2)
coin_arc(59, 64, 12, 1)
coin_run(64, 72, 1, 2)
coin_run(74, 82, 1, 2)
coin_arc(88, 93, 12, 1)
coin_run(95, 104, 2, 2)
coin_arc(104, 109, 12, 1)
coin_run(108, 114, 1, 2)
coin_run(115, 121, 1, 2)
coin_arc(126, 131, 12, 1)
coin_run(132, 142, 1, 2)
coin_arc(142, 147, 12, 1)
coin_run(147, 150, 1, 2)

# ---- descente : piques dispersées, gobelins, vers, pièces
spikes(152, 154)
enemy('G', 159)
enemy('W', 170)
enemy('G', 183)
coin_run(150, 157, 1, 2)
coin_run(157, 162, 1, 1)
coin_run(162, 165, 1, 1)
coin_arc(164, 169, 19, 1)
coin_run(168, 178, 1, 2)
coin_arc(177, 182, 23, 1)
coin_run(181, 185, 1, 2)

# ---- caverne : piques dispersées sur le miel (loin des trous et des abeilles)
for a, b in [(199, 201), (250, 252), (294, 296), (318, 320), (345, 347)]:
    spikes(a, b)

# abeilles : (colonne, ligne). Espacées de 13 à 21 colonnes (au plus 2 par écran de 24 colonnes),
# jamais placées juste au-dessus d'un trou, d'un bassin ou de piques.
BEES = [(189, 24), (206, 23), (221, 22), (235, 24), (255, 21), (275, 24),
        (291, 21), (312, 23), (327, 21), (340, 17), (354, 13), (367, 10)]
for c, r in BEES:
    enemy('A', c, r)

# escargots de la caverne : au moins 12 colonnes entre deux voisins, pour qu'une seule flèche
# (portée 160 px) ne les fasse pas tous rentrer.
SNAILS = [204, 244, 267, 289, 303, 326]
for c in SNAILS:
    assert CAVE_START < c < CAVE_END and fill[c] == 'M', f"escargot hors du miel colonne {c}"
    enemy('Z', c)

# pièces de la caverne (groupes de 2 pièces dans la caverne pour préserver l'équilibre des flèches)
coin_run(187, 193, 1, 2)
coin_arc(192, 197, 26, 1)
coin_run(197, 207, 1, 2)
coin_run(207, 210, 1, 2)
coin_arc(209, 216, 24, 1)
coin_run(217, 226, 1, 2)
coin_arc(228, 233, 26, 1)
coin_run(233, 238, 1, 2)
coin_arc(237, 242, 26, 1)
coin_run(242, 248, 1, 2)
coin_run(248, 257, 1, 2)
coin_run(257, 262, 1, 2)
coin_arc(261, 266, 26, 1)
coin_arc(269, 274, 26, 1)
coin_run(274, 278, 1, 2)
coin_arc(277, 282, 26, 1)
coin_run(282, 292, 1, 2)
coin_run(292, 298, 1, 2)
coin_arc(297, 302, 26, 1)
coin_arc(305, 310, 26, 1)
coin_run(310, 322, 1, 2)
for i in range(7):
    coin_run(322 + 7 * i, 329 + 7 * i, 1, 1)

# ---- sortie : 30 m de course
enemy('G', 388)
enemy('P', 397)   # sanglier de la sortie : face au joueur avant la ligne d'arrivée
coin_run(374, 399, 1, 2)
for c in (380, 394):
    if grid[top[c] - 1][c] == '.':
        grid[top[c] - 1][c] = 'Y'

# fleurs décoratives de la forêt
for c in range(8, 150, 13):
    if on_ground(c) and free(c, top[c] - 1) and 0 < c < 150:
        grid[top[c] - 1][c] = 'Y'

# ---- départ et arrivée
put(SPAWN_COL, top[SPAWN_COL] - 1, 'S')
for r in range(top[FINISH_COL] - 3, top[FINISH_COL]):
    put(FINISH_COL, r, 'F')


def write(path):
    header = [
        "; Niveau 2 - Le Vol des Ruches (400 m) : forêt, descente, caverne (ruche), remontée, sortie",
        "; Terrain : .=vide #=terre M=miel N=pierre ==planche ~=branche (traversable par-dessous)",
        ";           R=rocher B=jarre ^=piques E=EAU PIEGE (mortelle comme les piques) S=depart F=arrivee",
        "; Objets  : C=piece",
        "; Ennemis : G=gobelin (au sol) A=abeille (dans le vide) W=ver (embusque au sol) P=sanglier (au sol)",
        ";           Z=escargot (au sol, dans la caverne)",
        "; Decors  : Y=fleurs H=grande ruche h=petite ruche (sans collision)",
        "; Zones   : les lignes @zone <foret|caverne> <colonne> changent le fond a partir de la colonne",
        ";           (la premiere colonne du fichier est la colonne 0) ; sans directive : foret.",
        "; Le chemin avance toujours vers la droite : la distance est mesuree a la colonne maximale atteinte.",
        "; Genere par tools/build_level_02.py (LOT 6) : modifier le script puis le relancer.",
        f"@zone caverne {CAVE_START}",
        f"@zone foret {CAVE_END}",
    ]
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        f.write('\n'.join(header) + '\n')
        for row in grid:
            f.write(''.join(row) + '\n')


if __name__ == '__main__':
    here = os.path.dirname(os.path.abspath(__file__))
    out = os.path.join(here, '..', 'src', 'main', 'resources', 'levels', 'level_02.txt')
    if len(sys.argv) > 1:
        out = sys.argv[1]
    write(out)
    flat = ''.join(''.join(r) for r in grid)
    print(f"{WIDTH}x{HEIGHT} ; G={flat.count('G')} A={flat.count('A')} W={flat.count('W')} P={flat.count('P')} "
          f"Z={flat.count('Z')} "
          f"C={flat.count('C')} ^={flat.count('^')} E={flat.count('E')}")
