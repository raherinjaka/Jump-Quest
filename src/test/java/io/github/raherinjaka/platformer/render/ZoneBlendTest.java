package io.github.raherinjaka.platformer.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.model.level.LevelDescriptor;
import io.github.raherinjaka.platformer.model.level.LevelRegistry;
import io.github.raherinjaka.platformer.model.level.TextLevelLoader;
import io.github.raherinjaka.platformer.model.level.TileType;
import io.github.raherinjaka.platformer.model.level.Zone;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class ZoneBlendTest {

    /** 100 colonnes : forêt, caverne à partir de la colonne 40, forêt à partir de la colonne 80. */
    private static Level level() {
        TileType[][] grid = new TileType[3][100];
        for (TileType[] row : grid) {
            Arrays.fill(row, TileType.EMPTY);
        }
        return new Level(new LevelDescriptor("t", "T", 90, "/x"), 16, grid, 0, 1, 99, List.of(), List.of(),
                List.of(new Level.ZoneStart(Zone.CAVERN, 40), new Level.ZoneStart(Zone.FOREST, 80)));
    }

    private static double at(double col) {
        return ZoneBlend.cavernAmount(level(), col * 16);
    }

    @Test
    void farFromTheBordersTheBackgroundIsPureForestOrPureCavern() {
        assertEquals(0.0, at(5));
        assertEquals(0.0, at(40 - ZoneBlend.RADIUS_TILES));
        assertEquals(1.0, at(40 + ZoneBlend.RADIUS_TILES));
        assertEquals(1.0, at(60));
        assertEquals(1.0, at(80 - ZoneBlend.RADIUS_TILES));
        assertEquals(0.0, at(80 + ZoneBlend.RADIUS_TILES));
        assertEquals(0.0, at(99));
    }

    @Test
    void exactlyOnTheBorderTheTwoBackgroundsAreHalfAndHalf() {
        assertEquals(0.5, at(40), 1e-9);
        assertEquals(0.5, at(80), 1e-9);
    }

    @Test
    void theFadeIsContinuousAndGoesTheRightWay() {
        double previous = at(40 - ZoneBlend.RADIUS_TILES);
        for (double col = 40 - ZoneBlend.RADIUS_TILES; col <= 40 + ZoneBlend.RADIUS_TILES; col += 0.25) {
            double now = at(col);
            assertTrue(now >= previous - 1e-12, "entrée en caverne : doit croître à " + col);
            assertTrue(now - previous < 0.1, "saut brusque à " + col);
            previous = now;
        }
        previous = at(80 - ZoneBlend.RADIUS_TILES);
        for (double col = 80 - ZoneBlend.RADIUS_TILES; col <= 80 + ZoneBlend.RADIUS_TILES; col += 0.25) {
            double now = at(col);
            assertTrue(now <= previous + 1e-12, "sortie de caverne : doit décroître à " + col);
            previous = now;
        }
    }

    @Test
    void aLevelWithoutZonesIsAlwaysForest() throws IOException {
        Level one = new TextLevelLoader(16).load(LevelRegistry.defaultLevel());
        for (int x = 0; x < one.getWidthPixels(); x += 37) {
            assertEquals(0.0, ZoneBlend.cavernAmount(one, x));
        }
    }

    @Test
    void theCenterOutsideTheLevelStaysInRange() {
        assertEquals(0.0, ZoneBlend.cavernAmount(level(), -500));
        assertEquals(0.0, ZoneBlend.cavernAmount(level(), 99999));
    }
}
