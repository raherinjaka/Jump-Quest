package io.github.raherinjaka.platformer.model.enemy;

import io.github.raherinjaka.platformer.model.Entity;
import io.github.raherinjaka.platformer.model.level.Level;

/**
 * Sanglier : patrouille en marchant, puis charge en courant quand le joueur est devant lui.
 *
 * <p>Cycle : {@code WALK} (patrouille) → {@code ALERT} (s'arrête et souffle, ce qui laisse au
 * joueur le temps de réagir) → {@code CHARGE} (ligne droite) → {@code REST} (essoufflé) → {@code WALK}.
 * La charge s'arrête devant un mur, un rocher, des piques, un trou ou de l'eau, ou quand elle a
 * couvert la distance maximale : le sanglier ne tombe jamais. Il n'a pas d'attaque propre : il
 * blesse par simple contact (voir {@code World}), et il est vulnérable à tout moment, sauf pendant
 * la pause qui suit un coup encaissé, où il reste figé.
 *
 * <p>Le comportement est sans état : tout est dans l'{@link Enemy} (action, chronomètre, position
 * de départ de la charge).
 */
public final class BoarBehavior implements EnemyBehavior {

    /** Distance de vue devant lui, entre son museau et le joueur (pixels : 7 tuiles). */
    public static final double DEFAULT_DETECT_RANGE = 112.0;
    /** Pause entre le repérage et le départ de la charge (secondes). */
    public static final double DEFAULT_ALERT_SECONDS = 0.5;
    /** Vitesse de charge (pixels par seconde), un peu au-dessus de la course du joueur (110). */
    public static final double DEFAULT_CHARGE_SPEED = 125.0;
    /** Distance maximale d'une charge (pixels : 11 tuiles). */
    public static final double DEFAULT_MAX_CHARGE_DISTANCE = 176.0;
    /** Durée de l'essoufflement après une charge (secondes). */
    public static final double DEFAULT_REST_SECONDS = 1.1;

    /** Comme pour les attaques : un joueur plus haut que son dos ne déclenche pas la charge. */
    private static final double VERTICAL_TOLERANCE = 4.0;

    private final double detectRange;
    private final double alertSeconds;
    private final double chargeSpeed;
    private final double maxChargeDistance;
    private final double restSeconds;

    public BoarBehavior() {
        this(DEFAULT_DETECT_RANGE, DEFAULT_ALERT_SECONDS, DEFAULT_CHARGE_SPEED,
                DEFAULT_MAX_CHARGE_DISTANCE, DEFAULT_REST_SECONDS);
    }

    public BoarBehavior(double detectRange, double alertSeconds, double chargeSpeed,
            double maxChargeDistance, double restSeconds) {
        this.detectRange = positive(detectRange, "detectRange");
        this.alertSeconds = positive(alertSeconds, "alertSeconds");
        this.chargeSpeed = positive(chargeSpeed, "chargeSpeed");
        this.maxChargeDistance = positive(maxChargeDistance, "maxChargeDistance");
        this.restSeconds = positive(restSeconds, "restSeconds");
    }

    private static double positive(double value, String name) {
        if (!Double.isFinite(value) || value <= 0.0) {
            throw new IllegalArgumentException(name + " invalide : " + value);
        }
        return value;
    }

    public double getChargeSpeed() {
        return chargeSpeed;
    }

    public double getMaxChargeDistance() {
        return maxChargeDistance;
    }

    @Override
    public void update(Enemy enemy, Level level, double dt) {
        update(enemy, level, null, dt);
    }

    @Override
    public void update(Enemy enemy, Level level, Entity target, double dt) {
        if (enemy.isRecovering()) {
            return; // étourdi par un coup : il ne bouge plus, puis reprend ce qu'il faisait
        }
        switch (enemy.getAction()) {
            case WALK -> patrol(enemy, level, target, dt);
            case ALERT -> {
                if (enemy.getActionTime() >= alertSeconds) {
                    enemy.beginCharge((enemy.isFacingRight() ? 1.0 : -1.0) * chargeSpeed);
                }
            }
            case CHARGE -> charge(enemy, level, dt);
            case REST -> {
                if (enemy.getActionTime() >= restSeconds) {
                    resumePatrolAfterRest(enemy, level, dt);
                }
            }
            default -> { } // actions des autres ennemis : jamais prises par un sanglier
        }
    }

    // ----- Patrouille -----

    private void patrol(Enemy enemy, Level level, Entity target, double dt) {
        if (target != null && seesTarget(enemy, target)) {
            enemy.beginAlert();
            return;
        }
        double nextX = enemy.getX() + enemy.getVx() * dt;
        if (GroundWalk.canStandAhead(enemy, level, nextX, enemy.getVx() > 0)) {
            enemy.setX(nextX);
        } else {
            enemy.setVx(-enemy.getVx());
        }
    }

    /**
     * Vrai si le joueur est devant le sanglier (du côté où il regarde), à moins de
     * {@code detectRange} pixels de son museau et à sa hauteur : un joueur sur une plateforme
     * au-dessus, ou derrière lui, ne déclenche rien.
     */
    private boolean seesTarget(Enemy enemy, Entity target) {
        boolean right = enemy.isFacingRight();
        boolean inFront = right ? target.getCenterX() > enemy.getCenterX()
                : target.getCenterX() < enemy.getCenterX();
        if (!inFront) {
            return false;
        }
        double gap = right
                ? target.getX() - (enemy.getX() + enemy.getWidth())
                : enemy.getX() - (target.getX() + target.getWidth());
        boolean sameLevel = target.getY() + target.getHeight() > enemy.getY() - VERTICAL_TOLERANCE
                && target.getY() < enemy.getY() + enemy.getHeight();
        return gap <= detectRange && sameLevel;
    }

    // ----- Charge -----

    private void charge(Enemy enemy, Level level, double dt) {
        boolean right = enemy.getVx() > 0;
        double nextX = enemy.getX() + enemy.getVx() * dt;
        if (!GroundWalk.canStandAhead(enemy, level, nextX, right)) {
            enemy.beginRest(); // obstacle, trou ou eau devant : il s'arrête net
            return;
        }
        enemy.setX(nextX);
        if (Math.abs(enemy.getX() - enemy.getActionStartX()) >= maxChargeDistance) {
            enemy.beginRest();
        }
    }

    /**
     * Fin de l'essoufflement : il repart dans le sens où il regarde si le sol le permet, sinon il
     * fait demi-tour (charge arrêtée par un obstacle, un trou ou de l'eau).
     */
    private void resumePatrolAfterRest(Enemy enemy, Level level, double dt) {
        boolean right = enemy.isFacingRight();
        double walk = (right ? 1.0 : -1.0) * enemy.getType().speed();
        boolean clear = GroundWalk.canStandAhead(enemy, level, enemy.getX() + walk * dt, right);
        enemy.resumePatrol(clear ? walk : -walk);
    }
}
