package io.github.raherinjaka.platformer.render;

import io.github.raherinjaka.platformer.GameConfig;
import java.io.IOException;
import java.io.UncheckedIOException;
import javafx.scene.canvas.GraphicsContext;

/** Ciel et deux rangées de sapins défilant moins vite que le niveau (parallaxe). */
public final class BackgroundRenderer {

    private static final int SKY_SCROLL_DIVIDER = 10;
    private static final int FAR_SCROLL_DIVIDER = 5;
    private static final int NEAR_SCROLL_DIVIDER = 3;
    private static final int FAR_TOP = 84;
    private static final int NEAR_TOP = 128;

    private final SpriteSheet sky = load(DecorAtlas.SKY);
    private final SpriteSheet forest = load(DecorAtlas.FOREST);

    public void render(GraphicsContext gc, int camX) {
        drawLayer(gc, sky, DecorAtlas.SKY_LAYER, camX / SKY_SCROLL_DIVIDER, 0);
        drawLayer(gc, forest, DecorAtlas.FOREST_FAR, camX / FAR_SCROLL_DIVIDER, FAR_TOP);
        drawLayer(gc, forest, DecorAtlas.FOREST_NEAR, camX / NEAR_SCROLL_DIVIDER, NEAR_TOP);
    }

    /** Répète la bande en miroir une fois sur deux : les raccords sont invisibles. */
    private static void drawLayer(GraphicsContext gc, SpriteSheet sheet, DecorAtlas.Region r, int scroll, int y) {
        int index = Math.floorDiv(scroll, r.width());
        for (int x = -Math.floorMod(scroll, r.width()); x < GameConfig.VIEW_WIDTH; x += r.width(), index++) {
            sheet.drawRegion(gc, r.x(), r.y(), r.width(), r.height(), x, y, Math.floorMod(index, 2) == 1);
        }
    }

    private static SpriteSheet load(String path) {
        try {
            return SpriteSheet.load(path, GameConfig.TILE_SIZE, GameConfig.TILE_SIZE);
        } catch (IOException e) {
            throw new UncheckedIOException("Fond introuvable : " + path, e);
        }
    }
}
