package io.github.raherinjaka.platformer.model;

import io.github.raherinjaka.platformer.model.enemy.EnemyType;
import java.util.Objects;

/**
 * Représentation logique du joueur (aucune dépendance JavaFX).
 *
 * <p>Gère les intentions de déplacement, l'état courant, la dernière position sûre
 * et la distance maximale parcourue depuis le départ.
 */
public final class Player extends Entity {

    public static final int WIDTH = 12;
    public static final int HEIGHT = 16;
    /** Vies au départ, et maximum : on ne peut jamais en avoir plus. */
    public static final int MAX_LIVES = 4;
    /** Flèches au départ, et nombre rendu à chaque recharge. */
    public static final int ARROWS_PER_QUIVER = 5;
    /** Pièces à ramasser, carquois vide, pour obtenir une recharge. */
    public static final int COINS_PER_REFILL = 10;
    /** Points de vie (gagnés en tuant des ennemis) nécessaires pour regagner une vie. */
    public static final int LIFE_POINTS_PER_LIFE = 12;

    /** Protection après la perte d'une vie (secondes). */
    private static final double INVINCIBILITY_DURATION = 2.5;
    /** Durée de la pose « blessé » au retour en jeu (secondes). */
    private static final double HURT_DURATION = 0.4;

    /** Durée d'affichage de la pose de tir (secondes). */
    private static final double SHOOT_POSE_DURATION = 0.25;
    /** Délai minimal entre deux flèches (secondes). */
    private static final double SHOOT_COOLDOWN = 0.40;

    /** Gain de vitesse (px/s²) : vitesse maximale atteinte en 0,18 s environ. */
    private static final double ACCELERATION = 600.0;
    /** Freinage et demi-tour (px/s²) : arrêt en 0,14 s environ. */
    private static final double DECELERATION = 800.0;
    /** Temps pendant lequel on peut encore sauter après avoir quitté un bord (secondes). */
    private static final double COYOTE_TIME = 0.10;
    /** Temps pendant lequel un appui fait avant l'atterrissage reste valable (secondes). */
    private static final double JUMP_BUFFER_TIME = 0.12;

    private final double spawnX;
    private double lastSafeX;
    private double lastSafeY;
    private double maxDistancePx;
    private double shootPoseTime;
    private double shootCooldownTime;
    private double coyoteTimeLeft;
    private double jumpBufferLeft;
    private double invincibilityLeft;
    private double hurtLeft;
    private int lives = MAX_LIVES;
    /** TEMPORAIRE (test) : une vie perdue n'est pas retirée. Voir InfiniteLivesOption. */
    private boolean infiniteLives;
    private int arrowCount = ARROWS_PER_QUIVER;
    private int refillProgress;
    /** Points de vie déjà gagnés vers la prochaine vie, toujours inférieur à {@link #LIFE_POINTS_PER_LIFE}. */
    private int lifeProgress;

    private boolean onGround;
    private boolean facingRight = true;
    private PlayerState state = PlayerState.IDLE;

    public Player(double startX, double startY) {
        super(startX, startY, WIDTH, HEIGHT);
        this.spawnX = startX;
        this.lastSafeX = startX;
        this.lastSafeY = startY;
    }

    /**
     * Applique les commandes de déplacement horizontal et de saut avant le pas physique.
     *
     * @return vrai si un saut démarre pendant ce pas
     */
    public boolean applyInput(boolean moveLeft, boolean moveRight, boolean jumpPressed,
            double moveSpeed, double jumpVelocity, double dt) {
        int direction = (moveRight ? 1 : 0) - (moveLeft ? 1 : 0);
        double targetVx = direction * moveSpeed;
        boolean braking = direction == 0 || vx * direction < 0.0;
        this.vx = approach(vx, targetVx, (braking ? DECELERATION : ACCELERATION) * dt);
        if (direction > 0) {
            this.facingRight = true;
        } else if (direction < 0) {
            this.facingRight = false;
        }

        coyoteTimeLeft = onGround ? COYOTE_TIME : countDown(coyoteTimeLeft, dt);
        jumpBufferLeft = jumpPressed ? JUMP_BUFFER_TIME : countDown(jumpBufferLeft, dt);

        if (jumpBufferLeft > 0.0 && coyoteTimeLeft > 0.0) {
            this.vy = jumpVelocity;
            this.onGround = false;
            // Les deux fenêtres sont consommées : pas de second saut en l'air.
            this.coyoteTimeLeft = 0.0;
            this.jumpBufferLeft = 0.0;
            return true;
        }
        return false;
    }

