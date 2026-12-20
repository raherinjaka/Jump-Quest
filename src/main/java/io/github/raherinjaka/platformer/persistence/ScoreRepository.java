package io.github.raherinjaka.platformer.persistence;

import io.github.raherinjaka.platformer.model.GameResult;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Point d'entrée de la persistance pour le jeu : enregistrer une partie et lire le meilleur
 * score. Les deux méthodes rendent tout de suite la main ; le travail se fait hors du thread
 * JavaFX. Pour afficher un résultat, repasser sur le thread JavaFX avec
 * {@code Platform.runLater}.
 */
public final class ScoreRepository implements AutoCloseable {

    private final DatabaseManager database;
    private final PlayerDao playerDao = new PlayerDao();
    private final ScoreDao scoreDao = new ScoreDao();

    public ScoreRepository(DatabaseManager database) {
        this.database = Objects.requireNonNull(database, "database requis");
    }

    /** Enregistre la partie (joueur créé si besoin) dans une seule transaction. */
    public CompletableFuture<Void> save(GameResult result) {
        Objects.requireNonNull(result, "result requis");
        return database.submitInTransaction(connection -> {
            long playerId = playerDao.findOrCreate(connection, result.playerName().value());
            scoreDao.insert(connection, playerId, result);
            return null;
        });
    }

    /** Meilleur score du niveau, ou vide si aucune partie n'est enregistrée. */
    public CompletableFuture<Optional<BestScore>> loadBest(String levelId) {
        Objects.requireNonNull(levelId, "levelId requis");
        return database.submit(connection -> scoreDao.findBest(connection, levelId));
    }

    /** Meilleur score tous niveaux confondus, ou vide si aucune partie n'est enregistrée. */
    public CompletableFuture<Optional<BestScore>> loadBestOverall() {
        return database.submit(scoreDao::findBestOverall);
    }

    /** Nombre de joueurs enregistrés (utile surtout pour les tests). */
    public CompletableFuture<Integer> countPlayers() {
        return database.submit(playerDao::count);
    }

    @Override
    public void close() {
        database.close();
    }
}
