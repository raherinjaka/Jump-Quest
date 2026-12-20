package io.github.raherinjaka.platformer.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.raherinjaka.platformer.model.enemy.EnemyType;
import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.model.level.LevelRegistry;
import io.github.raherinjaka.platformer.model.level.TextLevelLoader;
import io.github.raherinjaka.platformer.model.level.TileType;
import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class Level02Test {

    /** Largeur de l'écran du jeu en tuiles (384 / 16). */
    private static final int SCREEN_TILES = 24;

    private static Level one;
    private static Level two;

    @BeforeAll
    static void load() throws IOException {
        TextLevelLoader loader = new TextLevelLoader(16);
        one = loader.load(LevelRegistry.findById("level_01").orElseThrow());
        two = loader.load(LevelRegistry.findById("level_02").orElseThrow());
    }

    private static Map<EnemyType, Integer> count(Level level) {
        Map<EnemyType, Integer> counts = new EnumMap<>(EnemyType.class);
        for (Level.EnemySpawn spawn : level.getEnemySpawns()) {
            counts.merge(spawn.type(), 1, Integer::sum);
        }
        return counts;
    }

    private static int hazards(Level level) {
        int total = 0;
        for (int row = 0; row < level.getHeightTiles(); row++) {
            for (int col = 0; col < level.getWidthTiles(); col++) {
                if (level.getTile(col, row).isHazard()) {
                    total++;
                }
            }
        }
        return total;
    }

    /** Colonnes sans aucun sol (trous) sur la ligne la plus basse : un trou compte une fois. */
    private static int pits(Level level) {
        int bottom = level.getHeightTiles() - 1;
        int pits = 0;
        boolean inPit = false;
        for (int col = 0; col < level.getWidthTiles(); col++) {
            boolean empty = !level.getTile(col, bottom).isSolid();
            if (empty && !inPit) {
                pits++;
            }
            inPit = empty;
        }
        return pits;
    }

    @Test
    void levelTwoIsAbout400MetersLongAndTallerThanLevelOne() {
        assertEquals(400, two.getTargetDistanceMeters());
        assertTrue(two.getHeightTiles() > one.getHeightTiles());
        assertTrue(two.getHeightTiles() <= 40);
    }

    @Test
    void levelTwoIsHarderThanLevelOne() {
        Map<EnemyType, Integer> first = count(one);
        Map<EnemyType, Integer> second = count(two);
        for (EnemyType type : EnemyType.values()) {
            assertTrue(second.getOrDefault(type, 0) > first.getOrDefault(type, 0),
                    "plus de " + type + " attendus au niveau 2");
        }
        assertTrue(hazards(two) > hazards(one), "plus de piques");
        assertTrue(pits(two) > pits(one), "plus de trous");
    }

    @Test
    void thereAreNeverMoreThanFourBeesOnOneScreen() {
        for (int start = 0; start + SCREEN_TILES <= two.getWidthTiles(); start++) {
            int from = start;
            long bees = two.getEnemySpawns().stream()
                    .filter(spawn -> spawn.type() == EnemyType.BEE)
                    .filter(spawn -> spawn.col() >= from && spawn.col() < from + SCREEN_TILES)
                    .count();
            assertTrue(bees <= 4, bees + " abeilles à partir de la colonne " + start);
        }
    }

    @Test
    void thereAreEnoughCoinsToRefillTheQuiver() {
        // 10 pièces = 1 recharge de 5 flèches ; au moins quelques recharges complètes.
        assertTrue(two.getCoinCells().size() >= 5 * Player.COINS_PER_REFILL);
    }

    @Test
    void groundEnemiesStandOnSolidBlocksNotOnBranches() {
        for (Level.EnemySpawn spawn : two.getEnemySpawns()) {
            if (spawn.type().behavior().needsGround()) {
                TileType below = two.getTile(spawn.col(), spawn.row() + 1);
                assertTrue(below.isSolid(), spawn + " n'a pas de sol solide dessous : " + below);
            }
        }
    }

    @Test
    void theStartIsOnTheLeftAndTheFinishLineIsFarOnTheRight() {
        assertTrue(two.getSpawnX() < 16 * 10);
        assertTrue(two.getFinishCol() > two.getWidthTiles() - 10);
    }
}
