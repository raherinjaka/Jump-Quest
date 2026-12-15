package io.github.raherinjaka.platformer.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class GameResultTest {

    private static final PlayerName NAME = PlayerName.of("Alice");

    @Test
    void keepsAllValues() {
        GameResult result = new GameResult(NAME, "level_01", 19, 3, 30, GameOutcome.GAMEOVER);
        assertEquals(NAME, result.playerName());
        assertEquals("level_01", result.levelId());
        assertEquals(19, result.coins());
        assertEquals(3, result.diamonds());
        assertEquals(30, result.distanceMeters());
        assertEquals(GameOutcome.GAMEOVER, result.outcome());
    }

    @Test
    void scoreIsCoinsPlusDiamonds() {
        GameResult result = new GameResult(NAME, "level_01", 19, 4, 30, GameOutcome.WIN);
        assertEquals(23, result.score());
    }

    @Test
    void acceptsZeroValues() {
        GameResult result = new GameResult(NAME, "level_01", 0, 0, 0, GameOutcome.WIN);
        assertEquals(0, result.coins());
    }

    @Test
    void rejectsMissingFields() {
        assertThrows(NullPointerException.class,
                () -> new GameResult(null, "level_01", 0, 0, 0, GameOutcome.WIN));
        assertThrows(NullPointerException.class,
                () -> new GameResult(NAME, "level_01", 0, 0, 0, null));
        assertThrows(IllegalArgumentException.class,
                () -> new GameResult(NAME, null, 0, 0, 0, GameOutcome.WIN));
        assertThrows(IllegalArgumentException.class,
                () -> new GameResult(NAME, "  ", 0, 0, 0, GameOutcome.WIN));
    }

    @Test
    void rejectsNegativeValues() {
        assertThrows(IllegalArgumentException.class,
                () -> new GameResult(NAME, "level_01", -1, 0, 0, GameOutcome.WIN));
        assertThrows(IllegalArgumentException.class,
                () -> new GameResult(NAME, "level_01", 0, -1, 0, GameOutcome.WIN));
        assertThrows(IllegalArgumentException.class,
                () -> new GameResult(NAME, "level_01", 0, 0, -1, GameOutcome.WIN));
    }
}
