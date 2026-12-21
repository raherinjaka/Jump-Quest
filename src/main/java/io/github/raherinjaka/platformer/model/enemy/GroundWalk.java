package io.github.raherinjaka.platformer.model.enemy;

import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.model.level.TileType;

/**
 * Sondes de marche communes aux ennemis qui restent au sol (gobelin, sanglier). Ces méthodes ne
 * modifient rien : elles répondent seulement à « puis-je poser mon bord avant à cet endroit ? ».
 */
final class GroundWalk {

    private static final double EPSILON = 0.001;

    private GroundWalk() {
    }

    /**
     * Vrai si, une fois l'ennemi déplacé en {@code nextX}, son bord avant ne rencontre ni mur,
     * ni piques, ni eau, et reste posé sur du solide. L'eau et les trous ne sont pas solides : un
     * marcheur s'arrête donc devant eux et ne tombe jamais.
     *
     * @param movingRight sens de la marche (le bord avant est à droite si {@code true})
     */
    static boolean canStandAhead(Enemy enemy, Level level, double nextX, boolean movingRight) {
        int col = frontColumn(enemy, level, nextX, movingRight);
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
    static int frontColumn(Enemy enemy, Level level, double nextX, boolean movingRight) {
        double front = movingRight ? nextX + enemy.getWidth() - EPSILON : nextX;
        if (front < 0 || front >= level.getWidthPixels()) {
            return -1;
        }
        return (int) Math.floor(front / level.getTileSize());
    }
}
