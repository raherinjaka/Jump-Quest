package io.github.raherinjaka.platformer.model;

/**
 * Seul endroit où les gains sont comptés (aucune dépendance JavaFX).
 *
 * <p>Deux compteurs indépendants : les pièces d'or ramassées et les diamants des ennemis vaincus
 * (ennemi A : 1, ennemi B : 2, valeur portée par le type d'ennemi).
 */
public final class ScorePolicy {

    private int coins;
    private int diamonds;

    void coinCollected() {
        coins += Coin.VALUE;
    }

    void enemyDefeated(int diamondReward) {
        if (diamondReward <= 0) {
            throw new IllegalArgumentException("Récompense invalide : " + diamondReward);
        }
        diamonds += diamondReward;
    }

    void reset() {
        coins = 0;
        diamonds = 0;
    }

    public int getCoins() {
        return coins;
    }

    public int getDiamonds() {
        return diamonds;
    }
}
