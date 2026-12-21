package io.github.raherinjaka.platformer.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.raherinjaka.platformer.model.Player;
import io.github.raherinjaka.platformer.model.enemy.Enemy;
import io.github.raherinjaka.platformer.model.enemy.EnemyType;
import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.model.level.LevelDescriptor;
import io.github.raherinjaka.platformer.model.level.TileType;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** Choix des images du sanglier et conformité de sa planche (sans JavaFX ni écran). */
class BoarAnimationTest {

    private static final double DT = 1.0 / 60.0;

    private static Level flat() {
        TileType[][] grid = new TileType[9][60];
        for (int row = 0; row < grid.length; row++) {
            Arrays.fill(grid[row], row >= 6 ? TileType.SOLID : TileType.EMPTY);
        }
        grid[5][58] = TileType.FINISH;
        return new Level(new LevelDescriptor("anim", "Anim", 57, "/inutile"),
                16, grid, 1, 5, 58, List.of(), List.of());
    }

    private static Enemy boar() {
        return new Enemy(EnemyType.BOAR, 700, 96 - EnemyType.BOAR.height());
    }

    @Test
    void walkingUsesTheWalkRowAndCyclesThroughItsSixFrames() {
        Level level = flat();
        Enemy boar = boar();
        boolean[] seen = new boolean[BoarAnimation.WALK_FRAMES];

        for (int i = 0; i < 120; i++) {
            boar.update(level, null, DT);
            BoarAnimation.Frame frame = BoarAnimation.frameOf(boar);
            assertEquals(BoarAnimation.WALK_ROW, frame.row());
            seen[frame.col()] = true;
        }
        for (boolean frame : seen) {
            assertTrue(frame);
        }
    }

    @Test
    void alertAndRestShowTheIdleRowAndChargeShowsTheRunRow() {
        Level level = flat();
        Enemy boar = boar();
        Player player = new Player(588, 96 - Player.HEIGHT);

        boar.update(level, player, DT);
        assertEquals(Enemy.Action.ALERT, boar.getAction());
        assertEquals(BoarAnimation.IDLE_ROW, BoarAnimation.frameOf(boar).row());

        while (boar.getAction() != Enemy.Action.CHARGE) {
            boar.update(level, player, DT);
        }
        for (int i = 0; i < 6; i++) {
            boar.update(level, player, DT);
            BoarAnimation.Frame frame = BoarAnimation.frameOf(boar);
            assertEquals(BoarAnimation.RUN_ROW, frame.row());
            assertTrue(frame.col() < BoarAnimation.RUN_FRAMES);
        }

        while (boar.getAction() != Enemy.Action.REST) {
            boar.update(level, player, DT);
        }
        assertEquals(BoarAnimation.IDLE_ROW, BoarAnimation.frameOf(boar).row());
    }

    @Test
    void aStunnedBoarFlashesWithTheHitRow() {
        Level level = flat();
        Enemy boar = boar();
        assertEquals(false, boar.damage(1));

        for (int i = 0; i < 20; i++) {
            boar.update(level, null, DT);
            BoarAnimation.Frame frame = BoarAnimation.frameOf(boar);
            assertEquals(BoarAnimation.HIT_ROW, frame.row());
            assertTrue(frame.col() < BoarAnimation.HIT_FRAMES);
        }
    }

    @Test
    void theDeathAnimationPlaysTheFourHitFramesThenEnds() {
        for (int index = 0; index < BoarAnimation.HIT_FRAMES; index++) {
            double age = (index + 0.5) * BoarAnimation.HIT_FRAME_TIME;
            assertEquals(new BoarAnimation.Frame(index, BoarAnimation.HIT_ROW),
                    BoarAnimation.defeatFrameAt(age));
        }
        assertNull(BoarAnimation.defeatFrameAt(BoarAnimation.defeatDuration()));
        assertNull(BoarAnimation.defeatFrameAt(10.0));
        assertEquals(0, BoarAnimation.defeatFrameAt(0.0).col());
        assertEquals(0, BoarAnimation.defeatFrameAt(-1.0).col(), "temps négatif : première image");
    }

    @Test
    void theSheetHasTheExpectedSizeAndEveryUsedCellIsDrawn() throws IOException {
        BufferedImage sheet;
        try (InputStream in = BoarAnimationTest.class.getResourceAsStream(BoarAnimation.SHEET_PATH)) {
            assertNotNull(in, "planche absente : " + BoarAnimation.SHEET_PATH);
            sheet = ImageIO.read(in);
        }
        assertEquals(6 * BoarAnimation.CELL_WIDTH, sheet.getWidth());
        assertEquals(4 * BoarAnimation.CELL_HEIGHT, sheet.getHeight());

        int[] frames = {BoarAnimation.WALK_FRAMES, BoarAnimation.RUN_FRAMES,
                BoarAnimation.IDLE_FRAMES, BoarAnimation.HIT_FRAMES};
        for (int row = 0; row < frames.length; row++) {
            for (int col = 0; col < frames[row]; col++) {
                assertTrue(hasOpaquePixel(sheet, col, row), "case vide : colonne " + col + ", ligne " + row);
            }
        }
        // Les cases non utilisées (lignes d'idle et de hit au-delà de 4 images) restent transparentes.
        assertTrue(!hasOpaquePixel(sheet, 4, BoarAnimation.IDLE_ROW));
        assertTrue(!hasOpaquePixel(sheet, 5, BoarAnimation.HIT_ROW));
    }

    private static boolean hasOpaquePixel(BufferedImage sheet, int col, int row) {
        for (int y = 0; y < BoarAnimation.CELL_HEIGHT; y++) {
            for (int x = 0; x < BoarAnimation.CELL_WIDTH; x++) {
                int argb = sheet.getRGB(col * BoarAnimation.CELL_WIDTH + x, row * BoarAnimation.CELL_HEIGHT + y);
                if ((argb >>> 24) != 0) {
                    return true;
                }
            }
        }
        return false;
    }
}
