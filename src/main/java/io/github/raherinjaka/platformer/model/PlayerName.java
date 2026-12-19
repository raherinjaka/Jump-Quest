package io.github.raherinjaka.platformer.model;

import java.util.Optional;

/**
 * Nom de joueur valide (aucune dépendance JavaFX).
 *
 * <p>Les espaces en début et en fin sont retirés. Le nom doit ensuite contenir de 1 à 16
 * caractères (comptés en caractères Unicode, un emoji compte pour un) et aucun caractère de
 * contrôle (tabulation, retour à la ligne...). Les espaces au milieu sont permis.
 */
public record PlayerName(String value) {

    public static final int MIN_LENGTH = 1;
    public static final int MAX_LENGTH = 16;

    /** Raison pour laquelle une saisie est refusée ; l'écran choisit le texte (FR ou EN). */
    public enum Problem {
        EMPTY,
        TOO_LONG,
        FORBIDDEN_CHARACTER
    }

    public PlayerName {
        Optional<Problem> problem = check(value);
        if (problem.isPresent()) {
            throw new IllegalArgumentException("Nom de joueur invalide : " + problem.get());
        }
        value = value.strip();
    }

    /** Crée un nom à partir de la saisie brute (équivalent du constructeur, plus lisible). */
    public static PlayerName of(String raw) {
        return new PlayerName(raw);
    }

    /**
     * Vérifie une saisie sans lever d'exception, pour afficher l'erreur dans l'interface.
     *
     * @return le problème trouvé, ou vide si la saisie est valide
     */
    public static Optional<Problem> check(String raw) {
        if (raw == null) {
            return Optional.of(Problem.EMPTY);
        }
        String name = raw.strip();
        if (name.isEmpty()) {
            return Optional.of(Problem.EMPTY);
        }
        if (name.codePointCount(0, name.length()) > MAX_LENGTH) {
            return Optional.of(Problem.TOO_LONG);
        }
        if (name.codePoints().anyMatch(Character::isISOControl)) {
            return Optional.of(Problem.FORBIDDEN_CHARACTER);
        }
        return Optional.empty();
    }
}
