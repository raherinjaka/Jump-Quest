package io.github.raherinjaka.platformer.audio;

import java.net.URL;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import javafx.scene.media.AudioClip;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;

/**
 * Lecture des sons, à utiliser depuis le thread JavaFX.
 *
 * <p>Les bruitages sont des {@link AudioClip} (gardés en mémoire, faible latence), la musique un
 * {@link MediaPlayer} (lu au fur et à mesure). Un fichier absent ou illisible est signalé dans la
 * console et le jeu continue sans ce son.
 */
public final class AudioManager implements AutoCloseable {

    private final Map<SoundEffect, AudioClip> clips = new EnumMap<>(SoundEffect.class);
    private AudioSettings settings;
    /** {@code null} si la musique n'a pas pu être chargée. */
    private MediaPlayer menuMusic;

    public AudioManager(AudioSettings settings) {
        this.settings = Objects.requireNonNull(settings, "settings requis");
        for (SoundEffect effect : SoundEffect.values()) {
            loadClip(effect);
        }
        loadMenuMusic();
    }

    public void play(SoundEffect effect) {
        AudioClip clip = clips.get(Objects.requireNonNull(effect, "effect requis"));
        double volume = settings.effectiveEffectsVolume();
        if (clip != null && volume > 0.0) {
            clip.play(volume);
        }
    }

    public void stopEffects() {
        clips.values().forEach(AudioClip::stop);
    }

    /** Sans effet si la musique joue déjà. */
    public void startMenuMusic() {
        if (menuMusic != null) {
            menuMusic.play();
        }
    }

    /** La prochaine lecture repartira du début. */
    public void stopMenuMusic() {
        if (menuMusic != null) {
            menuMusic.stop();
        }
    }

    public void apply(AudioSettings newSettings) {
        settings = Objects.requireNonNull(newSettings, "settings requis");
        if (menuMusic != null) {
            menuMusic.setVolume(settings.effectiveMusicVolume());
        }
    }

    @Override
    public void close() {
        stopEffects();
        if (menuMusic != null) {
            menuMusic.dispose();
            menuMusic = null;
        }
        clips.clear();
    }

    private void loadClip(SoundEffect effect) {
        find(effect.resourcePath()).ifPresent(url -> {
            try {
                clips.put(effect, new AudioClip(url));
            } catch (RuntimeException | LinkageError e) {
                report(effect.resourcePath(), e);
            }
        });
    }

    private void loadMenuMusic() {
        find(SoundEffect.MENU_MUSIC).ifPresent(url -> {
            try {
                MediaPlayer player = new MediaPlayer(new Media(url));
                player.setCycleCount(MediaPlayer.INDEFINITE);
                player.setVolume(settings.effectiveMusicVolume());
                player.setOnError(() -> report(SoundEffect.MENU_MUSIC, player.getError()));
                menuMusic = player;
            } catch (RuntimeException | LinkageError e) {
                report(SoundEffect.MENU_MUSIC, e);
            }
        });
    }

    private static Optional<String> find(String resource) {
        URL url = AudioManager.class.getResource(resource);
        if (url == null) {
            System.err.println("Son introuvable : " + resource);
            return Optional.empty();
        }
        return Optional.of(url.toExternalForm());
    }

    private static void report(String resource, Throwable cause) {
        System.err.println("Son illisible : " + resource + " (" + cause + ")");
    }
}
