package io.github.raherinjaka.platformer.physics;

/**
 * Boîte englobante alignée aux axes (Axis-Aligned Bounding Box).
 * Aucune dépendance JavaFX.
 */
public record AABB(double x, double y, double width, double height) {

    public AABB {
        if (!Double.isFinite(x) || !Double.isFinite(y)
                || !Double.isFinite(width) || !Double.isFinite(height)) {
            throw new IllegalArgumentException("Coordonnées ou dimensions non finies");
        }
        if (width < 0.0 || height < 0.0) {
            throw new IllegalArgumentException("Dimensions négatives interdites");
        }
    }

    public double left() {
        return x;
    }

    public double right() {
        return x + width;
    }

    public double top() {
        return y;
    }

    public double bottom() {
        return y + height;
    }

    public boolean intersects(AABB other) {
        return other != null
                && left() < other.right()
                && right() > other.left()
                && top() < other.bottom()
                && bottom() > other.top();
    }
}
