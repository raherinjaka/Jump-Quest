package io.github.raherinjaka.platformer.render;

import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.PixelReader;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;

/**
 * Découpage en grille régulière d'une planche de sprites ou d'un tileset PNG.
 * Supporte optionnellement le remplacement d'une couleur de fond exacte par de la transparence.
 */
public final class SpriteSheet {

    private final Image image;
    private final int tileWidth;
    private final int tileHeight;
    private final int columns;
    private final int rows;

    private SpriteSheet(Image image, int tileWidth, int tileHeight) {
        this.image = Objects.requireNonNull(image, "image requise");
        if (tileWidth <= 0 || tileHeight <= 0) {
            throw new IllegalArgumentException("Dimensions tuile invalides : " + tileWidth + "x" + tileHeight);
        }
        this.tileWidth = tileWidth;
        this.tileHeight = tileHeight;
        this.columns = Math.max(1, (int) (image.getWidth() / tileWidth));
        this.rows = Math.max(1, (int) (image.getHeight() / tileHeight));
    }

    /** Charge un PNG en conservant sa transparence native. */
    public static SpriteSheet load(String resourcePath, int tileWidth, int tileHeight) throws IOException {
        Image loaded = loadRawImage(resourcePath);
        return new SpriteSheet(loaded, tileWidth, tileHeight);
    }

    /**
     * Charge un PNG et rend transparente la couleur exacte {@code transparentRgb} (format 0xRRGGBB).
     */
    public static SpriteSheet loadWithColorKey(
            String resourcePath, int tileWidth, int tileHeight, int transparentRgb) throws IOException {
        Image source = loadRawImage(resourcePath);
        Image keyed = applyColorKey(source, transparentRgb & 0x00FFFFFF);
        return new SpriteSheet(keyed, tileWidth, tileHeight);
    }

    /** Dessine la tuile ({@code col}, {@code row}) à la position écran ({@code dx}, {@code dy}). */
    public void drawTile(GraphicsContext gc, int col, int row, double dx, double dy) {
        drawTile(gc, col, row, dx, dy, false);
    }

    /** Dessine la tuile ({@code col}, {@code row}) avec retournement horizontal optionnel. */
    public void drawTile(GraphicsContext gc, int col, int row, double dx, double dy, boolean flipX) {
        if (col < 0 || col >= columns || row < 0 || row >= rows) {
            throw new IllegalArgumentException(
                    "Index tuile hors grille (" + col + "," + row + "), grille=" + columns + "x" + rows);
        }
        double sx = col * (double) tileWidth;
        double sy = row * (double) tileHeight;
        if (flipX) {
            gc.drawImage(image, sx, sy, tileWidth, tileHeight,
                    dx + tileWidth, dy, -tileWidth, tileHeight);
        } else {
            drawRegion(gc, sx, sy, tileWidth, tileHeight, dx, dy);
        }
    }

    /** Dessine une zone rectangulaire arbitraire de la planche à la position écran ({@code dx}, {@code dy}). */
    public void drawRegion(GraphicsContext gc, double sx, double sy, double sw, double sh, double dx, double dy) {
        gc.drawImage(image, sx, sy, sw, sh, dx, dy, sw, sh);
    }

    /** Comme {@link #drawRegion}, avec retournement horizontal optionnel. */
    public void drawRegion(GraphicsContext gc, double sx, double sy, double sw, double sh,
            double dx, double dy, boolean flipX) {
        if (flipX) {
            gc.drawImage(image, sx, sy, sw, sh, dx + sw, dy, -sw, sh);
        } else {
            drawRegion(gc, sx, sy, sw, sh, dx, dy);
        }
    }

    public int getTileWidth() {
        return tileWidth;
    }

    public int getTileHeight() {
        return tileHeight;
    }

    public int getColumns() {
        return columns;
    }

    public int getRows() {
        return rows;
    }

    private static Image loadRawImage(String resourcePath) throws IOException {
        if (resourcePath == null || resourcePath.isBlank()) {
            throw new IllegalArgumentException("resourcePath requis");
        }
        try (InputStream stream = SpriteSheet.class.getResourceAsStream(resourcePath)) {
            if (stream == null) {
                throw new IOException("Ressource image introuvable : " + resourcePath);
            }
            Image image = new Image(stream);
            if (image.isError()) {
                throw new IOException("Erreur lecture image : " + resourcePath, image.getException());
            }
            return image;
        }
    }

    private static Image applyColorKey(Image source, int rgbKey) {
        int width = (int) source.getWidth();
        int height = (int) source.getHeight();
        int[] buffer = new int[width * height];

        PixelReader reader = source.getPixelReader();
        reader.getPixels(0, 0, width, height, PixelFormat.getIntArgbInstance(), buffer, 0, width);

        for (int i = 0; i < buffer.length; i++) {
            int argb = buffer[i];
            if ((argb & 0x00FFFFFF) == rgbKey) {
                buffer[i] = 0;
            }
        }

        WritableImage target = new WritableImage(width, height);
        PixelWriter writer = target.getPixelWriter();
        writer.setPixels(0, 0, width, height, PixelFormat.getIntArgbInstance(), buffer, 0, width);
        return target;
    }
}
