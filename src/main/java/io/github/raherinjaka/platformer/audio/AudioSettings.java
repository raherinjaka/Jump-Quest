package io.github.raherinjaka.platformer.audio;

/** Réglages du son. Les volumes vont de 0 (silence) à 1 (maximum). */
public record AudioSettings(double musicVolume, double effectsVolume, boolean musicMuted,
        boolean effectsMuted) {

    public static final AudioSettings DEFAULT = new AudioSettings(0.7, 0.7, false, false);

    public AudioSettings {
        requireVolume(musicVolume, "musicVolume");
        requireVolume(effectsVolume, "effectsVolume");
    }

    /** {@code false} aussi pour NaN et les infinis. */
    public static boolean isValidVolume(double volume) {
        return volume >= 0.0 && volume <= 1.0;
    }

    /** Volume à appliquer à la musique, coupure comprise. */
    public double effectiveMusicVolume() {
        return musicMuted ? 0.0 : musicVolume;
    }

    /** Volume à appliquer aux bruitages, coupure comprise. */
    public double effectiveEffectsVolume() {
        return effectsMuted ? 0.0 : effectsVolume;
    }

    private static void requireVolume(double volume, String name) {
        if (!isValidVolume(volume)) {
            throw new IllegalArgumentException(name + " hors de [0, 1] : " + volume);
        }
    }
}
