package io.github.raherinjaka.platformer.i18n;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.raherinjaka.platformer.audio.AudioSettings;
import io.github.raherinjaka.platformer.audio.AudioSettingsStore;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LanguageStoreTest {

    @TempDir
    Path folder;

    @Test
    void missingFileGivesTheDefaultLanguage() {
        assertEquals(Language.DEFAULT,
                new LanguageStore(folder.resolve("absent.properties")).load());
    }

    @Test
    void savedLanguageIsReadBackAndTheFolderIsCreated() throws IOException {
        LanguageStore store =
                new LanguageStore(folder.resolve("nouveau").resolve("settings.properties"));
        store.save(Language.EN);
        assertEquals(Language.EN, store.load());
        store.save(Language.FR);
        assertEquals(Language.FR, store.load());
    }

    @Test
    void unknownLanguageInTheFileGivesTheDefault() throws IOException {
        Path file = folder.resolve("settings.properties");
        Files.writeString(file, "language=klingon\n");
        assertEquals(Language.DEFAULT, new LanguageStore(file).load());
    }

    @Test
    void savingTheLanguageKeepsTheAudioSettings() throws IOException {
        Path file = folder.resolve("settings.properties");
        AudioSettings audio = new AudioSettings(0.25, 0.5, true, false);
        new AudioSettingsStore(file).save(audio);

        new LanguageStore(file).save(Language.EN);

        assertEquals(audio, new AudioSettingsStore(file).load());
        assertEquals(Language.EN, new LanguageStore(file).load());
    }

    @Test
    void savingTheAudioSettingsKeepsTheLanguage() throws IOException {
        Path file = folder.resolve("settings.properties");
        new LanguageStore(file).save(Language.EN);

        AudioSettings audio = new AudioSettings(0.9, 0.1, false, true);
        new AudioSettingsStore(file).save(audio);

        assertEquals(Language.EN, new LanguageStore(file).load());
        assertEquals(audio, new AudioSettingsStore(file).load());
    }
}
