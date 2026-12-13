package io.github.raherinjaka.platformer.physics;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.raherinjaka.platformer.model.Player;
import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.model.level.LevelDescriptor;
import io.github.raherinjaka.platformer.model.level.TileType;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class HazardHitboxTest {

    private static final double DT = 1.0 / 60.0;

    /** Une pique en (2,3), sur un sol en ligne 4. */
    private static Level level() {
        TileType[][] grid = new TileType[5][6];
        for (TileType[] row : grid) {
            Arrays.fill(row, TileType.EMPTY);
        }
        Arrays.fill(grid[4], TileType.SOLID);
        grid[3][2] = TileType.HAZARD;
        return new Level(new LevelDescriptor("t", "T", 5, "/x"), 16, grid, 0, 3, 5);
    }

    private static PhysicsEngine.StepOutcome stepAt(double feetY) {
        Player player = new Player(2 * 16, feetY - Player.HEIGHT);
        return new PhysicsEngine().step(player, level(), DT);
    }

    @Test
    void grazingAboveTheDrawnStakesIsSafe() {
        assertEquals(PhysicsEngine.StepOutcome.NONE, stepAt(48 + 3));
    }

    @Test
    void touchingTheStakesHurts() {
        assertEquals(PhysicsEngine.StepOutcome.HAZARD, stepAt(48 + 9));
    }
}
