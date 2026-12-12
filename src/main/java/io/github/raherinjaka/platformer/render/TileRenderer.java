package io.github.raherinjaka.platformer.render;

import io.github.raherinjaka.platformer.GameConfig;
import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.model.level.TileType;
import java.io.IOException;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

/**
 * Rendu optimisé des tuiles visibles dans la fenêtre de la caméra.
 * Test provisoire : charge /tiles/tileset_test.png avec transparence sur #5FCDE4 si présent.
 */
public final class TileRenderer {

    private static final String TEST_TILESET_PATH = "/tiles/tileset_test.png";
    private static final int COLOR_KEY_BLUE = 0x5FCDE4;

    // Coordonnées exactes des décors dans tileset_test.png (base alignée à y = 128)
    private record PropSprite(int sx, int sy, int sw, int sh) { }

    private static final PropSprite PROP_SACK = new PropSprite(129, 113, 15, 15);
    private static final PropSprite PROP_BARREL = new PropSprite(145, 112, 15, 16);
    private static final PropSprite PROP_ROCK = new PropSprite(166, 110, 22, 18);
    private static final PropSprite PROP_TREE = new PropSprite(194, 101, 29, 27);

    private static final Color GRASS_TOP = Color.web("#4ade80");
    private static final Color GRASS_BODY = Color.web("#22c55e");
    private static final Color DIRT_MAIN = Color.web("#8b4513");
    private static final Color DIRT_SHADE = Color.web("#71360d");
    private static final Color PLATFORM_TOP = Color.web("#f59e0b");
    private static final Color PLATFORM_EDGE = Color.web("#92400e");
    private static final Color SPIKE_DARK = Color.web("#64748b");
    private static final Color SPIKE_LIGHT = Color.web("#e2e8f0");
    private static final Color FLAG_POLE = Color.web("#f8fafc");
    private static final Color FLAG_BANNER = Color.web("#ef4444");
    private static final Color FLAG_ACCENT = Color.web("#fde047");

    private final SpriteSheet testSheet;

    public TileRenderer() {
        SpriteSheet loaded = null;
        try {
            loaded = SpriteSheet.loadWithColorKey(
                    TEST_TILESET_PATH, GameConfig.TILE_SIZE, GameConfig.TILE_SIZE, COLOR_KEY_BLUE);
        } catch (IOException e) {
            System.out.println("Info : " + TEST_TILESET_PATH + " absent, rendu vectoriel utilisé.");
        }
        this.testSheet = loaded;
    }

    public void render(GraphicsContext gc, Level level, int camX, int camY, int viewWidth, int viewHeight) {
        int tile = level.getTileSize();
        // Une colonne de marge : le rocher déborde de sa case.
        int startCol = Math.max(0, camX / tile - 1);
        int endCol = Math.min(level.getWidthTiles() - 1, (camX + viewWidth) / tile);
        int startRow = Math.max(0, camY / tile);
        int endRow = Math.min(level.getHeightTiles() - 1, (camY + viewHeight) / tile);

        for (int row = startRow; row <= endRow; row++) {
            int screenY = row * tile - camY;
            for (int col = startCol; col <= endCol; col++) {
                TileType type = level.getTile(col, row);
                if (type == TileType.EMPTY) {
                    continue;
                }
                int screenX = col * tile - camX;
                drawTile(gc, level, col, row, type, screenX, screenY, tile);
            }
        }
    }

    /**
     * Dessine les décors non-solides (arbre, roche, sac, tonneau) sur les surfaces planes visibles.
     */
    public void renderDecorations(GraphicsContext gc, Level level, int camX, int camY, int viewWidth, int viewHeight) {
        if (testSheet == null) {
            return;
        }
        int tile = level.getTileSize();
        // Marge de 2 colonnes à gauche pour ne pas couper un arbre qui déborde dans l'écran
        int startCol = Math.max(4, camX / tile - 2);
        int endCol = Math.min(level.getWidthTiles() - 5, (camX + viewWidth) / tile + 1);
        int startRow = Math.max(1, camY / tile);
        int endRow = Math.min(level.getHeightTiles() - 1, (camY + viewHeight) / tile + 1);

        for (int col = startCol; col <= endCol; col++) {
            PropSprite prop = pickPropForColumn(col);
            if (prop == null) {
                continue;
            }
            for (int row = startRow; row <= endRow; row++) {
                if (isFlatGrassSurface(level, col, row, prop.sw() > tile ? 2 : 1)) {
                    int groundY = row * tile - camY;
                    int drawX = col * tile - camX;
                    int drawY = groundY - prop.sh();
                    testSheet.drawRegion(gc, prop.sx(), prop.sy(), prop.sw(), prop.sh(), drawX, drawY);
                    break;
                }
            }
        }
    }

