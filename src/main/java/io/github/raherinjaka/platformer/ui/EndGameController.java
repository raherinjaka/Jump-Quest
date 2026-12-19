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
import javafx.scene.layout.StackPane;

/** Écran de fin de partie (Victoire ou Game Over) : résultat, Rejouer et Menu principal. */
public final class EndGameController {

    private static final String STYLE_VICTORY = "victory";
    private static final String STYLE_DEFEAT = "defeat";
    private static final String OVERLAY_VICTORY = "overlay-victory";
    private static final String OVERLAY_DEFEAT = "overlay-defeat";

    @FXML
    private StackPane rootOverlay;
    @FXML
    private ImageView titleIcon;
    @FXML
    private Label titleLabel;
    @FXML
    private Label subtitleLabel;
    @FXML
    private Label playerLabel;
    @FXML
    private ImageView coinIcon;
    @FXML
    private Label coinsLabel;
    @FXML
    private ImageView diamondIcon;
    @FXML
    private Label diamondsLabel;
    @FXML
    private ImageView distanceIcon;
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
        setStaticIcon(coinIcon, "/ui/icon_coin.png");
        setStaticIcon(diamondIcon, "/ui/icon_diamond.png");
        setStaticIcon(distanceIcon, "/ui/icon_distance.png");
    }

    private static void setStaticIcon(ImageView view, String resource) {
        view.setImage(loadImage(resource));
        view.setSmooth(false);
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

        rootOverlay.getStyleClass().removeAll(OVERLAY_VICTORY, OVERLAY_DEFEAT);
        rootOverlay.getStyleClass().add(victory ? OVERLAY_VICTORY : OVERLAY_DEFEAT);

        titleIcon.setImage(victory ? trophy : skull);
        titleLabel.setText(victory ? "VICTOIRE !" : "GAME OVER");
        titleLabel.getStyleClass().removeAll(STYLE_VICTORY, STYLE_DEFEAT);
        titleLabel.getStyleClass().add(victory ? STYLE_VICTORY : STYLE_DEFEAT);

        subtitleLabel.setText(victory
                ? "Ligne d'arrivee atteinte !"
                : "Toutes tes vies sont epuisees...");
        playerLabel.setText(result.playerName().value());
        coinsLabel.setText(Integer.toString(result.coins()));
        diamondsLabel.setText(Integer.toString(result.diamonds()));
        distanceLabel.setText(result.distanceMeters() + " m");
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
