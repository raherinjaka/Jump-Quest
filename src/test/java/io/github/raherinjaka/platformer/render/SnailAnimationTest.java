package io.github.raherinjaka.platformer.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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

/** Choix des images de l'escargot et conformité de sa planche (sans JavaFX ni écran). */
class SnailAnimationTest {

    private static final double DT = 1.0 / 60.0;
    private static final double SNAIL_Y = 96 - EnemyType.SNAIL.height();

    private static Level flat() {
        TileType[][] grid = new TileType[9][60];
        for (int row = 0; row < grid.length; row++) {
            Arrays.fill(grid[row], row >= 6 ? TileType.SOLID : TileType.EMPTY);
        }
        grid[5][58] = TileType.FINISH;
        return new Level(new LevelDescriptor("anim", "Anim", 57, "/inutile"),
                16, grid, 1, 5, 58, List.of(), List.of());
    }

    private static Enemy snail() {
        return new Enemy(EnemyType.SNAIL, 700, SNAIL_Y);
    }

    /** Escargot resté assez longtemps à découvert pour pouvoir se cacher, puis qui se cache. */
    private static Enemy hiddenInItsShell(Level level, Player player) {
        Enemy snail = snail();
        for (int i = 0; i < 92; i++) {
            snail.update(level, null, DT);
        }
        snail.update(level, player, DT);
        assertEquals(Enemy.Action.SHELL, snail.getAction());
        return snail;
    }

    @Test
    void walkingUsesTheWalkRowAndCyclesThroughItsEightFrames() {
        Level level = flat();
        Enemy snail = snail();
        boolean[] seen = new boolean[SnailAnimation.WALK_FRAMES];

        for (int i = 0; i < 240; i++) { // 4 s : plus de deux tours de 1,6 s
            snail.update(level, null, DT);
            if (snail.getAction() != Enemy.Action.WALK) {
                break; // exposé 1,5 s : le joueur est absent, il marche donc tout le temps
            }
            SnailAnimation.Frame frame = SnailAnimation.frameOf(snail);
            assertEquals(SnailAnimation.WALK_ROW, frame.row());
            seen[frame.col()] = true;
        }
        for (int col = 0; col < seen.length; col++) {
            assertTrue(seen[col], "image de marche jamais utilisée : " + col);
        }
    }

    @Test
    void closingPlaysFramesZeroToThreeThenTheClosedShellLoopsOnFramesFourToSeven() {
        Level level = flat();
        Player player = new Player(700 - Player.WIDTH - 20, 96 - Player.HEIGHT);
        Enemy snail = hiddenInItsShell(level, player);

        assertEquals(new SnailAnimation.Frame(0, SnailAnimation.SHELL_ROW), SnailAnimation.frameOf(snail));
        int previous = 0;
        for (int i = 0; i < 14; i++) { // moins de 0,24 s : la fermeture
            snail.update(level, player, DT);
            SnailAnimation.Frame frame = SnailAnimation.frameOf(snail);
            assertEquals(SnailAnimation.SHELL_ROW, frame.row());
            assertTrue(frame.col() >= previous && frame.col() < SnailAnimation.CLOSING_FRAMES,
                    "fermeture : colonne " + frame.col());
            previous = frame.col();
        }
        assertEquals(SnailAnimation.CLOSING_FRAMES - 1, previous, "la fermeture va jusqu'à l'image 3");

        boolean[] seen = new boolean[SnailAnimation.CLOSED_FRAMES];
        for (int i = 0; i < 90; i++) { // coquille fermée jusqu'à la sortie (1,8 s)
            snail.update(level, player, DT);
            if (snail.getAction() != Enemy.Action.SHELL) {
                break;
            }
            SnailAnimation.Frame frame = SnailAnimation.frameOf(snail);
            assertEquals(SnailAnimation.SHELL_ROW, frame.row());
            assertTrue(frame.col() >= SnailAnimation.CLOSED_FIRST
                    && frame.col() < SnailAnimation.CLOSED_FIRST + SnailAnimation.CLOSED_FRAMES,
                    "coquille fermée : colonne " + frame.col());
            seen[frame.col() - SnailAnimation.CLOSED_FIRST] = true;
        }
        for (boolean frame : seen) {
            assertTrue(frame);
        }
    }

