package io.github.raherinjaka.platformer.model.enemy;

import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.model.level.TileType;
import io.github.raherinjaka.platformer.physics.PhysicsConfig;

/**
 * Patrouille au sol. Devant un rocher ou un tonneau d'une tuile, il saute par-dessus si le sol
 * continue derrière ; devant un trou, des pics ou tout autre obstacle, il fait demi-tour.
 * Il reste donc toujours sur sa plateforme.
 */
public final class WalkerBehavior implements EnemyBehavior {

    private static final double EPSILON = 0.001;
    /** Impulsion de saut : sommet à environ 43 px, de quoi passer une tuile de 16 px. */
    private static final double JUMP_VELOCITY = -260.0;
    /** Vitesse horizontale en l'air : assez rapide pour franchir 16 px d'obstacle + son propre corps. */
    private static final double JUMP_SPEED = 70.0;
    /** Tuiles libres exigées au-dessus de l'obstacle pour que le saut aboutisse. */
    private static final int HEADROOM_ROWS = 3;
    /** Colonnes de sol exigées derrière l'obstacle pour atterrir. */
    private static final int LANDING_COLUMNS = 2;
    private static final double LANDING_TOLERANCE = 2.0;
    /** Distance minimale parcourue pour qu'un saut compte comme réussi (pixels). */
    private static final double MIN_JUMP_PROGRESS = 8.0;

    private final boolean jumpsObstacles;

    public WalkerBehavior() {
        this(false);
    }

    /** @param jumpsObstacles {@code true} pour sauter les rochers et tonneaux au lieu de faire demi-tour */
    public WalkerBehavior(boolean jumpsObstacles) {
        this.jumpsObstacles = jumpsObstacles;
    }

    @Override
    public void update(Enemy enemy, Level level, double dt) {
        if (enemy.getAction() == Enemy.Action.JUMP) {
            updateJump(enemy, level, dt);
            return;
        }
        double nextX = enemy.getX() + enemy.getVx() * dt;
        if (canStandAhead(enemy, level, nextX)) {
            enemy.setX(nextX);
        } else if (jumpsObstacles && canJumpAhead(enemy, level, nextX)) {
            double direction = Math.signum(enemy.getVx());
            enemy.beginJump(JUMP_VELOCITY, direction * JUMP_SPEED);
        } else {
            enemy.setVx(-enemy.getVx());
        }
    }

    // ----- Marche -----

    /** Vrai si le bord avant ne rencontre rien et reste posé sur du solide. */
    private boolean canStandAhead(Enemy enemy, Level level, double nextX) {
        int col = frontColumn(enemy, level, nextX);
        if (col < 0) {
            return false;
        }
        int tile = level.getTileSize();
        int topRow = (int) Math.floor(enemy.getY() / tile);
        int bottomRow = (int) Math.floor((enemy.getY() + enemy.getHeight() - EPSILON) / tile);
        for (int row = topRow; row <= bottomRow; row++) {
            TileType body = level.getTile(col, row);
            if (body.isSolid() || body.isHazard()) {
                return false;
            }
        }
        return level.getTile(col, bottomRow + 1).isSolid();
    }

    /** Colonne touchée par le bord avant au prochain pas, ou -1 si on sort du niveau. */
    private int frontColumn(Enemy enemy, Level level, double nextX) {
        double front = enemy.getVx() > 0 ? nextX + enemy.getWidth() - EPSILON : nextX;
        if (front < 0 || front >= level.getWidthPixels()) {
            return -1;
        }
        return (int) Math.floor(front / level.getTileSize());
    }

    // ----- Décision de sauter -----

    /**
     * Un saut n'est lancé que devant un obstacle d'une tuile de haut (rocher ou tonneau) avec
     * de la place au-dessus et du sol libre de pics derrière. Un trou ou un obstacle plus
     * haut ne passent jamais ce test.
     */
    private boolean canJumpAhead(Enemy enemy, Level level, double nextX) {
        int col = frontColumn(enemy, level, nextX);
        if (col < 0) {
            return false;
        }
        int tile = level.getTileSize();
        int step = enemy.getVx() > 0 ? 1 : -1;
        int topRow = (int) Math.floor(enemy.getY() / tile);
        int bottomRow = (int) Math.floor((enemy.getY() + enemy.getHeight() - EPSILON) / tile);

        for (int row = topRow; row <= bottomRow; row++) {
            if (!isJumpable(level.getTile(col, row))) {
                return false;
            }
        }
        // Place libre au-dessus de tout le trajet : là où il décolle, l'obstacle et l'atterrissage.
        int bodyBackCol = (int) Math.floor((step > 0 ? enemy.getX()
                : enemy.getX() + enemy.getWidth() - EPSILON) / tile);
        int fromCol = Math.min(bodyBackCol, col + step * LANDING_COLUMNS);
        int toCol = Math.max(bodyBackCol, col + step * LANDING_COLUMNS);
        for (int c = fromCol; c <= toCol; c++) {
            for (int row = topRow - HEADROOM_ROWS; row < topRow; row++) {
                if (level.getTile(c, row).isSolid()) {
                    return false;
                }
            }
        }
        // Sol libre de pics derrière l'obstacle pour atterrir.
        for (int offset = 1; offset <= LANDING_COLUMNS; offset++) {
            int c = col + step * offset;
            for (int row = topRow; row <= bottomRow; row++) {
                TileType body = level.getTile(c, row);
                if (body.isSolid() || body.isHazard()) {
                    return false;
                }
            }
            if (!level.getTile(c, bottomRow + 1).isSolid()) {
                return false;
            }
        }
        return true;
    }

