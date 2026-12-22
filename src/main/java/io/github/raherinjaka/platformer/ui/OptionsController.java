package io.github.raherinjaka.platformer.ui;

import io.github.raherinjaka.platformer.audio.AudioSettings;
import io.github.raherinjaka.platformer.i18n.Language;
import io.github.raherinjaka.platformer.i18n.Messages;
import io.github.raherinjaka.platformer.model.Player;
import io.github.raherinjaka.platformer.model.enemy.EnemyType;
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
 * <p>En haut : le meilleur score (nom du joueur et score), puis le rappel des touches. Les
 * boutons FR / EN changent la langue de tout le jeu ({@link Messages}). Les crédits sont lus
 * dans {@code /i18n/credits_fr.txt} ou {@code /i18n/credits_en.txt}.
 */
public final class OptionsController {

    private static final String CREDITS_RESOURCE_PATTERN = "/i18n/credits_%s.txt";
    private static final String TROPHY_RESOURCE = "/ui/icon_trophy.png";
    private static final String NO_BEST_SCORE = "--";

    @FXML
    private Label titleLabel;
    @FXML
    private Tooltip backTip;
    @FXML
    private Label controlsLabel;
    @FXML
    private Label livesLabel;
    @FXML
    private Tooltip musicTip;
    @FXML
    private Tooltip effectsTip;
    @FXML
    private Label languageLabel;
    @FXML
    private Label creditsTitleLabel;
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

    private final Tooltip bestScoreTip = new Tooltip();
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
        Tooltip.install(bestScoreIcon, bestScoreTip);
        showBestScore(Optional.empty());

        // Un seul bouton de langue enfoncé à la fois, et jamais aucun.
        ToggleGroup languages = new ToggleGroup();
        frenchButton.setToggleGroup(languages);
        englishButton.setToggleGroup(languages);
        languages.selectedToggleProperty().addListener((obs, previous, current) -> {
            if (current == null) {
                if (previous != null) {
                    previous.setSelected(true);
                }
                return;
            }
            Messages.setLanguage(current == englishButton ? Language.EN : Language.FR);
        });

        musicSlider.valueProperty().addListener((obs, previous, current) -> notifyAudioChange());
        effectsSlider.valueProperty().addListener((obs, previous, current) -> notifyAudioChange());
        muteMusicButton.selectedProperty()
                .addListener((obs, previous, current) -> notifyAudioChange());
        muteEffectsButton.selectedProperty()
                .addListener((obs, previous, current) -> notifyAudioChange());
        musicSlider.disableProperty().bind(muteMusicButton.selectedProperty());
        effectsSlider.disableProperty().bind(muteEffectsButton.selectedProperty());

        applyLanguage();
        Messages.addListener(language -> applyLanguage());
    }

    /** Réécrit tous les textes de l'écran dans la langue courante et cale les boutons FR / EN. */
    private void applyLanguage() {
        titleLabel.setText(Messages.get("options.title"));
        backTip.setText(Messages.get("options.tip.back"));
        bestScoreTip.setText(Messages.get("options.best_score"));
        controlsLabel.setText(Messages.get("options.controls"));
        // Les nombres viennent des données des ennemis : le texte ne peut pas se démentir.
        livesLabel.setText(Messages.format("options.lives",
                Player.killsForOneLife(EnemyType.BEE),
                Player.killsForOneLife(EnemyType.WORM),
                Player.killsForOneLife(EnemyType.GOBLIN),
                Player.killsForOneLife(EnemyType.BOAR),
                Player.killsForOneLife(EnemyType.SNAIL)));
        musicTip.setText(Messages.get("options.tip.music"));
        effectsTip.setText(Messages.get("options.tip.effects"));
        languageLabel.setText(Messages.get("options.language"));
        creditsTitleLabel.setText(Messages.get("options.credits"));
        creditsLabel.setText(loadCredits(Messages.language()));
        // Sans risque de boucle : redemander la langue déjà active ne fait rien.
        (Messages.language() == Language.EN ? englishButton : frenchButton).setSelected(true);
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

    private static String loadCredits(Language language) {
        String resource = String.format(CREDITS_RESOURCE_PATTERN, language.code());
        try (InputStream in = OptionsController.class.getResourceAsStream(resource)) {
            if (in == null) {
                System.err.println("Crédits introuvables : " + resource);
                return Messages.get("options.credits.unavailable");
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("Crédits illisibles : " + e);
            return Messages.get("options.credits.unavailable");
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
