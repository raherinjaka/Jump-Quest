_______________________________

         JUMP-QUEST
_______________________________


Jeu de plateforme 2D en pixel art, realise en Java avec JavaFX.
Projet réalisé par RAHERINJAKA Toky Tambiniaina.

Ce fichier presente l'installation, les commandes, les regles du jeu,
l'architecture technique, le depannage et les remerciements.

__________

 SOMMAIRE
__________

        1) CONFIGURATION REQUISE

        2) INSTALLATION ET LANCEMENT

        3) COMMANDES

        4) REGLES DU JEU ET NIVEAUX

        5) ARCHITECTURE ET OUTILS UTILISES

        6) DEPANNAGE (FAQ)

        7) AUTEUR ET DEPOT

        8) REMERCIEMENTS ET CREDITS

________________________________________________________________________

1) CONFIGURATION REQUISE
________________________

Systemes pris en charge :

        Windows 10 / 11 (64 bits)
        Linux (avec support audio / affichage JavaFX)
        macOS

Prerequis logiciels pour compiler et lancer depuis les sources :

        - JDK 25 (Eclipse Temurin LTS recommande)
        - Maven 3.9 ou superieur (ou Eclipse avec m2e integre)
        - Connexion Internet au premier build pour telecharger les dependances
          (JavaFX 25.0.2, SQLite JDBC 3.51.3.0, JUnit 5.13.4)
        - Carte son active pour la lecture des musiques et bruitages

________________________________________________________________________

2) INSTALLATION ET LANCEMENT
____________________________

Depuis un terminal (Git Bash, PowerShell ou terminal systeme) :

```bash
git clone https://github.com/raherinjaka/Jump-Quest.git
cd Jump-Quest
mvn javafx:run
```

Pour lancer la compilation et tous les tests automatiques (comme en CI) :

```bash
mvn -B verify
```

Depuis Eclipse :

        1. File -> Import -> Existing Maven Projects
        2. Selectionner le dossier du projet (contenant pom.xml)
        3. Lancer Launcher.java (Run As -> Java Application)
           ou pom.xml (Run As -> Maven build -> but : javafx:run)

Option de test disponible :

        Variable d'environnement JUMPQUEST_START_LEVEL=2
        Permet de demarrer directement au niveau 2 pour les essais
        (dans ce mode, les scores ne sont pas enregistres en base).

```bash
# Git Bash / Linux / macOS
JUMPQUEST_START_LEVEL=2 mvn javafx:run
```

```powershell
# PowerShell
$env:JUMPQUEST_START_LEVEL="2"; mvn javafx:run
```

Fichiers crees automatiquement sur la machine de l'utilisateur :

        - ~/.jumpquest/game.db           Base SQLite des joueurs et scores
        - ~/.jumpquest/settings.properties  Reglages audio et langue

________________________________________________________________________

3) COMMANDES
____________

        Fleche Gauche / Droite    Courir a gauche ou a droite
        Espace                    Sauter (saut + coyote time + jump buffer)
        X                         Tirer une fleche
        Echap                     Mettre en pause / reprendre la partie

Navigation dans les menus (Accueil, Options, Pause, Fin de partie) :

        - Souris sur les boutons-icones, curseurs de volume et choix FR/EN
        - Entree dans le champ pseudo pour lancer directement la partie

________________________________________________________________________

4) REGLES DU JEU ET NIVEAUX
___________________________

La campagne enchaine deux niveaux finis. Le score se cumule d'un niveau
a l'autre ; entre les deux niveaux, les vies et les fleches sont remises
au maximum.

Niveaux :

        Niveau 1 - La Foret des Ruches (300 m)
        Environnement de foret : herbe, plateformes, piques, gobelins,
        abeilles et vers.

        Niveau 2 - Le Vol des Ruches (400 m)
        Enchaine : foret avec etangs et sangliers, descente vers la ruche,
        caverne de miel avec abeilles et escargots, remontee et sortie.

Regles principales :

        - Vies : 4 au depart, 4 au maximum. Apres un coup, le joueur
          beneficie d'une courte invincibilite. A 0 vie : Game Over.
        - Gain de vie : sous 4 vies, vaincre des ennemis rapporte des
          points de vie ; 12 points rendent 1 vie.
        - Fleches : carquois de 5 fleches. Quand le carquois est vide,
          ramasser 10 pieces le recharge entierement.
        - Score : les pieces jaunes ramassees et les diamants gagnes sur
          les ennemis sont comptabilises ensemble. Le meilleur score est
          enregistre en local et consulte depuis l'ecran Options.
        - Pieges : les piques, l'eau et les chutes hors du niveau coutent
          une vie et replacent le joueur sur la derniere zone sure.

Ennemis :

        - Gobelin : patrouille au sol, saute les rochers et attaque de pres.
          Vaincu en 1 coup. Rapporte 1 diamant et 2 points de vie.

        - Abeille : plane en ondulant dans les airs et pique a portee.
          Vaincue en 2 coups. Rapporte 2 diamants et 4 points de vie.

        - Ver : surgit aleatoirement du sol, guette 5 secondes puis rentre
          s'il n'attaque pas. Vaincu en 2 fleches ou 3 sauts dessus.
          Rapporte 2 diamants et 3 points de vie.

        - Sanglier : souffle puis charge en ligne droite dans la foret.
          Vaincu en 2 coups. Rapporte 2 diamants et 3 points de vie.

        - Escargot : patrouille dans la caverne et se replie dans sa
          coquille invulnerable s'il recoit une fleche de loin.
          Rapporte 1 diamant et 2 points de vie.

________________________________________________________________________

5) ARCHITECTURE ET OUTILS UTILISES
__________________________________

