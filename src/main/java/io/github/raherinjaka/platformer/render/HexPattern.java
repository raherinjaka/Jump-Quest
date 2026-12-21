package io.github.raherinjaka.platformer.render;

/**
 * Motif d'alvéoles de la ruche, calculé pixel par pixel (aucune dépendance JavaFX : testable).
 *
 * <p>Une alvéole est un hexagone à pointe en haut dont le contour fait deux tons d'ambre. Placées
 * sur un réseau de {@link #CELL_WIDTH} x {@link #ROW_PITCH} px (une rangée sur deux décalée d'une
 * demi-largeur), les alvéoles se touchent par leurs bords comme dans un vrai rayon de miel.
 */
public final class HexPattern {

    /** Largeur d'une alvéole, et pas horizontal du réseau (pixels). */
    public static final int CELL_WIDTH = 32;
    /** Hauteur d'une alvéole, pointes comprises (pixels). */
    public static final int CELL_HEIGHT = 37;
    /** Pas vertical du réseau : 3/4 de la hauteur (pixels). */
    public static final int ROW_PITCH = 28;

    /** Ton clair du contour (ambre de la planche de la ruche), ARGB. */
    public static final int RING_LIGHT = 0xFFA66925;
    /** Ton sombre, côté intérieur du contour, ARGB. */
    public static final int RING_DARK = 0xFF753E16;
    public static final int TRANSPARENT = 0x00000000;

    /** Part du rayon où commence le contour clair, puis le contour sombre. */
    private static final double LIGHT_FROM = 0.84;
    private static final double DARK_FROM = 0.74;

    private HexPattern() {
    }

    /** Pixels ARGB d'une alvéole, ligne par ligne ({@link #CELL_WIDTH} x {@link #CELL_HEIGHT}). */
    public static int[] cellPixels() {
        int[] pixels = new int[CELL_WIDTH * CELL_HEIGHT];
        double cx = (CELL_WIDTH - 1) / 2.0;
        double cy = (CELL_HEIGHT - 1) / 2.0;
        double halfWidth = CELL_WIDTH / 2.0;
        double radius = CELL_HEIGHT / 2.0;
        for (int y = 0; y < CELL_HEIGHT; y++) {
            for (int x = 0; x < CELL_WIDTH; x++) {
                double dx = Math.abs(x - cx);
                double dy = Math.abs(y - cy);
                // Norme hexagonale : 1.0 sur le contour d'un hexagone à pointe en haut.
                double norm = Math.max(dx / halfWidth, (dy + dx / Math.sqrt(3.0)) / radius);
                int color = TRANSPARENT;
                if (norm <= 1.0 && norm >= LIGHT_FROM) {
                    color = RING_LIGHT;
                } else if (norm < LIGHT_FROM && norm >= DARK_FROM) {
                    color = RING_DARK;
                }
                pixels[y * CELL_WIDTH + x] = color;
            }
        }
        return pixels;
    }

    /**
     * Abscisse (pixels) de l'alvéole d'une rangée, pour une origine de réseau donnée : les rangées
     * impaires sont décalées d'une demi-largeur.
     */
    public static int cellX(int row, int index) {
        return index * CELL_WIDTH + (Math.floorMod(row, 2) == 1 ? CELL_WIDTH / 2 : 0);
    }

    /** Ordonnée (pixels) du haut des alvéoles d'une rangée. */
    public static int cellY(int row) {
        return row * ROW_PITCH;
    }
}
