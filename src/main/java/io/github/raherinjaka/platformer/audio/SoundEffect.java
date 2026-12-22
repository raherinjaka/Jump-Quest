package io.github.raherinjaka.platformer.audio;

import java.util.List;

/** Bruitages et musiques du jeu avec leur emplacement dans les ressources. */
public enum SoundEffect {
    // Bruitages de jeu : le second nombre est le gain (1,0 = fichier tel quel). Les WAV d'origine sont
    // beaucoup plus forts que la musique du niveau ; chaque gain les ramène sous elle pour que la
    // musique reste audible (niveau visé de chaque son : voir SfxMixTest). Les plus fréquents (saut,
    // pièce, tir, abeille) sont les plus bas ; « hurt » reste le plus net, c'est un avertissement.
    // Pour régler à la main : baisser le nombre = moins fort (0,5 = environ -6 dB).
    JUMP("jump", 0.20),
    SHOOT("shoot", 0.18),
    COIN("coin", 0.16),
    HURT("hurt", 0.40),
    ENEMY_HIT("enemy_hit", 0.44),
    ENEMY_DEATH("enemy_death", 0.14),
    GOBLIN_ATTACK("gobelin_attack", 0.52),
    GOBLIN_DIE("gobelin_die", 0.70),
    BEE_ATTACK("bee_attack", 0.68),
    BEE_DIE("bee_die", 0.46),
    WORM_EMERGE("worm_emerge", 0.68),
    WORM_ATTACK("worm_attack", 0.51),
    BOAR_SNORT("boar_snort", 0.54),
    BOAR_DIE("boar_die", 0.34),
    SNAIL_HIDE("snail_hide", 0.45),
    SNAIL_DIE("snail_die", 0.31),
    GAME_OVER("game_over"),

    // Clics de souris : un son par type de bouton (voir ButtonSounds). Même gain pour tous.
    /** Clic par défaut : bascules muet de la musique et des effets, boutons FR / EN. */
    CLICK("click"),
    /** Jouer, Reprendre. */
    CLICK_PLAY("click_play"),
    /** Retour, Menu principal, Quitter. */
    CLICK_BACK("click_back"),
    /** Options. */
    CLICK_OPTIONS("click_options"),
    /** Recommencer, Rejouer. */
    CLICK_RESTART("click_restart"),
    /** Nom refusé à l'accueil (vide, trop long ou caractère interdit). */
    NAME_ERROR("name_error"),

    // Frappe au clavier dans le champ du nom : discrète (gain réduit), cinq variantes (KeyboardSounds).
    KEY_1("key_1", Gain.KEYBOARD),
    KEY_2("key_2", Gain.KEYBOARD),
    KEY_3("key_3", Gain.KEYBOARD),
    KEY_4("key_4", Gain.KEYBOARD),
    KEY_5("key_5", Gain.KEYBOARD);

    /** Musique jouée en boucle à l'accueil et dans les options. */
    public static final String MENU_MUSIC = "/audio/music/menu.wav";
    /** Musique jouée en boucle pendant la partie. */
    public static final String LEVEL_MUSIC = "/audio/music/level.mp3";
    /** Musique jouée à l'écran de victoire. */
    public static final String VICTORY_MUSIC = "/audio/music/Win.wav";
    /** Musique jouée après le bruitage de game over. */
    public static final String GAME_OVER_MUSIC = "/audio/music/Retro_Nohope.wav";

    /** Niveaux relatifs (1,0 = plein volume du réglage « Effets »). */
    private static final class Gain {
        /**
         * Frappe du clavier : environ -8 dB sous un clic. Plus bas, elle se noie sous la musique ;
         * plus haut, elle couvre les autres sons. Réglage à la main : modifier ce nombre.
         */
        static final double KEYBOARD = 0.4;
    }

    private final String resourcePath;
    private final double gain;

    SoundEffect(String fileName) {
        this(fileName, 1.0);
    }

    SoundEffect(String fileName, double gain) {
        this.resourcePath = "/audio/sfx/" + fileName + ".wav";
        this.gain = gain;
    }

    /** Niveau de lecture de ce son, entre 0 (exclu) et 1, appliqué en plus du réglage « Effets ». */
    public double gain() {
        return gain;
    }

    public String resourcePath() {
        return resourcePath;
    }

    /** Chemins de toutes les pistes musicales du jeu. */
    public static List<String> allMusicPaths() {
        return List.of(MENU_MUSIC, LEVEL_MUSIC, VICTORY_MUSIC, GAME_OVER_MUSIC);
    }
}
