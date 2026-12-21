package io.github.raherinjaka.platformer.model;

import io.github.raherinjaka.platformer.model.level.Level;
import java.util.Objects;

/**
 * Flèche tirée par le joueur : vol horizontal, sans gravité (aucune dépendance JavaFX).
 * Elle disparaît au contact d'un bloc solide, hors du niveau ou au bout de sa portée.
 */
public final class Arrow extends Entity {

    public static final int WIDTH = 10;
    public static final int HEIGHT = 5;

    private static final double SPEED = 260.0;
    /** Portée : 10 tuiles (publique : l'escargot sait de quelle distance une flèche l'atteint). */
    public static final double MAX_RANGE_PX = 160.0;
    private static final double EPSILON = 0.001;

    private double travelled;

    Arrow(double x, double y, boolean facingRight) {
        super(x, y, WIDTH, HEIGHT);
        this.vx = facingRight ? SPEED : -SPEED;
    }

    /** Avance d'un pas fixe et désactive la flèche si elle ne peut plus voler. */
    void update(double dt, Level level) {
        capturePreviousPosition();
        double step = vx * dt;
        x += step;
        travelled += Math.abs(step);
        if (travelled > MAX_RANGE_PX || isBlocked(level)) {
            alive = false;
        }
    }

    /** Vrai si la pointe est hors du niveau ou dans un bloc solide. */
    boolean isBlocked(Level level) {
        Objects.requireNonNull(level, "level requis");
        double tip = vx > 0 ? x + width - EPSILON : x;
        if (tip < 0 || tip >= level.getWidthPixels()) {
            return true;
        }
        int tile = level.getTileSize();
        int col = (int) Math.floor(tip / tile);
        int topRow = (int) Math.floor(y / tile);
        int bottomRow = (int) Math.floor((y + height - EPSILON) / tile);
        for (int row = topRow; row <= bottomRow; row++) {
            if (level.getTile(col, row).isSolid()) {
                return true;
            }
        }
        return false;
    }

    public boolean isFacingRight() {
        return vx > 0;
    }
}