    private static boolean isJumpable(TileType tile) {
        return tile == TileType.ROCK || tile == TileType.BARREL;
    }

    // ----- Saut -----

    private void updateJump(Enemy enemy, Level level, double dt) {
        enemy.setVy(Math.min(PhysicsConfig.MAX_FALL_SPEED, enemy.getVy() + PhysicsConfig.GRAVITY * dt));

        // Contre le flanc de l'obstacle on attend de l'avoir dépassé : l'élan est conservé.
        double nextX = enemy.getX() + enemy.getVx() * dt;
        if (!blockedHorizontally(enemy, level, nextX)) {
            enemy.setX(nextX);
        }

        double nextY = enemy.getY() + enemy.getVy() * dt;
        if (enemy.getVy() >= 0.0) {
            if (!landOnGround(enemy, level, nextY)) {
                enemy.setY(nextY);
            }
        } else if (hitsCeiling(enemy, level, nextY)) {
            enemy.setVy(0.0);
        } else {
            enemy.setY(nextY);
        }

        if (enemy.getY() > level.getHeightPixels() + level.getTileSize() * 2.0) {
            enemy.setAlive(false); // filet de sécurité : ne devrait jamais arriver
        }
    }

    private boolean blockedHorizontally(Enemy enemy, Level level, double nextX) {
        if (nextX < 0 || nextX + enemy.getWidth() > level.getWidthPixels()) {
            return true;
        }
        int tile = level.getTileSize();
        double front = enemy.getVx() > 0 ? nextX + enemy.getWidth() - EPSILON : nextX;
        int col = (int) Math.floor(front / tile);
        int topRow = (int) Math.floor(enemy.getY() / tile);
        int bottomRow = (int) Math.floor((enemy.getY() + enemy.getHeight() - EPSILON) / tile);
        for (int row = topRow; row <= bottomRow; row++) {
            if (level.getTile(col, row).isSolid()) {
                return true;
            }
        }
        return false;
    }

    /** Pose l'ennemi si ses pieds traversent le haut d'une tuile solide ; renvoie vrai s'il atterrit. */
    private boolean landOnGround(Enemy enemy, Level level, double nextY) {
        int tile = level.getTileSize();
        double prevBottom = enemy.getY() + enemy.getHeight();
        int leftCol = (int) Math.floor(enemy.getX() / tile);
        int rightCol = (int) Math.floor((enemy.getX() + enemy.getWidth() - EPSILON) / tile);
        int startRow = (int) Math.floor((prevBottom - EPSILON) / tile);
        int endRow = (int) Math.floor((nextY + enemy.getHeight() - EPSILON) / tile);
        for (int row = startRow; row <= endRow; row++) {
            double tileTop = row * (double) tile;
            if (prevBottom > tileTop + LANDING_TOLERANCE) {
                continue;
            }
            for (int col = leftCol; col <= rightCol; col++) {
                if (level.getTile(col, row).isSolid()) {
                    enemy.setY(tileTop - enemy.getHeight());
                    double direction = Math.signum(enemy.getVx());
                    // Un saut qui n'a pas avancé (bloqué) ne doit pas se répéter : demi-tour.
                    boolean progressed = Math.abs(enemy.getX() - enemy.getJumpStartX()) >= MIN_JUMP_PROGRESS;
                    enemy.endJump((progressed ? direction : -direction) * enemy.getType().speed());
                    return true;
                }
            }
        }
        return false;
    }

    private boolean hitsCeiling(Enemy enemy, Level level, double nextY) {
        int tile = level.getTileSize();
        int row = (int) Math.floor(nextY / tile);
        int leftCol = (int) Math.floor(enemy.getX() / tile);
        int rightCol = (int) Math.floor((enemy.getX() + enemy.getWidth() - EPSILON) / tile);
        for (int col = leftCol; col <= rightCol; col++) {
            if (level.getTile(col, row).isSolid()) {
                return true;
            }
        }
        return false;
    }
}
