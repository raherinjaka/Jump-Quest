package io.github.raherinjaka.platformer.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.raherinjaka.platformer.model.GameOutcome;
import io.github.raherinjaka.platformer.model.GameResult;
import io.github.raherinjaka.platformer.model.Player;
import io.github.raherinjaka.platformer.model.PlayerName;
import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.model.level.LevelDescriptor;
import io.github.raherinjaka.platformer.model.level.TileType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.Test;

class CampaignTest {

    private static final double DT = 1.0 / 60.0;
    private static final int MAX_TICKS = 4000;
    private static final PlayerName NAME = PlayerName.of("Alice");

    private static TileType[][] emptyGrid() {
        TileType[][] grid = new TileType[5][30];
        for (TileType[] row : grid) {
            Arrays.fill(row, TileType.EMPTY);
        }
        return grid;
    }

    /** Sol plat, arrivée en colonne 6, {@code coins} pièces sur le chemin (colonnes 3, 4...). */
    private static Level winnable(String id, int coins) {
        TileType[][] grid = emptyGrid();
        Arrays.fill(grid[4], TileType.SOLID);
        grid[3][6] = TileType.FINISH;
        grid[2][6] = TileType.FINISH;
        List<Level.Cell> coinCells = new ArrayList<>();
        for (int i = 0; i < coins; i++) {
            coinCells.add(new Level.Cell(3 + i, 3));
        }
        return new Level(new LevelDescriptor(id, id, 27, "/inutile"), 16, grid, 2, 3, 6, coinCells);
    }

    /** Aucun sol : le joueur tombe jusqu'à perdre toutes ses vies. */
    private static Level doomed(String id) {
        return new Level(new LevelDescriptor(id, id, 27, "/inutile"), 16, emptyGrid(), 2, 3, 29);
    }

    private static void run(Campaign campaign, boolean right, int ticks) {
        for (int i = 0; i < ticks; i++) {
            campaign.update(DT, false, right, false, false);
        }
    }

    private static void runUntil(Campaign campaign, boolean right, BooleanSupplier condition) {
        for (int i = 0; i < MAX_TICKS && !condition.getAsBoolean(); i++) {
            campaign.update(DT, false, right, false, false);
        }
        assertTrue(condition.getAsBoolean(), "la condition n'a pas été atteinte");
    }

    private static void runThroughTransition(Campaign campaign, boolean right) {
        runUntil(campaign, right, () -> !campaign.isInTransition());
    }

    @Test
    void startsOnTheFirstLevelWithFullLivesAndArrows() {
        Campaign campaign = new Campaign(List.of(winnable("a", 2), winnable("b", 1)), NAME, r -> { });

        assertEquals(1, campaign.getLevelNumber());
        assertEquals(2, campaign.getLevelCount());
        assertFalse(campaign.isFinished());
        assertFalse(campaign.isInTransition());
        assertEquals(4, campaign.getWorld().getPlayer().getLives());
        assertEquals(Player.MAX_LIVES, campaign.getWorld().getPlayer().getLives());
        assertEquals(Player.ARROWS_PER_QUIVER, campaign.getWorld().getPlayer().getArrowCount());
    }

    @Test
    void levelChangeIsReportedOnceAtTheStart() {
        Campaign campaign = new Campaign(List.of(winnable("a", 0)), NAME, r -> { });
        assertTrue(campaign.consumeLevelChange());
        assertFalse(campaign.consumeLevelChange());
    }

    @Test
    void finishingTheFirstLevelStartsATransitionAndNoResult() {
        List<GameResult> received = new ArrayList<>();
        Campaign campaign = new Campaign(List.of(winnable("a", 0), winnable("b", 0)), NAME,
                received::add);
        campaign.consumeLevelChange();

        runUntil(campaign, true, campaign::isInTransition);

        assertEquals(2, campaign.getTransition().orElseThrow().levelNumber());
        assertTrue(received.isEmpty(), "aucun enregistrement entre les deux niveaux");
        assertFalse(campaign.isFinished());
        assertFalse(campaign.isEndScreenReady());
        assertTrue(campaign.getResult().isEmpty());
        assertEquals(1, campaign.getLevelNumber());
    }

    @Test
    void theSecondLevelStartsAfterTheTransitionWithFullLivesAndArrows() {
        Campaign campaign = new Campaign(List.of(winnable("a", 0), winnable("b", 0)), NAME, r -> { });
        campaign.consumeLevelChange();
        // Le joueur arrive au bout du niveau 1 blessé et sans flèches.
        Player first = campaign.getWorld().getPlayer();
        first.loseLife();
        first.loseLife();
        for (int i = 0; i < Player.ARROWS_PER_QUIVER; i++) {
            first.useArrow();
        }
        assertEquals(Player.MAX_LIVES - 2, first.getLives());
        assertEquals(0, first.getArrowCount());

        runUntil(campaign, true, campaign::isInTransition);
        runThroughTransition(campaign, true);

        assertEquals(2, campaign.getLevelNumber());
        assertEquals("b", campaign.getLevel().getDescriptor().id());
        Player second = campaign.getWorld().getPlayer();
        assertEquals(Player.MAX_LIVES, second.getLives());
        assertEquals(Player.ARROWS_PER_QUIVER, second.getArrowCount());
        assertTrue(campaign.consumeLevelChange());
        assertFalse(campaign.consumeLevelChange());
    }

