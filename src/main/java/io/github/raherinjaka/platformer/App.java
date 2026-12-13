package io.github.raherinjaka.platformer;

import io.github.raherinjaka.platformer.engine.Camera;
import io.github.raherinjaka.platformer.engine.GameLoop;
import io.github.raherinjaka.platformer.engine.GameSession;
import io.github.raherinjaka.platformer.engine.InputHandler;
import io.github.raherinjaka.platformer.model.GameEvent;
import io.github.raherinjaka.platformer.model.Player;
import io.github.raherinjaka.platformer.model.PlayerName;
import io.github.raherinjaka.platformer.model.World;
import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.model.level.LevelRegistry;
import io.github.raherinjaka.platformer.model.level.TextLevelLoader;
import io.github.raherinjaka.platformer.render.WorldRenderer;
import io.github.raherinjaka.platformer.ui.EndGameController;
import io.github.raherinjaka.platformer.ui.PauseController;
import io.github.raherinjaka.platformer.ui.ScreenManager;
import java.io.IOException;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Alert;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

/**
 * Fenêtre principale. Étape 6 : le jeu est dessiné sur un Canvas, les écrans (pause, fin de
 * partie) s'affichent par-dessus dans un {@link StackPane}.
 */
public final class App extends Application {

    /** Nom provisoire : l'écran d'accueil (saisie du nom) arrive au lot B. */
    private static final PlayerName DEFAULT_PLAYER = PlayerName.of("Joueur");

    private GameSession session;
    private InputHandler input;
    private WorldRenderer renderer;
    private Camera camera;
    private ScreenManager screens;
    private ScreenManager.Screen<PauseController> pauseScreen;
    private ScreenManager.Screen<EndGameController> endScreen;
    private boolean endScreenShown;

    @Override
    public void start(Stage stage) {
        Level level;
        try {
            level = new TextLevelLoader(GameConfig.TILE_SIZE).load(LevelRegistry.defaultLevel());
            pauseScreen = ScreenManager.load("/fxml/pause.fxml");
            endScreen = ScreenManager.load("/fxml/endgame.fxml");
        } catch (IOException e) {
            showStartupError("Impossible de charger une ressource du jeu", e);
            return;
        }

        Canvas canvas = new Canvas(GameConfig.WINDOW_WIDTH, GameConfig.WINDOW_HEIGHT);
        GraphicsContext gc = canvas.getGraphicsContext2D();
        StackPane root = new StackPane(canvas);
        Scene scene = new Scene(root, GameConfig.WINDOW_WIDTH, GameConfig.WINDOW_HEIGHT);

        screens = new ScreenManager(root);
        input = new InputHandler(scene);
        session = new GameSession(new World(level), DEFAULT_PLAYER);
        camera = new Camera(
                GameConfig.VIEW_WIDTH,
                GameConfig.VIEW_HEIGHT,
                level.getWidthPixels(),
                level.getHeightPixels());
        snapCameraToPlayer();
        renderer = new WorldRenderer();

        pauseScreen.controller().setActions(this::resumeGame, this::restartGame);
        endScreen.controller().setActions(this::restartGame);

        GameLoop loop = new GameLoop(this::tick, alpha -> renderer.render(gc, session.getWorld(),
                camera, session.getState() == GameSession.State.PAUSED ? 1.0 : alpha));

        stage.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
            if (!isFocused) {
                input.clear();
            }
        });
        stage.setOnCloseRequest(event -> loop.stop());
        stage.setTitle(GameConfig.TITLE + " - " + level.getDescriptor().name());
        stage.setResizable(false);
        stage.setScene(scene);
        stage.show();

        loop.start();
    }

    /** Un pas de 1/60 s : la pause se gère ici, car la boucle continue de tourner pendant l'arrêt. */
    private void tick(double dt) {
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
            renderer.updateAnimations(world, dt);
            updateCamera(world, dt);

            if (session.isEndScreenReady() && !endScreenShown) {
                showEndScreen();
            }
        }
        input.endTick();
    }

    private void togglePause() {
        if (session.pause()) {
            screens.show(pauseScreen);
            pauseScreen.controller().focusDefault();
        } else {
            resumeGame();
        }
    }

    private void resumeGame() {
        if (session.resume()) {
            screens.hide();
        }
    }

    private void restartGame() {
        session.restart();
        renderer.resetAnimations();
        snapCameraToPlayer();
        screens.hide();
        endScreenShown = false;
        input.clear();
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

    private void snapCameraToPlayer() {
        Player player = session.getWorld().getPlayer();
        camera.snapTo(player.getCenterX(), player.getCenterY());
    }

    private void showStartupError(String message, Exception cause) {
        System.err.println(message + " : " + cause.getMessage());
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(GameConfig.TITLE);
        alert.setHeaderText(message);
        alert.setContentText(cause.getMessage());
        alert.showAndWait();
    }
}
