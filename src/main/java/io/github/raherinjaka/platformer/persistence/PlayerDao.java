package io.github.raherinjaka.platformer.persistence;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;

/**
 * Table {@code players}. Le nom est unique sans tenir compte des majuscules (ASCII) : « alice »
 * et « Alice » sont le même joueur, enregistré avec la première graphie utilisée.
 */
public final class PlayerDao {

    /**
     * Retourne l'identifiant du joueur, en le créant s'il n'existe pas encore.
     * À appeler dans le thread de la base, avec la connexion fournie par {@link DatabaseManager}.
     */
    public long findOrCreate(Connection connection, String name) throws SQLException {
        try (PreparedStatement insert = connection.prepareStatement(
                "INSERT OR IGNORE INTO players (name, created_at) VALUES (?, ?)")) {
            insert.setString(1, name);
            insert.setString(2, Instant.now().toString());
            insert.executeUpdate();
        }
        try (PreparedStatement select = connection.prepareStatement(
                "SELECT id FROM players WHERE name = ?")) {
            select.setString(1, name);
            try (ResultSet rows = select.executeQuery()) {
                if (rows.next()) {
                    return rows.getLong(1);
                }
            }
        }
        throw new SQLException("Joueur introuvable après création : " + name);
    }

    public int count(Connection connection) throws SQLException {
        try (PreparedStatement select = connection.prepareStatement("SELECT COUNT(*) FROM players");
                ResultSet rows = select.executeQuery()) {
            return rows.next() ? rows.getInt(1) : 0;
        }
    }
}
