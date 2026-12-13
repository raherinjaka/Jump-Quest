package io.github.raherinjaka.platformer.model.enemy;

import io.github.raherinjaka.platformer.model.Entity;
import io.github.raherinjaka.platformer.model.level.Level;
import java.util.Objects;

/** Ennemi en jeu : position, points de vie, action en cours et type (aucune dépendance JavaFX). */
public final class Enemy extends Entity {

    /** Ce que fait l'ennemi en ce moment. */
    public enum Action {
        /** Patrouille au sol. */
        WALK,
        /** En l'air, après avoir sauté un obstacle. */
        JUMP,
        /** Immobile, en train de frapper. */
        ATTACK
    }

    /** Tolérance au-dessus de la tête : un joueur qui saute par-dessus ne déclenche rien. */
    private static final double VERTICAL_TOLERANCE = 4.0;

    /** Marge sur les bornes de la zone de coup, contre les erreurs d'arrondi des doubles. */
    private static final double EDGE_TOLERANCE = 1e-6;

    private final EnemyType type;
    private int health;
    private Action action = Action.WALK;
    /** Secondes écoulées depuis le début de l'action en cours. */
    private double actionTime;
    private double cooldownLeft;
    private boolean hitDone;
    private double jumpStartX;

    public Enemy(EnemyType type, double x, double y) {
        super(x, y, Objects.requireNonNull(type, "type requis").width(), type.height());
        this.type = type;
        this.health = type.health();
        // Part vers la gauche, à la rencontre du joueur.
        this.vx = -type.speed();
    }

    /** Avance d'un pas fixe : chronomètres, puis déplacement selon le comportement du type. */
    public void update(Level level, double dt) {
        capturePreviousPosition();
        cooldownLeft = Math.max(0.0, cooldownLeft - dt);
        actionTime += dt;
        if (action == Action.ATTACK) {
            type.attack().ifPresent(attack -> {
                if (actionTime >= attack.duration()) {
                    cooldownLeft = attack.cooldown();
                    switchTo(Action.WALK);
                }
            });
            return;
        }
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

    // ----- Attaque -----

    /**
     * Vrai si l'ennemi peut commencer une attaque contre {@code target} : au sol, sans pause
     * en cours, cible à moins de {@code triggerRange} pixels sur le côté et à sa hauteur.
     */
    public boolean canAttack(Entity target) {
        Objects.requireNonNull(target, "target requis");
        EnemyType.Attack attack = type.attack().orElse(null);
        if (attack == null || !alive || action != Action.WALK || cooldownLeft > 0.0) {
            return false;
        }
        double gap = Math.max(0.0, Math.max(target.getX() - (x + width),
                x - (target.getX() + target.getWidth())));
        boolean sameLevel = target.getY() + target.getHeight() > y - VERTICAL_TOLERANCE
                && target.getY() < y + height;
        return gap <= attack.triggerRange() && sameLevel;
    }

    /** Se tourne vers {@code target} et commence l'attaque (voir {@link #canAttack}). */
    public void startAttack(Entity target) {
        Objects.requireNonNull(target, "target requis");
        if (type.attack().isEmpty()) {
            throw new IllegalStateException(type + " n'attaque pas");
        }
        boolean targetOnRight = target.getCenterX() >= getCenterX();
        vx = (targetOnRight ? 1 : -1) * Math.abs(vx == 0.0 ? type.speed() : vx);
        switchTo(Action.ATTACK);
    }

    /**
     * Renvoie {@code true} une seule fois par attaque, au moment où le coup part.
     * L'appelant vérifie ensuite avec {@link #hitZoneTouches} si le joueur est touché.
     */
    public boolean consumeHit() {
        if (action != Action.ATTACK || hitDone) {
            return false;
        }
        double hitTime = type.attack().map(EnemyType.Attack::hitTime).orElse(Double.MAX_VALUE);
        if (actionTime < hitTime) {
            return false;
        }
        hitDone = true;
        return true;
    }

    /**
     * Vrai si {@code target} est dans la zone du coup : le corps de l'ennemi et la portée devant
     * lui, bornes comprises (un joueur pile à la limite du périmètre est touché).
     */
    public boolean hitZoneTouches(Entity target) {
        Objects.requireNonNull(target, "target requis");
        double reach = type.attack().map(EnemyType.Attack::reach).orElse(0.0);
        double targetRight = target.getX() + target.getWidth();
        boolean inFront = isFacingRight()
                ? target.getX() <= x + width + reach + EDGE_TOLERANCE && targetRight > x
                : targetRight >= x - reach - EDGE_TOLERANCE && target.getX() < x + width;
        return inFront && target.getY() < y + height && target.getY() + target.getHeight() > y;
    }

    /** Avancement de l'attaque dans [0, 1[, 0 hors attaque (sert à choisir la frame). */
    public double getAttackProgress() {
        if (action != Action.ATTACK) {
            return 0.0;
        }
        double duration = type.attack().map(EnemyType.Attack::duration).orElse(1.0);
        return Math.min(actionTime / duration, 0.999);
    }

    // ----- Saut (appelé par les comportements du même package) -----

    void beginJump(double jumpVy, double jumpVx) {
        jumpStartX = x;
        vy = jumpVy;
        vx = jumpVx;
        switchTo(Action.JUMP);
    }

    void endJump(double walkVx) {
        vy = 0.0;
        vx = walkVx;
        switchTo(Action.WALK);
    }

    /** Position X au décollage du dernier saut. */
    double getJumpStartX() {
        return jumpStartX;
    }

    private void switchTo(Action next) {
        action = next;
        actionTime = 0.0;
        hitDone = false;
    }

    // ----- Accès -----

    public EnemyType getType() {
        return type;
    }

    public Action getAction() {
        return action;
    }

    /** Secondes écoulées depuis le début de l'action en cours (sert à choisir la frame de saut). */
    public double getActionTime() {
        return actionTime;
    }

    public boolean isFacingRight() {
        return vx > 0;
    }
}
