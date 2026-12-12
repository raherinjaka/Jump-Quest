package io.github.raherinjaka.platformer.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.model.level.LevelRegistry;
import io.github.raherinjaka.platformer.model.level.TextLevelLoader;
import io.github.raherinjaka.platformer.model.level.TileType;
import java.io.IOException;
import org.junit.jupiter.api.Test;

class LevelLoaderTest {

    @Test
    void defaultLevelLoadsItsCoinsInEmptyCells() throws IOException {
        Level level = new TextLevelLoader(16).load(LevelRegistry.defaultLevel());

        assertFalse(level.getCoinCells().isEmpty());
        for (Level.Cell cell : level.getCoinCells()) {
            assertEquals(TileType.EMPTY, level.getTile(cell.col(), cell.row()), cell.toString());
        }
    }
}
