package io.github.raherinjaka.platformer.physics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.raherinjaka.platformer.model.Player;
import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.model.level.LevelDescriptor;
import io.github.raherinjaka.platformer.model.level.TileType;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

/** L'eau piège ('E') est mortelle comme les piques, mais plus profondément. */
class WaterHazardTest {

    private static final double DT = 1.0 / 60.0;

    /** Étang de 3 cases (colonnes 2 à 4) : eau en ligne 3 (surface) et 4, fond de terre en ligne 5. */
    private static Level pond() {
        TileType[][] grid = new TileType[6][9];
        for (TileType[] row : grid) {
            Arrays.fill(row, TileType.EMPTY);
        }
        Arrays.fill(grid[3], TileType.SOLID);
        Arrays.fill(grid[4], TileType.SOLID);
        Arrays.fill(grid[5], TileType.SOLID);
        for (int col = 2; col <= 4; col++) {
            grid[3][col] = TileType.WATER;
            grid[4][col] = TileType.WATER;
        }
        return new Level(new LevelDescriptor("t", "T", 5, "/x"), 16, grid, 0, 2, 8);
    }

    private static PhysicsEngine.StepOutcome stepWithFeetAt(double feetY) {
        Player player = new Player(3 * 16, feetY - Player.HEIGHT);
        return new PhysicsEngine().step(player, pond(), DT);
    }

    @Test
    void waterIsAHazardAndNotSolid() {
        assertTrue(TileType.WATER.isHazard());
        assertFalse(TileType.WATER.isSolid());
        assertEquals('E', TileType.WATER.getSymbol());
        assertEquals(TileType.WATER, TileType.fromSymbol('E'));
    }

    @Test
    void waterIsDeeperThanTheStakes() {
        assertEquals(14.0, PhysicsConfig.hazardHeight(TileType.WATER));
        assertEquals(PhysicsConfig.HAZARD_HEIGHT, PhysicsConfig.hazardHeight(TileType.HAZARD));
        assertTrue(PhysicsConfig.hazardHeight(TileType.WATER) > PhysicsConfig.hazardHeight(TileType.HAZARD));
    }

    @Test
    void feetAboveTheWaterSurfaceAreSafe() {
        // La surface de l'eau est en y = 48 ; la partie mortelle commence 2 px plus bas.
        assertEquals(PhysicsEngine.StepOutcome.NONE, stepWithFeetAt(48 + 2));
    }

    @Test
    void feetInTheWaterAreFatal() {
        assertEquals(PhysicsEngine.StepOutcome.HAZARD, stepWithFeetAt(48 + 6));
    }

    @Test
    void fallingIntoThePondIsFatalBeforeReachingItsBottom() {
        Player player = new Player(3 * 16, 0);
        PhysicsEngine engine = new PhysicsEngine();
        PhysicsEngine.StepOutcome outcome = PhysicsEngine.StepOutcome.NONE;
        for (int tick = 0; tick < 120 && outcome == PhysicsEngine.StepOutcome.NONE; tick++) {
            outcome = engine.step(player, pond(), DT);
        }
        assertEquals(PhysicsEngine.StepOutcome.HAZARD, outcome);
        assertTrue(player.getY() + player.getHeight() < 5 * 16, "mort avant d'atteindre le fond de l'étang");
    }

    @Test
    void jumpingOverThePondFromBankToBankWorks() {
        Player player = new Player(16, 3 * 16 - Player.HEIGHT);
        PhysicsEngine engine = new PhysicsEngine();
        player.setOnGround(true);
        boolean landed = false;
        for (int tick = 0; tick < 120; tick++) {
            player.applyInput(false, true, tick == 0, PhysicsConfig.MOVE_SPEED,
                    PhysicsConfig.JUMP_VELOCITY, DT);
            PhysicsEngine.StepOutcome outcome = engine.step(player, pond(), DT);
            assertEquals(PhysicsEngine.StepOutcome.NONE, outcome, "tick " + tick);
            if (tick > 10 && player.isOnGround() && player.getX() > 5 * 16) {
                landed = true;
                break;
            }
        }
        assertTrue(landed, "le joueur doit retomber sur la berge d'en face");
    }
}
