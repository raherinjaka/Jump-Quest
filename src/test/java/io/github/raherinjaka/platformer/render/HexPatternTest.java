package io.github.raherinjaka.platformer.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class HexPatternTest {

    private static int pixel(int[] pixels, int x, int y) {
        return pixels[y * HexPattern.CELL_WIDTH + x];
    }

    @Test
    void theCellHasTheAnnouncedSize() {
        assertEquals(HexPattern.CELL_WIDTH * HexPattern.CELL_HEIGHT, HexPattern.cellPixels().length);
    }

    @Test
    void theCenterAndTheCornersAreTransparentAndTheRingIsDrawn() {
        int[] pixels = HexPattern.cellPixels();
        int midX = HexPattern.CELL_WIDTH / 2;
        int midY = HexPattern.CELL_HEIGHT / 2;

        assertEquals(HexPattern.TRANSPARENT, pixel(pixels, midX, midY));
        assertEquals(HexPattern.TRANSPARENT, pixel(pixels, 0, 0));
        assertEquals(HexPattern.TRANSPARENT, pixel(pixels, HexPattern.CELL_WIDTH - 1, HexPattern.CELL_HEIGHT - 1));
        // Au milieu de la hauteur, le bord gauche et le bord droit sont deux tons d'ambre.
        assertEquals(HexPattern.RING_LIGHT, pixel(pixels, 0, midY));
        assertEquals(HexPattern.RING_LIGHT, pixel(pixels, HexPattern.CELL_WIDTH - 1, midY));
        assertEquals(HexPattern.RING_DARK, pixel(pixels, 3, midY));
    }

    @Test
    void theCellIsSymmetricLeftToRightAndTopToBottom() {
        int[] pixels = HexPattern.cellPixels();
        for (int y = 0; y < HexPattern.CELL_HEIGHT; y++) {
            for (int x = 0; x < HexPattern.CELL_WIDTH; x++) {
                assertEquals(pixel(pixels, x, y), pixel(pixels, HexPattern.CELL_WIDTH - 1 - x, y), x + "," + y);
                assertEquals(pixel(pixels, x, y), pixel(pixels, x, HexPattern.CELL_HEIGHT - 1 - y), x + "," + y);
            }
        }
    }

    @Test
    void oddRowsAreShiftedByHalfACellAndRowsAreSpacedByThePitch() {
        assertEquals(0, HexPattern.cellX(0, 0));
        assertEquals(HexPattern.CELL_WIDTH / 2, HexPattern.cellX(1, 0));
        assertEquals(HexPattern.CELL_WIDTH / 2, HexPattern.cellX(-1, 0));
        assertEquals(HexPattern.CELL_WIDTH * 3, HexPattern.cellX(2, 3));
        assertEquals(HexPattern.ROW_PITCH * 4, HexPattern.cellY(4));
        assertTrue(HexPattern.ROW_PITCH < HexPattern.CELL_HEIGHT, "les rangées s'emboîtent");
    }
}
