package io.github.raherinjaka.platformer.render;

import io.github.raherinjaka.platformer.model.enemy.Enemy;
import java.util.Objects;

/**
 * Choix de l'image du sanglier dans sa planche {@code /sprites/boar.png} (aucune dépendance
 * JavaFX, donc testable sans écran). Cases de 48x32 px ; le sanglier regarde vers la gauche.
 *
 * <pre>
 * ligne 0 : marche (6 images)   ligne 2 : repos / alerte (4 images)
 * ligne 1 : course (6 images)   ligne 3 : coup reçu et disparition (4 images, éclat blanc 1 sur 2)
 * </pre>
 */
final class BoarAnimation {

    /** Image à dessiner : colonne et ligne dans la planche. */
    record Frame(int col, int row) { }

    static final String SHEET_PATH = "/sprites/boar.png";
    static final int CELL_WIDTH = 48;
    static final int CELL_HEIGHT = 32;
    /** Le bas du sanglier touche le bas de sa case : les pieds sont à la ligne 32. */
    static final int FOOT_LINE = 32;

    static final int WALK_ROW = 0;
    static final int RUN_ROW = 1;
    static final int IDLE_ROW = 2;
    static final int HIT_ROW = 3;
    static final int WALK_FRAMES = 6;
    static final int RUN_FRAMES = 6;
    static final int IDLE_FRAMES = 4;
    static final int HIT_FRAMES = 4;

    static final double WALK_FRAME_TIME = 0.14;
    static final double RUN_FRAME_TIME = 0.06;
    static final double IDLE_FRAME_TIME = 0.2;
    static final double HIT_FRAME_TIME = 0.09;

    private BoarAnimation() {
    }

    /** Image d'un sanglier vivant : coup reçu, sinon selon son action. */
    static Frame frameOf(Enemy enemy) {
        Objects.requireNonNull(enemy, "enemy requis");
        if (enemy.isRecovering()) {
            return new Frame(cycle(enemy.getAge(), HIT_FRAME_TIME, HIT_FRAMES), HIT_ROW);
        }
        return switch (enemy.getAction()) {
            case CHARGE -> new Frame(cycle(enemy.getActionTime(), RUN_FRAME_TIME, RUN_FRAMES), RUN_ROW);
            case ALERT, REST -> new Frame(
                    cycle(enemy.getActionTime(), IDLE_FRAME_TIME, IDLE_FRAMES), IDLE_ROW);
            default -> new Frame(cycle(enemy.getAge(), WALK_FRAME_TIME, WALK_FRAMES), WALK_ROW);
        };
    }

    /**
     * Image de la disparition {@code age} secondes après la mort : les 4 images de la ligne « coup
     * reçu » (sanglier, éclat blanc, sanglier, éclat blanc), puis plus rien.
     *
     * @return l'image, ou {@code null} quand l'animation est terminée
     */
    static Frame defeatFrameAt(double age) {
        if (!(age >= 0.0)) {
            return new Frame(0, HIT_ROW);
        }
        int index = (int) (age / HIT_FRAME_TIME);
        return index < HIT_FRAMES ? new Frame(index, HIT_ROW) : null;
    }

    /** Durée de l'animation de disparition, en secondes. */
    static double defeatDuration() {
        return HIT_FRAMES * HIT_FRAME_TIME;
    }

    private static int cycle(double elapsed, double frameTime, int frames) {
        if (!(elapsed >= 0.0)) {
            return 0;
        }
        return (int) (elapsed / frameTime) % frames;
    }
}
