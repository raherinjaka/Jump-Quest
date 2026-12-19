package io.github.raherinjaka.platformer.i18n;

import java.text.MessageFormat;
import java.util.List;
import java.util.MissingResourceException;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Textes du jeu dans la langue choisie (aucune dépendance JavaFX).
 *
 * <p>Les textes sont dans {@code /i18n/messages_fr.properties} et
 * {@code /i18n/messages_en.properties}. Une clé manquante ne fait jamais planter le jeu : elle
 * s'affiche sous la forme {@code !la.cle!}, bien visible à l'écran et dans la console.
 *
 * <p>Les écrans s'abonnent avec {@link #addListener} pour se réécrire quand la langue change.
 * Les changements de langue se font depuis le thread JavaFX.
 */
public final class Messages {

    private static final String BUNDLE_NAME = "i18n.messages";

    private static final List<Consumer<Language>> LISTENERS = new CopyOnWriteArrayList<>();
    private static volatile Language current = Language.DEFAULT;

    private Messages() {
    }

    public static Language language() {
        return current;
    }

    /** Change la langue et prévient les abonnés ; ne fait rien si la langue est déjà celle-là. */
    public static void setLanguage(Language language) {
        Objects.requireNonNull(language, "language requis");
        synchronized (Messages.class) {
            if (language == current) {
                return;
            }
            current = language;
        }
        for (Consumer<Language> listener : LISTENERS) {
            try {
                listener.accept(language);
            } catch (RuntimeException e) {
                // Un écran défaillant ne doit pas empêcher les autres de se mettre à jour.
                System.err.println("Changement de langue : abonné en erreur : " + e);
            }
        }
    }

    public static void addListener(Consumer<Language> listener) {
        LISTENERS.add(Objects.requireNonNull(listener, "listener requis"));
    }

    public static void removeListener(Consumer<Language> listener) {
        LISTENERS.remove(listener);
    }

    /** Texte de la clé dans la langue courante, ou {@code !clé!} si elle n'existe pas. */
    public static String get(String key) {
        Objects.requireNonNull(key, "key requise");
        try {
            return bundle(current).getString(key);
        } catch (MissingResourceException e) {
            System.err.println("Texte manquant (" + current.code() + ") : " + key);
            return "!" + key + "!";
        }
    }

    /**
     * Texte avec paramètres {@code {0}}, {@code {1}}... Dans ces textes, une apostrophe s'écrit
     * deux fois ({@code l''ennemi}), règle de {@link MessageFormat}.
     */
    public static String format(String key, Object... args) {
        String pattern = get(key);
        if (pattern.equals("!" + key + "!")) {
            return pattern;
        }
        try {
            return new MessageFormat(pattern, current.locale()).format(args);
        } catch (IllegalArgumentException e) {
            System.err.println("Texte invalide (" + current.code() + ") : " + key + " : " + e);
            return pattern;
        }
    }

    /** Toutes les clés d'une langue (utile pour vérifier que FR et EN sont complètes). */
    public static Set<String> keys(Language language) {
        Objects.requireNonNull(language, "language requise");
        return bundle(language).keySet();
    }

    private static ResourceBundle bundle(Language language) {
        // Le cache est celui de ResourceBundle : le fichier n'est lu qu'une fois par langue.
        return ResourceBundle.getBundle(BUNDLE_NAME, language.locale(),
                Messages.class.getClassLoader());
    }
}
