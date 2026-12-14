package io.github.raherinjaka.platformer.ui;

import io.github.raherinjaka.platformer.model.PlayerName;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

/** Écran d'accueil : saisie du nom, puis trois boutons-icônes (Jouer, Options, Quitter). */
public final class HomeController {

    @FXML
    private TextField nameField;
    @FXML
    private Label errorLabel;

    private Consumer<PlayerName> playAction = name -> { };
    private Runnable optionsAction = () -> { };
    private Runnable quitAction = () -> { };

    @FXML
    private void initialize() {
        nameField.textProperty().addListener((obs, oldText, newText) -> errorLabel.setText(""));
    }

    public void setActions(Consumer<PlayerName> playAction, Runnable optionsAction,
            Runnable quitAction) {
        this.playAction = Objects.requireNonNull(playAction, "playAction requis");
        this.optionsAction = Objects.requireNonNull(optionsAction, "optionsAction requis");
        this.quitAction = Objects.requireNonNull(quitAction, "quitAction requis");
    }

    /** Prépare l'écran avant de l'afficher : nom précédent, erreur effacée, focus sur le champ. */
    public void prepare(String lastName) {
        nameField.setText(lastName == null ? "" : lastName);
        errorLabel.setText("");
        focusName();
    }

    /** Remet le curseur dans le champ du nom sans toucher à ce qui a été tapé. */
    public void focusName() {
        nameField.requestFocus();
        nameField.end();
    }

    @FXML
    private void handlePlay() {
        Optional<String> error = PlayerName.validate(nameField.getText());
        if (error.isPresent()) {
            errorLabel.setText(error.get());
            nameField.requestFocus();
            return;
        }
        playAction.accept(PlayerName.of(nameField.getText()));
    }

    @FXML
    private void handleOptions() {
        optionsAction.run();
    }

    @FXML
    private void handleQuit() {
        quitAction.run();
    }
}
