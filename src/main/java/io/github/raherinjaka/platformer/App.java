package io.github.raherinjaka.platformer;

import io.github.raherinjaka.platformer.audio.AudioManager;
import io.github.raherinjaka.platformer.audio.AudioSettings;
import io.github.raherinjaka.platformer.audio.AudioSettingsStore;
import io.github.raherinjaka.platformer.audio.ButtonSounds;
import io.github.raherinjaka.platformer.audio.KeyboardSounds;
import io.github.raherinjaka.platformer.audio.EventSounds;
import io.github.raherinjaka.platformer.audio.SoundEffect;
import io.github.raherinjaka.platformer.engine.Camera;
import io.github.raherinjaka.platformer.engine.Campaign;
import io.github.raherinjaka.platformer.engine.GameLoop;
import io.github.raherinjaka.platformer.engine.InfiniteLivesOption;
import io.github.raherinjaka.platformer.engine.InputHandler;
import io.github.raherinjaka.platformer.engine.LevelTransition;
import io.github.raherinjaka.platformer.engine.StartLevelOption;
import io.github.raherinjaka.platformer.i18n.Language;
import io.github.raherinjaka.platformer.i18n.LanguageStore;
import io.github.raherinjaka.platformer.i18n.Messages;
import io.github.raherinjaka.platformer.model.GameEvent;
import io.github.raherinjaka.platformer.model.GameResult;
import io.github.raherinjaka.platformer.model.Player;
import io.github.raherinjaka.platformer.model.PlayerName;
import io.github.raherinjaka.platformer.model.World;
import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.model.level.LevelDescriptor;
import io.github.raherinjaka.platformer.model.level.LevelRegistry;
import io.github.raherinjaka.platformer.model.level.TextLevelLoader;
import io.github.raherinjaka.platformer.persistence.DatabaseManager;
import io.github.raherinjaka.platformer.persistence.ScoreRepository;
import io.github.raherinjaka.platformer.render.WorldRenderer;
import io.github.raherinjaka.platformer.ui.EndGameController;
import io.github.raherinjaka.platformer.ui.HomeController;
import io.github.raherinjaka.platformer.ui.OptionsController;
import io.github.raherinjaka.platformer.ui.ParallaxBackground;
import io.github.raherinjaka.platformer.ui.PauseController;
import io.github.raherinjaka.platformer.ui.ScreenManager;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

/**
 * Fenêtre principale. Du fond vers l'avant : le décor animé des menus, le Canvas du jeu, puis
 * l'écran FXML affiché (accueil, options, pause ou fin de partie).
 *
 * <p>Flux : accueil (-> options) -> campagne (niveau 1, transition, niveau 2) -> pause / fin de
 * partie -> accueil ou nouvelle partie. La logique de la campagne est dans {@link Campaign}.
 */
public final class App extends Application {

    /** Tous les niveaux du registre, chargés au démarrage (une erreur s'affiche tout de suite). */
    private List<Level> levels;
    /** {@code null} tant qu'aucune partie n'est en cours (accueil, options). */
    private Campaign campaign;
    /** Index du niveau de départ : 0 en jeu normal, autre valeur seulement en mode test. */
    private int startLevelIndex;
    /** TEMPORAIRE (test) : vies infinies ; faux en jeu normal. */
    private boolean infiniteLives;
    private InputHandler input;
    private WorldRenderer renderer;
    private Camera camera;
    private ParallaxBackground menuBackground;
    private Canvas canvas;
    private Label introLabel;
    private ScreenManager screens;
    private ScreenManager.Screen<HomeController> homeScreen;
    private ScreenManager.Screen<OptionsController> optionsScreen;
    private ScreenManager.Screen<PauseController> pauseScreen;
    private ScreenManager.Screen<EndGameController> endScreen;
    private ScoreRepository scores;
    private AudioManager audio;
    private AudioSettingsStore audioStore;
    private AudioSettings audioSettings;
    private AudioSettings savedAudioSettings;
    private LanguageStore languageStore;
    private String lastPlayerName = "";
    private boolean optionsOpen;
    private boolean endScreenShown;

