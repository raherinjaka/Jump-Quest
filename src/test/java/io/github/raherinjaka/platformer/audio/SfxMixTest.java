package io.github.raherinjaka.platformer.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.EnumSet;
import java.util.Set;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;
import org.junit.jupiter.api.Test;

/**
 * Le mélange : aucun bruitage de jeu ne doit couvrir la musique du niveau, et aucun ne doit
 * devenir inaudible. Niveaux en dBFS, mesurés sur 100 ms (le « poids » d'un son court).
 */
class SfxMixTest {

    /**
     * Niveau moyen (RMS sur 400 ms, médiane) de {@code music/level.mp3}, mesuré avec ffmpeg. Le MP3
     * ne se lit pas en Java pur : si la musique change, remesurer et mettre à jour ce nombre.
     */
    private static final double LEVEL_MUSIC_DBFS = -15.8;
    /** Un bruitage de jeu reste au moins 1 dB sous la musique... */
    private static final double LOUDEST_ALLOWED = LEVEL_MUSIC_DBFS - 1.0;
    /** ... et au plus 14 dB sous elle, sinon on ne l'entend plus. */
    private static final double QUIETEST_ALLOWED = LEVEL_MUSIC_DBFS - 14.0;

    /** Les sons du jeu lui-même ; les clics de menu, la frappe et le game over ont leur propre réglage. */
    private static final Set<SoundEffect> GAMEPLAY = EnumSet.of(
            SoundEffect.JUMP, SoundEffect.SHOOT, SoundEffect.COIN, SoundEffect.HURT,
            SoundEffect.ENEMY_HIT, SoundEffect.ENEMY_DEATH,
            SoundEffect.GOBLIN_ATTACK, SoundEffect.GOBLIN_DIE,
            SoundEffect.BEE_ATTACK, SoundEffect.BEE_DIE,
            SoundEffect.WORM_EMERGE, SoundEffect.WORM_ATTACK,
            SoundEffect.BOAR_SNORT, SoundEffect.BOAR_DIE,
            SoundEffect.SNAIL_HIDE, SoundEffect.SNAIL_DIE);

    /** Niveau le plus fort sur 100 ms, en dBFS, une fois le gain du bruitage appliqué. */
    private static double heardLevel(SoundEffect effect) throws IOException, UnsupportedAudioFileException {
        try (InputStream raw = SfxMixTest.class.getResourceAsStream(effect.resourcePath())) {
            assertNotNull(raw, "son absent : " + effect.resourcePath());
            try (AudioInputStream audio = AudioSystem.getAudioInputStream(new BufferedInputStream(raw))) {
                int channels = audio.getFormat().getChannels();
                assertEquals(16, audio.getFormat().getSampleSizeInBits(), effect + " : 16 bits attendu");
                byte[] bytes = audio.readAllBytes();
                int frames = bytes.length / (2 * channels);
                int window = Math.min(frames, (int) (audio.getFormat().getFrameRate() * 0.1));
                int hop = Math.max(1, window / 2);
                double loudest = 0;
                for (int start = 0; start + window <= frames; start += hop) {
                    double sum = 0;
                    for (int frame = start; frame < start + window; frame++) {
                        double mixed = 0; // mélange des canaux en mono, comme ffmpeg -ac 1
                        for (int channel = 0; channel < channels; channel++) {
                            int at = 2 * (frame * channels + channel);
                            mixed += (short) ((bytes[at] & 0xFF) | (bytes[at + 1] << 8)) / 32768.0;
                        }
                        mixed /= channels;
                        sum += mixed * mixed;
                    }
                    loudest = Math.max(loudest, Math.sqrt(sum / window));
                }
                return 20 * Math.log10(loudest * effect.gain());
            }
        }
    }

    @Test
    void noGameplaySoundCoversTheLevelMusic() throws Exception {
        for (SoundEffect effect : GAMEPLAY) {
            double level = heardLevel(effect);
            assertTrue(level <= LOUDEST_ALLOWED,
                    effect + " : " + String.format("%.1f", level) + " dBFS, trop fort face à la musique ("
                            + LEVEL_MUSIC_DBFS + ")");
        }
    }

    @Test
    void noGameplaySoundBecomesInaudible() throws Exception {
        for (SoundEffect effect : GAMEPLAY) {
            double level = heardLevel(effect);
            assertTrue(level >= QUIETEST_ALLOWED,
                    effect + " : " + String.format("%.1f", level) + " dBFS, trop faible");
        }
    }

    @Test
    void gainsNeverAmplifyAndAreNeverZero() {
        for (SoundEffect effect : SoundEffect.values()) {
            assertTrue(effect.gain() > 0.0 && effect.gain() <= 1.0, effect + " : " + effect.gain());
        }
    }

    @Test
    void gettingHurtStaysTheMostAudibleGameplaySound() throws Exception {
        double hurt = heardLevel(SoundEffect.HURT);
        for (SoundEffect effect : GAMEPLAY) {
            assertTrue(effect == SoundEffect.HURT || heardLevel(effect) < hurt,
                    effect + " ne doit pas couvrir l'avertissement de la blessure");
        }
    }

    @Test
    void theMostFrequentSoundsAreAmongTheQuietest() throws Exception {
        double jump = heardLevel(SoundEffect.JUMP);
        double coin = heardLevel(SoundEffect.COIN);
        assertTrue(jump < heardLevel(SoundEffect.ENEMY_DEATH) + 3.0, "saut : " + jump);
        assertTrue(coin <= heardLevel(SoundEffect.GOBLIN_DIE), "pièce : " + coin);
    }
}