Langage et bibliotheques :

        - Java 25 (Temurin LTS)
        - JavaFX 25.0.2 (Canvas, FXML, CSS, javafx-media)
        - SQLite JDBC 3.51.3.0 (persistance locale sans serveur)
        - JUnit 5.13.4 (tests unitaires)
        - Maven + javafx-maven-plugin 0.0.8
        - GitHub Actions (.github/workflows/build.yml : mvn -B verify)
        - Python 3 + Pillow (scripts de generation dans tools/)

Organisation du code (src/main/java/io/github/raherinjaka/platformer/) :

        - Launcher / App / GameConfig : point d'entree separe d'Application
          (indispensable au packaging JavaFX), fenetre 1152x648 (384x216 x3)
        - model/       : entites, joueur, ennemis, niveaux, score (sans JavaFX)
        - physics/     : gravite et collisions AABB axe X puis Y (sans JavaFX)
        - engine/      : boucle fixe 60 Hz avec interpolation, clavier, camera
        - render/      : sprites, animations, tuiles, decors et HUD Canvas
        - ui/          : ecrans FXML, CSS, fond parallax, gestionnaire d'ecrans
        - audio/       : AudioClip pour bruitages, MediaPlayer pour musiques
        - persistence/ : base SQLite asynchrone hors thread JavaFX
        - i18n/        : textes et credits en francais et en anglais

Choix techniques notables :

        - Boucle logique a pas fixe (60 Hz) avec interpolation au rendu :
          comportement identique sur ecran 60 Hz et 144 Hz.
        - Lissage d'image desactive et coordonnees arrondies a l'entier :
          pixel art net sans scintillement.
        - model/ et physics/ sans import javafx.* : testables sans interface
          graphique dans la CI headless Linux.

________________________________________________________________________

6) DEPANNAGE (FAQ)
__________________

Q : La console affiche des avertissements "restricted method" ou module
    JavaFX au lancement. Est-ce grave ?
R : Non, ces messages sont normaux lorsque JavaFX est lance sur le
    classpath avec JDK 24/25. L'option --enable-native-access=ALL-UNNAMED
    est deja configuree dans pom.xml pour Maven.

Q : Comment reinitialiser mon meilleur score ou mes reglages ?
R : Supprimer le dossier ~/.jumpquest/ dans votre repertoire utilisateur.
    Une nouvelle base propre sera recreee au prochain lancement.

Q : Pourquoi certains sons ou l'ecran ne s'affichent pas apres ajout de
    fichiers dans Eclipse ?
R : Faire un clic droit sur le projet -> Refresh (F5) puis Maven ->
    Update Project (Alt+F5) pour copier les ressources dans target/.

Q : Le jeu se lance directement au niveau 2.
R : Verifier que la variable d'environnement JUMPQUEST_START_LEVEL n'est
    plus definie sur votre poste ou dans votre configuration Eclipse.

________________________________________________________________________

7) AUTEUR ET DEPOT
__________________

Auteur :
        RAHERINJAKA Toky Tambiniaina

Depot GitHub :
        https://github.com/raherinjaka/Jump-Quest

________________________________________________________________________

8) REMERCIEMENTS ET CREDITS
___________________________

Graphismes :

        - Anokolisa : Legacy Fantasy - High Forest 2.3 (tuiles, decors,
          abeille, sanglier, escargot, panneaux et icones du HUD)
          Licence : gratuit pour usage personnel et commercial (credit apprecie)
          https://anokolisa.itch.io/sidescroller-pixelart-sprites-asset-pack-forest-16x16

        - OlegKrylov : Pixel Art Parallax Background (fond anime des menus)
          Licence : CC BY 4.0
          https://opengameart.org/content/pixel-art-parallax-background

        - CookieEfedu : Monsters Slime, Skeleton and Goblin (sprite gobelin)
          Licence : conditions du createur avec credit

        - The Press Start 2P Project Authors : police Press Start 2P
          Licence : SIL Open Font License 1.1 (texte dans src/main/resources/fonts/OFL.txt)

        - Elements additionnels (boutons-icones de art/Separately/, archer,
          ver, piece, diamant, coeur) : issus de packs libres sans auteur
          identifie dans les fichiers locaux.

Musiques :

        - Zane Little : Pixel Sprinter LOOP (musique du menu)
          Licence : CC0 1.0 (https://ko-fi.com/zanelittle/)

        - Fupi (Fupicat) : Win Jingle (musique de victoire)
          Licence : CC0 1.0 (OpenGameArt)

        - Cleyton Kauffman (Cleyton R. Xavier) : No Hope / Game Over Theme
          (musique de game over)
          Licence : CC0 1.0 (OpenGameArt)

        - Rabbit n Foxes : New Age (musique de niveau, d'apres les tags du
          fichier level.mp3 - licence non verifiee)

Bruitages :

        - @Shades : bruitages du jeu (saut, tir, piece, blessure, game over)
          Licence : usage libre avec credit (https://soundcloud.com/noshades)

        - Independent.nu (depose par qubodup) : 16 button clicks
          (clics des menus et saisie clavier)
          Licence : CC0 (https://opengameart.org/content/16-button-clicks)

        - rubberduck : 80 CC0 Creature SFX #2 (sons abeille et sortie du ver)
          Licence : CC0 (OpenGameArt)

        - AD Sounds : Monster Sounds - Volume II (sons gobelin et attaque du ver)
          Licence : gratuit pour usage personnel et commercial

        - Bruitages du sanglier et de l'escargot : synthetises pour le projet
          (scripts Python dans tools/).

Outils et bibliotheques open source :

        - OpenJDK / Eclipse Temurin 25, OpenJFX (JavaFX), Apache Maven,
          Xerial SQLite JDBC, JUnit 5, Python et Pillow.


________________________________________________________________________
