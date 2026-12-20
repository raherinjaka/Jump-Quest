package io.github.raherinjaka.platformer.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.model.level.LevelDescriptor;
import io.github.raherinjaka.platformer.model.level.TileType;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class PlayerTest {

    private static final double DT = 1.0 / 60.0;
    private static final int SPIKE_COL = 10;
    private static final int PIT_COL = 20;

    /** Sol plat, un pic en colonne 10 et un trou de 4 tuiles à partir de la colonne 20. */
    private static World world() {
        TileType[][] grid = new TileType[5][40];
        for (TileType[] row : grid) {
            Arrays.fill(row, TileType.EMPTY);
        }
        Arrays.fill(grid[4], TileType.SOLID);
        Arrays.fill(grid[4], PIT_COL, PIT_COL + 4, TileType.EMPTY);
        grid[3][SPIKE_COL] = TileType.HAZARD;
        LevelDescriptor descriptor = new LevelDescriptor("test", "Test", 36, "/inutile");
        return new World(new Level(descriptor, 16, grid, 2, 3, 39));
    }

    private static void walk(World world, boolean right, int ticks) {
        for (int i = 0; i < ticks; i++) {
            world.update(DT, false, right, false, false);
        }
    }

    private static void walkUntilLifeLost(World world) {
        int lives = world.getPlayer().getLives();
        for (int i = 0; i < 600 && world.getPlayer().getLives() == lives; i++) {
            walk(world, true, 1);
        }
        assertEquals(lives - 1, world.getPlayer().getLives());
    }

    @Test
    void thePlayerStartsWithFourLives() {
        assertEquals(4, Player.MAX_LIVES);
        assertEquals(4, world().getPlayer().getLives());
    }

    @Test
    void spikeCostsALifeAndRespawnsNearbyWithInvincibility() {
        World world = world();
        assertEquals(Player.MAX_LIVES, world.getPlayer().getLives());

        walkUntilLifeLost(world);

        Player player = world.getPlayer();
        assertTrue(player.isInvincible());
        assertEquals(PlayerState.HURT, player.getState());
        // Près du pic, mais avec de la marge.
        double gap = SPIKE_COL * 16 - (player.getX() + Player.WIDTH);
        assertTrue(gap >= 8 && gap < 32, "écart = " + gap);

        walk(world, true, 30);
        assertEquals(Player.MAX_LIVES - 1, player.getLives());
    }

    @Test
    void fiveArrowsThenTenCoinsForARefill() {
        Player player = new Player(0, 0);
        assertEquals(5, player.getArrowCount());

        // Carquois non vide : les pièces ne comptent pas pour la recharge.
        player.countCoinForRefill();
        assertEquals(0, player.getRefillProgress());

        for (int i = 0; i < 5; i++) {
            assertTrue(player.tryShoot());
            player.useArrow();
            player.tickTimers(1.0);
        }
        assertFalse(player.tryShoot());

        for (int i = 0; i < 9; i++) {
            player.countCoinForRefill();
        }
        assertEquals(0, player.getArrowCount());
        player.countCoinForRefill();
        assertEquals(5, player.getArrowCount());
        assertEquals(0, player.getRefillProgress());
    }

    @Test
    void invincibilityEnds() {
        World world = world();
        walkUntilLifeLost(world);

        walk(world, false, 140);
        assertTrue(world.getPlayer().isInvincible());
        walk(world, false, 20);
        assertFalse(world.getPlayer().isInvincible());
    }

    @Test
    void fallingCostsALifeEvenWhenInvincibleAndKeepsDistance() {
        World world = world();
        walkUntilLifeLost(world);

        walkUntilLifeLost(world);

        assertTrue(world.getDistanceMeters() >= PIT_COL - 3);
        assertTrue(world.getPlayer().getX() + Player.WIDTH <= PIT_COL * 16 - 8);
    }

    @Test
    void lastLifeLostEndsTheGameAndResetRestores() {
        World world = world();
        for (int life = 0; life < Player.MAX_LIVES - 1; life++) {
            walkUntilLifeLost(world);
        }
        assertEquals(1, world.getPlayer().getLives());
        walk(world, false, 200);
        walkUntilLifeLost(world);

        assertTrue(world.isGameOver());
        assertEquals(PlayerState.DEAD, world.getPlayer().getState());
        assertTrue(world.getEvents().stream().anyMatch(e -> e.type() == GameEvent.Type.GAME_OVER));
        double x = world.getPlayer().getX();
        walk(world, true, 30);
        assertEquals(x, world.getPlayer().getX(), 1e-9);
        assertTrue(world.getEvents().isEmpty());

        world.reset();
        assertEquals(Player.MAX_LIVES, world.getPlayer().getLives());
        assertTrue(world.getOutcome().isEmpty());
    }
}
