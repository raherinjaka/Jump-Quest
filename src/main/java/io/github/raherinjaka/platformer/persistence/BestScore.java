package io.github.raherinjaka.platformer.persistence;

import java.util.Objects;

/**
 * Meilleur score enregistré pour un niveau.
 *
 * @param playerName     nom du joueur tel qu'il a été enregistré la première fois
 * @param coins          pièces de la partie
 * @param diamonds       diamants de la partie
 * @param score          score retenu (pièces + diamants au moment de l'enregistrement)
 * @param distanceMeters mètres parcourus pendant cette partie
 */
public record BestScore(String playerName, int coins, int diamonds, int score, int distanceMeters) {

    public BestScore {
        Objects.requireNonNull(playerName, "playerName requis");
        if (coins < 0 || diamonds < 0 || score < 0 || distanceMeters < 0) {
            throw new IllegalArgumentException("Valeurs négatives interdites");
        }
    }
}
