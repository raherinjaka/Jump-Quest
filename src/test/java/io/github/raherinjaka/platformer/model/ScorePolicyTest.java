package io.github.raherinjaka.platformer.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.model.level.LevelDescriptor;
import io.github.raherinjaka.platformer.model.level.TileType;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class ScorePolicyTest {

    @Test
    void coinsAndDiamondsAreCountedSeparately() {
        ScorePolicy score = new ScorePolicy();
        score.coinCollected();
        score.enemyDefeated(1);
        score.enemyDefeated(2);
        assertEquals(1, score.getCoins());
        assertEquals(3, score.getDiamonds());
        assertThrows(IllegalArgumentException.class, () -> score.enemyDefeated(0));

        score.reset();
        assertEquals(0, score.getCoins());
        assertEquals(0, score.getDiamonds());
    }

    @Test
    void aCoinIsCollectedOnlyOnce() {
        TileType[][] grid = new TileType[5][10];
        for (TileType[] row : grid) {
            Arrays.fill(row, TileType.EMPTY);
        }
        Arrays.fill(grid[4], TileType.SOLID);
        LevelDescriptor descriptor = new LevelDescriptor("test", "Test", 7, "/inutile");
        // Pièce posée sur le point de départ du joueur.
        World world = new World(new Level(descriptor, 16, grid, 2, 3, 9, List.of(new Level.Cell(2, 3))));

        for (int i = 0; i < 3; i++) {
            world.update(1.0 / 60.0, false, false, false, false);
        }
        assertEquals(1, world.getScore().getCoins());

        world.reset();
        assertEquals(0, world.getScore().getCoins());
    }
}
