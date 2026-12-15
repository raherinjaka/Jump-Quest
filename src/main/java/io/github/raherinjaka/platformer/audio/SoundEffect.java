package io.github.raherinjaka.platformer.audio;

/** Bruitages du jeu et emplacement de leurs fichiers dans les ressources. */
public enum SoundEffect {
    JUMP("jump"),
    SHOOT("shoot"),
    COIN("coin"),
    HURT("hurt"),
    ENEMY_HIT("enemy_hit"),
    ENEMY_DEATH("enemy_death"),
    VICTORY("victory"),
    GAME_OVER("game_over"),
    CLICK("click");

    /** Musique jouée en boucle à l'accueil et dans les options. */
    public static final String MENU_MUSIC = "/audio/music/menu.wav";

    private final String resourcePath;

    SoundEffect(String fileName) {
        this.resourcePath = "/audio/sfx/" + fileName + ".wav";
    }

    public String resourcePath() {
        return resourcePath;
    }
}
