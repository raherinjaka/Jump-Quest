package io.github.raherinjaka.platformer.model;

import io.github.raherinjaka.platformer.model.enemy.EnemyType;

/**
 * Fait survenu pendant un pas de simulation, à la position donnée en pixels logiques.
 * Le rendu s'en sert pour les effets, l'audio s'en sert pour les sons.
 *
 * @param enemyType type d'ennemi concerné pour les événements d'ennemis, ou {@code null} sinon
 * @param facingRight sens dans lequel regardait l'ennemi concerné (sert à orienter son animation
 *     de disparition) ; {@code false} pour les événements sans ennemi
 */
public record GameEvent(Type type, double x, double y, int value, EnemyType enemyType,
        boolean facingRight) {

    /** Événement sans valeur associée. */
    public GameEvent(Type type, double x, double y) {
        this(type, x, y, 0, null);
    }

    /** Événement d'ennemi sans orientation connue (regard vers la gauche). */
    public GameEvent(Type type, double x, double y, int value, EnemyType enemyType) {
        this(type, x, y, value, enemyType, false);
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
        /**
         * {@code x, y} : milieu des pieds de l'ennemi ; {@code value} : diamants gagnés ;
         * {@code facingRight} : sens de son regard au moment de sa mort.
         */
        ENEMY_KILLED,
        /** {@code x, y} : milieu des pieds de l'ennemi à l'instant du coup (touche ou non). */
        ENEMY_ATTACK,
        /** {@code x, y} : milieu des pieds de l'ennemi ; coup encaissé sans que l'ennemi meure. */
        ENEMY_HIT,
        /** {@code x, y} : milieu des pieds d'un ennemi qui surgit du sol. */
        ENEMY_EMERGE,
        /**
         * {@code x, y} : milieu des pieds d'un ennemi qui vient de réagir au joueur : le sanglier qui
         * le repère avant de charger, l'escargot qui rentre dans sa coquille.
         */
        ENEMY_ALERT,
        /**
         * Une vie vient d'être gagnée en tuant des ennemis. {@code x, y} : milieu du haut du
         * joueur ; {@code value} : nombre de vies après le gain.
         */
        LIFE_GAINED,
        /** Ligne d'arrivée atteinte. */
        WIN
    }
}
