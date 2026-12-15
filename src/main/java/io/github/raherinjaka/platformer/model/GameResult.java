package io.github.raherinjaka.platformer.model;

import java.util.Objects;

/**
 * Résultat immuable d'une partie terminée (aucune dépendance JavaFX).
 *
 * @param playerName     joueur ayant fait la partie
 * @param levelId        identifiant du niveau joué (voir {@code LevelDescriptor#id})
 * @param coins          pièces d'or ramassées
 * @param diamonds       diamants gagnés sur les ennemis
 * @param distanceMeters mètres parcourus (maximum atteint)
 * @param outcome        victoire ou game over
 */
public record GameResult(
        PlayerName playerName,
        String levelId,
        int coins,
        int diamonds,
        int distanceMeters,
        GameOutcome outcome) {

    public GameResult {
        Objects.requireNonNull(playerName, "playerName requis");
        Objects.requireNonNull(outcome, "outcome requis");
        if (levelId == null || levelId.isBlank()) {
            throw new IllegalArgumentException("levelId requis");
        }
        if (coins < 0 || diamonds < 0 || distanceMeters < 0) {
            throw new IllegalArgumentException("Valeurs négatives interdites : coins=" + coins
                    + ", diamonds=" + diamonds + ", distanceMeters=" + distanceMeters);
        }
    }

    /** Score de la partie (pièces + diamants), calculé par {@link ScorePolicy}. */
    public int score() {
        return ScorePolicy.total(coins, diamonds);
    }
}
