package io.github.raherinjaka.platformer.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.raherinjaka.platformer.model.GameOutcome;
import io.github.raherinjaka.platformer.model.GameResult;
import io.github.raherinjaka.platformer.model.PlayerName;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ScoreRepositoryTest {

    private static final String LEVEL = "level_01";

    @TempDir
    Path tempDir;

    private ScoreRepository newRepository() {
        return new ScoreRepository(new DatabaseManager(tempDir.resolve("game.db")));
    }

    private static <T> T await(CompletableFuture<T> future) throws Exception {
        return future.get(10, TimeUnit.SECONDS);
    }

    private static GameResult result(String name, String level, int coins, int diamonds,
            int distance, GameOutcome outcome) {
        return new GameResult(PlayerName.of(name), level, coins, diamonds, distance, outcome);
    }

    private static GameResult result(String name, int coins, int diamonds, int distance) {
        return result(name, LEVEL, coins, diamonds, distance, GameOutcome.GAMEOVER);
    }

    @Test
    void emptyDatabaseHasNoBestScore() throws Exception {
        try (ScoreRepository repository = newRepository()) {
            assertFalse(await(repository.loadBest(LEVEL)).isPresent());
        }
    }

    @Test
    void savedGameBecomesTheBestScoreWithCoinsPlusDiamonds() throws Exception {
        try (ScoreRepository repository = newRepository()) {
            await(repository.save(result("Alice", 12, 3, 150)));

            BestScore best = await(repository.loadBest(LEVEL)).orElseThrow();
            assertEquals("Alice", best.playerName());
            assertEquals(15, best.score());
            assertEquals(12, best.coins());
            assertEquals(3, best.diamonds());
            assertEquals(150, best.distanceMeters());
        }
    }

    @Test
    void aHigherScoreFromAnotherPlayerTakesTheRecord() throws Exception {
        try (ScoreRepository repository = newRepository()) {
            await(repository.save(result("Alice", 10, 0, 100)));
            await(repository.save(result("Bob", 8, 5, 40)));

            BestScore best = await(repository.loadBest(LEVEL)).orElseThrow();
            assertEquals("Bob", best.playerName());
            assertEquals(13, best.score());
        }
    }

    @Test
    void aLowerScoreDoesNotReplaceTheRecord() throws Exception {
        try (ScoreRepository repository = newRepository()) {
            await(repository.save(result("Alice", 20, 0, 100)));
            await(repository.save(result("Bob", 5, 5, 300)));

            assertEquals("Alice", await(repository.loadBest(LEVEL)).orElseThrow().playerName());
        }
    }

    @Test
    void sameScoreIsDecidedByDistance() throws Exception {
        try (ScoreRepository repository = newRepository()) {
            await(repository.save(result("Alice", 10, 0, 100)));
            await(repository.save(result("Bob", 6, 4, 120)));

            assertEquals("Bob", await(repository.loadBest(LEVEL)).orElseThrow().playerName());
        }
    }

    @Test
    void perfectTieKeepsTheFirstHolder() throws Exception {
        try (ScoreRepository repository = newRepository()) {
            await(repository.save(result("Alice", 10, 0, 100)));
            await(repository.save(result("Bob", 10, 0, 100)));

            assertEquals("Alice", await(repository.loadBest(LEVEL)).orElseThrow().playerName());
        }
    }

    @Test
    void aWinAndAGameOverAreComparedOnlyByScore() throws Exception {
        try (ScoreRepository repository = newRepository()) {
            await(repository.save(result("Alice", LEVEL, 9, 0, 300, GameOutcome.WIN)));
            await(repository.save(result("Bob", LEVEL, 10, 0, 20, GameOutcome.GAMEOVER)));

            assertEquals("Bob", await(repository.loadBest(LEVEL)).orElseThrow().playerName());
        }
    }

    @Test
    void sameNameIgnoringCaseIsTheSamePlayer() throws Exception {
        try (ScoreRepository repository = newRepository()) {
            await(repository.save(result("Alice", 5, 0, 10)));
            await(repository.save(result("aLiCe", 7, 0, 20)));

            assertEquals(1, await(repository.countPlayers()));
            BestScore best = await(repository.loadBest(LEVEL)).orElseThrow();
            assertEquals("Alice", best.playerName());
            assertEquals(7, best.score());
        }
    }

    @Test
    void bestScoreIsKeptPerLevel() throws Exception {
        try (ScoreRepository repository = newRepository()) {
            await(repository.save(result("Alice", LEVEL, 5, 0, 10, GameOutcome.WIN)));
            await(repository.save(result("Bob", "level_02", 50, 0, 10, GameOutcome.WIN)));

            assertEquals("Alice", await(repository.loadBest(LEVEL)).orElseThrow().playerName());
            assertEquals("Bob", await(repository.loadBest("level_02")).orElseThrow().playerName());
            assertFalse(await(repository.loadBest("level_03")).isPresent());
        }
    }

    @Test
    void recordSurvivesARestart() throws Exception {
        try (ScoreRepository first = newRepository()) {
            await(first.save(result("Alice", 11, 2, 80)));
        }
        try (ScoreRepository second = newRepository()) {
            Optional<BestScore> best = await(second.loadBest(LEVEL));
            assertTrue(best.isPresent());
            assertEquals(13, best.get().score());
        }
    }

    @Test
    void hostileNamesAreStoredAsPlainText() throws Exception {
        String hostile = "x'); DROP TABLE";
        try (ScoreRepository repository = newRepository()) {
            await(repository.save(result(hostile, 3, 0, 5)));
            await(repository.save(result("Bob", 1, 0, 5)));

            BestScore best = await(repository.loadBest(LEVEL)).orElseThrow();
            assertEquals(hostile, best.playerName());
            assertEquals(2, await(repository.countPlayers()));
        }
    }

    @Test
    void anUnusablePathFailsTheFutureWithoutCrashing() throws Exception {
        Path blocker = tempDir.resolve("fichier");
        Files.writeString(blocker, "je suis un fichier, pas un dossier");
        try (ScoreRepository repository = new ScoreRepository(
                new DatabaseManager(blocker.resolve("game.db")))) {
            ExecutionException error = assertThrows(ExecutionException.class,
                    () -> await(repository.save(result("Alice", 1, 0, 1))));
            assertTrue(error.getCause() instanceof DatabaseException);
        }
    }

    @Test
    void usingAClosedRepositoryFailsCleanly() throws Exception {
        ScoreRepository repository = newRepository();
        repository.close();

        ExecutionException error = assertThrows(ExecutionException.class,
                () -> await(repository.loadBest(LEVEL)));
        assertTrue(error.getCause() instanceof DatabaseException);
    }

    @Test
    void aFailedTransactionIsRolledBack() throws Exception {
        DatabaseManager database = new DatabaseManager(tempDir.resolve("game.db"));
        try (ScoreRepository repository = new ScoreRepository(database)) {
            ExecutionException error = assertThrows(ExecutionException.class,
                    () -> await(database.submitInTransaction(connection -> {
                        new PlayerDao().findOrCreate(connection, "Fantome");
                        throw new SQLException("échec simulé");
                    })));
            assertTrue(error.getCause() instanceof DatabaseException);
            assertEquals(0, await(repository.countPlayers()));
        }
    }
    @Test
    void bestOverallIsEmptyWithoutAnyGame() throws Exception {
        try (ScoreRepository repository = newRepository()) {
            assertFalse(await(repository.loadBestOverall()).isPresent());
        }
    }

    @Test
    void bestOverallComparesAllLevelsTogether() throws Exception {
        try (ScoreRepository repository = newRepository()) {
            await(repository.save(result("Alice", "level_01", 40, 5, 300, GameOutcome.WIN)));
            await(repository.save(result("Bob", "level_02", 90, 20, 640, GameOutcome.WIN)));
            await(repository.save(result("Chloe", "level_01", 50, 6, 120, GameOutcome.GAMEOVER)));

            BestScore overall = await(repository.loadBestOverall()).orElseThrow();
            assertEquals("Bob", overall.playerName());
            assertEquals(110, overall.score());
            assertEquals(640, overall.distanceMeters());

            // Le meilleur d'un niveau précis reste disponible : Chloe (56) devance Alice (45).
            assertEquals("Chloe", await(repository.loadBest("level_01")).orElseThrow().playerName());
        }
    }

    @Test
    void anOldLevelOneGameStillCountsForTheOverallBest() throws Exception {
        try (ScoreRepository repository = newRepository()) {
            await(repository.save(result("Alice", "level_01", 60, 9, 300, GameOutcome.WIN)));

            BestScore overall = await(repository.loadBestOverall()).orElseThrow();
            assertEquals("Alice", overall.playerName());
            assertEquals(69, overall.score());
        }
    }
}
