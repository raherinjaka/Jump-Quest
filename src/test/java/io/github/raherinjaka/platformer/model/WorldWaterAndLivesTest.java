package io.github.raherinjaka.platformer.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.model.level.LevelDescriptor;
import io.github.raherinjaka.platformer.model.level.TextLevelLoader;
import io.github.raherinjaka.platformer.model.level.TileType;
import java.io.IOException;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

/** Eau piège dans le monde, et option de test « vies infinies ». */
class WorldWaterAndLivesTest {

    private static final double DT = 1.0 / 60.0;

    private static Level level(TileType trap) {
        TileType[][] grid = new TileType[6][60];
        for (TileType[] row : grid) {
            Arrays.fill(row, TileType.EMPTY);
        }
        Arrays.fill(grid[4], TileType.SOLID);
        Arrays.fill(grid[5], TileType.SOLID);
        // Eau : un étang de 2 cases. Piques : une longue haie (50 cases), plus longue que ce que
        // l'invincibilité permet de traverser, pour que le joueur se fasse toucher plusieurs fois.
        int lastTrapCol = trap == TileType.WATER ? 7 : 55;
        for (int col = 6; col <= lastTrapCol; col++) {
            if (trap == TileType.WATER) {
                grid[4][col] = TileType.WATER;
            } else {
                grid[3][col] = TileType.HAZARD;
            }
        }
        return new Level(new LevelDescriptor("t", "T", 12, "/x"), 16, grid, 0, 3, 59);
    }

    private static int runRightUntilLifeLost(World world, int maxTicks) {
        for (int tick = 0; tick < maxTicks; tick++) {
            world.update(DT, false, true, false, false);
            if (world.getEvents().stream().anyMatch(e -> e.type() == GameEvent.Type.LIFE_LOST)) {
                return tick;
            }
        }
        return -1;
    }

    @Test
    void walkingIntoWaterCostsALifeAndPutsThePlayerBackOnSafeGround() {
        World world = new World(level(TileType.WATER));

        assertTrue(runRightUntilLifeLost(world, 600) >= 0, "l'eau doit retirer une vie");
        assertEquals(Player.MAX_LIVES - 1, world.getPlayer().getLives());
        assertTrue(world.getPlayer().getX() < 6 * 16, "retour avant l'étang");
        assertTrue(world.getPlayer().isInvincible());
        assertFalse(world.isGameOver());
    }

    @Test
    void withInfiniteLivesAHazardKeepsTheInvincibilityButNeverTakesALife() {
        World world = new World(level(TileType.HAZARD));
        world.setInfiniteLives(true);

        int losses = 0;
        for (int tick = 0; tick < 3000; tick++) {
            world.update(DT, false, true, false, false);
            for (GameEvent event : world.getEvents()) {
                if (event.type() == GameEvent.Type.LIFE_LOST) {
                    losses++;
                    assertTrue(world.getPlayer().isInvincible());
                }
            }
        }
        assertTrue(losses >= 3, "le joueur retombe dans le piège plusieurs fois : " + losses);
        assertEquals(Player.MAX_LIVES, world.getPlayer().getLives());
        assertFalse(world.isGameOver());
    }

    @Test
    void infiniteLivesSurviveAReset() {
        World world = new World(level(TileType.HAZARD));
        world.setInfiniteLives(true);

        world.reset();

        assertTrue(world.getPlayer().hasInfiniteLives());
    }

    @Test
    void withoutTheOptionLivesRunOutAndTheGameIsOver() {
        World world = new World(level(TileType.HAZARD));

        assertFalse(world.getPlayer().hasInfiniteLives());
        for (int tick = 0; tick < 6000 && !world.isGameOver(); tick++) {
            world.update(DT, false, true, false, false);
        }
        assertTrue(world.isGameOver());
        assertEquals(0, world.getPlayer().getLives());
    }

    @Test
    void levelTwoWaterTilesAreAllInsideTheGridAndOnTopOfSolidGroundOrWater() throws IOException {
        Level two = new TextLevelLoader(16).load(
                io.github.raherinjaka.platformer.model.level.LevelRegistry.findById("level_02").orElseThrow());
        int water = 0;
        for (int row = 0; row < two.getHeightTiles(); row++) {
            for (int col = 0; col < two.getWidthTiles(); col++) {
                if (two.getTile(col, row) != TileType.WATER) {
                    continue;
                }
                water++;
                TileType below = two.getTile(col, row + 1);
                assertTrue(below == TileType.WATER || below.isSolid(),
                        "eau sans fond en (" + col + "," + row + ") : " + below);
            }
        }
        assertTrue(water > 0);
    }
}
