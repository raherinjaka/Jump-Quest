package io.github.raherinjaka.platformer.ui;

import io.github.raherinjaka.platformer.model.GameOutcome;
import io.github.raherinjaka.platformer.model.GameResult;
import java.net.URL;
import java.util.Objects;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

/** Écran de fin de partie (Victoire ou Game Over) : résultat, Rejouer et Menu principal. */
public final class EndGameController {

    private static final String STYLE_VICTORY = "victory";
    private static final String STYLE_DEFEAT = "defeat";

    @FXML
    private ImageView titleIcon;
    @FXML
    private Label titleLabel;
    @FXML
    private Label playerLabel;
    @FXML
    private Label coinsLabel;
    @FXML
    private Label diamondsLabel;
    @FXML
    private Label distanceLabel;
    @FXML
    private Button retryButton;

    private Image trophy;
    private Image skull;
    private Runnable retryAction = () -> { };
    private Runnable menuAction = () -> { };

    @FXML
    private void initialize() {
        trophy = loadImage("/ui/icon_trophy.png");
        skull = loadImage("/ui/icon_skull.png");
        titleIcon.setSmooth(false);
    }

    private static Image loadImage(String resource) {
        URL url = EndGameController.class.getResource(resource);
        if (url == null) {
            throw new IllegalStateException("Image introuvable : " + resource);
        }
        return new Image(url.toExternalForm());
    }

    public void setActions(Runnable retryAction, Runnable menuAction) {
        this.retryAction = Objects.requireNonNull(retryAction, "retryAction requis");
        this.menuAction = Objects.requireNonNull(menuAction, "menuAction requis");
    }

    /** Remplit l'écran avec le résultat de la partie. */
    public void show(GameResult result) {
        Objects.requireNonNull(result, "result requis");
        boolean victory = result.outcome() == GameOutcome.WIN;
        titleIcon.setImage(victory ? trophy : skull);
        titleLabel.setText(victory ? "VICTOIRE !" : "GAME OVER");
        titleLabel.getStyleClass().removeAll(STYLE_VICTORY, STYLE_DEFEAT);
        titleLabel.getStyleClass().add(victory ? STYLE_VICTORY : STYLE_DEFEAT);
        playerLabel.setText(result.playerName().value());
        coinsLabel.setText("Pièces : " + result.coins());
        diamondsLabel.setText("Diamants : " + result.diamonds());
        distanceLabel.setText(result.distanceMeters() + " m parcourus");
    }

    public void focusDefault() {
        retryButton.requestFocus();
    }

    @FXML
    private void handleRetry() {
        retryAction.run();
    }

    @FXML
    private void handleMenu() {
        menuAction.run();
    }
}
