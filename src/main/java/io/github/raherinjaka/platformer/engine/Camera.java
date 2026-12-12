package io.github.raherinjaka.platformer.engine;

/**
 * Caméra 2D avec lissage temporel (lerp), bornée aux limites du niveau.
 *
 * <p>Les coordonnées retournées pour le rendu sont arrondies à l'entier le plus proche
 * afin d'éviter le scintillement des pixels en pixel art.
 */
public final class Camera {

    private static final double SMOOTH_SPEED = 10.0;
    private static final double PLAYER_SCREEN_RATIO_X = 0.38;
    private static final double PLAYER_SCREEN_RATIO_Y = 0.55;

    private final int viewWidth;
    private final int viewHeight;
    private final double maxX;
    private final double maxY;

    private double x;
    private double y;
    private double prevX;
    private double prevY;

    public Camera(int viewWidth, int viewHeight, int levelWidthPx, int levelHeightPx) {
        if (viewWidth <= 0 || viewHeight <= 0) {
            throw new IllegalArgumentException("Dimensions vue invalides : " + viewWidth + "x" + viewHeight);
        }
        this.viewWidth = viewWidth;
        this.viewHeight = viewHeight;
        this.maxX = Math.max(0.0, levelWidthPx - viewWidth);
        this.maxY = Math.max(0.0, levelHeightPx - viewHeight);
    }

    /** Place immédiatement la caméra sur la cible sans lissage (début ou respawn). */
    public void snapTo(double targetCenterX, double targetCenterY) {
        double targetX = clamp(targetCenterX - viewWidth * PLAYER_SCREEN_RATIO_X, maxX);
        double targetY = clamp(targetCenterY - viewHeight * PLAYER_SCREEN_RATIO_Y, maxY);
        this.x = targetX;
        this.y = targetY;
        this.prevX = targetX;
        this.prevY = targetY;
    }

    /** Met à jour la position lissée de la caméra pour le pas fixe {@code dt}. */
    public void update(double dt, double targetCenterX, double targetCenterY) {
        this.prevX = this.x;
        this.prevY = this.y;

        double targetX = clamp(targetCenterX - viewWidth * PLAYER_SCREEN_RATIO_X, maxX);
        double targetY = clamp(targetCenterY - viewHeight * PLAYER_SCREEN_RATIO_Y, maxY);

        double factor = 1.0 - Math.exp(-SMOOTH_SPEED * dt);
        this.x += (targetX - this.x) * factor;
        this.y += (targetY - this.y) * factor;
    }

    /** Coordonnée X arrondie à l'entier pour le rendu. */
    public int renderX(double alpha) {
        double t = clamp01(alpha);
        return (int) Math.round(prevX + (x - prevX) * t);
    }

    /** Coordonnée Y arrondie à l'entier pour le rendu. */
    public int renderY(double alpha) {
        double t = clamp01(alpha);
        return (int) Math.round(prevY + (y - prevY) * t);
    }

    public int getViewWidth() {
        return viewWidth;
    }

    public int getViewHeight() {
        return viewHeight;
    }

    private static double clamp(double value, double max) {
        if (value <= 0.0) {
            return 0.0;
        }
        return Math.min(max, value);
    }

    private static double clamp01(double value) {
        if (!Double.isFinite(value) || value <= 0.0) {
            return 0.0;
        }
        return Math.min(1.0, value);
    }
}
