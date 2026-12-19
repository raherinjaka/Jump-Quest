package io.github.raherinjaka.platformer.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class PlayerNameTest {

    @Test
    void stripsSpacesAtBothEnds() {
        assertEquals("Alice", PlayerName.of("  Alice \t ").value());
    }

    @Test
    void keepsSpacesInsideTheName() {
        assertEquals("Jean Pierre", PlayerName.of("Jean Pierre").value());
    }

    @Test
    void acceptsOneAndSixteenCharacters() {
        assertEquals("A", PlayerName.of("A").value());
        String sixteen = "a".repeat(16);
        assertEquals(sixteen, PlayerName.of(sixteen).value());
    }

    @Test
    void lengthIsCheckedAfterStripping() {
        String padded = "   " + "a".repeat(16) + "   ";
        assertEquals("a".repeat(16), PlayerName.of(padded).value());
    }

    @Test
    void rejectsSeventeenCharacters() {
        assertThrows(IllegalArgumentException.class, () -> PlayerName.of("a".repeat(17)));
    }

    @Test
    void rejectsNullEmptyAndBlank() {
        assertThrows(IllegalArgumentException.class, () -> PlayerName.of(null));
        assertThrows(IllegalArgumentException.class, () -> PlayerName.of(""));
        assertThrows(IllegalArgumentException.class, () -> PlayerName.of("   \t "));
    }

    @Test
    void rejectsControlCharactersInside() {
        assertThrows(IllegalArgumentException.class, () -> PlayerName.of("Al\tice"));
        assertThrows(IllegalArgumentException.class, () -> PlayerName.of("Al\nice"));
    }

    @Test
    void countsUnicodeCharactersNotJavaChars() {
        // Chaque émoji occupe 2 char Java mais compte pour un seul caractère.
        String sixteenEmojis = "\uD83D\uDE00".repeat(16);
        assertEquals(sixteenEmojis, PlayerName.of(sixteenEmojis).value());
        assertThrows(IllegalArgumentException.class,
                () -> PlayerName.of("\uD83D\uDE00".repeat(17)));
    }

    @Test
    void checkReturnsAProblemInsteadOfThrowing() {
        assertEquals(PlayerName.Problem.EMPTY, PlayerName.check("").orElseThrow());
        assertEquals(PlayerName.Problem.EMPTY, PlayerName.check(null).orElseThrow());
        assertEquals(PlayerName.Problem.EMPTY, PlayerName.check("  \t ").orElseThrow());
        assertEquals(PlayerName.Problem.TOO_LONG,
                PlayerName.check("a".repeat(17)).orElseThrow());
        assertEquals(PlayerName.Problem.FORBIDDEN_CHARACTER,
                PlayerName.check("Al\tice").orElseThrow());
        assertFalse(PlayerName.check("Alice").isPresent());
    }
}
