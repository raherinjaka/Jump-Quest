package io.github.raherinjaka.platformer.model;

/**
 * Base commune aux entités mobiles du monde (aucune dépendance JavaFX).
 *
 * <p>Stocke la position courante et précédente pour permettre l'interpolation au rendu.
 */
public abstract class Entity {

    protected double x;
    protected double y;
    protected double prevX;
    protected double prevY;
    protected double vx;
    protected double vy;
    protected final int width;
    protected final int height;
    protected boolean alive = true;

    protected Entity(double x, double y, int width, int height) {
        validateFinite(x, "x");
        validateFinite(y, "y");
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Dimensions invalides : " + width + "x" + height);
        }
        this.x = x;
        this.y = y;
        this.prevX = x;
        this.prevY = y;
        this.width = width;
        this.height = height;
    }

    /** Mémorise la position courante avant un pas de simulation. */
    public void capturePreviousPosition() {
        this.prevX = this.x;
        this.prevY = this.y;
    }

    /** Position X interpolée pour {@code alpha} dans [0, 1]. */
    public double interpolatedX(double alpha) {
        double t = clamp01(alpha);
        return prevX + (x - prevX) * t;
    }

    /** Position Y interpolée pour {@code alpha} dans [0, 1]. */
    public double interpolatedY(double alpha) {
        double t = clamp01(alpha);
        return prevY + (y - prevY) * t;
    }

    public double getX() {
        return x;
    }

    public void setX(double x) {
        validateFinite(x, "x");
        this.x = x;
    }

    public double getY() {
        return y;
    }

    public void setY(double y) {
        validateFinite(y, "y");
        this.y = y;
    }

    public double getVx() {
        return vx;
    }

    public void setVx(double vx) {
        validateFinite(vx, "vx");
        this.vx = vx;
    }

    public double getVy() {
        return vy;
    }

    public void setVy(double vy) {
        validateFinite(vy, "vy");
        this.vy = vy;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public boolean isAlive() {
        return alive;
    }

    public void setAlive(boolean alive) {
        this.alive = alive;
    }

    public double getCenterX() {
        return x + width * 0.5;
    }

    public double getCenterY() {
        return y + height * 0.5;
    }

    protected static void validateFinite(double value, String name) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " doit être un nombre fini : " + value);
        }
    }

    private static double clamp01(double value) {
        if (!Double.isFinite(value) || value <= 0.0) {
            return 0.0;
        }
        return Math.min(1.0, value);
    }
}
