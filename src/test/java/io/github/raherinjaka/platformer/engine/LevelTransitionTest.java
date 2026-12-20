package io.github.raherinjaka.platformer.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.raherinjaka.platformer.engine.LevelTransition.Phase;
import org.junit.jupiter.api.Test;

class LevelTransitionTest {

    private static final double EPS = 1e-9;

    @Test
    void startsFadingOutWithNoTextAndNoBlack() {
        LevelTransition transition = new LevelTransition(2);
        assertEquals(Phase.FADE_OUT, transition.phase());
        assertEquals(0.0, transition.blackAlpha(), EPS);
        assertEquals(0.0, transition.textAlpha(), EPS);
        assertEquals(2, transition.levelNumber());
        assertFalse(transition.isDone());
    }

    @Test
    void phasesFollowEachOtherInOrder() {
        LevelTransition transition = new LevelTransition(2);
        transition.update(LevelTransition.FADE_OUT_SECONDS + 0.01);
        assertEquals(Phase.TITLE, transition.phase());
        transition.update(LevelTransition.TITLE_SECONDS);
        assertEquals(Phase.FADE_IN, transition.phase());
        transition.update(LevelTransition.FADE_IN_SECONDS);
        assertEquals(Phase.DONE, transition.phase());
        assertTrue(transition.isDone());
    }

    @Test
    void screenGoesBlackThenComesBack() {
        LevelTransition transition = new LevelTransition(2);
        transition.update(LevelTransition.FADE_OUT_SECONDS / 2);
        assertEquals(0.5, transition.blackAlpha(), 1e-6);

        transition.update(LevelTransition.FADE_OUT_SECONDS / 2 + 0.5);
        assertEquals(Phase.TITLE, transition.phase());
        assertEquals(1.0, transition.blackAlpha(), EPS);

        transition.update(LevelTransition.TITLE_SECONDS - 0.5 + LevelTransition.FADE_IN_SECONDS / 2);
        assertEquals(Phase.FADE_IN, transition.phase());
        assertEquals(0.5, transition.blackAlpha(), 1e-6);

        transition.update(LevelTransition.FADE_IN_SECONDS);
        assertEquals(0.0, transition.blackAlpha(), EPS);
    }

    /** Transition avancée directement à l'instant {@code seconds} depuis son début. */
    private static LevelTransition at(double seconds) {
        LevelTransition transition = new LevelTransition(2);
        transition.update(seconds);
        return transition;
    }

    @Test
    void titleIsVisibleOnlyDuringTheTitlePhaseWithSoftEdges() {
        double titleStart = LevelTransition.FADE_OUT_SECONDS;
        double titleEnd = titleStart + LevelTransition.TITLE_SECONDS;
        double edge = LevelTransition.TITLE_FADE_SECONDS;

        assertEquals(0.0, at(titleStart - 0.05).textAlpha(), EPS);
        assertEquals(0.0, at(titleStart).textAlpha(), EPS);
        assertEquals(0.5, at(titleStart + edge / 2).textAlpha(), 1e-6);
        assertEquals(1.0, at(titleStart + edge).textAlpha(), EPS);
        assertEquals(1.0, at((titleStart + titleEnd) / 2).textAlpha(), EPS);
        assertEquals(0.5, at(titleEnd - edge / 2).textAlpha(), 1e-6);
        assertEquals(0.0, at(titleEnd + 0.01).textAlpha(), EPS);
        assertEquals(Phase.FADE_IN, at(titleEnd + 0.01).phase());
    }

    @Test
    void alphaValuesStayBetweenZeroAndOneAtEveryStep() {
        LevelTransition transition = new LevelTransition(3);
        for (int i = 0; i < 400; i++) {
            transition.update(1.0 / 60.0);
            assertTrue(transition.blackAlpha() >= 0.0 && transition.blackAlpha() <= 1.0);
            assertTrue(transition.textAlpha() >= 0.0 && transition.textAlpha() <= 1.0);
        }
        assertTrue(transition.isDone());
    }

    @Test
    void updatingAfterTheEndChangesNothing() {
        LevelTransition transition = new LevelTransition(2);
        transition.update(100.0);
        assertTrue(transition.isDone());
        transition.update(1.0);
        assertEquals(Phase.DONE, transition.phase());
        assertEquals(0.0, transition.blackAlpha(), EPS);
    }

    @Test
    void invalidArgumentsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new LevelTransition(0));
        LevelTransition transition = new LevelTransition(2);
        assertThrows(IllegalArgumentException.class, () -> transition.update(-0.1));
        assertThrows(IllegalArgumentException.class, () -> transition.update(Double.NaN));
    }
}
