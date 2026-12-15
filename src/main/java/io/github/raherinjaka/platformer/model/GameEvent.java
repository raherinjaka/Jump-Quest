package io.github.raherinjaka.platformer.model;

/**
 * Fait survenu pendant un pas de simulation, à la position donnée en pixels logiques.
 * Le rendu s'en sert pour les effets, l'audio s'en servira pour les sons.
 */
public record GameEvent(Type type, double x, double y, int value) {

    /** Événement sans valeur associée. */
    public GameEvent(Type type, double x, double y) {
        this(type, x, y, 0);
    }

    public enum Type {
        JUMP,
        SHOOT,
        COIN_COLLECTED,
        LIFE_LOST,
        GAME_OVER,
        /** {@code x, y} : milieu des pieds de l'ennemi ; {@code value} : diamants gagnés. */
        ENEMY_KILLED,
        /** {@code x, y} : milieu des pieds de l'ennemi à l'instant du coup (touche ou non). */
        ENEMY_ATTACK,
        /** {@code x, y} : milieu des pieds de l'ennemi ; coup encaissé sans que l'ennemi meure. */
        ENEMY_HIT,
        /** Ligne d'arrivée atteinte. */
        WIN
    }
}