    @Test
    void theLevelIsSwappedWhileTheScreenIsBlackAndNothingMovesDuringTheTransition() {
        Campaign campaign = new Campaign(List.of(winnable("a", 0), winnable("b", 0)), NAME, r -> { });
        campaign.consumeLevelChange();
        runUntil(campaign, true, campaign::isInTransition);

        runUntil(campaign, true, () -> campaign.getLevelNumber() == 2);
        assertTrue(campaign.isInTransition(), "le changement se fait pendant la transition");
        assertEquals(LevelTransition.Phase.TITLE, campaign.getTransition().orElseThrow().phase());
        double startX = campaign.getWorld().getPlayer().getX();

        // Même en maintenant la touche droite, le nouveau niveau attend la fin de la transition.
        runThroughTransition(campaign, true);
        assertEquals(startX, campaign.getWorld().getPlayer().getX(), 0.0);

        run(campaign, true, 20);
        assertTrue(campaign.getWorld().getPlayer().getX() > startX);
    }

    @Test
    void pauseIsRefusedDuringTheTransitionButWorksOtherwise() {
        Campaign campaign = new Campaign(List.of(winnable("a", 0), winnable("b", 0)), NAME, r -> { });
        assertTrue(campaign.pause());
        assertTrue(campaign.isPaused());
        double x = campaign.getWorld().getPlayer().getX();
        run(campaign, true, 30);
        assertEquals(x, campaign.getWorld().getPlayer().getX(), 0.0);
        assertTrue(campaign.resume());
        assertFalse(campaign.isPaused());

        runUntil(campaign, true, campaign::isInTransition);
        assertFalse(campaign.pause());
        assertFalse(campaign.isPaused());
        assertFalse(campaign.resume());
    }

    @Test
    void scoreIsKeptFromOneLevelToTheNext() {
        Campaign campaign = new Campaign(List.of(winnable("a", 2), winnable("b", 1)), NAME, r -> { });
        campaign.consumeLevelChange();
        runUntil(campaign, true, campaign::isInTransition);
        assertEquals(2, campaign.getWorld().getScore().getCoins());

        runThroughTransition(campaign, false);

        assertEquals(2, campaign.getWorld().getScore().getCoins());
        assertEquals(2 + 1, campaign.getWorld().getCoinsAvailable(), "pièces des deux niveaux");
    }

    @Test
    void theFinalVictoryCreatesOneCumulativeResult() {
        List<GameResult> received = new ArrayList<>();
        Campaign campaign = new Campaign(List.of(winnable("a", 2), winnable("b", 1)), NAME,
                received::add);
        campaign.consumeLevelChange();

        runUntil(campaign, true, campaign::isInTransition);
        int firstDistance = campaign.getWorld().getDistanceMeters();
        runThroughTransition(campaign, true);
        runUntil(campaign, true, campaign::isFinished);
        run(campaign, false, 60);

        assertEquals(1, received.size());
        GameResult result = campaign.getResult().orElseThrow();
        assertSame(result, received.get(0));
        assertEquals(GameOutcome.WIN, result.outcome());
        assertEquals("b", result.levelId());
        assertEquals(3, result.coins());
        assertEquals(firstDistance + campaign.getWorld().getDistanceMeters(), result.distanceMeters());
        assertEquals(NAME, result.playerName());
        assertTrue(campaign.isEndScreenReady());
    }

    @Test
    void gameOverInTheSecondLevelKeepsTheScoreAndIsRecordedOnce() {
        List<GameResult> received = new ArrayList<>();
        Campaign campaign = new Campaign(List.of(winnable("a", 2), doomed("b")), NAME,
                received::add);
        campaign.consumeLevelChange();

        runUntil(campaign, true, campaign::isInTransition);
        runThroughTransition(campaign, false);
        runUntil(campaign, false, campaign::isFinished);
        run(campaign, false, 120);

        assertEquals(1, received.size());
        GameResult result = campaign.getResult().orElseThrow();
        assertEquals(GameOutcome.GAMEOVER, result.outcome());
        assertEquals("b", result.levelId());
        assertEquals(2, result.coins());
        assertTrue(campaign.isEndScreenReady());
    }

