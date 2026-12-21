package io.github.raherinjaka.platformer.render;

import io.github.raherinjaka.platformer.GameConfig;
import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.model.level.TileType;
import io.github.raherinjaka.platformer.model.level.Zone;
import io.github.raherinjaka.platformer.physics.PhysicsConfig;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

/**
 * Rendu des décors visibles : arbres et buissons, eau, sol, blocs et objets, puis végétation.
 * Seules les cases proches de la caméra sont parcourues.
 */
public final class TileRenderer {

    private static final Color FLAG_POLE = Color.web("#f8fafc");
    private static final Color FLAG_BANNER = Color.web("#ef4444");
    private static final Color FLAG_ACCENT = Color.web("#fde047");

    /** Colonnes parcourues hors écran pour ne pas couper un arbre qui déborde. */
    private static final int TREE_MARGIN_COLS = 4;
    private static final int TREE_PERIOD = 11;
    private static final int BUSH_PERIOD = 17;
    /** Colonnes de marge pour les décors plus larges qu'une case. */
    private static final int DECOR_MARGIN_COLS = 2;
    private static final int[] STAKE_OFFSETS = {0, 6, 11};

    private final SpriteSheet tiles = load(DecorAtlas.TILES);
    private final SpriteSheet rocks = load(DecorAtlas.ROCKS);
    private final SpriteSheet trees = load(DecorAtlas.TREES);
    private final SpriteSheet hive = load(DecorAtlas.HIVE_SHEET);

    public void render(GraphicsContext gc, Level level, int camX, int camY, int viewWidth, int viewHeight) {
        int tile = level.getTileSize();
        int startCol = Math.max(0, camX / tile - 1);
        int endCol = Math.min(level.getWidthTiles() - 1, (camX + viewWidth) / tile + 1);
        int startRow = Math.max(0, camY / tile);
        int endRow = Math.min(level.getHeightTiles() - 1, (camY + viewHeight) / tile + 1);

        drawTrees(gc, level, camX, camY, startCol, endCol);
        drawBushes(gc, level, camX, camY, startCol, endCol);
        drawWater(gc, level, camX, camY, startCol, endCol);

        // Le sol d'abord : ses brins d'herbe ne doivent pas recouvrir la base des objets.
        for (int row = startRow; row <= endRow; row++) {
            for (int col = startCol; col <= endCol; col++) {
                if (level.getTile(col, row) == TileType.SOLID) {
                    draw(gc, DecorAtlas.ground(level, col, row), col * tile - camX, row * tile - camY);
                }
            }
        }
        int firstCol = Math.max(0, startCol - DECOR_MARGIN_COLS);
        int lastCol = Math.min(level.getWidthTiles() - 1, endCol + DECOR_MARGIN_COLS);
        for (int row = Math.max(0, startRow - 2); row <= endRow; row++) {
            for (int col = firstCol; col <= lastCol; col++) {
                drawObject(gc, level, col, row, col * tile - camX, row * tile - camY, tile);
            }
        }
        drawPlants(gc, level, camX, camY, startCol, endCol, startRow, endRow);
    }

