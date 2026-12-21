package io.github.raherinjaka.platformer.model.enemy;

import io.github.raherinjaka.platformer.model.Arrow;
import io.github.raherinjaka.platformer.model.Entity;
import io.github.raherinjaka.platformer.model.level.Level;

/**
 * Escargot : avance très lentement, blesse au contact, et rentre dans sa coquille quand le
 * joueur s'approche ou lui tire dessus.
 *
 * <p>Cycle : {@code WALK} (patrouille) → {@code SHELL} (rentré : invulnérable, inoffensif, les
 * flèches le traversent) → {@code UNSHELL} (il ressort, déjà vulnérable) → {@code WALK}. Après
 * chaque sortie il reste « à découvert » un moment ({@code exposedSeconds}) pendant lequel il
 * ne peut pas se recacher : c'est la fenêtre où le joueur peut le vaincre d'un saut ou de
 * flèches. Il ne ressort jamais tant que le joueur se trouve contre lui, pour ne pas le
 * blesser sans qu'il puisse réagir.
 *
 * <p>Comme le sanglier, il s'arrête devant un mur, un rocher, une jarre, des piques, un trou
 * ou de l'eau et ne tombe jamais. Le comportement est sans état : tout est dans l'{@link Enemy}.
 */
public final class SnailBehavior implements EnemyBehavior {

    /** Écart horizontal (bord à bord) sous lequel l'approche du joueur le fait rentrer (3,5 tuiles). */
    public static final double DEFAULT_DETECT_RANGE = 56.0;
    /** Durée passée dans la coquille, fermeture comprise (secondes). */
    public static final double DEFAULT_SHELL_SECONDS = 1.8;
    /** Durée de la sortie de la coquille (secondes), elle sert aussi à l'animation. */
    public static final double DEFAULT_UNSHELL_SECONDS = 0.24;
    /** Durée pendant laquelle il ne peut pas se recacher après être ressorti (secondes). */
    public static final double DEFAULT_EXPOSED_SECONDS = 1.5;

    /** Comme pour les autres ennemis : un joueur plus haut que son dos ne le fait pas rentrer. */
    private static final double VERTICAL_TOLERANCE = 4.0;
    /** Marge pour dire que le joueur est « contre » l'escargot (pixels). */
    private static final double TOUCH_MARGIN = 2.0;

    private final double detectRange;
    private final double shellSeconds;
    private final double unshellSeconds;
    private final double exposedSeconds;

    public SnailBehavior() {
        this(DEFAULT_DETECT_RANGE, DEFAULT_SHELL_SECONDS, DEFAULT_UNSHELL_SECONDS,
                DEFAULT_EXPOSED_SECONDS);
    }

    public SnailBehavior(double detectRange, double shellSeconds, double unshellSeconds,
            double exposedSeconds) {
        this.detectRange = positive(detectRange, "detectRange");
        this.shellSeconds = positive(shellSeconds, "shellSeconds");
        this.unshellSeconds = positive(unshellSeconds, "unshellSeconds");
        if (!Double.isFinite(exposedSeconds) || exposedSeconds < 0.0) {
            throw new IllegalArgumentException("exposedSeconds invalide : " + exposedSeconds);
        }
        this.exposedSeconds = exposedSeconds;
    }

    private static double positive(double value, String name) {
        if (!Double.isFinite(value) || value <= 0.0) {
            throw new IllegalArgumentException(name + " invalide : " + value);
        }
        return value;
    }

    public double getDetectRange() {
        return detectRange;
    }

    public double getShellSeconds() {
        return shellSeconds;
    }

    public double getExposedSeconds() {
        return exposedSeconds;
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
            case WALK -> {
                if (target != null && canHide(enemy) && seesTarget(enemy, target)) {
                    enemy.beginShell();
                } else {
                    patrol(enemy, level, dt);
                }
            }
            case SHELL -> {
                // Il attend à l'abri tant que le joueur est contre lui.
                if (enemy.getActionTime() >= shellSeconds && !touches(enemy, target)) {
                    enemy.beginUnshell();
                }
            }
            case UNSHELL -> {
                if (enemy.getActionTime() >= unshellSeconds) {
                    resumeWalking(enemy, level, dt);
                }
            }
            default -> { } // actions des autres ennemis : jamais prises par un escargot
        }
    }

    @Override
    public void onArrowFired(Enemy enemy, Arrow arrow) {
        if (!canHide(enemy)) {
            return;
        }
        double dx = enemy.getCenterX() - arrow.getCenterX();
        boolean toward = arrow.isFacingRight() ? dx > 0.0 : dx < 0.0;
        boolean inRange = Math.abs(dx) <= Arrow.MAX_RANGE_PX + enemy.getWidth() / 2.0;
        boolean inLine = arrow.getY() < enemy.getY() + enemy.getHeight()
                && arrow.getY() + arrow.getHeight() > enemy.getY();
        if (toward && inRange && inLine) {
            enemy.beginShell();
        }
    }

    // ----- Décisions -----

    /** Il peut se cacher s'il marche, n'est pas étourdi et n'est pas sorti à l'instant. */
    private boolean canHide(Enemy enemy) {
        return enemy.getAction() == Enemy.Action.WALK && !enemy.isRecovering()
                && enemy.getActionTime() >= exposedSeconds;
    }

    /**
     * Vrai si le joueur est à moins de {@code detectRange} pixels de lui (bord à bord, d'un côté
     * ou de l'autre) et à sa hauteur.
     */
    private boolean seesTarget(Enemy enemy, Entity target) {
        double gap = Math.max(0.0, Math.max(target.getX() - (enemy.getX() + enemy.getWidth()),
                enemy.getX() - (target.getX() + target.getWidth())));
        boolean sameLevel = target.getY() + target.getHeight() > enemy.getY() - VERTICAL_TOLERANCE
                && target.getY() < enemy.getY() + enemy.getHeight();
        return gap <= detectRange && sameLevel;
    }

    /** Vrai si le joueur chevauche l'escargot (à une petite marge près). */
    private boolean touches(Enemy enemy, Entity target) {
        if (target == null) {
            return false;
        }
        return target.getX() < enemy.getX() + enemy.getWidth() + TOUCH_MARGIN
                && target.getX() + target.getWidth() > enemy.getX() - TOUCH_MARGIN
                && target.getY() < enemy.getY() + enemy.getHeight()
                && target.getY() + target.getHeight() > enemy.getY();
    }

    // ----- Marche -----

    private void patrol(Enemy enemy, Level level, double dt) {
        double nextX = enemy.getX() + enemy.getVx() * dt;
        if (GroundWalk.canStandAhead(enemy, level, nextX, enemy.getVx() > 0)) {
            enemy.setX(nextX);
        } else {
            enemy.setVx(-enemy.getVx());
        }
    }

    /** Il repart dans le sens où il regarde si le sol le permet, sinon il fait demi-tour. */
    private void resumeWalking(Enemy enemy, Level level, double dt) {
        boolean right = enemy.isFacingRight();
        double walk = (right ? 1.0 : -1.0) * enemy.getType().speed();
        boolean clear = GroundWalk.canStandAhead(enemy, level, enemy.getX() + walk * dt, right);
        enemy.resumePatrol(clear ? walk : -walk);
    }
}
