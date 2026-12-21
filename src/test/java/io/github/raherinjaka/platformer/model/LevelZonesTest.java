package io.github.raherinjaka.platformer.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.model.level.LevelDescriptor;
import io.github.raherinjaka.platformer.model.level.LevelRegistry;
import io.github.raherinjaka.platformer.model.level.TextLevelLoader;
import io.github.raherinjaka.platformer.model.level.TileType;
import io.github.raherinjaka.platformer.model.level.Zone;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class LevelZonesTest {

    private static Level load(String name) throws IOException {
        return new TextLevelLoader(16).load(
                new LevelDescriptor("t", "T", 8, "/levels-test/" + name + ".txt"));
    }

    @Test
    void zoneDirectivesAreReadAndNeverTakenForGridLines() throws IOException {
        Level level = load("zones_ok");

        assertEquals(12, level.getWidthTiles());
        assertEquals(4, level.getHeightTiles());
        assertEquals(List.of(
                new Level.ZoneStart(Zone.FOREST, 0),
                new Level.ZoneStart(Zone.CAVERN, 4),
                new Level.ZoneStart(Zone.FOREST, 9)), level.getZones());
        assertEquals(Zone.FOREST, level.zoneAt(3));
        assertEquals(Zone.CAVERN, level.zoneAt(4));
        assertEquals(Zone.CAVERN, level.zoneAt(8));
        assertEquals(Zone.FOREST, level.zoneAt(9));
        assertEquals(Zone.FOREST, level.zoneAt(11));
    }

    @Test
    void outsideColumnsTakeTheNearestZone() throws IOException {
        Level level = load("zones_ok");

        assertEquals(Zone.FOREST, level.zoneAt(-5));
        assertEquals(Zone.FOREST, level.zoneAt(500));
    }

    @Test
    void withoutDirectiveTheWholeLevelIsForest() throws IOException {
        Level level = load("zones_none");

        assertEquals(List.of(new Level.ZoneStart(Zone.FOREST, 0)), level.getZones());
        assertEquals(Zone.FOREST, level.zoneAt(7));
    }

    @Test
    void directivesMayBeDeclaredInAnyOrder() throws IOException {
        Level level = load("zones_unordered");

        assertEquals(Zone.FOREST, level.zoneAt(2));
        assertEquals(Zone.CAVERN, level.zoneAt(3));
        assertEquals(Zone.FOREST, level.zoneAt(8));
    }

    @Test
    void theFirstLevelHasNoDirectiveAndStaysForest() throws IOException {
        Level one = new TextLevelLoader(16).load(LevelRegistry.defaultLevel());

        assertEquals(1, one.getZones().size());
        for (int col = 0; col < one.getWidthTiles(); col += 10) {
            assertEquals(Zone.FOREST, one.zoneAt(col));
        }
    }

    @Test
    void badDirectivesAreRejectedWithAClearMessage() {
        for (String name : List.of("zones_duplicate", "zones_outside", "zones_unknown_zone",
                "zones_unknown_directive", "zones_bad_number", "zones_missing_column")) {
            IOException e = assertThrows(IOException.class, () -> load(name), name);
            assertTrue(e.getMessage().contains("levels-test/" + name), e.getMessage());
        }
    }

    @Test
    void zoneNamesAreFoundIgnoringCaseAndAccents() {
        assertEquals(Optional.of(Zone.FOREST), Zone.fromName("Forêt"));
        assertEquals(Optional.of(Zone.FOREST), Zone.fromName("foret"));
        assertEquals(Optional.of(Zone.CAVERN), Zone.fromName(" CAVERNE "));
        assertEquals(Optional.empty(), Zone.fromName("lave"));
        assertEquals(Optional.empty(), Zone.fromName(null));
    }

    @Test
    void levelRejectsTwoZonesOnTheSameColumn() {
        TileType[][] grid = new TileType[2][4];
        for (TileType[] row : grid) {
            java.util.Arrays.fill(row, TileType.EMPTY);
        }
        LevelDescriptor descriptor = new LevelDescriptor("t", "T", 2, "/x");
        List<Level.ZoneStart> twice = List.of(new Level.ZoneStart(Zone.CAVERN, 2),
                new Level.ZoneStart(Zone.FOREST, 2));

        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> new Level(descriptor, 16, grid, 0, 1, 3, List.of(), List.of(), twice));
    }

    @Test
    void levelTwoGoesUnderTheHiveThenBackOutside() throws IOException {
        Level two = new TextLevelLoader(16).load(LevelRegistry.findById("level_02").orElseThrow());

        assertEquals(Zone.FOREST, two.zoneAt(0));
        assertEquals(Zone.FOREST, two.zoneAt(184));
        assertEquals(Zone.CAVERN, two.zoneAt(185));
        assertEquals(Zone.CAVERN, two.zoneAt(371));
        assertEquals(Zone.FOREST, two.zoneAt(372));
        assertEquals(Zone.FOREST, two.zoneAt(two.getFinishCol()));
    }
}
