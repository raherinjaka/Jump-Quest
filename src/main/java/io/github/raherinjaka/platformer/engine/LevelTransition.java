package io.github.raherinjaka.platformer.engine;

/**
 * Chronologie de la transition entre deux niveaux : fondu au noir, grand titre « NIVEAU n »,
 * puis retour de l'image. Aucune dépendance JavaFX : l'affichage lit simplement
 * {@link #blackAlpha()} et {@link #textAlpha()}.
 */
public final class LevelTransition {

    public enum Phase {
        /** L'écran du niveau terminé s'assombrit. */
        FADE_OUT,
        /** Écran noir, titre affiché ; c'est là que le niveau suivant est mis en place. */
        TITLE,
        /** Le nouveau niveau réapparaît. */
        FADE_IN,
        DONE
    }

    public static final double FADE_OUT_SECONDS = 0.8;
    public static final double TITLE_SECONDS = 1.8;
    public static final double FADE_IN_SECONDS = 0.6;
    /** Durée de l'apparition et de la disparition du titre, au début et à la fin de sa phase. */
    public static final double TITLE_FADE_SECONDS = 0.3;

    private static final double TOTAL_SECONDS = FADE_OUT_SECONDS + TITLE_SECONDS + FADE_IN_SECONDS;

    private final int levelNumber;
    private double elapsed;

    /** @param levelNumber numéro du niveau annoncé (à partir de 1) */
    public LevelTransition(int levelNumber) {
        if (levelNumber < 1) {
            throw new IllegalArgumentException("Numéro de niveau invalide : " + levelNumber);
        }
        this.levelNumber = levelNumber;
    }

    /** Avance la chronologie d'un pas ; sans effet une fois terminée. */
    public void update(double dt) {
        if (!Double.isFinite(dt) || dt < 0.0) {
            throw new IllegalArgumentException("dt invalide : " + dt);
        }
        elapsed = Math.min(TOTAL_SECONDS, elapsed + dt);
    }

    public Phase phase() {
        if (elapsed < FADE_OUT_SECONDS) {
            return Phase.FADE_OUT;
        }
        if (elapsed < FADE_OUT_SECONDS + TITLE_SECONDS) {
            return Phase.TITLE;
        }
        if (elapsed < TOTAL_SECONDS) {
            return Phase.FADE_IN;
        }
        return Phase.DONE;
    }

    public boolean isDone() {
        return phase() == Phase.DONE;
    }

    /** Opacité du voile noir, de 0 (rien) à 1 (écran noir). */
    public double blackAlpha() {
        return switch (phase()) {
            case FADE_OUT -> elapsed / FADE_OUT_SECONDS;
            case TITLE -> 1.0;
            case FADE_IN -> 1.0 - (elapsed - FADE_OUT_SECONDS - TITLE_SECONDS) / FADE_IN_SECONDS;
            case DONE -> 0.0;
        };
    }

    /** Opacité du titre : visible seulement pendant la phase {@link Phase#TITLE}. */
    public double textAlpha() {
        if (phase() != Phase.TITLE) {
            return 0.0;
        }
        double inTitle = elapsed - FADE_OUT_SECONDS;
        double appearing = inTitle / TITLE_FADE_SECONDS;
        double disappearing = (TITLE_SECONDS - inTitle) / TITLE_FADE_SECONDS;
        return Math.max(0.0, Math.min(1.0, Math.min(appearing, disappearing)));
    }

    /** Numéro du niveau annoncé par le titre. */
    public int levelNumber() {
        return levelNumber;
    }
}
