package io.github.raherinjaka.platformer;

import io.github.raherinjaka.platformer.engine.Camera;
import io.github.raherinjaka.platformer.engine.GameLoop;
import io.github.raherinjaka.platformer.engine.InputHandler;
import io.github.raherinjaka.platformer.model.GameEvent;
import io.github.raherinjaka.platformer.model.Player;
import io.github.raherinjaka.platformer.model.World;
import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.model.level.LevelRegistry;
import io.github.raherinjaka.platformer.model.level.TextLevelLoader;
import io.github.raherinjaka.platformer.render.WorldRenderer;
import java.io.IOException;
import javafx.application.Application;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Alert;
import javafx.scene.input.KeyCode;
import javafx.stage.Stage;

/** Fenêtre principale. Étape 3 : monde chargé depuis un fichier, collisions AABB, caméra et distance. */
public final class App extends Application {

    @Override
    public void start(Stage stage) {
        Level level;
        try {
            level = new TextLevelLoader(GameConfig.TILE_SIZE).load(LevelRegistry.defaultLevel());
        } catch (IOException e) {
            showStartupError("Impossible de charger le niveau par défaut", e);
            return;
        }

        Canvas canvas = new Canvas(GameConfig.WINDOW_WIDTH, GameConfig.WINDOW_HEIGHT);
        GraphicsContext gc = canvas.getGraphicsContext2D();
        Scene scene = new Scene(new Group(canvas));

        InputHandler input = new InputHandler(scene);
        World world = new World(level);
        Camera camera = new Camera(
                GameConfig.VIEW_WIDTH,
                GameConfig.VIEW_HEIGHT,
                level.getWidthPixels(),
                level.getHeightPixels());
        camera.snapTo(world.getPlayer().getCenterX(), world.getPlayer().getCenterY());

        WorldRenderer renderer = new WorldRenderer();

        GameLoop loop = new GameLoop(
                dt -> updateWorld(dt, input, world, camera, renderer),
                alpha -> renderer.render(gc, world, camera, alpha));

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

    private void updateWorld(double dt, InputHandler input, World world, Camera camera, WorldRenderer renderer) {
        if (input.isJustPressed(KeyCode.R)) {
            world.reset();
            renderer.resetAnimations();
            camera.snapTo(world.getPlayer().getCenterX(), world.getPlayer().getCenterY());
            input.endTick();
            return;
        }

        boolean moveLeft = input.isDown(KeyCode.LEFT);
        boolean moveRight = input.isDown(KeyCode.RIGHT);
        boolean jumpPressed = input.isJustPressed(KeyCode.SPACE);

        boolean shootPressed = input.isJustPressed(KeyCode.X);

        world.update(dt, moveLeft, moveRight, jumpPressed, shootPressed);
        renderer.updateAnimations(world, dt);

        Player player = world.getPlayer();
        boolean respawned = !world.isGameOver() && world.getEvents().stream()
                .anyMatch(event -> event.type() == GameEvent.Type.LIFE_LOST);
        if (respawned) {
            camera.snapTo(player.getCenterX(), player.getCenterY());
        } else {
            camera.update(dt, player.getCenterX(), player.getCenterY());
        }

        input.endTick();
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