package io.github.raherinjaka.platformer.audio;

import java.util.List;

/** Bruitages et musiques du jeu avec leur emplacement dans les ressources. */
public enum SoundEffect {
    JUMP("jump"),
    SHOOT("shoot"),
    COIN("coin"),
    HURT("hurt"),
    ENEMY_HIT("enemy_hit"),
    ENEMY_DEATH("enemy_death"),
    GOBLIN_ATTACK("gobelin_attack"),
    GOBLIN_DIE("gobelin_die"),
    BEE_ATTACK("bee_attack"),
    BEE_DIE("bee_die"),
    WORM_EMERGE("worm_emerge"),
    WORM_ATTACK("worm_attack"),
    BOAR_SNORT("boar_snort"),
    BOAR_DIE("boar_die"),
    SNAIL_HIDE("snail_hide"),
    SNAIL_DIE("snail_die"),
    GAME_OVER("game_over"),
    CLICK("click");

    /** Musique jouée en boucle à l'accueil et dans les options. */
    public static final String MENU_MUSIC = "/audio/music/menu.wav";
    /** Musique jouée en boucle pendant la partie. */
    public static final String LEVEL_MUSIC = "/audio/music/level.mp3";
    /** Musique jouée à l'écran de victoire. */
    public static final String VICTORY_MUSIC = "/audio/music/Win.wav";
    /** Musique jouée après le bruitage de game over. */
    public static final String GAME_OVER_MUSIC = "/audio/music/Retro_Nohope.wav";

    private final String resourcePath;

    SoundEffect(String fileName) {
        this.resourcePath = "/audio/sfx/" + fileName + ".wav";
    }

    public String resourcePath() {
        return resourcePath;
    }

    /** Chemins de toutes les pistes musicales du jeu. */
    public static List<String> allMusicPaths() {
        return List.of(MENU_MUSIC, LEVEL_MUSIC, VICTORY_MUSIC, GAME_OVER_MUSIC);
    }
}
