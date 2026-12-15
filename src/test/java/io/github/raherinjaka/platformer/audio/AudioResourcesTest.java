package io.github.raherinjaka.platformer.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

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
    void everySoundExistsAsPcm16Bits() throws IOException, UnsupportedAudioFileException {
        String[] resources = Stream.concat(
                        Arrays.stream(SoundEffect.values()).map(SoundEffect::resourcePath),
                        Stream.of(SoundEffect.MENU_MUSIC))
                .toArray(String[]::new);

        for (String resource : resources) {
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
}
