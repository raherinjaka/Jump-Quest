package io.github.raherinjaka.platformer.model.enemy;

import io.github.raherinjaka.platformer.model.Entity;
import io.github.raherinjaka.platformer.model.level.Level;
import java.util.Objects;

/** Ennemi en jeu : position, points de vie et type (aucune dépendance JavaFX). */
public final class Enemy extends Entity {

    private final EnemyType type;
    private int health;

    public Enemy(EnemyType type, double x, double y) {
        super(x, y, Objects.requireNonNull(type, "type requis").width(), type.height());
        this.type = type;
        this.health = type.health();
        // Part vers la gauche, à la rencontre du joueur.
        this.vx = -type.speed();
    }

    /** Avance d'un pas fixe selon le comportement du type. */
    public void update(Level level, double dt) {
        capturePreviousPosition();
        type.behavior().update(this, level, dt);
    }

    /**
     * Retire des points de vie.
     *
     * @return {@code true} si ce coup élimine l'ennemi
     */
    public boolean damage(int amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Dégâts invalides : " + amount);
        }
        if (!alive) {
            return false;
        }
        health -= amount;
        alive = health > 0;
        return !alive;
    }

    public EnemyType getType() {
        return type;
    }

    public boolean isFacingRight() {
        return vx > 0;
    }
}