    private static double approach(double value, double target, double maxStep) {
        return value < target
                ? Math.min(value + maxStep, target)
                : Math.max(value - maxStep, target);
    }

    /** Fait avancer les chronomètres de tir, de blessure et d'invincibilité d'un pas fixe. */
    public void tickTimers(double dt) {
        invincibilityLeft = countDown(invincibilityLeft, dt);
        hurtLeft = countDown(hurtLeft, dt);
        shootPoseTime = countDown(shootPoseTime, dt);
        shootCooldownTime = countDown(shootCooldownTime, dt);
    }

    /**
     * Déclenche un tir s'il reste une flèche et si le délai entre deux tirs est écoulé.
     * La flèche n'est retirée que par {@link #useArrow()}.
     *
     * @return {@code true} si une flèche doit être créée
     */
    public boolean tryShoot() {
        if (!alive || arrowCount == 0 || shootCooldownTime > 0.0) {
            return false;
        }
        shootCooldownTime = SHOOT_COOLDOWN;
        shootPoseTime = SHOOT_POSE_DURATION;
        return true;
    }

    /** Retire la flèche qui vient réellement de partir. */
    public void useArrow() {
        if (arrowCount > 0) {
            arrowCount--;
        }
    }

    /** Fait progresser la recharge : seules les pièces ramassées carquois vide comptent. */
    public void countCoinForRefill() {
        if (arrowCount > 0) {
            return;
        }
        refillProgress++;
        if (refillProgress >= COINS_PER_REFILL) {
            arrowCount = ARROWS_PER_QUIVER;
            refillProgress = 0;
        }
    }

    public int getArrowCount() {
        return arrowCount;
    }

    /** Pièces déjà réunies pour la prochaine recharge. */
    public int getRefillProgress() {
        return refillProgress;
    }

    public boolean isShooting() {
        return shootPoseTime > 0.0;
    }

    /**
     * Retire une vie. S'il en reste, le joueur devient invincible un court moment.
     * L'appelant décide si le coup compte : une chute dans le vide coûte une vie
     * même pendant l'invincibilité.
     *
     * @return {@code true} si le joueur est encore en vie
     */
    public boolean loseLife() {
        if (!alive) {
            return false;
        }
        if (!infiniteLives) {
            lives--;
        }
        if (lives <= 0) {
            alive = false;
            vx = 0.0;
            vy = 0.0;
            shootPoseTime = 0.0;
            invincibilityLeft = 0.0;
            refreshState();
            return false;
        }
        invincibilityLeft = INVINCIBILITY_DURATION;
        hurtLeft = HURT_DURATION;
        return true;
    }

    /** Rebond après avoir sauté sur un ennemi. */
    public void bounce(double velocity) {
        validateFinite(velocity, "velocity");
        this.vy = velocity;
        this.onGround = false;
        this.coyoteTimeLeft = 0.0;
    }

    public int getLives() {
        return lives;
    }

    /** Points déjà gagnés vers la prochaine vie (0 à {@code LIFE_POINTS_PER_LIFE - 1}). */
    public int getLifeProgress() {
        return lifeProgress;
    }

