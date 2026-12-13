package io.github.raherinjaka.platformer.physics;

import io.github.raherinjaka.platformer.model.Player;
import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.model.level.TileType;
import java.util.Objects;

/**
 * Moteur physique AABB à résolution séparée axe X puis axe Y contre la grille de tuiles.
 * Aucune dépendance JavaFX.
 */
public final class PhysicsEngine {

    private static final double EPSILON = 0.001;
    private static final double PLATFORM_TOLERANCE = 2.0;
    /** Sol exigé de chaque côté d'un point de réapparition (pixels). */
    private static final double SAFE_MARGIN = 8.0;

    /** Résultat d'un pas de simulation pour le joueur. */
    public enum StepOutcome {
        NONE,
        /** Contact avec une tuile dangereuse. */
        HAZARD,
        /** Chute sous le niveau. */
        FELL_OUT,
        REACHED_FINISH
    }

    public StepOutcome step(Player player, Level level, double dt) {
        Objects.requireNonNull(player, "player requis");
        Objects.requireNonNull(level, "level requis");
        if (!Double.isFinite(dt) || dt <= 0.0) {
            throw new IllegalArgumentException("dt invalide : " + dt);
        }

        double newVy = Math.min(PhysicsConfig.MAX_FALL_SPEED, player.getVy() + PhysicsConfig.GRAVITY * dt);
        player.setVy(newVy);

        resolveHorizontal(player, level, dt);
        boolean grounded = resolveVertical(player, level, dt);
        player.setOnGround(grounded);

        if (player.getY() > level.getHeightPixels() + level.getTileSize() * 2.0) {
            return StepOutcome.FELL_OUT;
        }

        StepOutcome tileOutcome = inspectOverlappingTiles(player, level);
        if (tileOutcome != StepOutcome.NONE) {
            return tileOutcome;
        }

        if (grounded) {
            updateSafePositionIfSupported(player, level);
        }
        return StepOutcome.NONE;
    }

    private void resolveHorizontal(Player player, Level level, double dt) {
        int tileSize = level.getTileSize();
        double currentX = player.getX();
        double nextX = currentX + player.getVx() * dt;

        double maxX = level.getWidthPixels() - player.getWidth();
        if (nextX < 0.0) {
            nextX = 0.0;
            player.setVx(0.0);
        } else if (nextX > maxX) {
            nextX = maxX;
            player.setVx(0.0);
        }

        int topRow = toTileIndex(player.getY(), tileSize);
        int bottomRow = toTileIndex(player.getY() + player.getHeight() - EPSILON, tileSize);

        if (nextX > currentX) {
            int rightCol = toTileIndex(nextX + player.getWidth() - EPSILON, tileSize);
            if (hasSolidInColumn(level, rightCol, topRow, bottomRow)) {
                nextX = rightCol * (double) tileSize - player.getWidth();
                player.setVx(0.0);
            }
        } else if (nextX < currentX) {
            int leftCol = toTileIndex(nextX, tileSize);
            if (hasSolidInColumn(level, leftCol, topRow, bottomRow)) {
                nextX = (leftCol + 1) * (double) tileSize;
                player.setVx(0.0);
            }
        }

        player.setX(nextX);
    }

