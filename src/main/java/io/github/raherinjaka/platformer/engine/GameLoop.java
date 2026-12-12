package io.github.raherinjaka.platformer.engine;

import io.github.raherinjaka.platformer.GameConfig;
import java.util.Objects;
import java.util.function.DoubleConsumer;
import javafx.animation.AnimationTimer;

/**
 * Boucle de jeu à pas fixe (60 Hz) avec interpolation temporelle au rendu.
 *
 * <p>Sépare la simulation déterministe ({@code updater}) de l'affichage ({@code renderer})
 * pour rester fluide sur tout taux de rafraîchissement d'écran (60 Hz, 144 Hz, etc.).
 */
public final class GameLoop extends AnimationTimer {

    /** Plafond du temps écoulé par image (évite la spirale de ralentissement après un blocage). */
    private static final double MAX_FRAME_TIME_SECONDS = 0.25;

    private final double fixedDt;
    private final DoubleConsumer updater;
    private final DoubleConsumer renderer;

    private long lastNanos;
    private double accumulator;

    public GameLoop(DoubleConsumer updater, DoubleConsumer renderer) {
        this(GameConfig.FIXED_DT, updater, renderer);
    }

    public GameLoop(double fixedDt, DoubleConsumer updater, DoubleConsumer renderer) {
        if (!Double.isFinite(fixedDt) || fixedDt <= 0.0) {
            throw new IllegalArgumentException("fixedDt doit être fini et strictement positif : " + fixedDt);
        }
        this.fixedDt = fixedDt;
        this.updater = Objects.requireNonNull(updater, "updater ne doit pas être null");
        this.renderer = Objects.requireNonNull(renderer, "renderer ne doit pas être null");
    }

    @Override
    public void start() {
        lastNanos = 0L;
        accumulator = 0.0;
        super.start();
    }

    @Override
    public void handle(long now) {
        if (lastNanos == 0L) {
            lastNanos = now;
            renderer.accept(0.0);
            return;
        }

        double frameTime = (now - lastNanos) * 1e-9;
        lastNanos = now;

        if (frameTime < 0.0) {
            frameTime = 0.0;
        } else if (frameTime > MAX_FRAME_TIME_SECONDS) {
            frameTime = MAX_FRAME_TIME_SECONDS;
        }

        accumulator += frameTime;
        while (accumulator >= fixedDt) {
            updater.accept(fixedDt);
            accumulator -= fixedDt;
        }

        double alpha = accumulator / fixedDt;
        renderer.accept(alpha);
    }
}
