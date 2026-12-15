package io.github.raherinjaka.platformer.persistence;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;

/**
 * Accès à la base SQLite du jeu. Toutes les opérations (y compris la création du fichier et des
 * tables) s'exécutent dans un thread à part, l'un après l'autre : le thread JavaFX n'est jamais
 * bloqué et l'ordre des écritures est garanti. Le constructeur ne touche pas au disque.
 *
 * <p>Le fichier est dans le dossier de l'utilisateur, jamais dans le projet ni dans le jar.
 */
public final class DatabaseManager implements AutoCloseable {

    /** Version du schéma, stockée dans la base ({@code PRAGMA user_version}). */
    private static final int SCHEMA_VERSION = 1;
    private static final long SHUTDOWN_WAIT_SECONDS = 3;

    /** Opération sur la base : reçoit une connexion ouverte et prête. */
    @FunctionalInterface
    public interface SqlTask<T> {
        T run(Connection connection) throws SQLException;
    }

    private final Path file;
    private final ExecutorService executor;
    /** Lu et écrit uniquement par le thread de la base. */
    private boolean schemaReady;

    public DatabaseManager(Path file) {
        this.file = Objects.requireNonNull(file, "file requis").toAbsolutePath();
        this.executor = Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "jumpquest-db");
            thread.setDaemon(true);
            return thread;
        });
    }

    /** Emplacement habituel : {@code ~/.jumpquest/game.db}. */
    public static Path defaultFile() {
        return Path.of(System.getProperty("user.home"), ".jumpquest", "game.db");
    }

    /** Lance une lecture dans le thread de la base. */
    public <T> CompletableFuture<T> submit(SqlTask<T> task) {
        return enqueue(task, false);
    }

    /** Lance une écriture dans une transaction : tout est enregistré, ou rien. */
    public <T> CompletableFuture<T> submitInTransaction(SqlTask<T> task) {
        return enqueue(task, true);
    }

    private <T> CompletableFuture<T> enqueue(SqlTask<T> task, boolean transactional) {
        Objects.requireNonNull(task, "task requis");
        try {
            return CompletableFuture.supplyAsync(() -> execute(task, transactional), executor);
        } catch (RejectedExecutionException e) {
            return CompletableFuture.failedFuture(new DatabaseException("Base de données fermée", e));
        }
    }

    private <T> T execute(SqlTask<T> task, boolean transactional) {
        try {
            Files.createDirectories(file.getParent());
            try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + file)) {
                try (Statement pragmas = connection.createStatement()) {
                    pragmas.execute("PRAGMA foreign_keys = ON");
                    pragmas.execute("PRAGMA busy_timeout = 3000");
                }
                ensureSchema(connection);
                if (!transactional) {
                    return task.run(connection);
                }
                connection.setAutoCommit(false);
                try {
                    T result = task.run(connection);
                    connection.commit();
                    return result;
                } catch (SQLException | RuntimeException e) {
                    try {
                        connection.rollback();
                    } catch (SQLException rollbackError) {
                        e.addSuppressed(rollbackError);
                    }
                    throw e;
                }
            }
        } catch (SQLException | IOException e) {
            throw new DatabaseException("Erreur de base de données (" + file + ") : "
                    + e.getMessage(), e);
        }
    }

    private void ensureSchema(Connection connection) throws SQLException {
        if (schemaReady) {
            return;
        }
        int version;
        try (Statement statement = connection.createStatement();
                ResultSet rows = statement.executeQuery("PRAGMA user_version")) {
            version = rows.getInt(1);
        }
        if (version > SCHEMA_VERSION) {
            throw new SQLException("Base créée par une version plus récente du jeu (schéma "
                    + version + ")");
        }
        if (version < SCHEMA_VERSION) {
            createSchema(connection);
        }
        schemaReady = true;
    }

    private static void createSchema(Connection connection) throws SQLException {
        boolean autoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);
        try (Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE IF NOT EXISTS players ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "name TEXT NOT NULL UNIQUE COLLATE NOCASE, "
                    + "created_at TEXT NOT NULL)");
            statement.execute("CREATE TABLE IF NOT EXISTS scores ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "player_id INTEGER NOT NULL REFERENCES players(id), "
                    + "level_id TEXT NOT NULL, "
                    + "coins INTEGER NOT NULL CHECK (coins >= 0), "
                    + "diamonds INTEGER NOT NULL CHECK (diamonds >= 0), "
                    + "score INTEGER NOT NULL CHECK (score >= 0), "
                    + "distance_m INTEGER NOT NULL CHECK (distance_m >= 0), "
                    + "outcome TEXT NOT NULL CHECK (outcome IN ('WIN', 'GAMEOVER')), "
                    + "played_at TEXT NOT NULL)");
            statement.execute("CREATE INDEX IF NOT EXISTS idx_scores_best "
                    + "ON scores (level_id, score DESC, distance_m DESC)");
            statement.execute("PRAGMA user_version = " + SCHEMA_VERSION);
            connection.commit();
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(autoCommit);
        }
    }

    /** Termine les opérations en cours (3 s maximum) puis arrête le thread de la base. */
    @Override
    public void close() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(SHUTDOWN_WAIT_SECONDS, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
