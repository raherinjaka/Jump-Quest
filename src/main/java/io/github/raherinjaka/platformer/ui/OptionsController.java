package io.github.raherinjaka.platformer.ui;

import io.github.raherinjaka.platformer.audio.AudioSettings;
import io.github.raherinjaka.platformer.persistence.BestScore;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

/**
 * Écran des options : réglages du son, langue et crédits.
 *
 * <p>En haut : le meilleur score (nom du joueur et score). Les boutons de langue ne sont pas
 * reliés au jeu : la traduction n'est pas prévue. Les crédits sont lus dans {@code /credits.txt}.
 */
public final class OptionsController {

    private static final String CREDITS_RESOURCE = "/credits.txt";
    private static final String TROPHY_RESOURCE = "/ui/icon_trophy.png";
    private static final String NO_BEST_SCORE = "--";

    @FXML
    private ImageView bestScoreIcon;
    @FXML
    private Label bestScoreLabel;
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
    private Consumer<AudioSettings> audioListener = settings -> { };

    @FXML
    private void initialize() {
        URL trophy = OptionsController.class.getResource(TROPHY_RESOURCE);
        if (trophy == null) {
            throw new IllegalStateException("Image introuvable : " + TROPHY_RESOURCE);
        }
        bestScoreIcon.setImage(new Image(trophy.toExternalForm()));
        bestScoreIcon.setSmooth(false);
        Tooltip.install(bestScoreIcon, new Tooltip("Meilleur score"));
        showBestScore(Optional.empty());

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

        musicSlider.valueProperty().addListener((obs, previous, current) -> notifyAudioChange());
        effectsSlider.valueProperty().addListener((obs, previous, current) -> notifyAudioChange());
        muteMusicButton.selectedProperty()
                .addListener((obs, previous, current) -> notifyAudioChange());
        muteEffectsButton.selectedProperty()
                .addListener((obs, previous, current) -> notifyAudioChange());
        musicSlider.disableProperty().bind(muteMusicButton.selectedProperty());
        effectsSlider.disableProperty().bind(muteEffectsButton.selectedProperty());
        creditsLabel.setText(loadCredits());
    }

    /** Place les curseurs sur les réglages enregistrés, puis signale chaque changement. */
    public void showAudioSettings(AudioSettings settings, Consumer<AudioSettings> listener) {
        Objects.requireNonNull(settings, "settings requis");
        Objects.requireNonNull(listener, "listener requis");
        audioListener = ignored -> { };
        musicSlider.setValue(settings.musicVolume() * 100.0);
        effectsSlider.setValue(settings.effectsVolume() * 100.0);
        muteMusicButton.setSelected(settings.musicMuted());
        muteEffectsButton.setSelected(settings.effectsMuted());
        audioListener = listener;
    }

    private void notifyAudioChange() {
        audioListener.accept(new AudioSettings(
                musicSlider.getValue() / 100.0,
                effectsSlider.getValue() / 100.0,
                muteMusicButton.isSelected(),
                muteEffectsButton.isSelected()));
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

    /** Affiche le meilleur score (nom et score), ou « -- » s'il n'y en a pas encore. */
    public void showBestScore(Optional<BestScore> best) {
        Objects.requireNonNull(best, "best requis");
        bestScoreLabel.setText(best
                .map(record -> record.playerName() + "  " + record.score())
                .orElse(NO_BEST_SCORE));
    }

    public void setActions(Runnable backAction) {
        this.backAction = Objects.requireNonNull(backAction, "backAction requis");
    }

    @FXML
    private void handleBack() {
        backAction.run();
    }
}
