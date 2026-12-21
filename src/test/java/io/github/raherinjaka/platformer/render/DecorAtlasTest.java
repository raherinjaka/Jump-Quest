package io.github.raherinjaka.platformer.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.model.level.LevelRegistry;
import io.github.raherinjaka.platformer.model.level.TextLevelLoader;
import io.github.raherinjaka.platformer.model.level.TileType;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class DecorAtlasTest {

    private static BufferedImage image(String path) throws IOException {
        try (InputStream stream = DecorAtlasTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, "ressource absente : " + path);
            return ImageIO.read(stream);
        }
    }

    private static void assertInside(BufferedImage image, DecorAtlas.Region r) {
        assertTrue(r.x() >= 0 && r.y() >= 0
                && r.x() + r.width() <= image.getWidth()
                && r.y() + r.height() <= image.getHeight(), "hors planche : " + r);
    }

    @Test
    void fixedRegionsFitInTheirSheets() throws IOException {
        BufferedImage tiles = image(DecorAtlas.TILES);
        for (DecorAtlas.Region r : List.of(DecorAtlas.POT, DecorAtlas.STAKE, DecorAtlas.WATER,
                DecorAtlas.GRASS_TUFT, DecorAtlas.MUSHROOM, DecorAtlas.MUSHROOM_SMALL)) {
            assertInside(tiles, r);
        }
        for (DecorAtlas.Region r : List.of(DecorAtlas.HIVE_BIG, DecorAtlas.HIVE_SMALL, DecorAtlas.FLOWERS,
                DecorAtlas.BIG_MUSHROOM, DecorAtlas.CHEST, DecorAtlas.LEAVES, DecorAtlas.BUSH,
                DecorAtlas.brick(2, 1))) {
            assertInside(tiles, r);
        }
        assertInside(image(DecorAtlas.HIVE_SHEET), DecorAtlas.THORNS);
        assertInside(image(DecorAtlas.HIVE_SHEET), DecorAtlas.HONEY_DRIP);
        assertInside(image(DecorAtlas.HIVE_SHEET), DecorAtlas.CAVE_TEXTURE);
        assertInside(image(DecorAtlas.ROCKS), DecorAtlas.ROCK);
        assertInside(image(DecorAtlas.TREES), DecorAtlas.TREE_MEDIUM);
        assertInside(image(DecorAtlas.TREES), DecorAtlas.TREE_SMALL);
        assertInside(image(DecorAtlas.SKY), DecorAtlas.SKY_LAYER);
        assertInside(image(DecorAtlas.FOREST), DecorAtlas.FOREST_FAR);
        assertInside(image(DecorAtlas.FOREST), DecorAtlas.FOREST_NEAR);
    }

    @Test
    void everyGroundAndPlankCellOfTheLevelCoversItsWholeTile() throws IOException {
        BufferedImage tiles = image(DecorAtlas.TILES);
        BufferedImage hive = image(DecorAtlas.HIVE_SHEET);
        Level level = new TextLevelLoader(16).load(LevelRegistry.defaultLevel());
        for (int row = 0; row < level.getHeightTiles(); row++) {
            for (int col = 0; col < level.getWidthTiles(); col++) {
                TileType type = level.getTile(col, row);
                if (type != TileType.SOLID && type != TileType.PLATFORM && type != TileType.HONEY) {
                    continue;
                }
                List<DecorAtlas.Piece> pieces = switch (type) {
                    case SOLID -> DecorAtlas.ground(level, col, row);
                    case HONEY -> DecorAtlas.honey(level, col, row);
                    default -> DecorAtlas.plank(level, col, row);
                };
                BufferedImage sheet = type == TileType.HONEY ? hive : tiles;
                boolean[][] covered = new boolean[16][16];
                for (DecorAtlas.Piece piece : pieces) {
                    assertInside(sheet, piece.source());
                    for (int y = Math.max(0, piece.dy());
                            y < Math.min(16, piece.dy() + piece.source().height()); y++) {
                        for (int x = Math.max(0, piece.dx());
                                x < Math.min(16, piece.dx() + piece.source().width()); x++) {
                            covered[y][x] = true;
                        }
                    }
                }
                int count = 0;
                for (boolean[] line : covered) {
                    for (boolean pixel : line) {
                        count += pixel ? 1 : 0;
                    }
                }
                assertEquals(256, count, "case incomplète (" + col + "," + row + ")");
            }
        }
    }

    @Test
    void caveTextureRepeatsWithoutAVisibleSeam() throws IOException {
        BufferedImage hive = image(DecorAtlas.HIVE_SHEET);
        DecorAtlas.Region r = DecorAtlas.CAVE_TEXTURE;
        long difference = 0;
        for (int k = 0; k < r.width(); k++) {
            difference += colorDistance(hive.getRGB(r.x(), r.y() + k), hive.getRGB(r.x() + r.width() - 1, r.y() + k));
            difference += colorDistance(hive.getRGB(r.x() + k, r.y()), hive.getRGB(r.x() + k, r.y() + r.height() - 1));
        }
        assertTrue(difference / (2.0 * r.width()) < 8.0, "raccord visible : " + difference);
    }

    private static int colorDistance(int a, int b) {
        return Math.abs(((a >> 16) & 255) - ((b >> 16) & 255)) + Math.abs(((a >> 8) & 255) - ((b >> 8) & 255))
                + Math.abs((a & 255) - (b & 255));
    }

    @Test
    void waterPiecesShowTheSurfaceOnTopAndTheBodyBelowAndStayInsideTheSheet() throws IOException {
        BufferedImage tiles = image(DecorAtlas.TILES);
        TileType[][] grid = new TileType[4][8];
        for (TileType[] row : grid) {
            java.util.Arrays.fill(row, TileType.EMPTY);
        }
        for (int col = 1; col <= 6; col++) {
            grid[1][col] = TileType.WATER;
            grid[2][col] = TileType.WATER;
        }
        Level level = new Level(new io.github.raherinjaka.platformer.model.level.LevelDescriptor("t", "T", 2, "/x"),
                16, grid, 0, 0, 7);

        for (int col = 1; col <= 6; col++) {
            DecorAtlas.Piece surface = DecorAtlas.water(level, col, 1);
            DecorAtlas.Piece body = DecorAtlas.water(level, col, 2);
            assertInside(tiles, surface.source());
            assertInside(tiles, body.source());
            assertEquals(2, surface.dy(), "la surface est dessinée 2 px sous le haut de la case");
            assertEquals(14, surface.source().height());
            assertEquals(0, body.dy());
            assertEquals(16, body.source().height());
            assertEquals(surface.source().x(), body.source().x(), "même colonne de la planche");
        }
        // Le motif d'eau se répète tous les 4 cases.
        assertEquals(DecorAtlas.water(level, 1, 1).source().x(), DecorAtlas.water(level, 5, 1).source().x());
    }
}
