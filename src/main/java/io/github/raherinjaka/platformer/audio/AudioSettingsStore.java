package io.github.raherinjaka.platformer.audio;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Properties;

/**
 * Lit et écrit les réglages du son dans un petit fichier texte du dossier utilisateur
 * (partagé avec {@code LanguageStore} : les clés des autres réglages sont conservées).
 * Un fichier absent ou abîmé ne bloque jamais le jeu : les valeurs par défaut prennent le relais.
 */
public final class AudioSettingsStore {

    private static final String MUSIC_VOLUME = "music.volume";
    private static final String EFFECTS_VOLUME = "effects.volume";
    private static final String MUSIC_MUTED = "music.muted";
    private static final String EFFECTS_MUTED = "effects.muted";

    private final Path file;

    public AudioSettingsStore(Path file) {
        this.file = Objects.requireNonNull(file, "file requis").toAbsolutePath();
    }

    /** Emplacement habituel : {@code ~/.jumpquest/settings.properties}. */
    public static Path defaultFile() {
        return Path.of(System.getProperty("user.home"), ".jumpquest", "settings.properties");
    }

    /** Chaque valeur absente ou invalide est remplacée par sa valeur par défaut. */
    public AudioSettings load() {
        if (!Files.exists(file)) {
            return AudioSettings.DEFAULT;
        }
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (IOException | IllegalArgumentException e) {
            System.err.println("Réglages illisibles (" + file + ") : " + e);
            return AudioSettings.DEFAULT;
        }
        AudioSettings fallback = AudioSettings.DEFAULT;
        return new AudioSettings(
                volume(properties, MUSIC_VOLUME, fallback.musicVolume()),
                volume(properties, EFFECTS_VOLUME, fallback.effectsVolume()),
                flag(properties, MUSIC_MUTED, fallback.musicMuted()),
                flag(properties, EFFECTS_MUTED, fallback.effectsMuted()));
    }

    public void save(AudioSettings settings) throws IOException {
        Objects.requireNonNull(settings, "settings requis");
        // On repart du fichier existant : les lignes écrites par d'autres réglages (la langue)
        // doivent survivre à cette sauvegarde.
        Properties properties = new Properties();
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                properties.load(reader);
            } catch (IOException | IllegalArgumentException e) {
                System.err.println("Réglages illisibles (" + file + ") : " + e);
            }
        }
        properties.setProperty(MUSIC_VOLUME, Double.toString(settings.musicVolume()));
        properties.setProperty(EFFECTS_VOLUME, Double.toString(settings.effectsVolume()));
        properties.setProperty(MUSIC_MUTED, Boolean.toString(settings.musicMuted()));
        properties.setProperty(EFFECTS_MUTED, Boolean.toString(settings.effectsMuted()));

        Files.createDirectories(file.getParent());
        try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            properties.store(writer, "JumpQuest");
        }
    }

    private static double volume(Properties properties, String key, double fallback) {
        String text = properties.getProperty(key);
        if (text == null) {
            return fallback;
        }
        try {
            double value = Double.parseDouble(text.trim());
            return AudioSettings.isValidVolume(value) ? value : fallback;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static boolean flag(Properties properties, String key, boolean fallback) {
        String text = properties.getProperty(key, "").trim();
        if (text.equals("true")) {
            return true;
        }
        return text.equals("false") ? false : fallback;
    }
}
