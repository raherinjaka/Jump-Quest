package io.github.raherinjaka.platformer.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;
import org.junit.jupiter.api.Test;

/** Les WAV convertis depuis le pack : courts, au bon niveau, et la frappe plus douce que les clics. */
class ButtonSoundFilesTest {

    private record Measure(double seconds, double peak) { }

    private static Measure measure(SoundEffect effect) throws IOException, UnsupportedAudioFileException {
        try (InputStream raw = ButtonSoundFilesTest.class.getResourceAsStream(effect.resourcePath())) {
            assertNotNull(raw, "son absent : " + effect.resourcePath());
            try (AudioInputStream audio = AudioSystem.getAudioInputStream(new BufferedInputStream(raw))) {
                AudioFormat format = audio.getFormat();
                assertEquals(1, format.getChannels(), effect + " : mono comme les autres sons");
                byte[] bytes = audio.readAllBytes();
                int peak = 0;
                for (int i = 0; i + 1 < bytes.length; i += 2) {
                    int sample = (short) ((bytes[i] & 0xFF) | (bytes[i + 1] << 8));
                    peak = Math.max(peak, Math.abs(sample));
                }
                double seconds = bytes.length / 2.0 / format.getFrameRate();
                return new Measure(seconds, peak / 32768.0);
            }
        }
    }

    @Test
    void mouseClicksAreShortAndClearlyAudible() throws Exception {
        List<SoundEffect> clicks = List.of(SoundEffect.CLICK, SoundEffect.CLICK_PLAY,
                SoundEffect.CLICK_BACK, SoundEffect.CLICK_OPTIONS, SoundEffect.CLICK_RESTART,
                SoundEffect.NAME_ERROR);
        for (SoundEffect click : clicks) {
            Measure m = measure(click);
            assertTrue(m.seconds() > 0.05 && m.seconds() <= 0.35, click + " : " + m.seconds() + " s");
            assertTrue(m.peak() > 0.4 && m.peak() < 0.6, click + " : crête " + m.peak());
        }
    }

    @Test
    void keyboardSoundsAreVeryShortSoTheyDoNotPileUpWhenTypingFast() throws Exception {
        for (SoundEffect key : KeyboardSounds.VARIANTS) {
            Measure m = measure(key);
            assertTrue(m.seconds() > 0.05 && m.seconds() <= 0.2, key + " : " + m.seconds() + " s");
        }
    }

    @Test
    void keyboardIsDiscreetButAudibleOnceTheGainIsApplied() throws Exception {
        for (SoundEffect key : KeyboardSounds.VARIANTS) {
            double heard = measure(key).peak() * key.gain();
            // 0,10 = environ -20 dB de la pleine échelle (net) ; 0,25 = -12 dB (encore discret).
            assertTrue(heard >= 0.10 && heard <= 0.25, key + " : crête entendue " + heard);
        }
    }
}
