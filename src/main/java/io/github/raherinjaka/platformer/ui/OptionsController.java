package io.github.raherinjaka.platformer.ui;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;

/**
 * Écran des options : réglages provisoires et crédits.
 *
 * <p>Les réglages (musique, effets, langue) ne sont pas encore reliés au jeu : l'audio arrive à
 * l'étape 8 et la traduction n'est pas prévue. Les crédits sont lus dans {@code /credits.txt}.
 */
public final class OptionsController {

    private static final String CREDITS_RESOURCE = "/credits.txt";

    @FXML
    private ToggleButton muteMusicButton;
    @FXML
    private ToggleButton muteEffectsButton;
    @FXML
    private Slider musicSlider;
    @FXML
    private Slider effectsSlider;
    @FXML
    private ToggleButton frenchButton;
    @FXML
    private ToggleButton englishButton;
    @FXML
    private Label creditsLabel;

    private Runnable backAction = () -> { };

    @FXML
    private void initialize() {
        // Un seul bouton de langue enfoncé à la fois, et jamais aucun.
        ToggleGroup languages = new ToggleGroup();
        frenchButton.setToggleGroup(languages);
        englishButton.setToggleGroup(languages);
        frenchButton.setSelected(true);
        languages.selectedToggleProperty().addListener((obs, previous, current) -> {
            if (current == null && previous != null) {
                previous.setSelected(true);
            }
        });

        musicSlider.disableProperty().bind(muteMusicButton.selectedProperty());
        effectsSlider.disableProperty().bind(muteEffectsButton.selectedProperty());
        creditsLabel.setText(loadCredits());
    }

    private static String loadCredits() {
        try (InputStream in = OptionsController.class.getResourceAsStream(CREDITS_RESOURCE)) {
            if (in == null) {
                System.err.println("Crédits introuvables : " + CREDITS_RESOURCE);
                return "Crédits indisponibles.";
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("Crédits illisibles : " + e);
            return "Crédits indisponibles.";
        }
    }

    public void setActions(Runnable backAction) {
        this.backAction = Objects.requireNonNull(backAction, "backAction requis");
    }

    @FXML
    private void handleBack() {
        backAction.run();
    }
}
