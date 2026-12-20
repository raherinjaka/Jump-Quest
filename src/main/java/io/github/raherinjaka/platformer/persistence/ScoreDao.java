package io.github.raherinjaka.platformer.persistence;

import io.github.raherinjaka.platformer.model.GameResult;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Optional;

/** Table {@code scores}. Toutes les requêtes utilisent des PreparedStatement. */
public final class ScoreDao {

    public void insert(Connection connection, long playerId, GameResult result)
            throws SQLException {
        try (PreparedStatement insert = connection.prepareStatement(
                "INSERT INTO scores (player_id, level_id, coins, diamonds, score, distance_m, "
                        + "outcome, played_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)")) {
            insert.setLong(1, playerId);
            insert.setString(2, result.levelId());
            insert.setInt(3, result.coins());
            insert.setInt(4, result.diamonds());
            insert.setInt(5, result.score());
            insert.setInt(6, result.distanceMeters());
            insert.setString(7, result.outcome().name());
            insert.setString(8, Instant.now().toString());
            insert.executeUpdate();
        }
    }

    /**
     * Meilleure partie d'un niveau : score le plus haut, puis distance la plus grande. En cas
     * d'égalité parfaite, la plus ancienne garde le record (il faut dépasser pour le prendre).
     */
    public Optional<BestScore> findBest(Connection connection, String levelId)
            throws SQLException {
        try (PreparedStatement select = connection.prepareStatement(
                "SELECT p.name, s.coins, s.diamonds, s.score, s.distance_m "
                        + "FROM scores s JOIN players p ON p.id = s.player_id "
                        + "WHERE s.level_id = ? "
                        + "ORDER BY s.score DESC, s.distance_m DESC, s.id ASC LIMIT 1")) {
            select.setString(1, levelId);
            return readBest(select);
        }
    }

    /**
     * Meilleure partie tous niveaux confondus (même ordre que {@link #findBest}). Une partie
     * complète enregistre son score cumulé ; les anciennes parties du niveau 1 seul restent
     * valides et comptent aussi.
     */
    public Optional<BestScore> findBestOverall(Connection connection) throws SQLException {
        try (PreparedStatement select = connection.prepareStatement(
                "SELECT p.name, s.coins, s.diamonds, s.score, s.distance_m "
                        + "FROM scores s JOIN players p ON p.id = s.player_id "
                        + "ORDER BY s.score DESC, s.distance_m DESC, s.id ASC LIMIT 1")) {
            return readBest(select);
        }
    }

    private static Optional<BestScore> readBest(PreparedStatement select) throws SQLException {
        try (ResultSet rows = select.executeQuery()) {
            if (!rows.next()) {
                return Optional.empty();
            }
            return Optional.of(new BestScore(
                    rows.getString(1), rows.getInt(2), rows.getInt(3),
                    rows.getInt(4), rows.getInt(5)));
        }
    }
}
