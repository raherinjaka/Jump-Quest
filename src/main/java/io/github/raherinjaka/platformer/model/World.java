package io.github.raherinjaka.platformer.model;

import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.physics.PhysicsConfig;
import io.github.raherinjaka.platformer.physics.PhysicsEngine;
import java.util.Objects;

/**
 * Conteneur logique de la partie en cours (aucune dépendance JavaFX).
 *
 * <p>Coordonne le niveau, le joueur et la physique ; accueillera les pièces et ennemis à l'étape 5.
 */
public final class World {

    private final Level level;
    private final PhysicsEngine physicsEngine;
    private Player player;
    private boolean levelCompleted;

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
        this.levelCompleted = false;
    }

    /** Avance la simulation d'un pas fixe {@code dt}. */
    public void update(double dt, boolean moveLeft, boolean moveRight, boolean jumpPressed) {
        if (levelCompleted) {
            player.capturePreviousPosition();
            return;
        }

        player.capturePreviousPosition();
        player.applyInput(moveLeft, moveRight, jumpPressed,
                PhysicsConfig.MOVE_SPEED, PhysicsConfig.JUMP_VELOCITY);

        PhysicsEngine.StepOutcome outcome = physicsEngine.step(player, level, dt);
        player.updateMaxDistance();
        player.refreshState();

        if (outcome == PhysicsEngine.StepOutcome.HAZARD_OR_PIT) {
            player.respawnAtLastSafePosition();
        } else if (outcome == PhysicsEngine.StepOutcome.REACHED_FINISH) {
            levelCompleted = true;
        }
    }

    public Level getLevel() {
        return level;
    }

    public Player getPlayer() {
        return player;
    }

    public boolean isLevelCompleted() {
        return levelCompleted;
    }

    public int getDistanceMeters() {
        return player.getDistanceMeters(level.getTileSize());
    }
}
