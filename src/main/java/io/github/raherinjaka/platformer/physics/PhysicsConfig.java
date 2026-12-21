package io.github.raherinjaka.platformer.physics;

import io.github.raherinjaka.platformer.model.level.TileType;

/** Constantes physiques globales du jeu (aucune dépendance JavaFX). */
public final class PhysicsConfig {

    public static final double MOVE_SPEED = 110.0;
    public static final double JUMP_VELOCITY = -255.0;
    public static final double GRAVITY = 780.0;
    public static final double MAX_FALL_SPEED = 360.0;
    /** Hauteur mortelle des piques depuis le bas de leur case (pixels) : celle des pieux dessinés. */
    public static final double HAZARD_HEIGHT = 12.0;

    /**
     * Profondeur mortelle de l'eau depuis le bas de sa case (pixels). L'eau est dessinée 2 px plus
     * bas que le haut de sa case : les pieds doivent y entrer d'environ 1 px pour que ce soit mortel.
     */
    public static final double WATER_HAZARD_HEIGHT = 14.0;

    private PhysicsConfig() {
    }

    /** Hauteur mortelle d'une tuile dangereuse, mesurée depuis le bas de sa case (pixels). */
    public static double hazardHeight(TileType tile) {
        return tile == TileType.WATER ? WATER_HAZARD_HEIGHT : HAZARD_HEIGHT;
    }
}
