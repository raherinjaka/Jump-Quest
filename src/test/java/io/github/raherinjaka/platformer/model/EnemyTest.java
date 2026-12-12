package io.github.raherinjaka.platformer.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.raherinjaka.platformer.model.enemy.Enemy;
import io.github.raherinjaka.platformer.model.enemy.EnemyType;
import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.model.level.LevelDescriptor;
import io.github.raherinjaka.platformer.model.level.LevelRegistry;
import io.github.raherinjaka.platformer.model.level.TextLevelLoader;
import io.github.raherinjaka.platformer.model.level.TileType;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class EnemyTest {

    private static final double DT = 1.0 / 60.0;

    /** Sol plat de la colonne 0 à 19, puis le vide ; joueur en colonne 2. */
    private static World world(int goblinCol) {
        TileType[][] grid = new TileType[6][30];
        for (TileType[] row : grid) {
            Arrays.fill(row, TileType.EMPTY);
        }
        Arrays.fill(grid[5], 0, 20, TileType.SOLID);
        LevelDescriptor descriptor = new LevelDescriptor("test", "Test", 27, "/inutile");
        return new World(new Level(descriptor, 16, grid, 2, 4, 29, List.of(),
                List.of(new Level.EnemySpawn(EnemyType.GOBLIN, goblinCol, 4))));
    }

    private static void run(World world, boolean right, boolean shoot) {
        world.update(DT, false, right, false, shoot);
    }

    @Test
    void walkerTurnsBackAtTheEdgeAndStaysOnGround() {
        World world = world(17);
        boolean turned = false;
        for (int i = 0; i < 600; i++) {
            run(world, false, false);
            if (!world.getEnemies().isEmpty()) {
                Enemy goblin = world.getEnemies().get(0);
                turned |= goblin.isFacingRight();
                assertTrue(goblin.getX() + goblin.getWidth() <= 20 * 16 + 1e-6);
            }
        }
        assertTrue(turned);
    }

    @Test
    void arrowKillsAndGivesOneDiamond() {
        World world = world(8);
        run(world, false, true);
        for (int i = 0; i < 40; i++) {
            run(world, false, false);
        }
        assertTrue(world.getEnemies().isEmpty());
        assertEquals(1, world.getScore().getDiamonds());
        assertEquals(Player.MAX_LIVES, world.getPlayer().getLives());

        world.reset();
        assertEquals(1, world.getEnemies().size());
        assertEquals(0, world.getScore().getDiamonds());
    }

    @Test
    void sideContactCostsALife() {
        World world = world(6);
        for (int i = 0; i < 200 && world.getPlayer().getLives() == Player.MAX_LIVES; i++) {
            run(world, false, false);
        }
        assertEquals(Player.MAX_LIVES - 1, world.getPlayer().getLives());
        assertEquals(1, world.getEnemies().size());

        // Invincible : le gobelin traverse sans retirer d'autre vie.
        for (int i = 0; i < 60; i++) {
            run(world, false, false);
        }
        assertEquals(Player.MAX_LIVES - 1, world.getPlayer().getLives());
    }

    @Test
    void landingOnTheHeadKillsAndBounces() {
        World world = world(6);
        Player player = world.getPlayer();
        run(world, false, false);
        Enemy goblin = world.getEnemies().get(0);
        // Place le joueur juste au-dessus du gobelin, en chute.
        player.setX(goblin.getX());
        player.setY(goblin.getY() - Player.HEIGHT - 2);
        player.setOnGround(false);
        player.setVy(200);

        run(world, false, false);

        assertTrue(world.getEnemies().isEmpty());
        assertTrue(player.getVy() < 0);
        assertEquals(Player.MAX_LIVES, player.getLives());
        assertEquals(1, world.getScore().getDiamonds());
    }

    @Test
    void defaultLevelHasEightGoblins() throws IOException {
        Level level = new TextLevelLoader(16).load(LevelRegistry.defaultLevel());
        assertEquals(8, level.getEnemySpawns().size());
    }
}
