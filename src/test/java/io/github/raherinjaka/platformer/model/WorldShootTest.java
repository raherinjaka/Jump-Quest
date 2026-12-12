package io.github.raherinjaka.platformer.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.model.level.LevelDescriptor;
import io.github.raherinjaka.platformer.model.level.TileType;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class WorldShootTest {

    private static final double DT = 1.0 / 60.0;

    /** Sol plat, joueur en colonne 2 ; {@code wallCol} ajoute un mur à sa hauteur (-1 : aucun). */
    private static World world(int wallCol) {
        TileType[][] grid = new TileType[5][30];
        for (TileType[] row : grid) {
            Arrays.fill(row, TileType.EMPTY);
        }
        Arrays.fill(grid[4], TileType.SOLID);
        if (wallCol >= 0) {
            grid[3][wallCol] = TileType.SOLID;
        }
        LevelDescriptor descriptor = new LevelDescriptor("test", "Test", 27, "/inutile");
        return new World(new Level(descriptor, 16, grid, 2, 3, 29));
    }

    private static void idle(World world, int ticks) {
        for (int i = 0; i < ticks; i++) {
            world.update(DT, false, false, false, false);
        }
    }

    private static void shoot(World world) {
        world.update(DT, false, false, false, true);
    }

    @Test
    void shootCreatesOneArrowAndCooldownBlocksTheNext() {
        World world = world(-1);
        shoot(world);
        shoot(world);
        assertEquals(1, world.getArrows().size());
        assertTrue(world.getPlayer().isShooting());

        idle(world, 24);
        assertFalse(world.getPlayer().isShooting());
        shoot(world);
        assertEquals(2, world.getArrows().size());
    }

    @Test
    void arrowMovesForwardThenDisappearsAtMaxRange() {
        World world = world(-1);
        shoot(world);
        double startX = world.getArrows().get(0).getX();

        idle(world, 10);
        assertTrue(world.getArrows().get(0).getX() > startX);

        idle(world, 60);
        assertTrue(world.getArrows().isEmpty());
    }

    @Test
    void noArrowSpawnsInsideAnAdjacentWall() {
        World world = world(3);
        // Le joueur avance jusqu'à toucher le mur.
        for (int i = 0; i < 10; i++) {
            world.update(DT, false, true, false, false);
        }
        shoot(world);
        assertTrue(world.getArrows().isEmpty());
    }

    @Test
    void arrowStopsOnADistantWall() {
        World world = world(6);
        shoot(world);
        assertEquals(1, world.getArrows().size());

        idle(world, 20);
        assertTrue(world.getArrows().isEmpty());
    }

    @Test
    void resetRemovesArrows() {
        World world = world(-1);
        shoot(world);
        world.reset();
        assertTrue(world.getArrows().isEmpty());
    }
}
