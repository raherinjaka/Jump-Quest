package io.github.raherinjaka.platformer;

import javafx.application.Application;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.stage.Stage;

/** Fenêtre principale. Pour l'instant : un décor de test. */
public final class App extends Application {

    private static final int TILE = 16;

    @Override
    public void start(Stage stage) {
        Canvas canvas = new Canvas(GameConfig.WINDOW_WIDTH, GameConfig.WINDOW_HEIGHT);
        drawTestScene(canvas.getGraphicsContext2D());

        stage.setTitle(GameConfig.TITLE);
        stage.setResizable(false);
        stage.setScene(new Scene(new Group(canvas)));
        stage.show();
    }

    private void drawTestScene(GraphicsContext gc) {
        gc.setImageSmoothing(false);
        // On dessine en coordonnées logiques (384x216), JavaFX agrandit par SCALE.
        gc.scale(GameConfig.SCALE, GameConfig.SCALE);

        gc.setFill(Color.web("#5c94fc"));
        gc.fillRect(0, 0, GameConfig.VIEW_WIDTH, GameConfig.VIEW_HEIGHT);

        int groundTop = GameConfig.VIEW_HEIGHT - 3 * TILE;
        for (int x = 0; x < GameConfig.VIEW_WIDTH; x += TILE) {
            for (int y = groundTop; y < GameConfig.VIEW_HEIGHT; y += TILE) {
                boolean alt = ((x / TILE) + (y / TILE)) % 2 == 0;
                gc.setFill(alt ? Color.web("#c84c0c") : Color.web("#e08040"));
                gc.fillRect(x, y, TILE, TILE);
            }
        }

        gc.setFill(Color.WHITE);
        gc.setFont(Font.font("Monospaced", 10));
        gc.fillText("Étape 1 OK : JavaFX " + System.getProperty("javafx.runtime.version"), 8, 16);
    }
}