    @Test
    void comingOutPlaysTheClosingFramesBackwards() {
        Level level = flat();
        Player player = new Player(700 - Player.WIDTH - 20, 96 - Player.HEIGHT);
        Enemy snail = hiddenInItsShell(level, player);
        while (snail.getAction() == Enemy.Action.SHELL) {
            snail.update(level, player, DT);
        }
        assertEquals(Enemy.Action.UNSHELL, snail.getAction());

        int previous = SnailAnimation.CLOSING_FRAMES - 1;
        assertEquals(new SnailAnimation.Frame(previous, SnailAnimation.SHELL_ROW),
                SnailAnimation.frameOf(snail), "il commence par l'image 3, la dernière de la fermeture");
        while (snail.getAction() == Enemy.Action.UNSHELL) {
            snail.update(level, player, DT);
            if (snail.getAction() != Enemy.Action.UNSHELL) {
                break;
            }
            SnailAnimation.Frame frame = SnailAnimation.frameOf(snail);
            assertEquals(SnailAnimation.SHELL_ROW, frame.row());
            assertTrue(frame.col() <= previous && frame.col() >= 0, "colonne " + frame.col());
            previous = frame.col();
        }
        assertTrue(previous <= 1, "la sortie finit sur les premières images : " + previous);
        assertEquals(Enemy.Action.WALK, snail.getAction());
        assertEquals(SnailAnimation.WALK_ROW, SnailAnimation.frameOf(snail).row());
    }

    @Test
    void aStunnedSnailKeepsAValidWalkingFrame() {
        Level level = flat();
        Enemy snail = snail();
        assertFalse(snail.damage(1));

        for (int i = 0; i < 20; i++) {
            snail.update(level, null, DT);
            SnailAnimation.Frame frame = SnailAnimation.frameOf(snail);
            assertEquals(SnailAnimation.WALK_ROW, frame.row());
            assertTrue(frame.col() < SnailAnimation.WALK_FRAMES);
        }
    }

    @Test
    void theDeathAnimationPlaysTheEightDeadFramesThenEnds() {
        for (int index = 0; index < SnailAnimation.DEAD_FRAMES; index++) {
            double age = (index + 0.5) * SnailAnimation.DEAD_FRAME_TIME;
            assertEquals(new SnailAnimation.Frame(index, SnailAnimation.DEAD_ROW),
                    SnailAnimation.defeatFrameAt(age));
        }
        assertNull(SnailAnimation.defeatFrameAt(SnailAnimation.defeatDuration()));
        assertNull(SnailAnimation.defeatFrameAt(10.0));
        assertEquals(0, SnailAnimation.defeatFrameAt(0.0).col());
        assertEquals(0, SnailAnimation.defeatFrameAt(-1.0).col(), "temps négatif : première image");
        assertTrue(SnailAnimation.defeatDuration() <= 0.7, "elle tient dans la durée du « +2 »");
    }

    @Test
    void theSheetHasTheExpectedSizeAndEveryCellIsDrawn() throws IOException {
        BufferedImage sheet;
        try (InputStream in = SnailAnimationTest.class.getResourceAsStream(SnailAnimation.SHEET_PATH)) {
            assertNotNull(in, "planche absente : " + SnailAnimation.SHEET_PATH);
            sheet = ImageIO.read(in);
        }
        assertEquals(SnailAnimation.COLUMNS * SnailAnimation.CELL_WIDTH, sheet.getWidth());
        assertEquals(SnailAnimation.ROWS * SnailAnimation.CELL_HEIGHT, sheet.getHeight());

        for (int row = 0; row < SnailAnimation.ROWS; row++) {
            for (int col = 0; col < SnailAnimation.COLUMNS; col++) {
                assertTrue(hasOpaquePixel(sheet, col, row), "case vide : colonne " + col + ", ligne " + row);
            }
        }
    }

    @Test
    void feetRestOnTheBottomLineOfTheWalkingFrames() throws IOException {
        // Les pieds sont à la ligne 32 : au moins un pixel opaque sur la dernière ligne de la case.
        BufferedImage sheet;
        try (InputStream in = SnailAnimationTest.class.getResourceAsStream(SnailAnimation.SHEET_PATH)) {
            assertNotNull(in);
            sheet = ImageIO.read(in);
        }
        for (int col = 0; col < SnailAnimation.WALK_FRAMES; col++) {
            boolean touchesBottom = false;
            for (int x = 0; x < SnailAnimation.CELL_WIDTH; x++) {
                int argb = sheet.getRGB(col * SnailAnimation.CELL_WIDTH + x,
                        SnailAnimation.WALK_ROW * SnailAnimation.CELL_HEIGHT + SnailAnimation.FOOT_LINE - 1);
                touchesBottom |= (argb >>> 24) != 0;
            }
            assertTrue(touchesBottom, "l'escargot flotte dans l'image de marche " + col);
        }
    }

    private static boolean hasOpaquePixel(BufferedImage sheet, int col, int row) {
        for (int y = 0; y < SnailAnimation.CELL_HEIGHT; y++) {
            for (int x = 0; x < SnailAnimation.CELL_WIDTH; x++) {
                int argb = sheet.getRGB(col * SnailAnimation.CELL_WIDTH + x,
                        row * SnailAnimation.CELL_HEIGHT + y);
                if ((argb >>> 24) != 0) {
                    return true;
                }
            }
        }
        return false;
    }
}
