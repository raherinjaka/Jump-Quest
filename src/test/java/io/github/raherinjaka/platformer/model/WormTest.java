package io.github.raherinjaka.platformer.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.raherinjaka.platformer.model.enemy.Enemy;
import io.github.raherinjaka.platformer.model.enemy.EnemyType;
import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.model.level.LevelDescriptor;
import io.github.raherinjaka.platformer.model.level.TileType;
import java.util.List;
import org.junit.jupiter.api.Test;

class WormTest {

    private static final double DT = 1.0 / 60.0;

    private static Level flatArenaWithWorm(int spawnCol, int wormCol) {
        int width = 30;
        int height = 8;
        TileType[][] grid = new TileType[height][width];
        for (int r = 0; r < height; r++) {
            for (int c = 0; c < width; c++) {
                grid[r][c] = r >= 6 ? TileType.SOLID : TileType.EMPTY;
            }
        }
        grid[5][width - 2] = TileType.FINISH;
        return new Level(
                new LevelDescriptor("worm_arena", "Worm Arena", 30, "/levels/level_01.txt"),
                16, grid, spawnCol, 5, width - 2,
                List.of(), List.of(new Level.EnemySpawn(EnemyType.WORM, wormCol, 5)));
    }

    @Test
    void startsHiddenAndCannotBeHitWhileUnderground() {
        Enemy worm = new Enemy(EnemyType.WORM, 100, 72);
        assertTrue(worm.isHidden());
        assertFalse(worm.canBeHit());
        assertFalse(worm.damage(1));
    }

    @Test
    void emergesThenRetreatsAfterFiveSecondsWithoutAttacking() {
        World world = new World(flatArenaWithWorm(2, 10));
        Enemy w = world.getEnemies().get(0);
        assertTrue(w.isHidden());

        // Avance jusqu'à l'émergence (délai max 3.0s)
        boolean emerged = false;
        for (int i = 0; i < 240; i++) {
            world.update(DT, false, false, false, false);
            emerged |= world.getEvents().stream()
                    .anyMatch(e -> e.type() == GameEvent.Type.ENEMY_EMERGE
                            && e.enemyType() == EnemyType.WORM);
            if (w.getAction() == Enemy.Action.WALK) {
                break;
            }
        }
        assertTrue(emerged, "Le ver doit émerger et émettre ENEMY_EMERGE");
        assertEquals(Enemy.Action.WALK, w.getAction());

        // Joueur hors portée pendant 5 secondes -> le ver rentre dans le sol
        for (int i = 0; i < 310; i++) {
            world.update(DT, false, false, false, false);
            if (w.getAction() == Enemy.Action.RETREAT || w.isHidden()) {
                break;
            }
        }
        assertTrue(w.getAction() == Enemy.Action.RETREAT || w.isHidden(),
                "Sans joueur à portée pendant 5s, le ver doit rentrer sous terre");

        for (int i = 0; i < 60 && !w.isHidden(); i++) {
            world.update(DT, false, false, false, false);
        }
        assertTrue(w.isHidden());
    }

    @Test
    void diesInTwoArrowsAndRewardsTwoDiamonds() {
        World world = new World(flatArenaWithWorm(2, 6));
        Enemy worm = world.getEnemies().get(0);

        // Attend qu'il sorte complètement
        for (int i = 0; i < 250 && worm.getAction() != Enemy.Action.WALK; i++) {
            world.update(DT, false, false, false, false);
        }
        assertFalse(worm.isHidden());

        // Tir 1
        world.update(DT, false, false, false, true);
        for (int i = 0; i < 40; i++) {
            world.update(DT, false, false, false, false);
        }
        assertTrue(worm.isAlive(), "1 flèche ne doit pas tuer le ver");

        // Tir 2 (attend fin cooldown tir et hit recovery)
        for (int i = 0; i < 30; i++) {
            world.update(DT, false, false, false, false);
        }
        world.update(DT, false, false, false, true);
        for (int i = 0; i < 40 && worm.isAlive(); i++) {
            world.update(DT, false, false, false, false);
        }
        assertFalse(worm.isAlive(), "2 flèches doivent tuer le ver");
        assertEquals(2, world.getScore().getDiamonds());
    }

    @Test
    void diesInThreeStomps() {
        Enemy worm = new Enemy(EnemyType.WORM, 100, 72);
        // Passe en surface
        Level level = flatArenaWithWorm(2, 8);
        for (int i = 0; i < 240 && worm.getAction() != Enemy.Action.WALK; i++) {
            worm.update(level, DT);
        }
        assertFalse(worm.isHidden());

        int stompDmg = EnemyType.WORM.stompDamage();
        assertFalse(worm.damage(stompDmg));
        for (int i = 0; i < 30; i++) {
            worm.update(level, DT);
        }
        assertFalse(worm.damage(stompDmg));
        for (int i = 0; i < 30; i++) {
            worm.update(level, DT);
        }
        assertTrue(worm.damage(stompDmg), "3 écrasements doivent tuer le ver");
    }
}
