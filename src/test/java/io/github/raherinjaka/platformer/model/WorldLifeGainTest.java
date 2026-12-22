package io.github.raherinjaka.platformer.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

/** Les vies gagnées en tuant : branchées sur la mort d'un ennemi, par saut comme par flèche. */
class WorldLifeGainTest {

    private static final double DT = 1.0 / 60.0;
    private static final int TILE = 16;
    private static final int GROUND_ROW = 6;

    /** Arène plate de 40 colonnes avec UN escargot en colonne {@code snailCol}. */
    private static World worldWithSnail(int spawnCol, int spawnRow, int snailCol) {
        TileType[][] grid = new TileType[9][40];
        for (int row = 0; row < grid.length; row++) {
            Arrays.fill(grid[row], row >= GROUND_ROW ? TileType.SOLID : TileType.EMPTY);
        }
        grid[5][38] = TileType.FINISH;
        Level level = new Level(new LevelDescriptor("life_world", "Life World", 37, "/inutile"),
                TILE, grid, spawnCol, spawnRow, 38, List.of(),
                List.of(new Level.EnemySpawn(EnemyType.SNAIL, snailCol, 5)));
        return new World(level);
    }

    private static long count(World world, GameEvent.Type type) {
        return world.getEvents().stream().filter(e -> e.type() == type).count();
    }

    /** Le joueur tombe du ciel sur l'escargot ; renvoie le pas de sa mort, ou -1. */
    private static int stompUntilKill(World world) {
        for (int i = 0; i < 90; i++) {
            world.update(DT, false, false, false, false);
            if (count(world, GameEvent.Type.ENEMY_KILLED) > 0) {
                return i;
            }
        }
        return -1;
    }

    @Test
    void killingAtFullLivesGivesNoLifeAndNoProgress() {
        World world = worldWithSnail(6, 1, 6);

        assertTrue(stompUntilKill(world) >= 0);

        assertEquals(0, count(world, GameEvent.Type.LIFE_GAINED));
        assertEquals(Player.MAX_LIVES, world.getPlayer().getLives());
        assertEquals(0, world.getPlayer().getLifeProgress());
    }

    @Test
    void killingBelowTheMaximumStoresThePointsWithoutGainingALifeYet() {
        World world = worldWithSnail(6, 1, 6);
        world.getPlayer().loseLife();

        assertTrue(stompUntilKill(world) >= 0);

        assertEquals(EnemyType.SNAIL.lifePoints(), world.getPlayer().getLifeProgress());
        assertEquals(0, count(world, GameEvent.Type.LIFE_GAINED));
        assertEquals(Player.MAX_LIVES - 1, world.getPlayer().getLives());
    }

    @Test
    void theKillThatCompletesTwelvePointsGivesALifeAndOneEvent() {
        World world = worldWithSnail(6, 1, 6);
        world.getPlayer().loseLife();
        world.getPlayer().addLifePoints(Player.LIFE_POINTS_PER_LIFE - EnemyType.SNAIL.lifePoints());

        assertTrue(stompUntilKill(world) >= 0);

        assertEquals(1, count(world, GameEvent.Type.LIFE_GAINED));
        GameEvent gained = world.getEvents().stream()
                .filter(e -> e.type() == GameEvent.Type.LIFE_GAINED).findFirst().orElseThrow();
        assertEquals(Player.MAX_LIVES, gained.value(), "value = vies après le gain");
        assertEquals(Player.MAX_LIVES, world.getPlayer().getLives());
        assertEquals(0, world.getPlayer().getLifeProgress());
        assertFalse(world.isGameOver());
    }

    @Test
    void anArrowKillGivesTheLifeOnlyOnTheLastArrow() {
        World world = worldWithSnail(2, 5, 8);
        world.getPlayer().loseLife();
        world.getPlayer().addLifePoints(Player.LIFE_POINTS_PER_LIFE - EnemyType.SNAIL.lifePoints());
        GameEvent kill = null;
        long gains = 0;

        for (int i = 0; i < 200 && kill == null; i++) {
            boolean shoot = i == 0 || i == 45; // la pause qui suit un coup dure 0,4 s
            world.update(DT, false, false, false, shoot);
            gains += count(world, GameEvent.Type.LIFE_GAINED);
            if (count(world, GameEvent.Type.ENEMY_HIT) > 0) {
                assertEquals(0, count(world, GameEvent.Type.LIFE_GAINED), "un coup qui ne tue pas ne rapporte rien");
                assertEquals(Player.MAX_LIVES - 1, world.getPlayer().getLives());
            }
            kill = world.getEvents().stream()
                    .filter(e -> e.type() == GameEvent.Type.ENEMY_KILLED).findFirst().orElse(null);
        }

        assertNotNull(kill, "deux flèches bien espacées tuent l'escargot");
        assertEquals(1, gains);
        assertEquals(Player.MAX_LIVES, world.getPlayer().getLives());
    }

    @Test
    void withInfiniteLivesNothingIsGained() {
        World world = worldWithSnail(6, 1, 6);
        world.setInfiniteLives(true);
        world.getPlayer().loseLife(); // invincibilité, mais toujours 4 vies

        assertTrue(stompUntilKill(world) >= 0);

        assertEquals(0, count(world, GameEvent.Type.LIFE_GAINED));
        assertEquals(Player.MAX_LIVES, world.getPlayer().getLives());
        assertEquals(0, world.getPlayer().getLifeProgress());
    }

    @Test
    void restartingTheWorldGivesAFreshPlayerWithoutProgress() {
        World world = worldWithSnail(6, 1, 6);
        world.getPlayer().loseLife();
        assertTrue(stompUntilKill(world) >= 0);
        assertTrue(world.getPlayer().getLifeProgress() > 0);

        world.reset();

        assertEquals(0, world.getPlayer().getLifeProgress());
        assertEquals(Player.MAX_LIVES, world.getPlayer().getLives());
    }

    @Test
    void levelOneIsUnchangedButTheRuleAppliesToItsEnemies() throws IOException {
        Level one = new TextLevelLoader(16).load(LevelRegistry.findById("level_01").orElseThrow());
        int points = 0;
        for (Level.EnemySpawn spawn : one.getEnemySpawns()) {
            assertTrue(spawn.type() != EnemyType.SNAIL && spawn.type() != EnemyType.BOAR,
                    "le niveau 1 n'a pas reçu de nouvel ennemi");
            points += spawn.type().lifePoints();
        }

        assertTrue(points >= Player.LIFE_POINTS_PER_LIFE,
                "assez d'ennemis au niveau 1 pour gagner au moins une vie : " + points);
    }
}
