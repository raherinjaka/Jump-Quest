# Jump-Quest

Jeu de plateforme 2D en pixel art, écrit en Java avec JavaFX.
Projet de cours d'IHM, réalisé seul par **RAHERINJAKA Toky Tambiniaina**.

## Le jeu

Vous traversez deux niveaux à pied, armé d'un arc, jusqu'à la ligne d'arrivée.

| Niveau | Longueur | Décor |
|---|---|---|
| 1. La Forêt des Ruches | 300 m | Forêt |
| 2. Le Vol des Ruches | 400 m | Forêt, descente, caverne dans la ruche, sortie |

Le niveau 2 s'enchaîne après le niveau 1. Le score se cumule ; les vies et les flèches sont remises au maximum.

### Commandes

| Touche | Action |
|---|---|
| Gauche / Droite | Courir |
| Espace | Sauter |
| X | Tirer une flèche |
| Échap | Pause |

### Règles

- **Vies** : 4 au départ, 4 au maximum. Sans vie, la partie est perdue et repart du niveau 1.
- **Vies gagnées** : sous 4 vies, les ennemis vaincus rapportent des points ; 12 points rendent une vie.
- **Flèches** : carquois de 5. Carquois vide, 10 pièces ramassées le rechargent.
- **Score** : pièces ramassées et diamants gagnés sur les ennemis, additionnés. Le meilleur score est affiché dans les Options.
- **Pièges** : les piques, l'eau et les chutes coûtent une vie.

### Ennemis

| Ennemi | Comportement | Points de vie rapportés |
|---|---|---|
| Gobelin | Patrouille, saute les rochers, attaque de près | 2 |
| Abeille | Vole en ondulant et pique | 4 |
| Ver | Surgit du sol puis y retourne | 3 |
| Sanglier | Souffle puis charge en ligne droite | 3 |
| Escargot | Se réfugie dans sa coquille, où il est invulnérable | 2 |

## Lancer le jeu

Prérequis : un **JDK 25** (Temurin) et **Maven**. JavaFX est téléchargé par Maven.

```bash
git clone https://github.com/raherinjaka/Jump-Quest.git
cd Jump-Quest
mvn javafx:run
```

Tests et vérification complète :

```bash
mvn -B verify
```

Sous Eclipse : *File > Import > Existing Maven Projects*, puis *Run As > Maven build* avec le but `javafx:run`.

### Options de test

| Variable d'environnement | Effet |
|---|---|
| `JUMPQUEST_START_LEVEL=2` | Démarre directement au niveau 2 |
| `JUMPQUEST_INFINITE_LIVES=1` | Vies infinies (temporaire, pour les essais) |

```bash
# Git Bash, Linux, macOS
JUMPQUEST_START_LEVEL=2 mvn javafx:run
```

```powershell
# PowerShell
$env:JUMPQUEST_START_LEVEL="2"; mvn javafx:run
```

## Technique

### Outils

| Rôle | Outil |
|---|---|
| Langage | Java 25 |
| Interface et rendu | JavaFX 25.0.2 (Canvas, FXML, CSS, javafx-media) |
| Construction | Maven, javafx-maven-plugin 0.0.8 |
| Données | SQLite (sqlite-jdbc 3.51.3.0) |
| Tests | JUnit 5.13.4 |
| Intégration continue | GitHub Actions (`mvn -B verify`) |
| Versionnement | Git, GitHub |
| IDE | Eclipse |
| Préparation des images et des sons | Scripts Python (`tools/`, Pillow pour les images) |

### Architecture

Sources dans `src/main/java/io/github/raherinjaka/platformer/` :

| Paquet | Contenu |
|---|---|
| `model/` | Joueur, ennemis, niveaux, score (sans JavaFX) |
| `physics/` | Gravité et collisions AABB (sans JavaFX) |
| `engine/` | Boucle de jeu, clavier, caméra, campagne |
| `render/` | Dessin des sprites, tuiles et décors |
| `ui/` | Écrans (FXML et CSS) |
| `audio/` | Musiques et bruitages |
| `persistence/` | Base SQLite |
| `i18n/` | Français et anglais |

- **Boucle à pas fixe** de 60 Hz avec interpolation au rendu : la physique ne dépend pas de la fréquence de l'écran.
- **Rendu** en 384 x 216, agrandi trois fois sans lissage.
- **Niveaux en fichiers texte** (`src/main/resources/levels/`). Le niveau 2 est produit par `python3 tools/build_level_02.py`.
- **Base de données** dans `~/.jumpquest/game.db`, écrite hors du thread JavaFX. Elle n'est jamais versionnée.

## Crédits

### Graphismes

| Ressource | Auteur | Licence |
|---|---|---|
| [Legacy Fantasy - High Forest](https://anokolisa.itch.io/sidescroller-pixelart-sprites-asset-pack-forest-16x16) : tuiles, décors, abeille, sanglier, escargot, interface | Anokolisa | Gratuit, conditions sur la page |
| [Monsters Slime, Skeleton and Goblin](https://opengameart.org/content/monsters-slime-skeleton-and-goblin) : gobelin | CookieEfedu | Voir la page |
| [Pixel Art Parallax Background](https://opengameart.org/content/pixel-art-parallax-background) : fond animé | OlegKrylov | CC BY 4.0 |
| Boutons-icônes de l'interface (`art/Separately/`) | Auteur non identifié | Non connue |
| Press Start 2P : police | The Press Start 2P Project Authors | SIL OFL 1.1 ([texte](src/main/resources/fonts/OFL.txt)) |

### Sons

| Ressource | Auteur | Licence |
|---|---|---|
| Bruitages du jeu et des monstres | [@Shades](https://soundcloud.com/noshades) | Usage libre avec crédit |
| [16 button clicks](https://opengameart.org/content/16-button-clicks) : clics et frappe au clavier | Independent.nu (déposé par qubodup) | CC0 |
| Sons du sanglier et de l'escargot | Synthétisés pour ce projet (`tools/`) | Libres |
| Musiques | Auteurs non identifiés | Non connue |

Les fichiers d'origine des ressources sont dans `art/` ; le jeu ne lit que les copies de `src/main/resources/`.
