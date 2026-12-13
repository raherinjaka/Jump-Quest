package io.github.raherinjaka.platformer.engine;

import io.github.raherinjaka.platformer.model.GameOutcome;
import io.github.raherinjaka.platformer.model.GameResult;
import io.github.raherinjaka.platformer.model.PlayerName;
import io.github.raherinjaka.platformer.model.World;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Une partie : le monde, le joueur et l'état (en cours, pause, victoire, game over).
 * Aucune dépendance JavaFX, donc testable sans affichage.
 *
 * <p>En pause, le monde ne bouge plus. Une fois la partie finie, le monde continue de se mettre
 * à jour sans entrées (animation de mort), et le {@link GameResult} est créé une seule fois.
 */
public final class GameSession {

    public enum State {
        PLAYING,
        PAUSED,
        WON,
        GAME_OVER;

        public boolean isFinished() {
            return this == WON || this == GAME_OVER;
        }
    }

    /** Laisse voir l'animation de mort avant d'afficher l'écran de fin (secondes). */
    public static final double GAME_OVER_SCREEN_DELAY = 0.8;

    private final World world;
    private final PlayerName playerName;
    private final Consumer<GameResult> onFinished;
    private State state = State.PLAYING;
    private GameResult result;
    private double timeSinceEnd;

    public GameSession(World world, PlayerName playerName) {
        this(world, playerName, finished -> { });
    }

    /**
     * @param onFinished appelé une seule fois par partie, à la fin (l'étape 7 y branchera
     *                   l'enregistrement du score)
     */
    public GameSession(World world, PlayerName playerName, Consumer<GameResult> onFinished) {
        this.world = Objects.requireNonNull(world, "world requis");
        this.playerName = Objects.requireNonNull(playerName, "playerName requis");
        this.onFinished = Objects.requireNonNull(onFinished, "onFinished requis");
    }

    /** Avance la partie d'un pas fixe. Sans effet en pause. */
    public void update(double dt, boolean moveLeft, boolean moveRight, boolean jumpPressed,
            boolean shootPressed) {
        if (!Double.isFinite(dt) || dt <= 0.0) {
            throw new IllegalArgumentException("dt invalide : " + dt);
        }
        switch (state) {
            case PAUSED -> { }
            case PLAYING -> {
                world.update(dt, moveLeft, moveRight, jumpPressed, shootPressed);
                world.getOutcome().ifPresent(this::finish);
            }
            case WON, GAME_OVER -> {
                world.update(dt, false, false, false, false);
                timeSinceEnd += dt;
            }
        }
    }

    private void finish(GameOutcome outcome) {
        state = outcome == GameOutcome.WIN ? State.WON : State.GAME_OVER;
        timeSinceEnd = 0.0;
        result = new GameResult(
                playerName,
                world.getLevel().getDescriptor().id(),
                world.getScore().getCoins(),
                world.getScore().getDiamonds(),
                world.getDistanceMeters(),
                outcome);
        onFinished.accept(result);
    }

    /** @return {@code true} si la partie vient de passer en pause */
    public boolean pause() {
        if (state != State.PLAYING) {
            return false;
        }
        state = State.PAUSED;
        return true;
    }

    /** @return {@code true} si la partie vient de reprendre */
    public boolean resume() {
        if (state != State.PAUSED) {
            return false;
        }
        state = State.PLAYING;
        return true;
    }

    /** Recommence depuis le début, quel que soit l'état actuel. */
    public void restart() {
        world.reset();
        state = State.PLAYING;
        result = null;
        timeSinceEnd = 0.0;
    }

    /** Vrai quand l'écran de fin peut s'afficher (après le délai pour un game over). */
    public boolean isEndScreenReady() {
        return state == State.WON
                || (state == State.GAME_OVER && timeSinceEnd >= GAME_OVER_SCREEN_DELAY);
    }

    public State getState() {
        return state;
    }

    public World getWorld() {
        return world;
    }

    public PlayerName getPlayerName() {
        return playerName;
    }

    /** Résultat de la partie, vide tant qu'elle n'est pas terminée. */
    public Optional<GameResult> getResult() {
        return Optional.ofNullable(result);
    }
}
