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
| `../../sprites/boar.png` | `Mob/Boar/` : marche, course (charge), repos et coup reçu, cases de 48x32 assemblées en 4 lignes par `tools/build_boar_assets.py` (variantes White et Black non utilisées) |
| `../../sprites/snail.png` | `Mob/Snail/` : marche, coquille (`Hide-Sheet`) et mort (`Dead-Sheet`), 8 images de 48x32 par ligne (et non 12 images de 32x32 : à 32 px de large les images débordent de leur case), assemblées en 3 lignes par `tools/build_snail_assets.py` |

## Sons

| Dossier | Origine | Licence |
|---|---|---|
| `audio/*.wav` (hors musique) | @Shades, https://soundcloud.com/noshades | Usage libre avec crédit (voir `audio/README.txt`) |
| `audio/pixel_sprinter_loop.wav` | À compléter | À compléter |
| `src/main/resources/audio/sfx/boar_snort.wav`, `boar_die.wav` | Synthèse maison, générés par `tools/build_boar_sounds.py` (aucun échantillon extérieur) | Créés pour le projet, aucune restriction |
| `src/main/resources/audio/sfx/snail_hide.wav`, `snail_die.wav` | Synthèse maison, générés par `tools/build_snail_sounds.py` (aucun échantillon extérieur) | Créés pour le projet, aucune restriction |
| `src/main/resources/audio/sfx/click*.wav`, `name_error.wav`, `key_1..5.wav` | Pack `art/buttons_and_clicks/` (FLAC) converti en WAV par `tools/build_button_sounds.py` : `Clic03/04/05/06/07/08` pour les clics de souris et le nom refusé, `button01/02/04/05/06` pour la frappe du nom (`Clic01/02/09/10` et `button03` non utilisés) | Auteur et licence du pack à compléter (crédits du LOT 7) |

Les sons utilisés par le jeu sont dans `src/main/resources/audio/`. La musique d'accueil
(`music/menu.wav`) est une copie de `pixel_sprinter_loop.wav` convertie en PCM 16 bits.
