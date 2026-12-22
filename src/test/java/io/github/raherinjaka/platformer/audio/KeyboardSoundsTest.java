package io.github.raherinjaka.platformer.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Frappe au clavier du champ du nom : variée, jamais deux fois la même de suite. */
class KeyboardSoundsTest {

    @Test
    void neverTheSameVariantTwiceInARow() {
        KeyboardSounds sounds = new KeyboardSounds(new Random(42));
        SoundEffect previous = sounds.next();
        for (int i = 0; i < 2000; i++) {
            SoundEffect next = sounds.next();
            assertNotEquals(previous, next);
            previous = next;
        }
    }

    @Test
    void usesEveryVariantAndOnlyKeyboardSounds() {
        KeyboardSounds sounds = new KeyboardSounds(new Random(7));
        Set<SoundEffect> seen = EnumSet.noneOf(SoundEffect.class);
        for (int i = 0; i < 500; i++) {
            seen.add(sounds.next());
        }
        assertEquals(Set.copyOf(KeyboardSounds.VARIANTS), seen);
        assertEquals(5, seen.size());
    }

    @Test
    void sameSeedGivesTheSameSequence() {
        KeyboardSounds first = new KeyboardSounds(new Random(1));
        KeyboardSounds second = new KeyboardSounds(new Random(1));
        for (int i = 0; i < 50; i++) {
            assertEquals(first.next(), second.next());
        }
    }

    @Test
    void keyboardSoundsAreSofterThanClicksButStillAudible() {
        for (SoundEffect key : KeyboardSounds.VARIANTS) {
            assertTrue(key.gain() < 0.5, key + " doit rester discret");
            assertTrue(key.gain() >= 0.2, key + " doit rester audible");
        }
    }

    @Test
    void printableCharactersMakeASoundButControlKeysDoNot() {
        assertTrue(KeyboardSounds.isTypedCharacter("a"));
        assertTrue(KeyboardSounds.isTypedCharacter("Z"));
        assertTrue(KeyboardSounds.isTypedCharacter("7"));
        assertTrue(KeyboardSounds.isTypedCharacter(" "));
        assertTrue(KeyboardSounds.isTypedCharacter("é"));
        assertTrue(KeyboardSounds.isTypedCharacter("_"));
        assertFalse(KeyboardSounds.isTypedCharacter("\r"));
        assertFalse(KeyboardSounds.isTypedCharacter("\n"));
        assertFalse(KeyboardSounds.isTypedCharacter("\t"));
        assertFalse(KeyboardSounds.isTypedCharacter("\b"));
        assertFalse(KeyboardSounds.isTypedCharacter("\u001b"));
        assertFalse(KeyboardSounds.isTypedCharacter("\u007f"));
        assertFalse(KeyboardSounds.isTypedCharacter(""));
        assertFalse(KeyboardSounds.isTypedCharacter(null));
    }
}
