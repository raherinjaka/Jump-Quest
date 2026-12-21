package io.github.raherinjaka.platformer.engine;

import java.util.Locale;
import java.util.Set;

/**
 * Option de TEST (temporaire) : vies infinies, pour parcourir un niveau sans game over.
 *
 * <p>Sans réglage, le jeu est normal. Le réglage se donne par la propriété Java
 * {@code -Djumpquest.infiniteLives=1} ou par la variable d'environnement
 * {@code JUMPQUEST_INFINITE_LIVES=1}. Valeurs acceptées : 1, true, yes, oui, on. Aucun code n'est
 * à modifier ni à remettre : il suffit de ne plus donner le réglage. Comme pour
 * {@link StartLevelOption}, les scores ne sont pas enregistrés dans ce mode.
 *
 * <p>À retirer ou à documenter au LOT 7 (finitions).
 */
public final class InfiniteLivesOption {

    public static final String PROPERTY = "jumpquest.infiniteLives";
    public static final String ENVIRONMENT = "JUMPQUEST_INFINITE_LIVES";

    private static final Set<String> TRUE_VALUES = Set.of("1", "true", "yes", "oui", "on");

    private InfiniteLivesOption() {
    }

    /** Lit le réglage (la propriété d'abord, puis la variable d'environnement). */
    public static boolean fromEnvironment() {
        String raw = System.getProperty(PROPERTY);
        if (raw == null || raw.isBlank()) {
            try {
                raw = System.getenv(ENVIRONMENT);
            } catch (SecurityException e) {
                raw = null;
            }
        }
        return parse(raw);
    }

    /**
     * @param raw texte du réglage, ou {@code null}
     * @return {@code true} seulement pour une valeur affirmative reconnue ; toute autre valeur
     *         (absente, vide, inconnue) laisse le jeu normal
     */
    public static boolean parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return false;
        }
        boolean enabled = TRUE_VALUES.contains(raw.strip().toLowerCase(Locale.ROOT));
        if (!enabled && !Set.of("0", "false", "no", "non", "off").contains(raw.strip().toLowerCase(Locale.ROOT))) {
            System.err.println("Vies infinies ignorées (attendu : 1 ou 0) : " + raw);
        }
        return enabled;
    }
}
