package io.github.raherinjaka.platformer.render;

import io.github.raherinjaka.platformer.GameConfig;
import java.io.IOException;
import java.io.UncheckedIOException;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;

/**
 * Fonds défilant moins vite que le niveau (parallaxe) : ciel et deux rangées de sapins en forêt,
 * rayon d'alvéoles dans la caverne. Entre les deux zones, le fond de caverne apparaît en fondu
 * (voir {@link ZoneBlend}).
 */
public final class BackgroundRenderer {

    private static final int SKY_SCROLL_DIVIDER = 10;
    private static final int FAR_SCROLL_DIVIDER = 5;
    private static final int NEAR_SCROLL_DIVIDER = 3;
    private static final int FAR_TOP = 84;
    private static final int NEAR_TOP = 128;

    /** La texture de la ruche défile au quart de la vitesse du niveau, les alvéoles à la moitié. */
    private static final int CAVE_TEXTURE_DIVIDER = 4;
    private static final int CAVE_CELL_DIVIDER = 2;
    private static final Color CAVE_BASE = Color.web("#3b1d0b");
    private static final double CAVE_CELL_OPACITY = 0.42;
    private static final Color CAVE_SHADE = Color.rgb(0, 0, 0, 0.28);
    /** Plus sombre au plafond et au sol qu'au milieu, pour donner de la profondeur. */
    private static final LinearGradient CAVE_DEPTH = new LinearGradient(
            0, 0, 0, GameConfig.VIEW_HEIGHT, false, CycleMethod.NO_CYCLE,
            new Stop(0.0, Color.rgb(0, 0, 0, 0.55)),
            new Stop(0.5, Color.rgb(0, 0, 0, 0.10)),
            new Stop(1.0, Color.rgb(0, 0, 0, 0.40)));

    private final SpriteSheet sky = load(DecorAtlas.SKY);
    private final SpriteSheet forest = load(DecorAtlas.FOREST);
    private final SpriteSheet hive = load(DecorAtlas.HIVE_SHEET);
    private final WritableImage cell = createCell();

    /**
     * @param camY      défilement vertical du fond (0 pour un niveau de la hauteur de l'écran)
     * @param cavern    part de fond de caverne, de 0 (forêt) à 1 (caverne) ; voir {@link ZoneBlend}
     */
    public void render(GraphicsContext gc, int camX, int camY, double cavern) {
        if (cavern < 1.0) {
            drawLayer(gc, sky, DecorAtlas.SKY_LAYER, camX / SKY_SCROLL_DIVIDER, -camY / SKY_SCROLL_DIVIDER);
            drawLayer(gc, forest, DecorAtlas.FOREST_FAR, camX / FAR_SCROLL_DIVIDER,
                    FAR_TOP - camY / FAR_SCROLL_DIVIDER);
            drawLayer(gc, forest, DecorAtlas.FOREST_NEAR, camX / NEAR_SCROLL_DIVIDER,
                    NEAR_TOP - camY / NEAR_SCROLL_DIVIDER);
        }
        if (cavern > 0.0) {
            drawCavern(gc, camX, camY, Math.min(1.0, cavern));
        }
    }

    /** Fond de ruche : texture sombre, alvéoles en réseau, puis ombre plus forte en haut et en bas. */
    private void drawCavern(GraphicsContext gc, int camX, int camY, double amount) {
        gc.save();
        gc.setGlobalAlpha(amount);
        gc.setFill(CAVE_BASE);
        gc.fillRect(0, 0, GameConfig.VIEW_WIDTH, GameConfig.VIEW_HEIGHT);

        DecorAtlas.Region texture = DecorAtlas.CAVE_TEXTURE;
        int textureX = Math.floorMod(camX / CAVE_TEXTURE_DIVIDER, texture.width());
        int textureY = Math.floorMod(camY / CAVE_TEXTURE_DIVIDER, texture.height());
        for (int y = -textureY; y < GameConfig.VIEW_HEIGHT; y += texture.height()) {
            for (int x = -textureX; x < GameConfig.VIEW_WIDTH; x += texture.width()) {
                hive.drawRegion(gc, texture.x(), texture.y(), texture.width(), texture.height(), x, y);
            }
        }
        gc.setFill(CAVE_SHADE);
        gc.fillRect(0, 0, GameConfig.VIEW_WIDTH, GameConfig.VIEW_HEIGHT);

        gc.setGlobalAlpha(amount * CAVE_CELL_OPACITY);
        int scrollX = camX / CAVE_CELL_DIVIDER;
        int scrollY = camY / CAVE_CELL_DIVIDER;
        int firstRow = Math.floorDiv(scrollY, HexPattern.ROW_PITCH) - 1;
        for (int row = firstRow; HexPattern.cellY(row) - scrollY < GameConfig.VIEW_HEIGHT; row++) {
            int y = HexPattern.cellY(row) - scrollY;
            int firstIndex = Math.floorDiv(scrollX, HexPattern.CELL_WIDTH) - 1;
            for (int index = firstIndex; HexPattern.cellX(row, index) - scrollX < GameConfig.VIEW_WIDTH; index++) {
                gc.drawImage(cell, HexPattern.cellX(row, index) - scrollX, y);
            }
        }

        gc.setGlobalAlpha(amount);
        gc.setFill(CAVE_DEPTH);
        gc.fillRect(0, 0, GameConfig.VIEW_WIDTH, GameConfig.VIEW_HEIGHT);
        gc.restore();
    }

    /** Répète la bande en miroir une fois sur deux : les raccords sont invisibles. */
    private static void drawLayer(GraphicsContext gc, SpriteSheet sheet, DecorAtlas.Region r, int scroll, int y) {
        int index = Math.floorDiv(scroll, r.width());
        for (int x = -Math.floorMod(scroll, r.width()); x < GameConfig.VIEW_WIDTH; x += r.width(), index++) {
            sheet.drawRegion(gc, r.x(), r.y(), r.width(), r.height(), x, y, Math.floorMod(index, 2) == 1);
        }
    }

    private static WritableImage createCell() {
        WritableImage image = new WritableImage(HexPattern.CELL_WIDTH, HexPattern.CELL_HEIGHT);
        image.getPixelWriter().setPixels(0, 0, HexPattern.CELL_WIDTH, HexPattern.CELL_HEIGHT,
                PixelFormat.getIntArgbInstance(), HexPattern.cellPixels(), 0, HexPattern.CELL_WIDTH);
        return image;
    }

    private static SpriteSheet load(String path) {
        try {
            return SpriteSheet.load(path, GameConfig.TILE_SIZE, GameConfig.TILE_SIZE);
        } catch (IOException e) {
            throw new UncheckedIOException("Fond introuvable : " + path, e);
        }
    }
}
