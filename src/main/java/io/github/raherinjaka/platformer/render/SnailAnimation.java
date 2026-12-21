package io.github.raherinjaka.platformer.render;

import io.github.raherinjaka.platformer.model.enemy.Enemy;
import io.github.raherinjaka.platformer.model.enemy.SnailBehavior;
import java.util.Objects;

/**
 * Choix de l'image de l'escargot dans sa planche {@code /sprites/snail.png} (aucune dépendance
 * JavaFX, donc testable sans écran). Cases de 48x32 px ; l'escargot regarde vers la gauche.
 *
 * <pre>
 * ligne 0 : marche (8 images)
 * ligne 1 : coquille (8 images) : 0 à 3 il rentre, 4 à 7 il est rentré (boucle) ; 3 à 0 il ressort
 * ligne 2 : mort (8 images, éclat blanc sur les images 4 et 6)
 * </pre>
 */
final class SnailAnimation {

    /** Image à dessiner : colonne et ligne dans la planche. */
    record Frame(int col, int row) { }

    static final String SHEET_PATH = "/sprites/snail.png";
    static final int CELL_WIDTH = 48;
    static final int CELL_HEIGHT = 32;
    /** Le bas de l'escargot touche le bas de sa case : les pieds sont à la ligne 32. */
    static final int FOOT_LINE = 32;
    static final int COLUMNS = 8;
    static final int ROWS = 3;

    static final int WALK_ROW = 0;
    static final int SHELL_ROW = 1;
    static final int DEAD_ROW = 2;
    static final int WALK_FRAMES = 8;
    static final int DEAD_FRAMES = 8;
    /** Images de la fermeture (colonnes 0 à 3 de la ligne coquille). */
    static final int CLOSING_FRAMES = 4;
    /** Première image de la coquille fermée et nombre d'images de cette boucle. */
    static final int CLOSED_FIRST = 4;
    static final int CLOSED_FRAMES = 4;

    static final double WALK_FRAME_TIME = 0.2;
    static final double CLOSING_FRAME_TIME = 0.06;
    static final double CLOSED_FRAME_TIME = 0.15;
    static final double DEAD_FRAME_TIME = 0.08;

    private SnailAnimation() {
    }

    /** Image d'un escargot vivant selon son action : coquille qui se ferme ou se rouvre, ou marche. */
    static Frame frameOf(Enemy enemy) {
        Objects.requireNonNull(enemy, "enemy requis");
        return switch (enemy.getAction()) {
            case SHELL -> shellFrame(enemy.getActionTime());
            case UNSHELL -> {
                double progress = SnailBehavior.DEFAULT_UNSHELL_SECONDS <= 0.0 ? 1.0
                        : enemy.getActionTime() / SnailBehavior.DEFAULT_UNSHELL_SECONDS;
                int step = (int) (Math.max(0.0, Math.min(progress, 0.999)) * CLOSING_FRAMES);
                yield new Frame(CLOSING_FRAMES - 1 - step, SHELL_ROW);
            }
            default -> new Frame(cycle(enemy.getAge(), WALK_FRAME_TIME, WALK_FRAMES), WALK_ROW);
        };
    }

    /** Fermeture de la coquille (images 0 à 3), puis boucle de la coquille fermée (images 4 à 7). */
    private static Frame shellFrame(double elapsed) {
        double closing = CLOSING_FRAMES * CLOSING_FRAME_TIME;
        if (!(elapsed >= 0.0)) {
            return new Frame(0, SHELL_ROW);
        }
        if (elapsed < closing) {
            return new Frame((int) (elapsed / CLOSING_FRAME_TIME), SHELL_ROW);
        }
        return new Frame(CLOSED_FIRST + cycle(elapsed - closing, CLOSED_FRAME_TIME, CLOSED_FRAMES),
                SHELL_ROW);
    }

    /**
     * Image de la disparition {@code age} secondes après la mort : les 8 images de la ligne
     * « mort », puis plus rien.
     *
     * @return l'image, ou {@code null} quand l'animation est terminée
     */
    static Frame defeatFrameAt(double age) {
        if (!(age >= 0.0)) {
            return new Frame(0, DEAD_ROW);
        }
        int index = (int) (age / DEAD_FRAME_TIME);
        return index < DEAD_FRAMES ? new Frame(index, DEAD_ROW) : null;
    }

    /** Durée de l'animation de disparition, en secondes. */
    static double defeatDuration() {
        return DEAD_FRAMES * DEAD_FRAME_TIME;
    }

    private static int cycle(double elapsed, double frameTime, int frames) {
        if (!(elapsed >= 0.0)) {
            return 0;
        }
        return (int) (elapsed / frameTime) % frames;
    }
}
