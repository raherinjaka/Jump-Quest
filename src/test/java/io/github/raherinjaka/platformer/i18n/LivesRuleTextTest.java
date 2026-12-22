package io.github.raherinjaka.platformer.i18n;

import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.raherinjaka.platformer.model.Player;
import io.github.raherinjaka.platformer.model.enemy.EnemyType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Le texte des Options sur les vies gagnées contient les vrais nombres, dans les deux langues. */
class LivesRuleTextTest {

    @AfterEach
    void backToDefaultLanguage() {
        Messages.setLanguage(Language.DEFAULT);
    }

    private static String text() {
        return Messages.format("options.lives",
                Player.killsForOneLife(EnemyType.BEE),
                Player.killsForOneLife(EnemyType.WORM),
                Player.killsForOneLife(EnemyType.GOBLIN),
                Player.killsForOneLife(EnemyType.BOAR),
                Player.killsForOneLife(EnemyType.SNAIL));
    }

    @Test
    void frenchTextGivesTheKillsNeededForEachEnemy() {
        Messages.setLanguage(Language.FR);
        String text = text();

        assertTrue(text.contains("3 ABEILLES"), text);
        assertTrue(text.contains("4 VERS"), text);
        assertTrue(text.contains("6 GOBELINS"), text);
        assertTrue(text.contains("4 SANGLIERS"), text);
        assertTrue(text.contains("6 ESCARGOTS"), text);
    }

    @Test
    void englishTextGivesTheKillsNeededForEachEnemy() {
        Messages.setLanguage(Language.EN);
        String text = text();

        assertTrue(text.contains("3 BEES"), text);
        assertTrue(text.contains("4 WORMS"), text);
        assertTrue(text.contains("6 GOBLINS"), text);
        assertTrue(text.contains("4 BOARS"), text);
        assertTrue(text.contains("6 SNAILS"), text);
    }

    @Test
    void theTextIsShortEnoughForTwoLinesOfTheOptionsBar() {
        for (Language language : Language.values()) {
            Messages.setLanguage(language);
            // Barre de ~800 px en police de 10 px : environ 80 caractères par ligne.
            assertTrue(text().length() <= 160, language + " : " + text().length());
        }
    }
}
