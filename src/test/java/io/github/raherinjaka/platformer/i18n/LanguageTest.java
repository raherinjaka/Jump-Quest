package io.github.raherinjaka.platformer.i18n;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class LanguageTest {

    @Test
    void findsALanguageFromItsCodeWhateverTheCaseOrSpaces() {
        assertEquals(Optional.of(Language.FR), Language.fromCode("fr"));
        assertEquals(Optional.of(Language.EN), Language.fromCode(" EN "));
    }

    @Test
    void unknownOrMissingCodeGivesNothing() {
        assertTrue(Language.fromCode("de").isEmpty());
        assertTrue(Language.fromCode("").isEmpty());
        assertTrue(Language.fromCode(null).isEmpty());
    }

    @Test
    void defaultLanguageIsFrench() {
        assertEquals(Language.FR, Language.DEFAULT);
    }

    @Test
    void localeMatchesTheCode() {
        for (Language language : Language.values()) {
            assertEquals(language.code(), language.locale().getLanguage());
        }
    }
}
