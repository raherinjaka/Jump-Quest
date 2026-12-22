package io.github.raherinjaka.platformer.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.raherinjaka.platformer.model.enemy.EnemyType;
import org.junit.jupiter.api.Test;

/** Règle des vies gagnées : 12 points de vie = 1 vie, 4 vies au maximum. */
class PlayerLifePointsTest {

    private static Player playerWithLives(int lives) {
        Player player = new Player(0, 0);
        while (player.getLives() > lives) {
            player.loseLife();
        }
        return player;
    }

    @Test
    void everyEnemyTypeGivesBetweenOneAndTwelvePoints() {
        for (EnemyType type : EnemyType.values()) {
            assertTrue(type.lifePoints() >= 1 && type.lifePoints() <= Player.LIFE_POINTS_PER_LIFE,
                    type + " : " + type.lifePoints());
        }
    }

    @Test
    void theValuesAreThoseChosenForTheGame() {
        assertEquals(12, Player.LIFE_POINTS_PER_LIFE);
        assertEquals(4, EnemyType.BEE.lifePoints());
        assertEquals(3, EnemyType.WORM.lifePoints());
        assertEquals(2, EnemyType.GOBLIN.lifePoints());
        assertEquals(3, EnemyType.BOAR.lifePoints());
        assertEquals(2, EnemyType.SNAIL.lifePoints());
    }

    @Test
    void killsNeededForOneLifeMatchTheRule() {
        assertEquals(3, Player.killsForOneLife(EnemyType.BEE), "3 abeilles = 1 vie");
        assertEquals(4, Player.killsForOneLife(EnemyType.WORM), "4 vers = 1 vie");
        assertEquals(6, Player.killsForOneLife(EnemyType.GOBLIN));
        assertEquals(4, Player.killsForOneLife(EnemyType.BOAR));
        assertEquals(6, Player.killsForOneLife(EnemyType.SNAIL));
    }

    @Test
    void aNewPlayerHasNoProgress() {
        assertEquals(0, new Player(0, 0).getLifeProgress());
    }

    @Test
    void twelvePointsAreNeededToGainALife() {
        Player player = playerWithLives(3);

        assertFalse(player.addLifePoints(11));
        assertEquals(3, player.getLives());
        assertEquals(11, player.getLifeProgress());

        assertTrue(player.addLifePoints(1));
        assertEquals(4, player.getLives());
    }

    @Test
    void threeBeesOrFourWormsGiveOneLife() {
        Player player = playerWithLives(2);
        for (int i = 0; i < 2; i++) {
            assertFalse(player.addLifePoints(EnemyType.BEE.lifePoints()));
        }
        assertTrue(player.addLifePoints(EnemyType.BEE.lifePoints()));
        assertEquals(3, player.getLives());
        assertEquals(0, player.getLifeProgress());

        for (int i = 0; i < 3; i++) {
            assertFalse(player.addLifePoints(EnemyType.WORM.lifePoints()));
        }
        assertTrue(player.addLifePoints(EnemyType.WORM.lifePoints()));
        assertEquals(4, player.getLives());
    }

    @Test
    void atFullLivesNothingAccumulates() {
        Player player = new Player(0, 0);

        assertFalse(player.addLifePoints(100));

        assertEquals(Player.MAX_LIVES, player.getLives());
        assertEquals(0, player.getLifeProgress());
        // Après une blessure, il faut bien les 12 points entiers et non un reliquat.
        player.loseLife();
        assertFalse(player.addLifePoints(11));
        assertTrue(player.addLifePoints(1));
    }

    @Test
    void theRemainderIsKeptBelowTheMaximum() {
        Player player = playerWithLives(2);

        assertTrue(player.addLifePoints(14));

        assertEquals(3, player.getLives());
        assertEquals(2, player.getLifeProgress());
    }

    @Test
    void reachingTheMaximumDropsTheRemainder() {
        Player player = playerWithLives(3);
        player.addLifePoints(10);

        assertTrue(player.addLifePoints(4));

        assertEquals(4, player.getLives());
        assertEquals(0, player.getLifeProgress());
    }

    @Test
    void severalLivesCanBeGainedAtOnceButNeverMoreThanTheMaximum() {
        Player player = playerWithLives(1);

        assertTrue(player.addLifePoints(24));
        assertEquals(3, player.getLives());
        assertEquals(0, player.getLifeProgress());

        assertTrue(player.addLifePoints(500));
        assertEquals(Player.MAX_LIVES, player.getLives());
        assertEquals(0, player.getLifeProgress());
    }

    @Test
    void losingALifeKeepsTheProgress() {
        Player player = playerWithLives(3);
        player.addLifePoints(7);

        player.loseLife();

        assertEquals(2, player.getLives());
        assertEquals(7, player.getLifeProgress());
    }

    @Test
    void aDeadPlayerGainsNothing() {
        Player player = playerWithLives(1);
        player.loseLife();
        assertEquals(0, player.getLives());

        assertFalse(player.addLifePoints(12));
        assertEquals(0, player.getLives());
    }

    @Test
    void zeroPointsChangeNothingAndNegativePointsAreRefused() {
        Player player = playerWithLives(3);

        assertFalse(player.addLifePoints(0));
        assertEquals(0, player.getLifeProgress());
        assertThrows(IllegalArgumentException.class, () -> player.addLifePoints(-1));
    }

    @Test
    void withInfiniteLivesThePlayerStaysAtFourAndGainsNothing() {
        Player player = new Player(0, 0);
        player.setInfiniteLives(true);
        player.loseLife();

        assertEquals(Player.MAX_LIVES, player.getLives());
        assertFalse(player.addLifePoints(12));
        assertEquals(0, player.getLifeProgress());
    }
}
