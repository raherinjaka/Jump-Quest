package io.github.raherinjaka.platformer.model;

import io.github.raherinjaka.platformer.physics.AABB;

/** Pièce d'or posée dans le niveau (aucune dépendance JavaFX). */
public final class Coin {

    /** Nombre de pièces gagnées au ramassage. */
    public static final int VALUE = 1;
    /** Côté de la zone de ramassage, un peu plus large que le dessin (10 x 12). */
    private static final int PICKUP_SIZE = 14;

    private final double x;
    private final double y;
    private final int size;
    private boolean collected;

    /** @param x coin haut gauche de la case occupée, {@code tileSize} son côté */
    Coin(double x, double y, int tileSize) {
        this.x = x;
        this.y = y;
        this.size = tileSize;
    }

    /** Ramasse la pièce si la boîte la touche. Retourne vrai une seule fois. */
    boolean tryCollect(AABB collector) {
        if (collected) {
            return false;
        }
        double margin = (size - PICKUP_SIZE) / 2.0;
        AABB pickup = new AABB(x + margin, y + margin, PICKUP_SIZE, PICKUP_SIZE);
        collected = pickup.intersects(collector);
        return collected;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public boolean isCollected() {
        return collected;
    }
}
