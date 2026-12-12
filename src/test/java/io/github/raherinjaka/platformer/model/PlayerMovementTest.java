package io.github.raherinjaka.platformer.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PlayerMovementTest {

    private static final double DT = 1.0 / 60.0;
    private static final double SPEED = 110.0;
    private static final double JUMP = -255.0;

    private static void tick(Player player, boolean right, boolean jump) {
        player.applyInput(false, right, jump, SPEED, JUMP, DT);
    }

    private static Player grounded() {
        Player player = new Player(0, 0);
        player.setOnGround(true);
        return player;
    }

    @Test
    void speedRisesGraduallyThenFallsBackToZero() {
        Player player = grounded();
        tick(player, true, false);
        assertTrue(player.getVx() > 0 && player.getVx() < SPEED);

        for (int i = 0; i < 30; i++) {
            tick(player, true, false);
        }
        assertEquals(SPEED, player.getVx(), 1e-9);

        tick(player, false, false);
        assertTrue(player.getVx() > 0 && player.getVx() < SPEED);
        for (int i = 0; i < 30; i++) {
            tick(player, false, false);
        }
        assertEquals(0.0, player.getVx(), 1e-9);
    }

    @Test
    void canStillJumpJustAfterLeavingALedge() {
        Player player = grounded();
        tick(player, false, false);
        player.setOnGround(false);
        for (int i = 0; i < 4; i++) {
            tick(player, false, false);
        }
        tick(player, false, true);
        assertEquals(JUMP, player.getVy(), 1e-9);
    }

    @Test
    void cannotJumpLongAfterLeavingALedge() {
        Player player = grounded();
        tick(player, false, false);
        player.setOnGround(false);
        for (int i = 0; i < 10; i++) {
            tick(player, false, false);
        }
        tick(player, false, true);
        assertEquals(0.0, player.getVy(), 1e-9);
    }

    @Test
    void jumpPressedJustBeforeLandingIsKept() {
        Player player = new Player(0, 0);
        tick(player, false, true);
        tick(player, false, false);
        assertEquals(0.0, player.getVy(), 1e-9);

        player.setOnGround(true);
        tick(player, false, false);
        assertEquals(JUMP, player.getVy(), 1e-9);
    }

    @Test
    void noSecondJumpInTheAir() {
        Player player = grounded();
        tick(player, false, true);
        player.setVy(-100.0);
        tick(player, false, true);
        assertEquals(-100.0, player.getVy(), 1e-9);
    }
}
