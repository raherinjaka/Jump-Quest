package io.github.raherinjaka.platformer.engine;

/**
 * Option de TEST : démarrer la partie directement à un niveau donné, sans finir les précédents.
 *
 * <p>Sans réglage, le jeu démarre normalement au niveau 1. Le réglage se donne soit par la
 * propriété Java {@code -Djumpquest.startLevel=2}, soit par la variable d'environnement
 * {@code JUMPQUEST_START_LEVEL=2}. Aucun code n'est à modifier ni à remettre : il suffit de ne
 * plus donner le réglage. Les numéros sont ceux du jeu (à partir de 1).
 */
public final class StartLevelOption {

    public static final String PROPERTY = "jumpquest.startLevel";
    public static final String ENVIRONMENT = "JUMPQUEST_START_LEVEL";

    private StartLevelOption() {
    }

    /**
     * Lit le réglage (la propriété d'abord, puis la variable d'environnement).
     *
     * @return l'index du niveau de départ, à partir de 0 ; 0 si rien n'est réglé
     */
    public static int fromEnvironment(int levelCount) {
        String raw = System.getProperty(PROPERTY);
        if (raw == null || raw.isBlank()) {
            try {
                raw = System.getenv(ENVIRONMENT);
            } catch (SecurityException e) {
                raw = null;
            }
        }
        return parse(raw, levelCount);
    }

    /**
     * @param raw        texte du réglage (numéro de niveau à partir de 1), ou {@code null}
     * @param levelCount nombre de niveaux de la campagne
     * @return l'index du niveau de départ ; 0 si le réglage est absent ou invalide (signalé sur
     *         la sortie d'erreur)
     */
    public static int parse(String raw, int levelCount) {
        if (levelCount < 1) {
            throw new IllegalArgumentException("levelCount invalide : " + levelCount);
        }
        if (raw == null || raw.isBlank()) {
            return 0;
        }
        try {
            int number = Integer.parseInt(raw.trim());
            if (number >= 1 && number <= levelCount) {
                return number - 1;
            }
        } catch (NumberFormatException e) {
            // traité comme un réglage invalide, ci-dessous
        }
        System.err.println("Niveau de départ ignoré (attendu : 1 à " + levelCount + ") : " + raw);
        return 0;
    }
}
