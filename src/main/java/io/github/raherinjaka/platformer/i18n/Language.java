package io.github.raherinjaka.platformer.i18n;

import java.util.Locale;
import java.util.Optional;

/** Langues proposées par le jeu (aucune dépendance JavaFX). */
public enum Language {
    FR("fr"),
    EN("en");

    /** Langue utilisée tant que le joueur n'a rien choisi. */
    public static final Language DEFAULT = FR;

    private final String code;

    Language(String code) {
        this.code = code;
    }

    /** Code court, aussi utilisé dans les noms de fichiers ({@code messages_fr.properties}). */
    public String code() {
        return code;
    }

    public Locale locale() {
        return Locale.forLanguageTag(code);
    }

    /** Retrouve une langue depuis son code ; vide si le code est inconnu ou absent. */
    public static Optional<Language> fromCode(String code) {
        if (code == null) {
            return Optional.empty();
        }
        String wanted = code.strip().toLowerCase(Locale.ROOT);
        for (Language language : values()) {
            if (language.code.equals(wanted)) {
                return Optional.of(language);
            }
        }
        return Optional.empty();
    }
}
