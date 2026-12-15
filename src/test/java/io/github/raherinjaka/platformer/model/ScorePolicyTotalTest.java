package io.github.raherinjaka.platformer.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class ScorePolicyTotalTest {

    @Test
    void totalIsCoinsPlusDiamonds() {
        assertEquals(15, ScorePolicy.total(12, 3));
        assertEquals(0, ScorePolicy.total(0, 0));
    }

    @Test
    void totalRejectsNegativeValues() {
        assertThrows(IllegalArgumentException.class, () -> ScorePolicy.total(-1, 0));
        assertThrows(IllegalArgumentException.class, () -> ScorePolicy.total(0, -1));
    }

    @Test
    void totalRejectsAnOverflow() {
        assertThrows(ArithmeticException.class, () -> ScorePolicy.total(Integer.MAX_VALUE, 1));
    }

    @Test
    void instanceTotalFollowsTheCounters() {
        ScorePolicy score = new ScorePolicy();
        score.coinCollected();
        score.coinCollected();
        score.enemyDefeated(2);
        assertEquals(2 * Coin.VALUE + 2, score.getTotal());
        score.reset();
        assertEquals(0, score.getTotal());
    }
}