    @Test
    void gameOverInTheFirstLevelEndsTheGameWithoutAnyTransition() {
        List<GameResult> received = new ArrayList<>();
        Campaign campaign = new Campaign(List.of(doomed("a"), winnable("b", 1)), NAME, received::add);

        runUntil(campaign, false, campaign::isFinished);
        run(campaign, false, 120);

        assertEquals(1, received.size());
        assertEquals(GameOutcome.GAMEOVER, received.get(0).outcome());
        assertEquals("a", received.get(0).levelId());
        assertFalse(campaign.isInTransition());
        assertEquals(1, campaign.getLevelNumber());
    }

    @Test
    void restartAfterAGameOverGoesBackToLevelOneWithAZeroScore() {
        List<GameResult> received = new ArrayList<>();
        Campaign campaign = new Campaign(List.of(winnable("a", 2), doomed("b")), NAME,
                received::add);
        campaign.consumeLevelChange();
        runUntil(campaign, true, campaign::isInTransition);
        runThroughTransition(campaign, false);
        runUntil(campaign, false, campaign::isFinished);
        assertEquals(2, received.get(0).coins());

        campaign.restart();

        assertEquals(1, campaign.getLevelNumber());
        assertEquals("a", campaign.getLevel().getDescriptor().id());
        assertFalse(campaign.isFinished());
        assertTrue(campaign.getResult().isEmpty());
        assertEquals(0, campaign.getWorld().getScore().getCoins());
        assertEquals(2, campaign.getWorld().getCoinsAvailable());
        assertEquals(Player.MAX_LIVES, campaign.getWorld().getPlayer().getLives());
        assertTrue(campaign.consumeLevelChange());

        // Une nouvelle partie complète : un deuxième enregistrement, pas de cumul avec le premier.
        runUntil(campaign, true, campaign::isInTransition);
        runThroughTransition(campaign, false);
        runUntil(campaign, false, campaign::isFinished);
        assertEquals(2, received.size());
        assertEquals(2, received.get(1).coins());
    }

    @Test
    void restartDuringTheTransitionCancelsIt() {
        List<GameResult> received = new ArrayList<>();
        Campaign campaign = new Campaign(List.of(winnable("a", 1), winnable("b", 1)), NAME,
                received::add);
        runUntil(campaign, true, campaign::isInTransition);

        campaign.restart();

        assertFalse(campaign.isInTransition());
        assertEquals(1, campaign.getLevelNumber());
        assertEquals(0, campaign.getWorld().getScore().getCoins());
        assertTrue(received.isEmpty());
    }

    @Test
    void aSingleLevelCampaignEndsDirectlyOnVictory() {
        List<GameResult> received = new ArrayList<>();
        Campaign campaign = new Campaign(List.of(winnable("a", 1)), NAME, received::add);

        runUntil(campaign, true, campaign::isFinished);

        assertFalse(campaign.isInTransition());
        assertEquals(1, received.size());
        assertEquals(GameOutcome.WIN, received.get(0).outcome());
    }

    @Test
    void invalidArgumentsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Campaign(List.of(), NAME, r -> { }));
        assertThrows(NullPointerException.class, () -> new Campaign(null, NAME, r -> { }));
        assertThrows(NullPointerException.class,
                () -> new Campaign(List.of(winnable("a", 0)), null, r -> { }));
        assertThrows(NullPointerException.class,
                () -> new Campaign(List.of(winnable("a", 0)), NAME, null));
        Campaign campaign = new Campaign(List.of(winnable("a", 0)), NAME, r -> { });
        assertThrows(IllegalArgumentException.class,
                () -> campaign.update(0.0, false, false, false, false));
    }
    @Test
    void aTestStartAtLevelTwoBeginsThereAndRestartsThere() {
        List<GameResult> received = new ArrayList<>();
        Campaign campaign = new Campaign(List.of(winnable("a", 2), winnable("b", 1)), NAME,
                received::add, 1);

        assertEquals(2, campaign.getLevelNumber());
        assertEquals("b", campaign.getLevel().getDescriptor().id());
        assertEquals(0, campaign.getWorld().getScore().getCoins());
        assertEquals(1, campaign.getWorld().getCoinsAvailable());

        // Dernier niveau : la victoire termine la partie sans transition.
        runUntil(campaign, true, campaign::isFinished);
        assertFalse(campaign.isInTransition());
        assertEquals(1, received.size());
        assertEquals("b", received.get(0).levelId());

        campaign.restart();
        assertEquals(2, campaign.getLevelNumber());
        assertFalse(campaign.isFinished());
    }

    @Test
    void theStartLevelMustBeInsideTheCampaign() {
        List<Level> levels = List.of(winnable("a", 0), winnable("b", 0));
        assertThrows(IllegalArgumentException.class, () -> new Campaign(levels, NAME, r -> { }, -1));
        assertThrows(IllegalArgumentException.class, () -> new Campaign(levels, NAME, r -> { }, 2));
    }
}