    private void drawObject(GraphicsContext gc, Level level, int col, int row, int x, int y, int tile) {
        switch (level.getTile(col, row)) {
            case PLATFORM -> draw(gc, DecorAtlas.plank(level, col, row), x, y);
            case BRANCH -> {
                DecorAtlas.Piece branch = DecorAtlas.branch(level, col, row);
                drawRegion(gc, tiles, branch.source(), x + branch.dx(), y + branch.dy());
            }
            case HONEY -> {
                for (DecorAtlas.Piece piece : DecorAtlas.honey(level, col, row)) {
                    drawRegion(gc, hive, piece.source(), x + piece.dx(), y + piece.dy());
                }
                if (level.getTile(col, row + 1) == TileType.EMPTY && col % 3 == 1) {
                    drawRegion(gc, hive, DecorAtlas.HONEY_DRIP, x + 1, y + tile - 2);
                }
            }
            case BRICK -> drawRegion(gc, tiles, DecorAtlas.brick(col, row), x, y);
            case HIVE -> drawHanging(gc, DecorAtlas.HIVE_BIG, x, y, tile);
            case SMALL_HIVE -> drawHanging(gc, DecorAtlas.HIVE_SMALL, x, y, tile);
            case FLOWERS -> drawStanding(gc, DecorAtlas.FLOWERS, x, y, tile);
            case BIG_MUSHROOM -> drawStanding(gc, DecorAtlas.BIG_MUSHROOM, x, y, tile);
            case CHEST -> drawStanding(gc, DecorAtlas.CHEST, x, y, tile);
            case HAZARD -> {
                // Épines sur le miel, pieux en bois ailleurs ; même hauteur mortelle.
                if (level.getTile(col, row + 1) == TileType.HONEY) {
                    drawRegion(gc, hive, DecorAtlas.THORNS, x, y + tile - DecorAtlas.THORNS.height());
                } else {
                    drawStakes(gc, x, y, tile);
                }
            }
            case FINISH -> drawFinish(gc, level.getTile(col, row - 1) != TileType.FINISH, x, y, tile);
            case ROCK -> {
                // Dessiné deux fois pour couvrir toute la hauteur de la case solide.
                drawRegion(gc, rocks, DecorAtlas.ROCK, x, y);
                drawRegion(gc, rocks, DecorAtlas.ROCK, x, y + tile - DecorAtlas.ROCK.height());
            }
            case BARREL -> drawRegion(gc, tiles, DecorAtlas.POT, x, y);
            case WATER -> {
                DecorAtlas.Piece water = DecorAtlas.water(level, col, row);
                drawRegion(gc, tiles, water.source(), x + water.dx(), y + water.dy());
            }
            case EMPTY, SOLID -> { }
        }
    }

    /** Décor accroché au plafond de sa case (ruche sous une branche ou du miel). */
    private void drawHanging(GraphicsContext gc, DecorAtlas.Region r, int x, int y, int tile) {
        drawRegion(gc, tiles, r, x + (tile - r.width()) / 2, y - 3);
    }

    /** Décor posé sur le bas de sa case. */
    private void drawStanding(GraphicsContext gc, DecorAtlas.Region r, int x, int y, int tile) {
        drawRegion(gc, tiles, r, x + (tile - r.width()) / 2, y + tile - r.height() + 1);
    }

    /** Buissons au second plan, sur le sol principal. */
    private void drawBushes(GraphicsContext gc, Level level, int camX, int camY, int startCol, int endCol) {
        int tile = level.getTileSize();
        DecorAtlas.Region bush = DecorAtlas.BUSH;
        for (int col = Math.max(0, startCol - 8); col <= endCol + 8; col++) {
            if (col % BUSH_PERIOD != 9 || level.zoneAt(col) == Zone.CAVERN) {
                continue;
            }
            int surface = groundSurfaceRow(level, col);
            if (surface >= 0 && groundSurfaceRow(level, col - 2) == surface
                    && groundSurfaceRow(level, col + 2) == surface) {
                drawRegion(gc, tiles, bush, col * tile - bush.width() / 2 - camX,
                        surface * tile - bush.height() + 4 - camY);
            }
        }
    }

    private void drawStakes(GraphicsContext gc, int x, int y, int tile) {
        int top = y + tile - (int) PhysicsConfig.HAZARD_HEIGHT;
        for (int offset : STAKE_OFFSETS) {
            drawRegion(gc, tiles, DecorAtlas.STAKE, x + offset, top);
        }
    }

    /** Eau au fond des trous ; elle dépasse sous les bords voisins, irréguliers. */
    private void drawWater(GraphicsContext gc, Level level, int camX, int camY, int startCol, int endCol) {
        int tile = level.getTileSize();
        int bottomRow = level.getHeightTiles() - 1;
        DecorAtlas.Region water = DecorAtlas.WATER;
        int y = level.getHeightPixels() - water.height() - camY;
        for (int col = startCol; col <= endCol; col++) {
            if (level.zoneAt(col) == Zone.CAVERN) {
                continue; // pas d'eau décorative dans la ruche
            }
            boolean nearPit = false;
            for (int c = Math.max(0, col - 1); c <= Math.min(level.getWidthTiles() - 1, col + 1); c++) {
                nearPit |= level.getTile(c, bottomRow) == TileType.EMPTY;
            }
            if (nearPit) {
                int sx = water.x() + Math.floorMod(col, water.width() / tile) * tile;
                tiles.drawRegion(gc, sx, water.y(), tile, water.height(), col * tile - camX, y);
            }
        }
    }

