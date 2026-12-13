package io.github.raherinjaka.platformer.ui;

import io.github.raherinjaka.platformer.model.GameOutcome;
import io.github.raherinjaka.platformer.model.GameResult;
import java.util.Objects;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;

/** Écran de fin de partie (Victoire ou Game Over) : résultat et bouton Rejouer. */
public final class EndGameController {

    private static final String STYLE_VICTORY = "victory";
    private static final String STYLE_DEFEAT = "defeat";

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

    private Runnable retryAction = () -> { };

    public void setActions(Runnable retryAction) {
        this.retryAction = Objects.requireNonNull(retryAction, "retryAction requis");
    }

    /** Remplit l'écran avec le résultat de la partie. */
    public void show(GameResult result) {
        Objects.requireNonNull(result, "result requis");
        boolean victory = result.outcome() == GameOutcome.WIN;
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
}
