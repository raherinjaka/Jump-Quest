package io.github.raherinjaka.platformer.model.enemy;

import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.model.level.TileType;

/** Patrouille au sol : demi-tour devant un obstacle, des pics ou le vide. */
public final class WalkerBehavior implements EnemyBehavior {

    private static final double EPSILON = 0.001;

    @Override
    public void update(Enemy enemy, Level level, double dt) {
        double nextX = enemy.getX() + enemy.getVx() * dt;
        if (canStandAhead(enemy, level, nextX)) {
            enemy.setX(nextX);
        } else {
            enemy.setVx(-enemy.getVx());
        }
    }

    /** Vrai si le bord avant ne rencontre rien et reste posé sur du solide. */
    private boolean canStandAhead(Enemy enemy, Level level, double nextX) {
        double front = enemy.getVx() > 0 ? nextX + enemy.getWidth() - EPSILON : nextX;
        if (front < 0 || front >= level.getWidthPixels()) {
            return false;
        }
        int tile = level.getTileSize();
        int col = (int) Math.floor(front / tile);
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
}
