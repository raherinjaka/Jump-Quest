package io.github.raherinjaka.platformer.audio;

import java.net.URL;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import javafx.scene.media.AudioClip;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.util.Duration;

/**
 * Lecture des sons et musiques, à utiliser depuis le thread JavaFX.
 *
 * <p>Les bruitages sont des {@link AudioClip} (gardés en mémoire, faible latence), les musiques et
 * la séquence de game over utilisent {@link MediaPlayer}. Un fichier absent ou illisible est
 * signalé dans la console sans bloquer le jeu.
 */
public final class AudioManager implements AutoCloseable {

    private enum MusicTrack {
        MENU(SoundEffect.MENU_MUSIC, true),
        LEVEL(SoundEffect.LEVEL_MUSIC, true),
        VICTORY(SoundEffect.VICTORY_MUSIC, false),
        GAME_OVER(SoundEffect.GAME_OVER_MUSIC, true);

        private final String resourcePath;
        private final boolean looping;

        MusicTrack(String resourcePath, boolean looping) {
            this.resourcePath = resourcePath;
            this.looping = looping;
        }
    }

    private final Map<SoundEffect, AudioClip> clips = new EnumMap<>(SoundEffect.class);
    private final Map<MusicTrack, MediaPlayer> musicPlayers = new EnumMap<>(MusicTrack.class);
    private MediaPlayer gameOverSfxPlayer;
    private MusicTrack activeTrack;
    private boolean awaitingGameOverMusic;
    private AudioSettings settings;

    public AudioManager(AudioSettings settings) {
        this.settings = Objects.requireNonNull(settings, "settings requis");
        for (SoundEffect effect : SoundEffect.values()) {
            if (effect != SoundEffect.GAME_OVER) {
                loadClip(effect);
            }
        }
        loadGameOverSfx();
        for (MusicTrack track : MusicTrack.values()) {
            loadMusic(track);
        }
    }

    /**
     * Joue un bruitage. Pour {@link SoundEffect#GAME_OVER}, coupe la musique en cours, joue
     * {@code sfx/game_over.wav}, puis enchaîne automatiquement sur {@code music/Retro_Nohope.wav}.
     */
    public void play(SoundEffect effect) {
        Objects.requireNonNull(effect, "effect requis");
        if (effect == SoundEffect.GAME_OVER) {
            playGameOverSequence();
            return;
        }
        AudioClip clip = clips.get(effect);
        double volume = settings.effectiveEffectsVolume() * effect.gain();
        if (clip != null && volume > 0.0) {
            clip.play(volume);
        }
    }

    public void stopEffects() {
        clips.values().forEach(AudioClip::stop);
        cancelGameOverSfx();
    }

    /** Lance la musique du menu en boucle (sans redémarrer si elle joue déjà). */
    public void startMenuMusic() {
        if (activeTrack == MusicTrack.MENU && !awaitingGameOverMusic) {
            MediaPlayer player = musicPlayers.get(MusicTrack.MENU);
            if (player != null) {
                player.play();
            }
            return;
        }
        playTrackFromStart(MusicTrack.MENU);
    }

    public void stopMenuMusic() {
        if (activeTrack == MusicTrack.MENU) {
            stopAllMusic();
        }
    }

    /** Lance la musique du niveau depuis le début en boucle. */
    public void startLevelMusic() {
        playTrackFromStart(MusicTrack.LEVEL);
    }

    public void pauseLevelMusic() {
        if (activeTrack == MusicTrack.LEVEL) {
            MediaPlayer player = musicPlayers.get(MusicTrack.LEVEL);
            if (player != null) {
                player.pause();
            }
        }
    }

    public void resumeLevelMusic() {
        if (activeTrack == MusicTrack.LEVEL) {
            MediaPlayer player = musicPlayers.get(MusicTrack.LEVEL);
            if (player != null) {
                player.play();
            }
        }
    }

    /** Coupe la musique du niveau et joue la musique de victoire. */
    public void startVictoryMusic() {
        playTrackFromStart(MusicTrack.VICTORY);
    }

    /**
     * Coupe la musique en cours, joue {@code sfx/game_over.wav}, puis lance
     * {@code music/Retro_Nohope.wav} dès la fin du bruitage.
     */
    public void playGameOverSequence() {
        stopAllMusic();
        awaitingGameOverMusic = true;
        double effectsVolume = settings.effectiveEffectsVolume();
        if (gameOverSfxPlayer == null || effectsVolume <= 0.0) {
            awaitingGameOverMusic = false;
            playTrackFromStart(MusicTrack.GAME_OVER);
            return;
        }
        gameOverSfxPlayer.setVolume(effectsVolume);
        gameOverSfxPlayer.stop();
        gameOverSfxPlayer.seek(Duration.ZERO);
        gameOverSfxPlayer.play();
    }

    public void stopAllMusic() {
        cancelGameOverSfx();
        activeTrack = null;
        for (MediaPlayer player : musicPlayers.values()) {
            player.stop();
        }
    }

    public void apply(AudioSettings newSettings) {
        settings = Objects.requireNonNull(newSettings, "settings requis");
        double musicVolume = settings.effectiveMusicVolume();
        for (MediaPlayer player : musicPlayers.values()) {
            player.setVolume(musicVolume);
        }
        if (gameOverSfxPlayer != null) {
            gameOverSfxPlayer.setVolume(settings.effectiveEffectsVolume());
        }
    }

    @Override
    public void close() {
        stopAllMusic();
        stopEffects();
        if (gameOverSfxPlayer != null) {
            gameOverSfxPlayer.dispose();
            gameOverSfxPlayer = null;
        }
        for (MediaPlayer player : musicPlayers.values()) {
            player.dispose();
        }
        musicPlayers.clear();
        clips.clear();
    }

    private void playTrackFromStart(MusicTrack track) {
        stopAllMusic();
        MediaPlayer player = musicPlayers.get(track);
        if (player == null) {
            return;
        }
        activeTrack = track;
        player.setVolume(settings.effectiveMusicVolume());
        player.seek(Duration.ZERO);
        player.play();
    }

    private void cancelGameOverSfx() {
        awaitingGameOverMusic = false;
        if (gameOverSfxPlayer != null) {
            gameOverSfxPlayer.stop();
        }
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

    private void loadGameOverSfx() {
        String path = SoundEffect.GAME_OVER.resourcePath();
        find(path).ifPresent(url -> {
            try {
                MediaPlayer player = new MediaPlayer(new Media(url));
                player.setCycleCount(1);
                player.setVolume(settings.effectiveEffectsVolume());
                player.setOnEndOfMedia(() -> {
                    if (awaitingGameOverMusic) {
                        awaitingGameOverMusic = false;
                        playTrackFromStart(MusicTrack.GAME_OVER);
                    }
                });
                player.setOnError(() -> {
                    report(path, player.getError());
                    if (awaitingGameOverMusic) {
                        awaitingGameOverMusic = false;
                        playTrackFromStart(MusicTrack.GAME_OVER);
                    }
                });
                gameOverSfxPlayer = player;
            } catch (RuntimeException | LinkageError e) {
                report(path, e);
            }
        });
    }

    private void loadMusic(MusicTrack track) {
        find(track.resourcePath).ifPresent(url -> {
            try {
                MediaPlayer player = new MediaPlayer(new Media(url));
                player.setCycleCount(track.looping ? MediaPlayer.INDEFINITE : 1);
                player.setVolume(settings.effectiveMusicVolume());
                player.setOnError(() -> report(track.resourcePath, player.getError()));
                musicPlayers.put(track, player);
            } catch (RuntimeException | LinkageError e) {
                report(track.resourcePath, e);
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