    /** Arbres de fond, uniquement sur le sol principal (relié au bas du niveau). */
    private void drawTrees(GraphicsContext gc, Level level, int camX, int camY, int startCol, int endCol) {
        int tile = level.getTileSize();
        int first = Math.max(1, startCol - TREE_MARGIN_COLS);
        int last = Math.min(level.getWidthTiles() - 2, endCol + TREE_MARGIN_COLS);
        for (int col = first; col <= last; col++) {
            if (col % TREE_PERIOD != 4 || level.zoneAt(col) == Zone.CAVERN) {
                continue;
            }
            int surface = groundSurfaceRow(level, col);
            if (surface < 0 || groundSurfaceRow(level, col - 1) != surface
                    || groundSurfaceRow(level, col + 1) != surface) {
                continue;
            }
            DecorAtlas.Region tree = col % 3 == 0 ? DecorAtlas.TREE_MEDIUM : DecorAtlas.TREE_SMALL;
            int x = col * tile + tile / 2 - tree.width() / 2 - camX;
            int y = surface * tile - tree.height() + 2 - camY;
            drawRegion(gc, trees, tree, x, y);
        }
    }

    private void drawPlants(GraphicsContext gc, Level level, int camX, int camY,
            int startCol, int endCol, int startRow, int endRow) {
        int tile = level.getTileSize();
        for (int col = startCol; col <= endCol; col++) {
            DecorAtlas.Region plant = plantFor(col);
            if (plant == null || level.zoneAt(col) == Zone.CAVERN) {
                continue;
            }
            for (int row = Math.max(1, startRow); row <= endRow; row++) {
                if (level.getTile(col, row) == TileType.SOLID
                        && level.getTile(col, row - 1) == TileType.EMPTY) {
                    drawRegion(gc, tiles, plant,
                            col * tile + (tile - plant.width()) / 2 - camX,
                            row * tile - plant.height() - camY);
                }
            }
        }
    }

    /** Choix fixe par colonne : le décor ne change pas d'une image à l'autre. */
    private static DecorAtlas.Region plantFor(int col) {
        if (col % 31 == 19) {
            return DecorAtlas.LEAVES;
        }
        if (col % 7 == 2) {
            return DecorAtlas.GRASS_TUFT;
        }
        if (col % 23 == 12) {
            return DecorAtlas.MUSHROOM;
        }
        if (col % 29 == 17) {
            return DecorAtlas.MUSHROOM_SMALL;
        }
        return null;
    }

    private static int groundSurfaceRow(Level level, int col) {
        int row = level.getHeightTiles();
        while (row > 0 && level.getTile(col, row - 1) == TileType.SOLID) {
            row--;
        }
        return row == level.getHeightTiles() ? -1 : row;
    }

    private void draw(GraphicsContext gc, List<DecorAtlas.Piece> pieces, int x, int y) {
        for (DecorAtlas.Piece piece : pieces) {
            drawRegion(gc, tiles, piece.source(), x + piece.dx(), y + piece.dy());
        }
    }

    private static void drawRegion(GraphicsContext gc, SpriteSheet sheet, DecorAtlas.Region r, int x, int y) {
        sheet.drawRegion(gc, r.x(), r.y(), r.width(), r.height(), x, y);
    }

    private static void drawFinish(GraphicsContext gc, boolean top, int x, int y, int tile) {
        gc.setFill(FLAG_POLE);
        gc.fillRect(x + tile / 2 - 1, y, 2, tile);
        if (!top) {
            return;
        }
        gc.setFill(FLAG_BANNER);
        gc.fillRect(x + tile / 2 + 1, y + 1, 7, 8);
        gc.setFill(FLAG_ACCENT);
        gc.fillRect(x + tile / 2 + 2, y + 2, 2, 2);
        gc.fillRect(x + tile / 2 + 5, y + 5, 2, 2);
    }

    /** Ces images sont embarquées dans le JAR : leur absence est une erreur de build. */
    private static SpriteSheet load(String path) {
        try {
            return SpriteSheet.load(path, GameConfig.TILE_SIZE, GameConfig.TILE_SIZE);
        } catch (IOException e) {
            throw new UncheckedIOException("Décor introuvable : " + path, e);
        }
    }
}
