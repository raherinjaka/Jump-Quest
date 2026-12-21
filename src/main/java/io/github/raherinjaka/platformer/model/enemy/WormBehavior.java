package io.github.raherinjaka.platformer.model.enemy;

import io.github.raherinjaka.platformer.model.level.Level;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.DoubleSupplier;

/**
 * Ennemi C (ver) : démarre caché sous le sol, surgit après un délai aléatoire, reste 5 secondes
 * en surface pour attaquer si le joueur est à portée, puis rentre dans le sol s'il n'attaque pas.
 */
public final class WormBehavior implements EnemyBehavior {

    public static final double DEFAULT_MIN_HIDE_SECONDS = 0.8;
    public static final double DEFAULT_MAX_HIDE_SECONDS = 3.0;
    public static final double DEFAULT_EMERGE_DURATION = 0.56;
    public static final double DEFAULT_SURFACE_TIMEOUT = 5.0;
    public static final double DEFAULT_RETREAT_DURATION = 0.56;

    private final double emergeDuration;
    private final double surfaceTimeout;
    private final double retreatDuration;
    private final DoubleSupplier hideDelaySupplier;

    public WormBehavior() {
        this(DEFAULT_EMERGE_DURATION, DEFAULT_SURFACE_TIMEOUT, DEFAULT_RETREAT_DURATION,
                () -> ThreadLocalRandom.current()
                        .nextDouble(DEFAULT_MIN_HIDE_SECONDS, DEFAULT_MAX_HIDE_SECONDS));
    }

    public WormBehavior(double emergeDuration, double surfaceTimeout, double retreatDuration,
            DoubleSupplier hideDelaySupplier) {
        if (!Double.isFinite(emergeDuration) || emergeDuration <= 0.0) {
            throw new IllegalArgumentException("emergeDuration invalide : " + emergeDuration);
        }
        if (!Double.isFinite(surfaceTimeout) || surfaceTimeout <= 0.0) {
            throw new IllegalArgumentException("surfaceTimeout invalide : " + surfaceTimeout);
        }
        if (!Double.isFinite(retreatDuration) || retreatDuration <= 0.0) {
            throw new IllegalArgumentException("retreatDuration invalide : " + retreatDuration);
        }
        this.emergeDuration = emergeDuration;
        this.surfaceTimeout = surfaceTimeout;
        this.retreatDuration = retreatDuration;
        this.hideDelaySupplier = Objects.requireNonNull(hideDelaySupplier, "hideDelaySupplier requis");
    }

    @Override
    public Enemy.Action initialAction() {
        return Enemy.Action.HIDDEN;
    }

    @Override
    public void update(Enemy enemy, Level level, double dt) {
        switch (enemy.getAction()) {
            case HIDDEN -> {
                if (enemy.getStateDuration() <= 0.0) {
                    enemy.setStateDuration(nextHideDelay());
                }
                if (enemy.getActionTime() >= enemy.getStateDuration()) {
                    enemy.beginEmerge();
                }
            }
            case EMERGE -> {
                if (enemy.getActionTime() >= emergeDuration) {
                    enemy.reachSurface();
                }
            }
            case WALK -> {
                if (enemy.getActionTime() >= surfaceTimeout) {
                    enemy.beginRetreat();
                }
            }
            case RETREAT -> {
                if (enemy.getActionTime() >= retreatDuration) {
                    enemy.hideFor(nextHideDelay());
                }
            }
            case JUMP, ATTACK, ALERT, CHARGE, REST, SHELL, UNSHELL -> { }
        }
    }

    private double nextHideDelay() {
        double delay = hideDelaySupplier.getAsDouble();
        if (!Double.isFinite(delay) || delay <= 0.0) {
            throw new IllegalStateException("Délai souterrain invalide : " + delay);
        }
        return delay;
    }
}