    private boolean resolveVertical(Player player, Level level, double dt) {
        int tileSize = level.getTileSize();
        double currentY = player.getY();
        double prevBottom = currentY + player.getHeight();
        double nextY = currentY + player.getVy() * dt;

        int leftCol = toTileIndex(player.getX(), tileSize);
        int rightCol = toTileIndex(player.getX() + player.getWidth() - EPSILON, tileSize);

        if (player.getVy() >= 0.0) {
            int startRow = toTileIndex(prevBottom - EPSILON, tileSize);
            int endRow = toTileIndex(nextY + player.getHeight() - EPSILON, tileSize);
            for (int row = startRow; row <= endRow; row++) {
                double tileTop = row * (double) tileSize;
                if (hasSupportingTileInRow(level, row, leftCol, rightCol, prevBottom, tileTop)) {
                    player.setY(tileTop - player.getHeight());
                    player.setVy(0.0);
                    return true;
                }
            }
            player.setY(nextY);
            return false;
        }

        int startRow = toTileIndex(currentY, tileSize);
        int endRow = toTileIndex(nextY, tileSize);
        for (int row = startRow; row >= endRow; row--) {
            if (hasSolidInRow(level, row, leftCol, rightCol)) {
                player.setY((row + 1) * (double) tileSize);
                player.setVy(0.0);
                return false;
            }
        }
        player.setY(nextY);
        return false;
    }

    private boolean hasSolidInColumn(Level level, int col, int topRow, int bottomRow) {
        for (int row = topRow; row <= bottomRow; row++) {
            if (level.getTile(col, row).isSolid()) {
                return true;
            }
        }
        return false;
    }

    private boolean hasSolidInRow(Level level, int row, int leftCol, int rightCol) {
        for (int col = leftCol; col <= rightCol; col++) {
            if (level.getTile(col, row).isSolid()) {
                return true;
            }
        }
        return false;
    }

    private boolean hasSupportingTileInRow(Level level, int row, int leftCol, int rightCol,
            double prevBottom, double tileTop) {
        boolean canLandOnOneWay = prevBottom <= tileTop + PLATFORM_TOLERANCE;
        for (int col = leftCol; col <= rightCol; col++) {
            TileType tile = level.getTile(col, row);
            if (tile.isSolid() || (canLandOnOneWay && tile.isOneWayPlatform())) {
                return true;
            }
        }
        return false;
    }

    private StepOutcome inspectOverlappingTiles(Player player, Level level) {
        int tileSize = level.getTileSize();
        int leftCol = toTileIndex(player.getX() + 1.0, tileSize);
        int rightCol = toTileIndex(player.getX() + player.getWidth() - 1.0 - EPSILON, tileSize);
        int topRow = toTileIndex(player.getY() + 1.0, tileSize);
        int bottomRow = toTileIndex(player.getY() + player.getHeight() - 1.0 - EPSILON, tileSize);

        for (int row = topRow; row <= bottomRow; row++) {
            for (int col = leftCol; col <= rightCol; col++) {
                TileType tile = level.getTile(col, row);
                double hazardTop = (row + 1) * (double) tileSize - PhysicsConfig.HAZARD_HEIGHT;
                if (tile.isHazard() && player.getY() + player.getHeight() - 1.0 > hazardTop) {
                    return StepOutcome.HAZARD;
                }
                if (tile.isFinishLine()) {
                    return StepOutcome.REACHED_FINISH;
                }
            }
        }
        return StepOutcome.NONE;
    }

    /**
     * Mémorise la position seulement si le sol se prolonge de chaque côté : on ne réapparaît
     * ainsi jamais au ras d'un trou ou collé à des pics.
     */
    private void updateSafePositionIfSupported(Player player, Level level) {
        int tileSize = level.getTileSize();
        int leftCol = toTileIndex(player.getX() - SAFE_MARGIN, tileSize);
        int rightCol = toTileIndex(player.getX() + player.getWidth() + SAFE_MARGIN - EPSILON, tileSize);
        int footRow = toTileIndex(player.getY() + player.getHeight() + 1.0, tileSize);
        int bodyRow = toTileIndex(player.getY() + player.getHeight() - EPSILON, tileSize);

        for (int col = leftCol; col <= rightCol; col++) {
            if (!level.getTile(col, footRow).isSolid() || level.getTile(col, bodyRow).isHazard()) {
                return;
            }
        }
        player.markSafePosition(player.getX(), player.getY());
    }

    private static int toTileIndex(double pixelCoord, int tileSize) {
        return (int) Math.floor(pixelCoord / tileSize);
    }
}
