package io.github.raherinjaka.platformer.physics;

import io.github.raherinjaka.platformer.model.Player;
import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.model.level.TileType;
import java.util.Objects;
import java.util.ArrayList;
import java.util.List;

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

    /** Collision d'un décor plus grand que sa case, en pixels monde. */
    private record Box(double left, double top, double right, double bottom) {
        boolean overlapsX(double fromX, double toX) {
            return fromX < right - EPSILON && toX > left + EPSILON;
        }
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

        player.setX(clampAgainstBoxes(player, level, currentX, nextX));
    }

    /** Arrête le joueur au bord des boîtes qui débordent sur les cases voisines. */
    private double clampAgainstBoxes(Player player, Level level, double currentX, double nextX) {
        double top = player.getY();
        double bottom = top + player.getHeight();
        double width = player.getWidth();
        double result = nextX;
        for (Box box : boxesNear(level, Math.min(currentX, nextX), top,
                Math.max(currentX, nextX) + width, bottom)) {
            if (bottom <= box.top() + EPSILON || top >= box.bottom() - EPSILON) {
                continue;
            }
            if (result > currentX && currentX + width <= box.left() + EPSILON
                    && result + width > box.left()) {
                result = box.left() - width;
                player.setVx(0.0);
            } else if (result < currentX && currentX >= box.right() - EPSILON
                    && result < box.right()) {
                result = box.right();
                player.setVx(0.0);
            }
        }
        return result;
    }

    private boolean resolveVertical(Player player, Level level, double dt) {
        int tileSize = level.getTileSize();
        double currentY = player.getY();
        double prevBottom = currentY + player.getHeight();
        double nextY = currentY + player.getVy() * dt;
        double fromX = player.getX();
        double toX = fromX + player.getWidth();

        int leftCol = toTileIndex(fromX, tileSize);
        int rightCol = toTileIndex(toX - EPSILON, tileSize);

        if (player.getVy() >= 0.0) {
            double landing = Double.POSITIVE_INFINITY;
            int startRow = toTileIndex(prevBottom - EPSILON, tileSize);
            int endRow = toTileIndex(nextY + player.getHeight() - EPSILON, tileSize);
            for (int row = startRow; row <= endRow; row++) {
                double tileTop = row * (double) tileSize;
                if (hasSupportingTileInRow(level, row, leftCol, rightCol, prevBottom, tileTop)) {
                    landing = tileTop;
                    break;
                }
            }
            for (Box box : boxesNear(level, fromX, currentY, toX, nextY + player.getHeight())) {
                if (box.overlapsX(fromX, toX) && prevBottom <= box.top() + EPSILON
                        && nextY + player.getHeight() >= box.top()) {
                    landing = Math.min(landing, box.top());
                }
            }
            if (landing < Double.POSITIVE_INFINITY) {
                player.setY(landing - player.getHeight());
                player.setVy(0.0);
                return true;
            }
            player.setY(nextY);
            return false;
        }

        double ceiling = Double.NEGATIVE_INFINITY;
        int startRow = toTileIndex(currentY, tileSize);
        int endRow = toTileIndex(nextY, tileSize);
        for (int row = startRow; row >= endRow; row--) {
            if (hasSolidInRow(level, row, leftCol, rightCol)) {
                ceiling = (row + 1) * (double) tileSize;
                break;
            }
        }
        for (Box box : boxesNear(level, fromX, nextY, toX, prevBottom)) {
            if (box.overlapsX(fromX, toX) && currentY >= box.bottom() - EPSILON
                    && nextY < box.bottom()) {
                ceiling = Math.max(ceiling, box.bottom());
            }
        }
        if (ceiling > Double.NEGATIVE_INFINITY) {
            player.setY(ceiling);
            player.setVy(0.0);
            return false;
        }
        player.setY(nextY);
        return false;
    }

    /** Boîtes des décors proches du rectangle donné (une case de marge suffit à leur taille). */
    private List<Box> boxesNear(Level level, double left, double top, double right, double bottom) {
        int size = level.getTileSize();
        List<Box> boxes = new ArrayList<>();
        for (int row = toTileIndex(top, size) - 1; row <= toTileIndex(bottom, size) + 1; row++) {
            for (int col = toTileIndex(left, size) - 1; col <= toTileIndex(right, size) + 1; col++) {
                TileType tile = level.getTile(col, row);
                if (tile.hasCustomBox()) {
                    double x = col * size + (size - tile.getBoxWidth()) / 2.0;
                    double floor = (row + 1) * (double) size;
                    boxes.add(new Box(x, floor - tile.getBoxHeight(), x + tile.getBoxWidth(), floor));
                }
            }
        }
        return boxes;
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
                double hazardTop = (row + 1) * (double) tileSize - PhysicsConfig.hazardHeight(tile);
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