    private PropSprite pickPropForColumn(int col) {
        if (col % 17 == 6) {
            return PROP_TREE;
        }
        if (col % 19 == 14) {
            return PROP_SACK;
        }
        return null;
    }

    private boolean isFlatGrassSurface(Level level, int col, int row, int spanCols) {
        for (int offset = 0; offset < spanCols; offset++) {
            int c = col + offset;
            if (level.getTile(c, row) != TileType.SOLID
                    || level.getTile(c, row - 1) != TileType.EMPTY
                    || level.getTile(c, row - 2) != TileType.EMPTY) {
                return false;
            }
        }
        return true;
    }

    private void drawTile(GraphicsContext gc, Level level, int col, int row,
            TileType type, int x, int y, int tile) {
        switch (type) {
            case SOLID -> drawSolidTile(gc, level, col, row, x, y, tile);
            case PLATFORM -> drawPlatformTile(gc, x, y, tile);
            case HAZARD -> drawHazardTile(gc, x, y, tile);
            case FINISH -> drawFinishTile(gc, x, y, tile);
            case ROCK -> drawSolidProp(gc, PROP_ROCK, x, y, tile);
            case BARREL -> drawSolidProp(gc, PROP_BARREL, x, y, tile);
            case EMPTY -> { }
        }
    }

    /** Décor solide : centré sur sa case, posé sur le bas de celle-ci. */
    private void drawSolidProp(GraphicsContext gc, PropSprite prop, int x, int y, int tile) {
        if (testSheet == null) {
            gc.setFill(PLATFORM_EDGE);
            gc.fillRect(x, y, tile, tile);
            return;
        }
        int dx = x - (prop.sw() - tile) / 2;
        int dy = y + tile - prop.sh();
        testSheet.drawRegion(gc, prop.sx(), prop.sy(), prop.sw(), prop.sh(), dx, dy);
    }

    private void drawSolidTile(GraphicsContext gc, Level level, int col, int row, int x, int y, int tile) {
        // Seul le sol compte : un rocher posé dessus ne doit pas effacer l'herbe.
        boolean exposedTop = level.getTile(col, row - 1) != TileType.SOLID;
        if (testSheet != null) {
            if (exposedTop) {
                boolean leftEmpty = level.getTile(col - 1, row) != TileType.SOLID;
                boolean rightEmpty = level.getTile(col + 1, row) != TileType.SOLID;
                int sheetCol = leftEmpty ? 0 : (rightEmpty ? 2 : 1);
                testSheet.drawTile(gc, sheetCol, 0, x, y);
            } else {
                testSheet.drawTile(gc, 1, 1, x, y);
            }
            return;
        }

        gc.setFill(DIRT_MAIN);
        gc.fillRect(x, y, tile, tile);

        gc.setFill(DIRT_SHADE);
        gc.fillRect(x + 2, y + 6, 4, 4);
        gc.fillRect(x + 10, y + 10, 4, 4);

        if (exposedTop) {
            gc.setFill(GRASS_BODY);
            gc.fillRect(x, y, tile, 4);
            gc.setFill(GRASS_TOP);
            gc.fillRect(x, y, tile, 2);
        }
    }

    private void drawPlatformTile(GraphicsContext gc, int x, int y, int tile) {
        if (testSheet != null) {
            testSheet.drawTile(gc, 1, 3, x, y);
            return;
        }

        gc.setFill(PLATFORM_EDGE);
        gc.fillRect(x, y, tile, 6);
        gc.setFill(PLATFORM_TOP);
        gc.fillRect(x + 1, y + 1, tile - 2, 3);
    }

    private void drawHazardTile(GraphicsContext gc, int x, int y, int tile) {
        int half = tile / 2;
        for (int i = 0; i < 2; i++) {
            int sx = x + i * half;
            gc.setFill(SPIKE_DARK);
            gc.fillPolygon(
                    new double[] { sx + 1, sx + half * 0.5, sx + half - 1 },
                    new double[] { y + tile, y + 4, y + tile },
                    3);
            gc.setFill(SPIKE_LIGHT);
            gc.fillRect(sx + half / 2 - 1, y + 6, 1, tile - 6);
        }
    }

    private void drawFinishTile(GraphicsContext gc, int x, int y, int tile) {
        gc.setFill(FLAG_POLE);
        gc.fillRect(x + tile / 2 - 1, y, 2, tile);

        gc.setFill(FLAG_BANNER);
        gc.fillRect(x + tile / 2 + 1, y + 1, 7, 8);
        gc.setFill(FLAG_ACCENT);
        gc.fillRect(x + tile / 2 + 2, y + 2, 2, 2);
        gc.fillRect(x + tile / 2 + 5, y + 5, 2, 2);
    }
}
