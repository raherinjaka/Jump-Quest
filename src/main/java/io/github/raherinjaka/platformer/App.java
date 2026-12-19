package io.github.raherinjaka.platformer;

import io.github.raherinjaka.platformer.audio.AudioManager;
import io.github.raherinjaka.platformer.audio.AudioSettings;
import io.github.raherinjaka.platformer.audio.AudioSettingsStore;
import io.github.raherinjaka.platformer.audio.EventSounds;
import io.github.raherinjaka.platformer.audio.SoundEffect;
import io.github.raherinjaka.platformer.engine.Camera;
import io.github.raherinjaka.platformer.engine.GameLoop;
import io.github.raherinjaka.platformer.engine.GameSession;
import io.github.raherinjaka.platformer.engine.InputHandler;
import io.github.raherinjaka.platformer.i18n.Language;
import io.github.raherinjaka.platformer.i18n.LanguageStore;
import io.github.raherinjaka.platformer.i18n.Messages;
import io.github.raherinjaka.platformer.model.GameEvent;
import io.github.raherinjaka.platformer.model.GameResult;
import io.github.raherinjaka.platformer.model.Player;
import io.github.raherinjaka.platformer.model.PlayerName;
import io.github.raherinjaka.platformer.model.World;
import io.github.raherinjaka.platformer.model.level.Level;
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
import java.util.Optional;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBase;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

/**
 * Fenêtre principale. Du fond vers l'avant : le décor animé des menus, le Canvas du jeu, puis
 * l'écran FXML affiché (accueil, options, pause ou fin de partie).
 *
 * <p>Flux : accueil (-> options) -> partie -> pause / fin de partie -> accueil ou nouvelle partie.
 */
public final class App extends Application {

    private Level level;
    private GameSession session;
    private InputHandler input;
    private WorldRenderer renderer;
    private Camera camera;
    private ParallaxBackground menuBackground;
    private Canvas canvas;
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
            level = new TextLevelLoader(GameConfig.TILE_SIZE).load(LevelRegistry.defaultLevel());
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

        // Aucun accès disque ici : la base est créée par son propre thread au premier usage.
        scores = new ScoreRepository(new DatabaseManager(DatabaseManager.defaultFile()));

        audioStore = new AudioSettingsStore(AudioSettingsStore.defaultFile());
        audioSettings = audioStore.load();
        savedAudioSettings = audioSettings;
        audio = new AudioManager(audioSettings);

        canvas = new Canvas(GameConfig.WINDOW_WIDTH, GameConfig.WINDOW_HEIGHT);
        GraphicsContext gc = canvas.getGraphicsContext2D();
        StackPane root = new StackPane(menuBackground, canvas);
        Scene scene = new Scene(root, GameConfig.WINDOW_WIDTH, GameConfig.WINDOW_HEIGHT);
        // Aussi sur la scène : les info-bulles sont des fenêtres séparées des écrans.
        scene.getStylesheets().add(theme);

        // Clic de tous les boutons. En remontée (handler et non filtre) : le son part après
        // l'action du bouton, qui peut couper les sons en cours.
        root.addEventHandler(ActionEvent.ACTION, event -> {
            if (event.getTarget() instanceof ButtonBase) {
                audio.play(SoundEffect.CLICK);
            }
        });

        screens = new ScreenManager(root);
        input = new InputHandler(scene);
        renderer = new WorldRenderer();
        camera = new Camera(
                GameConfig.VIEW_WIDTH,
                GameConfig.VIEW_HEIGHT,
                level.getWidthPixels(),
                level.getHeightPixels());

        // Enregistré après les écrans : eux se réécrivent d'abord, puis le choix est mémorisé.
        Messages.addListener(this::saveLanguage);

        homeScreen.controller().setActions(this::startGame, this::openOptions, Platform::exit);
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
        if (session == null) {
            if (optionsOpen && input.isJustPressed(KeyCode.ESCAPE)) {
                closeOptions();
            }
        } else {
            if (input.isJustPressed(KeyCode.ESCAPE)) {
                togglePause();
            }

            if (session.getState() != GameSession.State.PAUSED) {
                session.update(dt,
                        input.isDown(KeyCode.LEFT),
                        input.isDown(KeyCode.RIGHT),
                        input.isJustPressed(KeyCode.SPACE),
                        input.isJustPressed(KeyCode.X));
                World world = session.getWorld();
                EventSounds.soundsFor(world.getEvents()).forEach(audio::play);
                if (world.getEvents().stream().anyMatch(e -> e.type() == GameEvent.Type.WIN)) {
                    audio.startVictoryMusic();
                }
                renderer.updateAnimations(world, dt);
                updateCamera(world, dt);

                if (session.isEndScreenReady() && !endScreenShown) {
                    showEndScreen();
                }
            }
        }
        input.endTick();
    }

    private void render(GraphicsContext gc, double alpha) {
        if (session == null) {
            return;
        }
        boolean paused = session.getState() == GameSession.State.PAUSED;
        renderer.render(gc, session.getWorld(), camera, paused ? 1.0 : alpha);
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
        session = new GameSession(new World(level), playerName, this::saveResult);
        beginRun();
    }

    private void restartGame() {
        session.restart();
        beginRun();
    }

    /** Remet l'affichage et les entrées à zéro au début d'une partie. */
    private void beginRun() {
        renderer.resetAnimations();
        Player player = session.getWorld().getPlayer();
        camera.snapTo(player.getCenterX(), player.getCenterY());
        showMenuBackground(false);
        screens.hide();
        audio.stopEffects();
        audio.startLevelMusic();
        endScreenShown = false;
        input.clear();
    }

    /** Retourne à l'accueil ; la partie en cours est abandonnée. */
    private void backToMenu() {
        session = null;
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

    /** Relit le meilleur score en arrière-plan puis l'affiche dans l'écran Options. */
    private void refreshBestScore() {
        scores.loadBest(level.getDescriptor().id()).whenComplete((best, error) ->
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
        if (session.pause()) {
            audio.pauseLevelMusic();
            screens.show(pauseScreen);
            pauseScreen.controller().focusDefault();
        } else {
            resumeGame();
        }
    }

    private void resumeGame() {
        if (session != null && session.resume()) {
            audio.resumeLevelMusic();
            screens.hide();
        }
    }

    private void showEndScreen() {
        session.getResult().ifPresent(result -> {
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
