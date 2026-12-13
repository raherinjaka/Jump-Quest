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

    public PlayerName {
        Optional<String> error = validate(value);
        if (error.isPresent()) {
            throw new IllegalArgumentException(error.get());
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
     * @return le message d'erreur à afficher, ou vide si la saisie est valide
     */
    public static Optional<String> validate(String raw) {
        if (raw == null) {
            return Optional.of("Le nom est obligatoire.");
        }
        String name = raw.strip();
        if (name.isEmpty()) {
            return Optional.of("Le nom est obligatoire.");
        }
        if (name.codePointCount(0, name.length()) > MAX_LENGTH) {
            return Optional.of("Le nom ne doit pas dépasser " + MAX_LENGTH + " caractères.");
        }
        if (name.codePoints().anyMatch(Character::isISOControl)) {
            return Optional.of("Le nom contient un caractère non autorisé.");
        }
        return Optional.empty();
    }
}
