package io.github.raherinjaka.platformer.model;

import io.github.raherinjaka.platformer.model.enemy.Enemy;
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
 * <p>Coordonne le niveau, le joueur, la physique, les pièces, les vies et les ennemis.
 */
public final class World {

    /** Hauteur de la flèche par rapport au haut du joueur (aligne la pointe sur l'arc). */
    private static final int ARROW_OFFSET_Y = 6;

    /** Au-delà de cette distance, un ennemi attend le joueur sans bouger. */
    private static final double ACTIVATION_DISTANCE = 400.0;
    /** Distance à laquelle un ennemi enfoui commence à guetter pour surgir sous les yeux du joueur. */
    private static final double EMERGE_ACTIVATION_DISTANCE = 220.0;
    /** Enfoncement maximal des pieds pour qu'un contact compte comme un saut sur la tête. */
    private static final double STOMP_TOLERANCE = 6.0;
    private static final double STOMP_BOUNCE_VELOCITY = -180.0;

    private final List<Enemy> enemies = new ArrayList<>();
    private final List<Arrow> arrows = new ArrayList<>();
    private final List<Coin> coins = new ArrayList<>();
    private final List<GameEvent> events = new ArrayList<>();
    private final ScorePolicy score = new ScorePolicy();
    private final Level level;
    private final PhysicsEngine physicsEngine;
    /** Gains des niveaux précédents : le score du monde repart de là à chaque {@link #reset()}. */
    private final StartingScore startingScore;
    private Player player;
    /** TEMPORAIRE (test) : vies infinies, gardées à chaque {@link #reset()}. */
    private boolean infiniteLives;
    /** {@code null} tant que la partie est en cours. */
    private GameOutcome outcome;

    public World(Level level) {
        this(level, new PhysicsEngine(), StartingScore.NONE);
    }

    public World(Level level, PhysicsEngine physicsEngine) {
        this(level, physicsEngine, StartingScore.NONE);
    }

    /**
     * Monde d'un niveau suivant dans une campagne : le joueur est neuf (vies et flèches au
     * maximum) mais le score garde les gains des niveaux précédents.
     */
    public World(Level level, StartingScore startingScore) {
        this(level, new PhysicsEngine(), startingScore);
    }

    public World(Level level, PhysicsEngine physicsEngine, StartingScore startingScore) {
        this.level = Objects.requireNonNull(level, "level ne doit pas être null");
        this.physicsEngine = Objects.requireNonNull(physicsEngine, "physicsEngine ne doit pas être null");
        this.startingScore = Objects.requireNonNull(startingScore, "startingScore ne doit pas être null");
        reset();
    }

    /** Réinitialise le monde au point de départ du niveau. */
    public void reset() {
        this.player = new Player(level.getSpawnX(), level.getSpawnY(Player.HEIGHT));
        this.player.setInfiniteLives(infiniteLives);
        this.outcome = null;
        this.arrows.clear();
        this.events.clear();
        this.score.resetTo(startingScore.coins(), startingScore.diamonds());
        this.coins.clear();
        int tile = level.getTileSize();
        for (Level.Cell cell : level.getCoinCells()) {
            coins.add(new Coin(cell.col() * (double) tile, cell.row() * (double) tile, tile));
        }
        this.enemies.clear();
        for (Level.EnemySpawn spawn : level.getEnemySpawns()) {
            double x = spawn.col() * (double) tile + (tile - spawn.type().width()) / 2.0;
            enemies.add(new Enemy(spawn.type(), x, spawnY(spawn, tile)));
        }
    }

    /**
     * TEMPORAIRE (test) : active ou non les vies infinies, tout de suite et à chaque nouveau départ
     * de ce monde. Voir {@code InfiniteLivesOption}.
     */
    public void setInfiniteLives(boolean infiniteLives) {
        this.infiniteLives = infiniteLives;
        this.player.setInfiniteLives(infiniteLives);
    }

    /** Un marcheur pose ses pieds sur le bas de sa case ; un volant se centre dans sa case. */
    private static double spawnY(Level.EnemySpawn spawn, int tile) {
        int height = spawn.type().height();
        if (spawn.type().behavior().needsGround()) {
            return (spawn.row() + 1) * (double) tile - height;
        }
        return spawn.row() * (double) tile + (tile - height) / 2.0;
    }

