package io.github.raherinjaka.platformer.model.enemy;

import io.github.raherinjaka.platformer.model.level.Level;

/**
 * Ennemi B : plane sans gravité. Il va et vient horizontalement autour de sa case d'apparition
 * et ondule verticalement selon une sinusoïde ; la hauteur ne dépend que du temps, donc elle
 * reste déterministe et testable.
 *
 * <p>Pendant une attaque, {@link Enemy#update} n'appelle pas ce comportement : le papillon reste
 * en suspens, puis l'ondulation reprend sans saut grâce à {@link Enemy#getFlightTime()}.
 *
 * <p>Il fait demi-tour au bout de sa zone de patrouille, devant un bloc solide et au bord du
 * niveau. Il survole les trous et les pics sans y être sensible.
 */
public final class FlyerOrToughBehavior implements EnemyBehavior {

    /** Demi-largeur de la zone de patrouille (pixels, soit 3 tuiles). */
    static final double DEFAULT_RANGE = 48.0;
    /** Amplitude de l'ondulation verticale (pixels). */
    static final double DEFAULT_AMPLITUDE = 10.0;
    /** Durée d'une ondulation complète (secondes). */
    static final double DEFAULT_PERIOD = 1.8;

    private static final double EPSILON = 0.001;

    private final double range;
    private final double amplitude;
    private final double period;

    public FlyerOrToughBehavior() {
        this(DEFAULT_RANGE, DEFAULT_AMPLITUDE, DEFAULT_PERIOD);
    }

    /**
     * @param range demi-largeur de la patrouille autour du point d'apparition (pixels, &ge; 0)
     * @param amplitude amplitude de l'ondulation verticale (pixels, &ge; 0)
     * @param period durée d'une ondulation complète (secondes, &gt; 0)
     */
    public FlyerOrToughBehavior(double range, double amplitude, double period) {
        if (!Double.isFinite(range) || range < 0.0) {
            throw new IllegalArgumentException("range invalide : " + range);
        }
        if (!Double.isFinite(amplitude) || amplitude < 0.0) {
            throw new IllegalArgumentException("amplitude invalide : " + amplitude);
        }
        if (!Double.isFinite(period) || period <= 0.0) {
            throw new IllegalArgumentException("period doit être > 0 : " + period);
        }
        this.range = range;
        this.amplitude = amplitude;
        this.period = period;
    }

    @Override
    public void update(Enemy enemy, Level level, double dt) {
        moveHorizontally(enemy, level, dt);
        enemy.setY(enemy.getOriginY() + amplitude * Math.sin(2.0 * Math.PI * enemy.getFlightTime() / period));
    }

    @Override
    public boolean needsGround() {
        return false;
    }

    private void moveHorizontally(Enemy enemy, Level level, double dt) {
        double nextX = enemy.getX() + enemy.getVx() * dt;
        double minX = enemy.getOriginX() - range;
        double maxX = enemy.getOriginX() + range;

        if (nextX < minX || nextX > maxX) {
            // Bout de patrouille : on se cale sur la borne et on repart de l'autre côté.
            enemy.setX(Math.max(minX, Math.min(maxX, nextX)));
            enemy.setVx(-enemy.getVx());
        } else if (isBlocked(enemy, level, nextX)) {
            enemy.setVx(-enemy.getVx());
        } else {
            enemy.setX(nextX);
        }
    }

    /** Vrai si le bord avant touche un bloc solide ou sort du niveau au prochain pas. */
    private static boolean isBlocked(Enemy enemy, Level level, double nextX) {
        double front = enemy.getVx() > 0 ? nextX + enemy.getWidth() - EPSILON : nextX;
        if (front < 0 || front >= level.getWidthPixels()) {
            return true;
        }
        int tile = level.getTileSize();
        int col = (int) Math.floor(front / tile);
        int topRow = (int) Math.floor(enemy.getY() / tile);
        int bottomRow = (int) Math.floor((enemy.getY() + enemy.getHeight() - EPSILON) / tile);
        for (int row = topRow; row <= bottomRow; row++) {
            if (level.getTile(col, row).isSolid()) {
                return true;
            }
        }
        return false;
    }
}
