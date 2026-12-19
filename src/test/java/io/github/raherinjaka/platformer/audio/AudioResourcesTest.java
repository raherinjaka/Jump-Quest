package io.github.raherinjaka.platformer.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.stream.Stream;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;
import org.junit.jupiter.api.Test;

/** Vérifie les fichiers sans carte son : présents, et dans un format que JavaFX sait lire. */
class AudioResourcesTest {

    @Test
    void everyWavSoundExistsAsPcm16Bits() throws IOException, UnsupportedAudioFileException {
        String[] wavResources = Stream.concat(
                        Arrays.stream(SoundEffect.values()).map(SoundEffect::resourcePath),
                        SoundEffect.allMusicPaths().stream().filter(path -> path.endsWith(".wav")))
                .toArray(String[]::new);

        for (String resource : wavResources) {
            try (InputStream raw = AudioResourcesTest.class.getResourceAsStream(resource)) {
                assertNotNull(raw, "son absent : " + resource);
                try (AudioInputStream audio =
                        AudioSystem.getAudioInputStream(new BufferedInputStream(raw))) {
                    AudioFormat format = audio.getFormat();
                    assertEquals(AudioFormat.Encoding.PCM_SIGNED, format.getEncoding(), resource);
                    assertEquals(16, format.getSampleSizeInBits(), resource);
                }
            }
        }
    }

    @Test
    void everyMp3MusicExistsWithValidHeader() throws IOException {
        for (String resource : SoundEffect.allMusicPaths()) {
            if (!resource.endsWith(".mp3")) {
                continue;
            }
            try (InputStream raw = AudioResourcesTest.class.getResourceAsStream(resource)) {
                assertNotNull(raw, "musique absente : " + resource);
                byte[] header = raw.readNBytes(3);
                assertEquals(3, header.length, "fichier MP3 vide : " + resource);
                boolean id3 = header[0] == 'I' && header[1] == 'D' && header[2] == '3';
                boolean mpegSync = (header[0] & 0xFF) == 0xFF && (header[1] & 0xE0) == 0xE0;
                assertTrue(id3 || mpegSync, "en-tête MP3 invalide : " + resource);
            }
        }
    }
}
