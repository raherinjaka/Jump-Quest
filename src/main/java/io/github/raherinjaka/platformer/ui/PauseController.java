package io.github.raherinjaka.platformer.ui;

import java.util.Objects;
import javafx.fxml.FXML;
import javafx.scene.control.Button;

/** Écran de pause : Reprendre, Recommencer ou Menu principal. */
public final class PauseController {

    @FXML
    private Button resumeButton;

    private Runnable resumeAction = () -> { };
    private Runnable restartAction = () -> { };
    private Runnable menuAction = () -> { };

    public void setActions(Runnable resumeAction, Runnable restartAction, Runnable menuAction) {
        this.resumeAction = Objects.requireNonNull(resumeAction, "resumeAction requis");
        this.restartAction = Objects.requireNonNull(restartAction, "restartAction requis");
        this.menuAction = Objects.requireNonNull(menuAction, "menuAction requis");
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

    @FXML
    private void handleMenu() {
        menuAction.run();
    }
}
