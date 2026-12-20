package io.github.raherinjaka.platformer.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class StartLevelOptionTest {

    @Test
    void withoutAnySettingTheGameStartsAtLevelOne() {
        assertEquals(0, StartLevelOption.parse(null, 2));
        assertEquals(0, StartLevelOption.parse("", 2));
        assertEquals(0, StartLevelOption.parse("   ", 2));
    }

    @Test
    void aValidNumberGivesTheMatchingIndex() {
        assertEquals(0, StartLevelOption.parse("1", 2));
        assertEquals(1, StartLevelOption.parse("2", 2));
        assertEquals(1, StartLevelOption.parse(" 2 ", 2));
    }

    @Test
    void anInvalidSettingIsIgnoredAndLevelOneIsUsed() {
        assertEquals(0, StartLevelOption.parse("0", 2));
        assertEquals(0, StartLevelOption.parse("3", 2));
        assertEquals(0, StartLevelOption.parse("-1", 2));
        assertEquals(0, StartLevelOption.parse("deux", 2));
    }

    @Test
    void aCampaignNeedsAtLeastOneLevel() {
        assertThrows(IllegalArgumentException.class, () -> StartLevelOption.parse("1", 0));
    }
}