    /**
     * Ajoute des points de vie gagnés en tuant un ennemi. Douze points rendent une vie, sans
     * jamais dépasser {@link #MAX_LIVES}. À vie pleine, rien ne s'accumule ; quand on atteint le
     * maximum, le reste de points est perdu. Sous le maximum, le reste est conservé pour la vie
     * suivante, et une vie perdue ne remet pas la progression à zéro.
     *
     * @param points points rapportés par l'ennemi (0 ou plus)
     * @return {@code true} si au moins une vie a été gagnée
     */
    public boolean addLifePoints(int points) {
        if (points < 0) {
            throw new IllegalArgumentException("points négatifs : " + points);
        }
        if (!alive || lives >= MAX_LIVES) {
            return false;
        }
        lifeProgress += points;
        boolean gained = false;
        while (lifeProgress >= LIFE_POINTS_PER_LIFE && lives < MAX_LIVES) {
            lifeProgress -= LIFE_POINTS_PER_LIFE;
            lives++;
            gained = true;
        }
        if (lives >= MAX_LIVES) {
            lifeProgress = 0;
        }
        return gained;
    }

    /** Nombre d'ennemis de ce type à tuer pour gagner une vie (arrondi au supérieur). */
    public static int killsForOneLife(EnemyType type) {
        int points = Objects.requireNonNull(type, "type requis").lifePoints();
        return (LIFE_POINTS_PER_LIFE + points - 1) / points;
    }

    /** TEMPORAIRE (test) : si vrai, {@link #loseLife()} garde l'invincibilité mais ne retire plus de vie. */
    public void setInfiniteLives(boolean infiniteLives) {
        this.infiniteLives = infiniteLives;
    }

    public boolean hasInfiniteLives() {
        return infiniteLives;
    }

    public boolean isInvincible() {
        return invincibilityLeft > 0.0;
    }

    /** Temps d'invincibilité restant, utilisé pour le clignotement. */
    public double getInvincibilityLeft() {
        return invincibilityLeft;
    }

    private static double countDown(double time, double dt) {
        double remaining = time - dt;
        // Le seuil absorbe les erreurs d'arrondi des soustractions successives.
        return remaining > 1e-9 ? remaining : 0.0;
    }

    /** Met à jour l'état logique après résolution physique. */
    public void refreshState() {
        if (!alive) {
            state = PlayerState.DEAD;
        } else if (hurtLeft > 0.0) {
            state = PlayerState.HURT;
        } else if (!onGround) {
            state = vy < 0.0 ? PlayerState.JUMP : PlayerState.FALL;
        } else if (Math.abs(vx) > 1.0) {
            state = PlayerState.RUN;
        } else {
            state = PlayerState.IDLE;
        }
    }

    /** Met à jour la distance maximale atteinte depuis le point de départ. */
    public void updateMaxDistance() {
        double delta = x - spawnX;
        if (delta > maxDistancePx) {
            maxDistancePx = delta;
        }
    }

    /** Enregistre une position sûre pour pouvoir y replacer le joueur après une chute. */
    public void markSafePosition(double safeX, double safeY) {
        validateFinite(safeX, "safeX");
        validateFinite(safeY, "safeY");
        this.lastSafeX = safeX;
        this.lastSafeY = safeY;
    }

    /** Replace le joueur à la dernière position sûre sans interpolation parasite. */
    public void respawnAtLastSafePosition() {
        this.x = lastSafeX;
        this.y = lastSafeY;
        this.prevX = lastSafeX;
        this.prevY = lastSafeY;
        this.vx = 0.0;
        this.vy = 0.0;
        this.onGround = false;
        this.shootPoseTime = 0.0;
        this.shootCooldownTime = 0.0;
        this.coyoteTimeLeft = 0.0;
        this.jumpBufferLeft = 0.0;
        refreshState();
    }

    public int getDistanceMeters(int tileSize) {
        if (tileSize <= 0) {
            throw new IllegalArgumentException("tileSize doit être > 0 : " + tileSize);
        }
        return (int) Math.floor(maxDistancePx / tileSize);
    }

    public boolean isOnGround() {
        return onGround;
    }

    public void setOnGround(boolean onGround) {
        this.onGround = onGround;
    }

    public boolean isFacingRight() {
        return facingRight;
    }

    public PlayerState getState() {
        return state;
    }
}
