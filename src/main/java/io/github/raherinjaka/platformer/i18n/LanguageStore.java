package io.github.raherinjaka.platformer.i18n;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Properties;

/**
 * Mémorise la langue choisie dans le fichier de réglages du dossier utilisateur
 * ({@code ~/.jumpquest/settings.properties}, le même que celui du son : les autres lignes du
 * fichier sont conservées). Un fichier absent ou abîmé ne bloque jamais le jeu.
 */
public final class LanguageStore {

    private static final String LANGUAGE_KEY = "language";

    private final Path file;

    public LanguageStore(Path file) {
        this.file = Objects.requireNonNull(file, "file requis").toAbsolutePath();
    }

    /** La langue enregistrée, ou {@link Language#DEFAULT} si elle est absente ou inconnue. */
    public Language load() {
        return Language.fromCode(readExisting().getProperty(LANGUAGE_KEY))
                .orElse(Language.DEFAULT);
    }

    public void save(Language language) throws IOException {
        Objects.requireNonNull(language, "language requise");
        Properties properties = readExisting();
        properties.setProperty(LANGUAGE_KEY, language.code());

        Files.createDirectories(file.getParent());
        try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            properties.store(writer, "JumpQuest");
        }
    }

    /** Contenu actuel du fichier, ou une liste vide s'il n'existe pas ou n'est pas lisible. */
    private Properties readExisting() {
        Properties properties = new Properties();
        if (!Files.exists(file)) {
            return properties;
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (IOException | IllegalArgumentException e) {
            System.err.println("Réglages illisibles (" + file + ") : " + e);
        }
        return properties;
    }
}
