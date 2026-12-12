package io.github.raherinjaka.platformer;

/** Constantes globales du jeu. Toutes les valeurs sont en pixels. */
public final class GameConfig {

    public static final String TITLE = "JumpQuest";

    /** Résolution logique : le jeu est dessiné à cette taille puis agrandi. */
    public static final int VIEW_WIDTH = 384;
    public static final int VIEW_HEIGHT = 216;

    /** Agrandissement entier, indispensable pour garder des pixels nets. */
    public static final int SCALE = 3;

    public static final int WINDOW_WIDTH = VIEW_WIDTH * SCALE;
    public static final int WINDOW_HEIGHT = VIEW_HEIGHT * SCALE;

    /** Taille d'une tuile carrée en pixels logiques (1 tuile = 1 mètre). */
    public static final int TILE_SIZE = 16;

    /** Cadence fixe de simulation logique (mises à jour par seconde). */
    public static final int TICK_RATE = 60;
    public static final double FIXED_DT = 1.0 / TICK_RATE;

    private GameConfig() {
    }
}