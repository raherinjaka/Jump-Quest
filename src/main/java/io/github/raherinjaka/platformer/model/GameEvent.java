package io.github.raherinjaka.platformer.model;

import io.github.raherinjaka.platformer.model.enemy.EnemyType;

/**
 * Fait survenu pendant un pas de simulation, à la position donnée en pixels logiques.
 * Le rendu s'en sert pour les effets, l'audio s'en sert pour les sons.
 *
 * @param enemyType type d'ennemi concerné pour les événements d'ennemis, ou {@code null} sinon
 */
public record GameEvent(Type type, double x, double y, int value, EnemyType enemyType) {

    /** Événement sans valeur associée. */
    public GameEvent(Type type, double x, double y) {
        this(type, x, y, 0, null);
    }

    /** Événement avec valeur associée. */
    public GameEvent(Type type, double x, double y, int value) {
        this(type, x, y, value, null);
    }

    /** Événement lié à un type d'ennemi sans valeur associée. */
    public GameEvent(Type type, double x, double y, EnemyType enemyType) {
        this(type, x, y, 0, enemyType);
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
        /** {@code x, y} : milieu des pieds d'un ennemi qui surgit du sol. */
        ENEMY_EMERGE,
        /** Ligne d'arrivée atteinte. */
        WIN
    }
}
