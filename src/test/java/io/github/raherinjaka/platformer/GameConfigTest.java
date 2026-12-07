package io.github.raherinjaka.platformer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GameConfigTest {

    @Test
    void windowDimensionsMatchIntegerScale() {
        assertTrue(GameConfig.SCALE >= 1, "Le facteur d'échelle doit être positif");
        assertEquals(GameConfig.VIEW_WIDTH * GameConfig.SCALE, GameConfig.WINDOW_WIDTH);
        assertEquals(GameConfig.VIEW_HEIGHT * GameConfig.SCALE, GameConfig.WINDOW_HEIGHT);
    }

    @Test
    void titleIsDefined() {
        assertEquals("JumpQuest", GameConfig.TITLE);
    }
}
