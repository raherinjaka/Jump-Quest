package io.github.raherinjaka.platformer.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.model.level.LevelDescriptor;
import io.github.raherinjaka.platformer.model.level.TileType;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class WorldWinTest {

    private static final double DT = 1.0 / 60.0;

    @Test
    void reachingTheFinishEmitsWinExactlyOnce() {
        TileType[][] grid = new TileType[5][30];
        for (TileType[] row : grid) {
            Arrays.fill(row, TileType.EMPTY);
        }
        Arrays.fill(grid[4], TileType.SOLID);
        grid[3][6] = TileType.FINISH;
        grid[2][6] = TileType.FINISH;
        LevelDescriptor descriptor = new LevelDescriptor("test", "Test", 27, "/inutile");
        World world = new World(new Level(descriptor, 16, grid, 2, 3, 6));

        long wins = 0;
        for (int tick = 0; tick < 600; tick++) {
            world.update(DT, false, true, false, false);
            wins += world.getEvents().stream()
                    .filter(event -> event.type() == GameEvent.Type.WIN)
                    .count();
        }
        assertEquals(1, wins);
    }
}
