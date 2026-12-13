package io.github.raherinjaka.platformer.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.raherinjaka.platformer.model.GameOutcome;
import io.github.raherinjaka.platformer.model.GameResult;
import io.github.raherinjaka.platformer.model.Player;
import io.github.raherinjaka.platformer.model.PlayerName;
import io.github.raherinjaka.platformer.model.World;
import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.model.level.LevelDescriptor;
import io.github.raherinjaka.platformer.model.level.TileType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class GameSessionTest {

    private static final double DT = 1.0 / 60.0;
    private static final int MAX_TICKS = 3000;
    private static final PlayerName NAME = PlayerName.of("Alice");
    private static final LevelDescriptor DESCRIPTOR = new LevelDescriptor("test", "Test", 27, "/inutile");

    /** Sol plat avec une ligne d'arrivée proche : aller à droite suffit pour gagner. */
    private static World winnableWorld() {
        TileType[][] grid = emptyGrid();
        Arrays.fill(grid[4], TileType.SOLID);
        grid[3][6] = TileType.FINISH;
        grid[2][6] = TileType.FINISH;
        return new World(new Level(DESCRIPTOR, 16, grid, 2, 3, 6));
    }

    /** Aucun sol : le joueur tombe dans le vide jusqu'à perdre toutes ses vies. */
    private static World doomedWorld() {
        return new World(new Level(DESCRIPTOR, 16, emptyGrid(), 2, 3, 29));
    }

    private static TileType[][] emptyGrid() {
        TileType[][] grid = new TileType[5][30];
        for (TileType[] row : grid) {
            Arrays.fill(row, TileType.EMPTY);
        }
        return grid;
    }

    private static void idle(GameSession session, int ticks) {
        for (int i = 0; i < ticks; i++) {
            session.update(DT, false, false, false, false);
        }
    }

    private static void runUntilFinished(GameSession session, boolean moveRight) {
        for (int i = 0; i < MAX_TICKS && !session.getState().isFinished(); i++) {
            session.update(DT, false, moveRight, false, false);
        }
        assertTrue(session.getState().isFinished(), "la partie aurait dû se terminer");
    }

    @Test
    void startsInPlayingWithoutResult() {
        GameSession session = new GameSession(winnableWorld(), NAME);
        assertEquals(GameSession.State.PLAYING, session.getState());
        assertFalse(session.getResult().isPresent());
        assertFalse(session.isEndScreenReady());
    }

    @Test
    void pauseFreezesTheWorldAndResumeUnfreezesIt() {
        GameSession session = new GameSession(winnableWorld(), NAME);
        idle(session, 5);
        assertTrue(session.pause());
        double xBefore = session.getWorld().getPlayer().getX();

        for (int i = 0; i < 30; i++) {
            session.update(DT, false, true, false, false);
        }
        assertEquals(xBefore, session.getWorld().getPlayer().getX(), 0.0);

        assertTrue(session.resume());
        for (int i = 0; i < 10; i++) {
            session.update(DT, false, true, false, false);
        }
        assertTrue(session.getWorld().getPlayer().getX() > xBefore);
    }

    @Test
    void pauseAndResumeOnlyWorkFromTheRightState() {
        GameSession session = new GameSession(winnableWorld(), NAME);
        assertFalse(session.resume());
        assertTrue(session.pause());
        assertFalse(session.pause());
        assertTrue(session.resume());

        runUntilFinished(session, true);
        assertFalse(session.pause());
        assertEquals(GameSession.State.WON, session.getState());
    }

    @Test
    void reachingTheFinishLineWinsAndCreatesOneResult() {
        List<GameResult> received = new ArrayList<>();
        GameSession session = new GameSession(winnableWorld(), NAME, received::add);

        runUntilFinished(session, true);
        idle(session, 50);

        assertEquals(GameSession.State.WON, session.getState());
        assertEquals(1, received.size());
        GameResult result = session.getResult().orElseThrow();
        assertEquals(result, received.get(0));
        assertEquals(GameOutcome.WIN, result.outcome());
        assertEquals("test", result.levelId());
        assertEquals(NAME, result.playerName());
        assertEquals(0, result.coins());
        assertEquals(session.getWorld().getDistanceMeters(), result.distanceMeters());
    }

    @Test
    void loosingAllLivesIsAGameOverWithOneResult() {
        List<GameResult> received = new ArrayList<>();
        GameSession session = new GameSession(doomedWorld(), NAME, received::add);

        runUntilFinished(session, false);
        idle(session, 50);

        assertEquals(GameSession.State.GAME_OVER, session.getState());
        assertEquals(1, received.size());
        assertEquals(GameOutcome.GAMEOVER, session.getResult().orElseThrow().outcome());
    }

    @Test
    void endScreenIsImmediateOnWinAndDelayedOnGameOver() {
        GameSession won = new GameSession(winnableWorld(), NAME);
        runUntilFinished(won, true);
        assertTrue(won.isEndScreenReady());

        GameSession lost = new GameSession(doomedWorld(), NAME);
        runUntilFinished(lost, false);
        assertFalse(lost.isEndScreenReady());
        int delayTicks = (int) Math.ceil(GameSession.GAME_OVER_SCREEN_DELAY / DT) + 1;
        idle(lost, delayTicks);
        assertTrue(lost.isEndScreenReady());
    }

    @Test
    void restartResetsEverythingAndAllowsANewResult() {
        List<GameResult> received = new ArrayList<>();
        GameSession session = new GameSession(doomedWorld(), NAME, received::add);
        runUntilFinished(session, false);

        session.restart();
        assertEquals(GameSession.State.PLAYING, session.getState());
        assertFalse(session.getResult().isPresent());
        assertFalse(session.isEndScreenReady());
        assertEquals(Player.MAX_LIVES, session.getWorld().getPlayer().getLives());

        runUntilFinished(session, false);
        assertEquals(2, received.size());
    }

    @Test
    void restartWorksFromPause() {
        GameSession session = new GameSession(winnableWorld(), NAME);
        idle(session, 5);
        session.pause();
        session.restart();
        assertEquals(GameSession.State.PLAYING, session.getState());
    }

    @Test
    void rejectsInvalidTimeStep() {
        GameSession session = new GameSession(winnableWorld(), NAME);
        assertThrows(IllegalArgumentException.class,
                () -> session.update(0.0, false, false, false, false));
        assertThrows(IllegalArgumentException.class,
                () -> session.update(Double.NaN, false, false, false, false));
    }
}
