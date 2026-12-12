package io.github.raherinjaka.platformer.model;

/**
 * Représentation logique du joueur (aucune dépendance JavaFX).
 *
 * <p>Gère les intentions de déplacement, l'état courant, la dernière position sûre
 * et la distance maximale parcourue depuis le départ.
 */
public final class Player extends Entity {

    public static final int WIDTH = 12;
    public static final int HEIGHT = 16;

    /** Durée d'affichage de la pose de tir (secondes). */
    private static final double SHOOT_POSE_DURATION = 0.25;
    /** Délai minimal entre deux flèches (secondes). */
    private static final double SHOOT_COOLDOWN = 0.40;

    private final double spawnX;
    private double lastSafeX;
    private double lastSafeY;
    private double maxDistancePx;
    private double shootPoseTime;
    private double shootCooldownTime;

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
     */
    public void applyInput(boolean moveLeft, boolean moveRight, boolean jumpPressed,
            double moveSpeed, double jumpVelocity) {
        int direction = (moveRight ? 1 : 0) - (moveLeft ? 1 : 0);
        this.vx = direction * moveSpeed;
        if (direction > 0) {
            this.facingRight = true;
        } else if (direction < 0) {
            this.facingRight = false;
        }

        if (jumpPressed && onGround) {
            this.vy = jumpVelocity;
            this.onGround = false;
        }
    }

    /** Fait avancer les chronomètres de tir d'un pas fixe. */
    public void tickShootTimers(double dt) {
        shootPoseTime = countDown(shootPoseTime, dt);
        shootCooldownTime = countDown(shootCooldownTime, dt);
    }

    /**
     * Déclenche un tir si le délai entre deux flèches est écoulé.
     *
     * @return {@code true} si une flèche doit être créée
     */
    public boolean tryShoot() {
        if (!alive || shootCooldownTime > 0.0) {
            return false;
        }
        shootCooldownTime = SHOOT_COOLDOWN;
        shootPoseTime = SHOOT_POSE_DURATION;
        return true;
    }

    public boolean isShooting() {
        return shootPoseTime > 0.0;
    }

    private static double countDown(double time, double dt) {
        double remaining = time - dt;
        // Le seuil absorbe les erreurs d'arrondi des soustractions successives.
        return remaining > 1e-9 ? remaining : 0.0;
    }

    /** Met à jour l'état logique (repos, course, saut, chute) après résolution physique. */
    public void refreshState() {
        if (!alive) {
            state = PlayerState.DEAD;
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
