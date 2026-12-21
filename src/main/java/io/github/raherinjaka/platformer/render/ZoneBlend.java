package io.github.raherinjaka.platformer.render;

import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.model.level.Zone;
import java.util.List;
import java.util.Objects;

/**
 * Fondu entre le fond de forêt et le fond de caverne autour des limites de zones (aucune
 * dépendance JavaFX : testable). Le fondu s'étend sur {@link #RADIUS_TILES} cases de chaque côté
 * de la limite et suit le centre de la caméra, jamais le joueur.
 */
public final class ZoneBlend {

    /** Demi-largeur du fondu, en cases. */
    public static final double RADIUS_TILES = 8.0;

    private ZoneBlend() {
    }

    /**
     * @param centerX abscisse monde (pixels) du centre de l'écran
     * @return 0 pour un fond de forêt complet, 1 pour un fond de caverne complet, entre les deux
     *         près d'une limite de zone
     */
    public static double cavernAmount(Level level, double centerX) {
        Objects.requireNonNull(level, "level requis");
        double col = centerX / level.getTileSize();
        double result = value(level.zoneAt((int) Math.floor(col)));
        double nearest = Double.MAX_VALUE;

        List<Level.ZoneStart> zones = level.getZones();
        for (int i = 1; i < zones.size(); i++) {
            Zone before = zones.get(i - 1).zone();
            Zone after = zones.get(i).zone();
            double border = zones.get(i).col();
            double distance = Math.abs(col - border);
            if (before == after || distance >= RADIUS_TILES || distance >= nearest) {
                continue;
            }
            nearest = distance;
            double t = (col - (border - RADIUS_TILES)) / (2.0 * RADIUS_TILES);
            double smooth = t * t * (3.0 - 2.0 * t);
            result = value(before) + (value(after) - value(before)) * smooth;
        }
        return Math.max(0.0, Math.min(1.0, result));
    }

    private static double value(Zone zone) {
        return zone == Zone.CAVERN ? 1.0 : 0.0;
    }
}
