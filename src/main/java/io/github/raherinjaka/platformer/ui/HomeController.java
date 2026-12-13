package io.github.raherinjaka.platformer.ui;

import io.github.raherinjaka.platformer.GameConfig;
import io.github.raherinjaka.platformer.model.PlayerName;
import java.net.URL;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

/** Écran d'accueil : saisie du nom, Jouer, Classement (étape 7) et Quitter. */
public final class HomeController {

    /** Image de fond facultative : si le fichier n'existe pas, le dégradé du CSS s'affiche. */
    private static final String BACKGROUND_RESOURCE = "/ui/home_background.png";
    /** Au-delà de cette largeur, l'image n'est pas du pixel art : on la lisse. */
    private static final double PIXEL_ART_MAX_WIDTH = 600;

    @FXML
    private ImageView backgroundView;
    @FXML
    private TextField nameField;
    @FXML
    private Label errorLabel;

    private Consumer<PlayerName> playAction = name -> { };
    private Runnable quitAction = () -> { };

    @FXML
    private void initialize() {
        backgroundView.setFitWidth(GameConfig.WINDOW_WIDTH);
        backgroundView.setFitHeight(GameConfig.WINDOW_HEIGHT);
        backgroundView.setPreserveRatio(false);
        URL url = HomeController.class.getResource(BACKGROUND_RESOURCE);
        if (url != null) {
            Image image = new Image(url.toExternalForm());
            if (image.isError()) {
                System.err.println("Fond d'accueil illisible : " + BACKGROUND_RESOURCE);
            } else {
                backgroundView.setImage(image);
                backgroundView.setSmooth(image.getWidth() > PIXEL_ART_MAX_WIDTH);
            }
        }
        nameField.textProperty().addListener((obs, oldText, newText) -> errorLabel.setText(""));
    }

    public void setActions(Consumer<PlayerName> playAction, Runnable quitAction) {
        this.playAction = Objects.requireNonNull(playAction, "playAction requis");
        this.quitAction = Objects.requireNonNull(quitAction, "quitAction requis");
    }

    /** Prépare l'écran avant de l'afficher : nom précédent, erreur effacée, focus sur le champ. */
    public void prepare(String lastName) {
        nameField.setText(lastName == null ? "" : lastName);
        errorLabel.setText("");
        nameField.requestFocus();
        nameField.selectAll();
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
    private void handleQuit() {
        quitAction.run();
    }
}
