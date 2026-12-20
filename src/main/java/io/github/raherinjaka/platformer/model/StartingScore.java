package io.github.raherinjaka.platformer.model;

/**
 * Gains déjà acquis dans les niveaux précédents d'une campagne (aucune dépendance JavaFX).
 *
 * @param coins          pièces ramassées avant ce niveau
 * @param diamonds       diamants gagnés avant ce niveau
 * @param coinsAvailable pièces qui existaient dans les niveaux précédents (pour le compteur du HUD)
 */
public record StartingScore(int coins, int diamonds, int coinsAvailable) {

    /** Début de partie : rien n'est encore acquis. */
    public static final StartingScore NONE = new StartingScore(0, 0, 0);

    public StartingScore {
        if (coins < 0 || diamonds < 0 || coinsAvailable < 0) {
            throw new IllegalArgumentException("Valeurs négatives interdites : coins=" + coins
                    + ", diamonds=" + diamonds + ", coinsAvailable=" + coinsAvailable);
        }
        if (coins > coinsAvailable) {
            throw new IllegalArgumentException("Plus de pièces ramassées (" + coins
                    + ") que de pièces existantes (" + coinsAvailable + ")");
        }
    }
}
