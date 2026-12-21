package io.github.raherinjaka.platformer.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.raherinjaka.platformer.model.enemy.EnemyType;
import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.model.level.LevelDescriptor;
import io.github.raherinjaka.platformer.model.level.LevelRegistry;
import io.github.raherinjaka.platformer.model.level.TextLevelLoader;
import io.github.raherinjaka.platformer.model.level.TileType;
import java.io.IOException;
import org.junit.jupiter.api.Test;

class LevelLoaderTest {

    @Test
    void defaultLevelLoadsItsCoinsInEmptyCells() throws IOException {
        Level level = new TextLevelLoader(16).load(LevelRegistry.defaultLevel());

        assertFalse(level.getCoinCells().isEmpty());
        for (Level.Cell cell : level.getCoinCells()) {
            assertEquals(TileType.EMPTY, level.getTile(cell.col(), cell.row()), cell.toString());
        }
    }

    @Test
    void theSymbolPLoadsABoarStandingOnSolidGround() throws IOException {
        Level level = new TextLevelLoader(16).load(
                new LevelDescriptor("t", "T", 8, "/levels-test/boar_ok.txt"));

        assertEquals(1, level.getEnemySpawns().size());
        Level.EnemySpawn boar = level.getEnemySpawns().get(0);
        assertEquals(EnemyType.BOAR, boar.type());
        assertEquals(5, boar.col());
        assertEquals(2, boar.row());
        assertEquals(TileType.EMPTY, level.getTile(boar.col(), boar.row()));
    }

    @Test
    void aBoarWithoutSolidGroundBelowIsRejected() {
        IOException e = assertThrows(IOException.class, () -> new TextLevelLoader(16).load(
                new LevelDescriptor("t", "T", 8, "/levels-test/boar_no_ground.txt")));

        assertTrue(e.getMessage().contains("sans sol"), e.getMessage());
    }

    @Test
    void theSymbolZLoadsASnailStandingOnSolidGround() throws IOException {
        Level level = new TextLevelLoader(16).load(
                new LevelDescriptor("t", "T", 8, "/levels-test/snail_ok.txt"));

        assertEquals(1, level.getEnemySpawns().size());
        Level.EnemySpawn snail = level.getEnemySpawns().get(0);
        assertEquals(EnemyType.SNAIL, snail.type());
        assertEquals(5, snail.col());
        assertEquals(2, snail.row());
        assertEquals(TileType.EMPTY, level.getTile(snail.col(), snail.row()));
    }

    @Test
    void aSnailWithoutSolidGroundBelowIsRejected() {
        IOException e = assertThrows(IOException.class, () -> new TextLevelLoader(16).load(
                new LevelDescriptor("t", "T", 8, "/levels-test/snail_no_ground.txt")));

        assertTrue(e.getMessage().contains("sans sol"), e.getMessage());
    }
}
