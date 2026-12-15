package io.github.raherinjaka.platformer.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AudioSettingsStoreTest {

    @TempDir
    Path folder;

    @Test
    void missingFileGivesDefaults() {
        AudioSettingsStore store = new AudioSettingsStore(folder.resolve("absent.properties"));
        assertEquals(AudioSettings.DEFAULT, store.load());
    }

    @Test
    void savedSettingsAreReadBackAndTheFolderIsCreated() throws IOException {
        AudioSettingsStore store =
                new AudioSettingsStore(folder.resolve("nouveau").resolve("settings.properties"));
        AudioSettings settings = new AudioSettings(0.25, 0.0, true, false);
        store.save(settings);
        assertEquals(settings, store.load());
    }

    @Test
    void eachInvalidValueFallsBackOnItsOwn() throws IOException {
        Path file = folder.resolve("settings.properties");
        Files.writeString(file, """
                music.volume=beaucoup
                effects.volume=0.3
                music.muted=oui
                effects.muted=true
                """);
        AudioSettings loaded = new AudioSettingsStore(file).load();
        assertEquals(new AudioSettings(AudioSettings.DEFAULT.musicVolume(), 0.3, false, true),
                loaded);
    }

    @Test
    void outOfRangeVolumeIsIgnored() throws IOException {
        Path file = folder.resolve("settings.properties");
        Files.writeString(file, "music.volume=42\neffects.volume=NaN\n");
        assertEquals(AudioSettings.DEFAULT, new AudioSettingsStore(file).load());
    }
}
