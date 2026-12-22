package io.github.raherinjaka.platformer.ui;

import io.github.raherinjaka.platformer.audio.KeyboardSounds;
import io.github.raherinjaka.platformer.i18n.Messages;
import io.github.raherinjaka.platformer.model.PlayerName;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

/** Écran d'accueil : saisie du nom, puis trois boutons-icônes (Jouer, Options, Quitter). */
public final class HomeController {

    @FXML
    private Label nameLabel;
    @FXML
    private TextField nameField;
    @FXML
    private Label errorLabel;
    @FXML
    private Tooltip playTip;
    @FXML
    private Tooltip optionsTip;
    @FXML
    private Tooltip quitTip;

    private Consumer<PlayerName> playAction = name -> { };
    private Runnable optionsAction = () -> { };
    private Runnable quitAction = () -> { };
    private Runnable typingSound = () -> { };
    private Runnable refusedNameSound = () -> { };
    /** Erreur affichée, gardée pour la réécrire dans la nouvelle langue si elle change. */
    private PlayerName.Problem shownProblem;

    @FXML
    private void initialize() {
        nameField.textProperty().addListener((obs, oldText, newText) -> showProblem(null));
        // Frappe : en filtre, pour entendre la touche même si le champ refuse le caractère.
        nameField.addEventFilter(KeyEvent.KEY_TYPED, event -> {
            if (!event.isShortcutDown() && !event.isAltDown()
                    && KeyboardSounds.isTypedCharacter(event.getCharacter())) {
                typingSound.run();
            }
        });
        nameField.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            boolean erase = event.getCode() == KeyCode.BACK_SPACE || event.getCode() == KeyCode.DELETE;
            if (erase && !event.isShortcutDown() && !nameField.getText().isEmpty()) {
                typingSound.run();
            }
        });
        applyLanguage();
        Messages.addListener(language -> applyLanguage());
    }

    /** Réécrit tous les textes de l'écran dans la langue courante. */
    private void applyLanguage() {
        nameLabel.setText(Messages.get("home.name.label"));
        nameField.setPromptText(Messages.get("home.name.prompt"));
        playTip.setText(Messages.get("home.tip.play"));
        optionsTip.setText(Messages.get("home.tip.options"));
        quitTip.setText(Messages.get("home.tip.quit"));
        showProblem(shownProblem);
    }

    public void setActions(Consumer<PlayerName> playAction, Runnable optionsAction,
            Runnable quitAction) {
        this.playAction = Objects.requireNonNull(playAction, "playAction requis");
        this.optionsAction = Objects.requireNonNull(optionsAction, "optionsAction requis");
        this.quitAction = Objects.requireNonNull(quitAction, "quitAction requis");
    }

    /**
     * Sons de l'écran : {@code typing} à chaque touche tapée ou effacée dans le champ du nom,
     * {@code refusedName} quand « Jouer » est refusé faute d'un nom valide (le clic habituel du
     * bouton est alors supprimé, voir {@link #handlePlay(ActionEvent)}).
     */
    public void setSoundActions(Runnable typing, Runnable refusedName) {
        this.typingSound = Objects.requireNonNull(typing, "typing requis");
        this.refusedNameSound = Objects.requireNonNull(refusedName, "refusedName requis");
    }

    /** Prépare l'écran avant de l'afficher : nom précédent, erreur effacée, focus sur le champ. */
    public void prepare(String lastName) {
        nameField.setText(lastName == null ? "" : lastName);
        showProblem(null);
        focusName();
    }

    /** Remet le curseur dans le champ du nom sans toucher à ce qui a été tapé. */
    public void focusName() {
        nameField.requestFocus();
        nameField.end();
    }

    private void showProblem(PlayerName.Problem problem) {
        shownProblem = problem;
        errorLabel.setText(problem == null ? "" : describe(problem));
    }

    private static String describe(PlayerName.Problem problem) {
        return switch (problem) {
            case EMPTY -> Messages.get("name.error.empty");
            case TOO_LONG -> Messages.format("name.error.too_long", PlayerName.MAX_LENGTH);
            case FORBIDDEN_CHARACTER -> Messages.get("name.error.forbidden");
        };
    }

    @FXML
    private void handlePlay(ActionEvent event) {
        Optional<PlayerName.Problem> problem = PlayerName.check(nameField.getText());
        if (problem.isPresent()) {
            showProblem(problem.get());
            nameField.requestFocus();
            // Son d'erreur à la place du clic : l'événement ne remonte plus jusqu'au clic général.
            refusedNameSound.run();
            event.consume();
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
