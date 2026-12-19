package io.github.raherinjaka.platformer.ui;

import io.github.raherinjaka.platformer.i18n.Messages;
import java.util.Objects;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;

/** Écran de pause : Reprendre, Recommencer ou Menu principal. */
public final class PauseController {

    @FXML
    private Label titleLabel;
    @FXML
    private Button resumeButton;
    @FXML
    private Tooltip resumeTip;
    @FXML
    private Tooltip restartTip;
    @FXML
    private Tooltip menuTip;

    private Runnable resumeAction = () -> { };
    private Runnable restartAction = () -> { };
    private Runnable menuAction = () -> { };

    @FXML
    private void initialize() {
        applyLanguage();
        Messages.addListener(language -> applyLanguage());
    }

    /** Réécrit tous les textes de l'écran dans la langue courante. */
    private void applyLanguage() {
        titleLabel.setText(Messages.get("pause.title"));
        resumeTip.setText(Messages.get("pause.tip.resume"));
        restartTip.setText(Messages.get("pause.tip.restart"));
        menuTip.setText(Messages.get("pause.tip.menu"));
    }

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