    @Override
    public void start(Stage stage) {
        // La langue d'abord : les écrans écrivent leurs textes dès leur chargement.
        languageStore = new LanguageStore(AudioSettingsStore.defaultFile());
        Messages.setLanguage(languageStore.load());

        String theme;
        try {
            TextLevelLoader loader = new TextLevelLoader(GameConfig.TILE_SIZE);
            levels = new ArrayList<>();
            for (LevelDescriptor descriptor : LevelRegistry.all()) {
                levels.add(loader.load(descriptor));
            }
            homeScreen = ScreenManager.load("/fxml/home.fxml");
            optionsScreen = ScreenManager.load("/fxml/options.fxml");
            pauseScreen = ScreenManager.load("/fxml/pause.fxml");
            endScreen = ScreenManager.load("/fxml/endgame.fxml");
            theme = ScreenManager.themeStylesheet();
            menuBackground = new ParallaxBackground(
                    GameConfig.WINDOW_WIDTH, GameConfig.WINDOW_HEIGHT);
        } catch (IOException | RuntimeException e) {
            showStartupError(Messages.get("app.error.resources"), e);
            return;
        }

        // Option de test : démarrer à un niveau précis (voir StartLevelOption). Sans réglage : niveau 1.
        startLevelIndex = StartLevelOption.fromEnvironment(levels.size());
        if (startLevelIndex != 0) {
            System.err.println("[TEST] Départ forcé au niveau " + (startLevelIndex + 1)
                    + " : les scores ne sont pas enregistrés.");
        }

        // Option de test temporaire : vies infinies (voir InfiniteLivesOption).
        infiniteLives = InfiniteLivesOption.fromEnvironment();
        if (infiniteLives) {
            System.err.println("[TEST] Vies infinies : les scores ne sont pas enregistrés.");
        }

        // Aucun accès disque ici : la base est créée par son propre thread au premier usage.
        scores = new ScoreRepository(new DatabaseManager(DatabaseManager.defaultFile()));

        audioStore = new AudioSettingsStore(AudioSettingsStore.defaultFile());
        audioSettings = audioStore.load();
        savedAudioSettings = audioSettings;
        audio = new AudioManager(audioSettings);

        canvas = new Canvas(GameConfig.WINDOW_WIDTH, GameConfig.WINDOW_HEIGHT);
        GraphicsContext gc = canvas.getGraphicsContext2D();
        introLabel = new Label();
        introLabel.getStyleClass().add("level-intro");
        introLabel.setMouseTransparent(true);
        introLabel.setVisible(false);
        // Le titre « NIVEAU n » est au-dessus du jeu ; les écrans FXML se posent encore au-dessus.
        StackPane root = new StackPane(menuBackground, canvas, introLabel);
        Scene scene = new Scene(root, GameConfig.WINDOW_WIDTH, GameConfig.WINDOW_HEIGHT);
        // Aussi sur la scène : les info-bulles sont des fenêtres séparées des écrans.
        scene.getStylesheets().add(theme);

        // Clic de tous les boutons. En remontée (handler et non filtre) : le son part après
        // l'action du bouton, qui peut couper les sons en cours.
        root.addEventHandler(ActionEvent.ACTION, event -> {
            if (event.getTarget() instanceof ButtonBase button) {
                audio.play(ButtonSounds.forStyleClasses(button.getStyleClass()));
            }
        });

        screens = new ScreenManager(root);
        input = new InputHandler(scene);
        renderer = new WorldRenderer();
        camera = createCamera(levels.get(0));

        // Enregistré après les écrans : eux se réécrivent d'abord, puis le choix est mémorisé.
        Messages.addListener(this::saveLanguage);

        homeScreen.controller().setActions(this::startGame, this::openOptions, Platform::exit);
        // Champ du nom : une frappe discrète par touche, et un son d'erreur quand le nom est refusé.
        KeyboardSounds keyboard = new KeyboardSounds();
        homeScreen.controller().setSoundActions(
                () -> audio.play(keyboard.next()),
                () -> audio.play(SoundEffect.NAME_ERROR));
        optionsScreen.controller().setActions(this::closeOptions);
        optionsScreen.controller().showAudioSettings(audioSettings, this::changeAudioSettings);
        pauseScreen.controller().setActions(this::resumeGame, this::restartGame, this::backToMenu);
        endScreen.controller().setActions(this::restartGame, this::backToMenu);

        GameLoop loop = new GameLoop(this::tick, alpha -> render(gc, alpha));

        stage.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
            if (!isFocused) {
                input.clear();
            }
        });
        stage.setOnCloseRequest(event -> loop.stop());
        stage.setTitle(GameConfig.TITLE);
        stage.setResizable(false);
        stage.setScene(scene);
        backToMenu();
        stage.show();

        loop.start();
    }

    /** Un pas de 1/60 s : la pause se gère ici, car la boucle continue de tourner pendant l'arrêt. */
    private void tick(double dt) {
        if (campaign == null) {
            if (optionsOpen && input.isJustPressed(KeyCode.ESCAPE)) {
                closeOptions();
            }
        } else {
            // Pendant la transition entre deux niveaux, Échap et les touches sont ignorés.
            if (input.isJustPressed(KeyCode.ESCAPE) && !campaign.isInTransition()) {
                togglePause();
            }

            if (!campaign.isPaused()) {
                campaign.update(dt,
                        input.isDown(KeyCode.LEFT),
                        input.isDown(KeyCode.RIGHT),
                        input.isJustPressed(KeyCode.SPACE),
                        input.isJustPressed(KeyCode.X));
                if (campaign.consumeLevelChange()) {
                    syncLevel();
                }
                World world = campaign.getWorld();
                EventSounds.soundsFor(world.getEvents()).forEach(audio::play);
                // La victoire du niveau 1 mène au niveau 2 : la musique de victoire est
                // réservée à la fin de la campagne.
                if (campaign.isFinished() && world.getEvents().stream()
                        .anyMatch(e -> e.type() == GameEvent.Type.WIN)) {
                    audio.startVictoryMusic();
                }
                renderer.updateAnimations(world, dt);
                updateCamera(world, dt);
                updateIntroLabel();

                if (campaign.isEndScreenReady() && !endScreenShown) {
                    showEndScreen();
                }
            }
        }
        input.endTick();
    }

    private void render(GraphicsContext gc, double alpha) {
        if (campaign == null) {
            return;
        }
        renderer.render(gc, campaign.getWorld(), camera, campaign.isPaused() ? 1.0 : alpha);
        campaign.getTransition().ifPresent(transition -> drawVeil(gc, transition.blackAlpha()));
    }

    /** Voile noir de la transition, par-dessus tout le Canvas (fondu au noir puis retour). */
    private void drawVeil(GraphicsContext gc, double alpha) {
        if (alpha <= 0.0) {
            return;
        }
        gc.setGlobalAlpha(Math.min(1.0, alpha));
        gc.setFill(Color.BLACK);
        gc.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());
        gc.setGlobalAlpha(1.0);
    }

    /** Affiche « NIVEAU n » pendant la phase titre ; le texte est relu à chaque pas (langue à jour). */
    private void updateIntroLabel() {
        Optional<LevelTransition> transition = campaign.getTransition();
        double alpha = transition.map(LevelTransition::textAlpha).orElse(0.0);
        if (alpha <= 0.0) {
            introLabel.setVisible(false);
            return;
        }
        String text = Messages.format("level.intro.title", transition.get().levelNumber());
        if (!text.equals(introLabel.getText())) {
            introLabel.setText(text);
        }
        introLabel.setOpacity(alpha);
        introLabel.setVisible(true);
    }

    /** Affiche le décor des menus ou le jeu, jamais les deux. */
    private void showMenuBackground(boolean menu) {
        menuBackground.setVisible(menu);
        canvas.setVisible(!menu);
        if (menu) {
            menuBackground.start();
        } else {
            menuBackground.stop();
        }
    }

    /** Lance une nouvelle partie depuis l'accueil avec le nom saisi. */
    private void startGame(PlayerName playerName) {
        lastPlayerName = playerName.value();
        campaign = new Campaign(levels, playerName, this::saveResult, startLevelIndex, infiniteLives);
        beginRun();
    }

    /** « Recommencer » ou « Rejouer » : retour au niveau de départ (le niveau 1), score à zéro. */
    private void restartGame() {
        campaign.restart();
        beginRun();
    }

    private Camera createCamera(Level level) {
        return new Camera(
                GameConfig.VIEW_WIDTH,
                GameConfig.VIEW_HEIGHT,
                level.getWidthPixels(),
                level.getHeightPixels());
    }

    /** Met en place le niveau courant : caméra à sa taille, animations et entrées à zéro. */
    private void syncLevel() {
        camera = createCamera(campaign.getLevel());
        renderer.resetAnimations();
        Player player = campaign.getWorld().getPlayer();
        camera.snapTo(player.getCenterX(), player.getCenterY());
        input.clear();
    }

    /** Remet l'affichage et les entrées à zéro au début d'une partie. */
    private void beginRun() {
        campaign.consumeLevelChange();
        syncLevel();
        introLabel.setVisible(false);
        showMenuBackground(false);
        screens.hide();
        audio.stopEffects();
        audio.startLevelMusic();
        endScreenShown = false;
        input.clear();
    }

    /** Retourne à l'accueil ; la partie en cours est abandonnée. */
    private void backToMenu() {
        campaign = null;
        if (introLabel != null) {
            introLabel.setVisible(false);
        }
        endScreenShown = false;
        optionsOpen = false;
        showMenuBackground(true);
        audio.stopEffects();
        audio.startMenuMusic();
        screens.show(homeScreen);
        homeScreen.controller().prepare(lastPlayerName);
        if (input != null) {
            input.clear();
        }
    }

    /** Appelée une seule fois par partie, à la fin : enregistre le score hors du thread JavaFX. */
    private void saveResult(GameResult result) {
        if (infiniteLives) {
            return; // mode test : avec des vies infinies, le score ne doit pas fausser le meilleur score
        }
        if (startLevelIndex != 0) {
            return; // mode test : une partie commencée au niveau 2 ne doit pas fausser le meilleur score
        }
        scores.save(result).whenComplete((done, error) -> {
            if (error != null) {
                System.err.println("Score non enregistré : " + error.getMessage());
            }
        });
    }

    private void openOptions() {
        optionsOpen = true;
        screens.show(optionsScreen);
        refreshBestScore();
    }

    /** Relit le meilleur score (tous niveaux) en arrière-plan puis l'affiche dans l'écran Options. */
    private void refreshBestScore() {
        scores.loadBestOverall().whenComplete((best, error) ->
                Platform.runLater(() -> {
                    if (error != null) {
                        System.err.println("Meilleur score illisible : " + error.getMessage());
                    }
                    optionsScreen.controller().showBestScore(
                            error == null ? best : Optional.empty());
                }));
    }

    /** Termine proprement : les scores en attente d'écriture sont enregistrés avant de quitter. */
    @Override
    public void stop() {
        if (scores != null) {
            scores.close();
        }
        if (audio != null) {
            saveAudioSettings();
            audio.close();
        }
    }

    private void closeOptions() {
        optionsOpen = false;
        screens.show(homeScreen);
        homeScreen.controller().focusName();
        saveAudioSettings();
    }

    /** Mémorise la langue choisie pour le prochain lancement (quelques octets, sans effet sur le jeu). */
    private void saveLanguage(Language language) {
        try {
            languageStore.save(language);
        } catch (IOException e) {
            System.err.println("Langue non enregistrée : " + e);
        }
    }

    private void changeAudioSettings(AudioSettings settings) {
        audioSettings = settings;
        audio.apply(settings);
    }

    /** Écrit les réglages seulement s'ils ont changé (quelques octets, sans effet sur le jeu). */
    private void saveAudioSettings() {
        if (audioSettings.equals(savedAudioSettings)) {
            return;
        }
        try {
            audioStore.save(audioSettings);
            savedAudioSettings = audioSettings;
        } catch (IOException e) {
            System.err.println("Réglages non enregistrés : " + e);
        }
    }

    private void togglePause() {
        if (campaign.pause()) {
            audio.pauseLevelMusic();
            screens.show(pauseScreen);
            pauseScreen.controller().focusDefault();
        } else {
            resumeGame();
        }
    }

    private void resumeGame() {
        if (campaign != null && campaign.resume()) {
            audio.resumeLevelMusic();
            screens.hide();
        }
    }

    private void showEndScreen() {
        campaign.getResult().ifPresent(result -> {
            endScreen.controller().show(result);
            screens.show(endScreen);
            endScreen.controller().focusDefault();
            endScreenShown = true;
        });
    }

    private void updateCamera(World world, double dt) {
        Player player = world.getPlayer();
        boolean respawned = !world.isGameOver() && world.getEvents().stream()
                .anyMatch(event -> event.type() == GameEvent.Type.LIFE_LOST);
        if (respawned) {
            camera.snapTo(player.getCenterX(), player.getCenterY());
        } else {
            camera.update(dt, player.getCenterX(), player.getCenterY());
        }
    }

    private void showStartupError(String message, Exception cause) {
        System.err.println(message + " : " + cause);
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(GameConfig.TITLE);
        alert.setHeaderText(message);
        alert.setContentText(String.valueOf(cause.getMessage()));
        alert.showAndWait();
    }
}