    /** Avance la simulation d'un pas fixe {@code dt}. */
    public void update(double dt, boolean moveLeft, boolean moveRight, boolean jumpPressed,
            boolean shootPressed) {
        events.clear();
        if (outcome != null) {
            player.capturePreviousPosition();
            enemies.forEach(Enemy::capturePreviousPosition);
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

        updateEnemies(dt);
        hitEnemiesWithArrows();
        boolean touched = resolveEnemyContacts();
        enemies.removeIf(enemy -> !enemy.isAlive());
        boolean struck = resolveEnemyAttacks();
        if (touched || struck) {
            handleLifeLost();
            return;
        }

        collectCoins();
        if (step == PhysicsEngine.StepOutcome.REACHED_FINISH) {
            outcome = GameOutcome.WIN;
            emit(GameEvent.Type.WIN, player.getX(), player.getY());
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

    private void updateEnemies(double dt) {
        for (Enemy enemy : enemies) {
            double maxRange = enemy.isHidden() ? EMERGE_ACTIVATION_DISTANCE : ACTIVATION_DISTANCE;
            if (Math.abs(enemy.getX() - player.getX()) < maxRange) {
                enemy.update(level, player, dt);
                emitAlertIfAny(enemy);
                if (enemy.consumeEmerged()) {
                    enemy.faceToward(player);
                    events.add(new GameEvent(GameEvent.Type.ENEMY_EMERGE,
                            enemy.getCenterX(), enemy.getY() + enemy.getHeight(), enemy.getType()));
                }
            } else {
                enemy.capturePreviousPosition();
            }
        }
    }

    /** Signale par un événement l'ennemi qui vient de réagir au joueur (souffle, coquille). */
    private void emitAlertIfAny(Enemy enemy) {
        if (enemy.consumeAlerted()) {
            events.add(new GameEvent(GameEvent.Type.ENEMY_ALERT,
                    enemy.getCenterX(), enemy.getY() + enemy.getHeight(), enemy.getType()));
        }
    }

    private void hitEnemiesWithArrows() {
        for (Arrow arrow : arrows) {
            for (Enemy enemy : enemies) {
                // Un ennemi en pause après un coup laisse passer la flèche.
                if (enemy.canBeHit() && boxOf(arrow).intersects(boxOf(enemy))) {
                    damage(enemy, enemy.getType().arrowDamage());
                    arrow.setAlive(false);
                    break;
                }
            }
        }
        arrows.removeIf(arrow -> !arrow.isAlive());
    }

    /**
     * Saut sur la tête : l'ennemi prend un coup et le joueur rebondit. Tout autre contact blesse,
     * sauf pendant l'invincibilité. Un ennemi qui vient d'encaisser un coup et survit est ignoré
     * quelques instants : le joueur qui rebondi le chevauche encore, ce n'est pas un contact.
     *
     * @return {@code true} si le joueur doit perdre une vie
     */
    private boolean resolveEnemyContacts() {
        AABB body = boxOf(player);
        double previousY = player.interpolatedY(0.0);
        boolean falling = player.getY() > previousY;
        double previousBottom = previousY + player.getHeight();

        boolean stomped = false;
        boolean touched = false;
        for (Enemy enemy : enemies) {
            if (!enemy.canBeHit() || !body.intersects(boxOf(enemy))) {
                continue;
            }
            if (falling && previousBottom <= enemy.getY() + STOMP_TOLERANCE) {
                damage(enemy, enemy.getType().stompDamage());
                stomped = true;
            } else {
                touched = true;
            }
        }
        if (stomped) {
            player.bounce(STOMP_BOUNCE_VELOCITY);
            player.refreshState();
            return false;
        }
        return touched && !player.isInvincible();
    }

    /**
     * Les ennemis qui attaquent déclenchent leur coup quand le joueur entre dans leur périmètre,
     * puis le coup part à l'instant prévu par leur animation. Un joueur qui s'est éloigné ou qui
     * a sauté entre-temps l'esquive ; un joueur invincible n'est pas touché.
     *
     * @return {@code true} si le joueur reçoit un coup et doit perdre une vie
     */
    private boolean resolveEnemyAttacks() {
        boolean struck = false;
        for (Enemy enemy : enemies) {
            if (enemy.canAttack(player)) {
                enemy.startAttack(player);
            }
            if (enemy.consumeHit()) {
                events.add(new GameEvent(GameEvent.Type.ENEMY_ATTACK,
                        enemy.getCenterX(), enemy.getY() + enemy.getHeight(), enemy.getType()));
                struck |= enemy.hitZoneTouches(player);
            }
        }
        return struck && !player.isInvincible();
    }

    private void damage(Enemy enemy, int amount) {
        if (!enemy.canBeHit()) {
            return;
        }
        if (enemy.damage(amount)) {
            int diamonds = enemy.getType().diamonds();
            score.enemyDefeated(diamonds);
            events.add(new GameEvent(GameEvent.Type.ENEMY_KILLED,
                    enemy.getCenterX(), enemy.getY() + enemy.getHeight(),
                    diamonds, enemy.getType(), enemy.isFacingRight()));
            // Un seul endroit pour la mort par saut ET par flèche : on y compte aussi les vies.
            if (player.addLifePoints(enemy.getType().lifePoints())) {
                events.add(new GameEvent(GameEvent.Type.LIFE_GAINED,
                        player.getCenterX(), player.getY(), player.getLives()));
            }
        } else {
            events.add(new GameEvent(GameEvent.Type.ENEMY_HIT,
                    enemy.getCenterX(), enemy.getY() + enemy.getHeight(), enemy.getType()));
        }
    }

    private static AABB boxOf(Entity entity) {
        return new AABB(entity.getX(), entity.getY(), entity.getWidth(), entity.getHeight());
    }

    /** Ennemis encore en vie (liste en lecture seule). */
    public List<Enemy> getEnemies() {
        return Collections.unmodifiableList(enemies);
    }

    private void collectCoins() {
        AABB body = boxOf(player);
        for (Coin coin : coins) {
            if (coin.tryCollect(body)) {
                score.coinCollected();
                player.countCoinForRefill();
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
            player.useArrow();
            // Les ennemis qui se protègent des flèches (escargot) réagissent au tir.
            for (Enemy enemy : enemies) {
                enemy.onArrowFired(arrow);
                emitAlertIfAny(enemy);
            }
        }
    }

    /** Toutes les pièces du niveau, ramassées ou non (liste en lecture seule). */
    public List<Coin> getCoins() {
        return Collections.unmodifiableList(coins);
    }

    /** Pièces existantes dans ce niveau et les précédents : le total du compteur du HUD. */
    public int getCoinsAvailable() {
        return startingScore.coinsAvailable() + coins.size();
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
