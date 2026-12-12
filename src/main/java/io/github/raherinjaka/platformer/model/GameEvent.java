package io.github.raherinjaka.platformer.model;

/**
 * Fait survenu pendant un pas de simulation, à la position donnée en pixels logiques.
 * Le rendu s'en sert pour les effets, l'audio s'en servira pour les sons.
 */
public record GameEvent(Type type, double x, double y) {

    public enum Type {
        JUMP,
        SHOOT,
        COIN_COLLECTED,
        LIFE_LOST,
        GAME_OVER
    }
}
