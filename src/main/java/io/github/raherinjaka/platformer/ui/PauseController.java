package io.github.raherinjaka.platformer.ui;

import java.util.Objects;
import javafx.fxml.FXML;
import javafx.scene.control.Button;

/** Écran de pause : Reprendre ou Recommencer. */
public final class PauseController {

    @FXML
    private Button resumeButton;

    private Runnable resumeAction = () -> { };
    private Runnable restartAction = () -> { };

    public void setActions(Runnable resumeAction, Runnable restartAction) {
        this.resumeAction = Objects.requireNonNull(resumeAction, "resumeAction requis");
        this.restartAction = Objects.requireNonNull(restartAction, "restartAction requis");
    }

    /** Place le focus sur « Reprendre » pour pouvoir naviguer au clavier (Tab, Entrée). */
    public void focusDefault() {
        resumeButton.requestFocus();
    }

    @FXML
    private void handleResume() {
        resumeAction.run();
    }

    @FXML
    private void handleRestart() {
        restartAction.run();
    }
}
