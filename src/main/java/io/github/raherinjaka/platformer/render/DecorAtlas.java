package io.github.raherinjaka.platformer.render;

import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.model.level.TileType;
import java.util.ArrayList;
import java.util.List;

/**
 * Coordonnées des décors dans les planches « Legacy Fantasy - High Forest » et choix des morceaux
 * selon les cases voisines. Aucune dépendance JavaFX : testable sans affichage.
 */
public final class DecorAtlas {

    public static final String TILES = "/tiles/forest/tiles.png";
    public static final String ROCKS = "/tiles/forest/rocks.png";
    public static final String TREES = "/tiles/forest/trees.png";
    public static final String SKY = "/tiles/forest/sky.png";
    public static final String FOREST = "/tiles/forest/forest.png";

    /** Zone rectangulaire d'une planche. */
    public record Region(int x, int y, int width, int height) { }

    /** Morceau de planche à dessiner, décalé par rapport au coin haut gauche de la case. */
    public record Piece(Region source, int dx, int dy) { }

    public static final Region ROCK = new Region(161, 1, 15, 14);
    public static final Region POT = new Region(368, 304, 16, 16);
    /** Pieu en bois, tronqué à 12 px : la base est plantée dans le sol. */
    public static final Region STAKE = new Region(342, 256, 5, 12);
    public static final Region WATER = new Region(96, 300, 64, 32);

    public static final Region GRASS_TUFT = new Region(353, 274, 14, 11);
    public static final Region MUSHROOM_SMALL = new Region(242, 241, 11, 14);
    public static final Region MUSHROOM = new Region(241, 257, 14, 15);
    public static final Region TREE_MEDIUM = new Region(6, 944, 88, 144);
    public static final Region TREE_SMALL = new Region(5, 1092, 70, 108);

    public static final Region SKY_LAYER = new Region(0, 0, 480, 272);
    public static final Region FOREST_FAR = new Region(464, 0, 96, 256);
    public static final Region FOREST_NEAR = new Region(112, 0, 96, 256);

    private static final int TILE = 16;

    private DecorAtlas() {
    }

    /** Morceaux d'une case de sol {@code #} : herbe, bords ou terre selon les voisines. */
    public static List<Piece> ground(Level level, int col, int row) {
        boolean top = !isGround(level, col, row - 1);
        boolean bottom = !isGround(level, col, row + 1);
        boolean left = !isGround(level, col - 1, row);
        boolean right = !isGround(level, col + 1, row);

        // Tranches horizontales {x source, largeur, décalage x}
        int[][] columns;
        if (left && right) {
            columns = new int[][] {{3, 8, 0}, {69, 8, 8}};
        } else if (left) {
            columns = new int[][] {{3, TILE, 0}};
        } else if (right) {
            columns = new int[][] {{61, TILE, 0}};
        } else {
            columns = new int[][] {{TILE + TILE * Math.floorMod(col, 3), TILE, 0}};
        }

        // Tranches verticales {y source, hauteur, décalage y}. La surface marchable de l'herbe
        // est à y = 12 dans la planche : les brins dépassent de 2 px au-dessus de la case.
        int[][] rows;
        if (top && bottom) {
            rows = new int[][] {{10, 12, -2}, {74, 6, 10}};
        } else if (top) {
            rows = new int[][] {{10, 18, -2}};
        } else if (bottom) {
            rows = new int[][] {{64, TILE, 0}};
        } else if (!isGround(level, col, row - 2)) {
            rows = new int[][] {{28, TILE, 0}};
        } else {
            rows = new int[][] {{32 + TILE * Math.floorMod(row, 2), TILE, 0}};
        }

        List<Piece> pieces = new ArrayList<>(columns.length * rows.length);
        for (int[] r : rows) {
            for (int[] c : columns) {
                pieces.add(new Piece(new Region(c[0], r[0], c[1], r[1]), c[2], r[2]));
            }
        }
        return pieces;
    }

    /** Morceaux d'une case de plateforme {@code =} : planche de 16 px de haut, comme sa collision. */
    public static List<Piece> plank(Level level, int col, int row) {
        boolean left = level.getTile(col - 1, row) != TileType.PLATFORM;
        boolean right = level.getTile(col + 1, row) != TileType.PLATFORM;

        int[][] columns;
        if (left && right) {
            columns = new int[][] {{80, 8, 0}, {120, 8, 8}};
        } else if (left) {
            columns = new int[][] {{80, TILE, 0}};
        } else if (right) {
            columns = new int[][] {{112, TILE, 0}};
        } else {
            columns = new int[][] {{96, TILE, 0}};
        }

        List<Piece> pieces = new ArrayList<>(columns.length * 2);
        for (int[] c : columns) {
            pieces.add(new Piece(new Region(c[0], 94, c[1], 12), c[2], 0));
            // Le bas de la planche est répété pour combler les 4 px restants.
            pieces.add(new Piece(new Region(c[0], 102, c[1], 4), c[2], 12));
        }
        return pieces;
    }

    /** Sous le niveau et sur les côtés, le sol continue : pas de bord dessiné au cadre du monde. */
    private static boolean isGround(Level level, int col, int row) {
        if (col < 0 || col >= level.getWidthTiles() || row >= level.getHeightTiles()) {
            return true;
        }
        return level.getTile(col, row) == TileType.SOLID;
    }
}
