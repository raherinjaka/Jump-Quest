package io.github.raherinjaka.platformer.physics;

/** Constantes physiques globales du jeu (aucune dépendance JavaFX). */
public final class PhysicsConfig {

    public static final double MOVE_SPEED = 110.0;
    public static final double JUMP_VELOCITY = -255.0;
    public static final double GRAVITY = 780.0;
    public static final double MAX_FALL_SPEED = 360.0;
    /** Hauteur mortelle des piques depuis le bas de leur case (pixels) : celle des pieux dessinés. */
    public static final double HAZARD_HEIGHT = 12.0;

    private PhysicsConfig() {
    }
}
