package io.github.raherinjaka.platformer.model;

/**
 * Seul endroit où les gains sont comptés (aucune dépendance JavaFX).
 *
 * <p>Deux compteurs indépendants : les pièces d'or ramassées et les diamants des ennemis vaincus
 * (ennemi A : 1, ennemi B : 2, valeur portée par le type d'ennemi).
 *
 * <p>Le score affiché et enregistré (meilleur score) est leur somme : voir {@link #total}.
 * Changer la formule se fait uniquement ici ; les scores déjà enregistrés gardent l'ancienne.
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

    /** Repart d'un score déjà acquis (niveau suivant d'une campagne). */
    void resetTo(int startCoins, int startDiamonds) {
        if (startCoins < 0 || startDiamonds < 0) {
            throw new IllegalArgumentException("Valeurs négatives interdites : coins="
                    + startCoins + ", diamonds=" + startDiamonds);
        }
        coins = startCoins;
        diamonds = startDiamonds;
    }

    /** Score d'une partie : pièces et diamants additionnés. */
    public static int total(int coins, int diamonds) {
        if (coins < 0 || diamonds < 0) {
            throw new IllegalArgumentException(
                    "Valeurs négatives interdites : coins=" + coins + ", diamonds=" + diamonds);
        }
        return Math.addExact(coins, diamonds);
    }

    public int getTotal() {
        return total(coins, diamonds);
    }

    public int getCoins() {
        return coins;
    }

    public int getDiamonds() {
        return diamonds;
    }
}
