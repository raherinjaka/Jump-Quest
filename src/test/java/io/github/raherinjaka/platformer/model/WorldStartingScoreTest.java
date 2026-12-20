package io.github.raherinjaka.platformer.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.model.level.LevelDescriptor;
import io.github.raherinjaka.platformer.model.level.TileType;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class WorldStartingScoreTest {

    private static final double DT = 1.0 / 60.0;

    private static Level levelWithTwoCoins() {
        TileType[][] grid = new TileType[5][30];
        for (TileType[] row : grid) {
            Arrays.fill(row, TileType.EMPTY);
        }
        Arrays.fill(grid[4], TileType.SOLID);
        grid[3][20] = TileType.FINISH;
        return new Level(new LevelDescriptor("test", "Test", 18, "/inutile"), 16, grid, 2, 3, 20,
                List.of(new Level.Cell(3, 3), new Level.Cell(4, 3)));
    }

    @Test
    void aNormalWorldStartsAtZero() {
        World world = new World(levelWithTwoCoins());
        assertEquals(0, world.getScore().getCoins());
        assertEquals(0, world.getScore().getDiamonds());
        assertEquals(2, world.getCoinsAvailable());
    }

    @Test
    void aLaterLevelStartsFromTheEarnedScoreButWithANewPlayer() {
        World world = new World(levelWithTwoCoins(), new StartingScore(30, 7, 40));

        assertEquals(30, world.getScore().getCoins());
        assertEquals(7, world.getScore().getDiamonds());
        assertEquals(37, world.getScore().getTotal());
        assertEquals(42, world.getCoinsAvailable());
        assertEquals(Player.MAX_LIVES, world.getPlayer().getLives());
        assertEquals(Player.ARROWS_PER_QUIVER, world.getPlayer().getArrowCount());
    }

    @Test
    void coinsCollectedInTheLevelAreAddedToTheStartingScore() {
        World world = new World(levelWithTwoCoins(), new StartingScore(30, 7, 40));
        for (int i = 0; i < 40; i++) {
            world.update(DT, false, true, false, false);
        }
        assertEquals(32, world.getScore().getCoins());
        assertEquals(7, world.getScore().getDiamonds());
    }

    @Test
    void resetGoesBackToTheStartingScoreNotToZero() {
        World world = new World(levelWithTwoCoins(), new StartingScore(30, 7, 40));
        for (int i = 0; i < 40; i++) {
            world.update(DT, false, true, false, false);
        }

        world.reset();

        assertEquals(30, world.getScore().getCoins());
        assertEquals(7, world.getScore().getDiamonds());
    }

    @Test
    void invalidStartingScoresAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new StartingScore(-1, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new StartingScore(0, -1, 0));
        assertThrows(IllegalArgumentException.class, () -> new StartingScore(0, 0, -1));
        assertThrows(IllegalArgumentException.class, () -> new StartingScore(5, 0, 4));
        assertThrows(NullPointerException.class, () -> new World(levelWithTwoCoins(), (StartingScore) null));
    }
}
