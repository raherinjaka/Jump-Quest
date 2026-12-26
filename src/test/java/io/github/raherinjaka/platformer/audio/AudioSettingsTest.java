package io.github.raherinjaka.platformer.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class AudioSettingsTest {

    @Test
    void mutedChannelHasZeroEffectiveVolumeButKeepsItsSetting() {
        AudioSettings settings = new AudioSettings(0.4, 0.9, true, false);
        assertEquals(0.0, settings.effectiveMusicVolume());
        assertEquals(0.4, settings.musicVolume());
        assertEquals(0.9, settings.effectiveEffectsVolume());
    }

    @Test
    void defaultEffectsKeepTheMusicSettingsAndUnmuteTheEffects() {
        AudioSettings saved = new AudioSettings(0.2, 0.0, true, true);
        assertEquals(new AudioSettings(0.2, AudioSettings.DEFAULT.effectsVolume(), true, false),
                saved.withDefaultEffects());
    }

    @Test
    void rejectsVolumesOutsideTheRange() {
        for (double invalid : new double[] {-0.01, 1.01, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class,
                    () -> new AudioSettings(invalid, 0.5, false, false));
            assertThrows(IllegalArgumentException.class,
                    () -> new AudioSettings(0.5, invalid, false, false));
        }
    }
}
