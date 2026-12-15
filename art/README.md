# Sources graphiques

Fichiers d'origine, hors du JAR. Le jeu ne lit que les copies dans `src/main/resources/`.

| Dossier | Origine | Licence |
|---|---|---|
| `legacy-fantasy-high-forest/` | Anokolisa, https://anokolisa.itch.io/sidescroller-pixelart-sprites-asset-pack-forest-16x16 | CC0 1.0 (indiquée sur la page) |

Copies utilisées dans `src/main/resources/tiles/forest/` :

| Fichier | Source |
|---|---|
| `tiles.png` | `Assets/Tiles.png` |
| `rocks.png` | `Assets/Props-Rocks.png` |
| `trees.png` | `Trees/Green-Tree.png` |
| `sky.png` | `Background/Background.png` |
| `forest.png` | `Trees/Background.png` |
| `hive.png` | `Assets/Hive.png` |
| `../../sprites/bee.png` | `Mob/Small Bee/` : vol, attaque et coup reçu, assemblés en 3 lignes |

## Sons

| Dossier | Origine | Licence |
|---|---|---|
| `audio/*.wav` (hors musique) | @Shades, https://soundcloud.com/noshades | Usage libre avec crédit (voir `audio/README.txt`) |
| `audio/pixel_sprinter_loop.wav` | À compléter | À compléter |

Les sons utilisés par le jeu sont dans `src/main/resources/audio/`. La musique d'accueil
(`music/menu.wav`) est une copie de `pixel_sprinter_loop.wav` convertie en PCM 16 bits.
