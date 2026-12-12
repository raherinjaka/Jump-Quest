package io.github.raherinjaka.platformer.engine;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

/**
 * Gestion centralisée des entrées clavier sur une scène JavaFX.
 *
 * <p>Distingue l'état maintenu ({@link #isDown}) du front montant ({@link #isJustPressed})
 * afin d'éviter qu'une touche maintenue ne déclenche plusieurs actions via l'auto-répétition OS.
 */
public final class InputHandler {

    private final Set<KeyCode> pressedKeys = EnumSet.noneOf(KeyCode.class);
    private final Set<KeyCode> justPressedKeys = EnumSet.noneOf(KeyCode.class);

    public InputHandler(Scene scene) {
        Objects.requireNonNull(scene, "scene ne doit pas être null");
        scene.addEventHandler(KeyEvent.KEY_PRESSED, this::onKeyPressed);
        scene.addEventHandler(KeyEvent.KEY_RELEASED, this::onKeyReleased);
    }

    private void onKeyPressed(KeyEvent event) {
        KeyCode code = event.getCode();
        if (pressedKeys.add(code)) {
            justPressedKeys.add(code);
        }
    }

    private void onKeyReleased(KeyEvent event) {
        pressedKeys.remove(event.getCode());
    }

    /** Indique si la touche est actuellement enfoncée. */
    public boolean isDown(KeyCode code) {
        return code != null && pressedKeys.contains(code);
    }

    /** Indique si la touche vient d'être pressée depuis le dernier tick logique. */
    public boolean isJustPressed(KeyCode code) {
        return code != null && justPressedKeys.contains(code);
    }

    /** À appeler à la fin de chaque tick logique pour consommer les fronts montants. */
    public void endTick() {
        justPressedKeys.clear();
    }

    /** Réinitialise toutes les touches (utile lors d'une perte de focus ou d'une pause). */
    public void clear() {
        pressedKeys.clear();
        justPressedKeys.clear();
    }
}
