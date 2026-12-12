package io.github.raherinjaka.platformer.model;

import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.physics.AABB;
import io.github.raherinjaka.platformer.physics.PhysicsConfig;
import io.github.raherinjaka.platformer.physics.PhysicsEngine;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Conteneur logique de la partie en cours (aucune dépendance JavaFX).
 *
 * <p>Coordonne le niveau, le joueur, la physique, les pièces et les vies ; accueillera les ennemis.
 */
public final class World {

    /** Hauteur de la flèche par rapport au haut du joueur (aligne la pointe sur l'arc). */
    private static final int ARROW_OFFSET_Y = 6;

    private final List<Arrow> arrows = new ArrayList<>();
    private final List<Coin> coins = new ArrayList<>();
    private final List<GameEvent> events = new ArrayList<>();
    private final ScorePolicy score = new ScorePolicy();
    private final Level level;
    private final PhysicsEngine physicsEngine;
    private Player player;
    /** {@code null} tant que la partie est en cours. */
    private GameOutcome outcome;

    public World(Level level) {
        this(level, new PhysicsEngine());
    }

    public World(Level level, PhysicsEngine physicsEngine) {
        this.level = Objects.requireNonNull(level, "level ne doit pas être null");
        this.physicsEngine = Objects.requireNonNull(physicsEngine, "physicsEngine ne doit pas être null");
        reset();
    }

    /** Réinitialise le monde au point de départ du niveau. */
    public void reset() {
        this.player = new Player(level.getSpawnX(), level.getSpawnY(Player.HEIGHT));
        this.outcome = null;
        this.arrows.clear();
        this.events.clear();
        this.score.reset();
        this.coins.clear();
        int tile = level.getTileSize();
        for (Level.Cell cell : level.getCoinCells()) {
            coins.add(new Coin(cell.col() * (double) tile, cell.row() * (double) tile, tile));
        }
    }

    /** Avance la simulation d'un pas fixe {@code dt}. */
    public void update(double dt, boolean moveLeft, boolean moveRight, boolean jumpPressed,
            boolean shootPressed) {
        events.clear();
        if (outcome != null) {
            player.capturePreviousPosition();
            arrows.clear();
            return;
        }

        player.capturePreviousPosition();
        if (player.applyInput(moveLeft, moveRight, jumpPressed,
                PhysicsConfig.MOVE_SPEED, PhysicsConfig.JUMP_VELOCITY, dt)) {
            emit(GameEvent.Type.JUMP, player.getX(), player.getY());
        }
        player.tickTimers(dt);

        PhysicsEngine.StepOutcome step = physicsEngine.step(player, level, dt);
        player.updateMaxDistance();
        player.refreshState();
        updateArrows(dt);

        boolean fell = step == PhysicsEngine.StepOutcome.FELL_OUT;
        boolean hurt = step == PhysicsEngine.StepOutcome.HAZARD && !player.isInvincible();
        if (fell || hurt) {
            handleLifeLost();
            return;
        }

        collectCoins();
        if (step == PhysicsEngine.StepOutcome.REACHED_FINISH) {
            outcome = GameOutcome.WIN;
        } else if (shootPressed && player.tryShoot()) {
            spawnArrow();
        }
    }

    /** Retire une vie, puis fait réapparaître le joueur ou termine la partie. */
    private void handleLifeLost() {
        emit(GameEvent.Type.LIFE_LOST, player.getX(), player.getY());
        arrows.clear();
        if (player.loseLife()) {
            player.respawnAtLastSafePosition();
        } else {
            outcome = GameOutcome.GAMEOVER;
            emit(GameEvent.Type.GAME_OVER, player.getX(), player.getY());
        }
    }

    private void collectCoins() {
        AABB body = new AABB(player.getX(), player.getY(), player.getWidth(), player.getHeight());
        for (Coin coin : coins) {
            if (coin.tryCollect(body)) {
                score.coinCollected();
                emit(GameEvent.Type.COIN_COLLECTED, coin.getX(), coin.getY());
            }
        }
    }

    private void emit(GameEvent.Type type, double x, double y) {
        events.add(new GameEvent(type, x, y));
    }

    private void updateArrows(double dt) {
        for (Arrow arrow : arrows) {
            arrow.update(dt, level);
        }
        arrows.removeIf(arrow -> !arrow.isAlive());
    }

    private void spawnArrow() {
        boolean right = player.isFacingRight();
        double x = right ? player.getCenterX() : player.getCenterX() - Arrow.WIDTH;
        Arrow arrow = new Arrow(x, player.getY() + ARROW_OFFSET_Y, right);
        emit(GameEvent.Type.SHOOT, x, player.getY() + ARROW_OFFSET_Y);
        // Collé à un mur : on joue la pose mais aucune flèche n'apparaît dans le bloc.
        if (!arrow.isBlocked(level)) {
            arrows.add(arrow);
        }
    }

    /** Toutes les pièces du niveau, ramassées ou non (liste en lecture seule). */
    public List<Coin> getCoins() {
        return Collections.unmodifiableList(coins);
    }

    /** Événements du dernier pas de simulation (liste en lecture seule). */
    public List<GameEvent> getEvents() {
        return Collections.unmodifiableList(events);
    }

    public ScorePolicy getScore() {
        return score;
    }

    /** Flèches en vol (liste en lecture seule). */
    public List<Arrow> getArrows() {
        return Collections.unmodifiableList(arrows);
    }

    public Level getLevel() {
        return level;
    }

    public Player getPlayer() {
        return player;
    }

    /** Issue de la partie, vide tant qu'elle est en cours. */
    public Optional<GameOutcome> getOutcome() {
        return Optional.ofNullable(outcome);
    }

    public boolean isLevelCompleted() {
        return outcome == GameOutcome.WIN;
    }

    public boolean isGameOver() {
        return outcome == GameOutcome.GAMEOVER;
    }

    public int getDistanceMeters() {
        return player.getDistanceMeters(level.getTileSize());
    }
}
