package io.github.raherinjaka.platformer.render;

import io.github.raherinjaka.platformer.GameConfig;
import io.github.raherinjaka.platformer.model.Arrow;
import io.github.raherinjaka.platformer.model.Player;
import io.github.raherinjaka.platformer.model.World;
import java.io.IOException;
import java.util.Objects;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

/**
 * HUD en pixel art : pièces et diamants à gauche, vies au centre, distance à droite.
 * Les chiffres sont des matrices 5 x 7, donc parfaitement nets après agrandissement.
 */
public final class HudRenderer {

    private static final int MARGIN = 6;
    private static final int GLYPH_WIDTH = 5;
    private static final int ADVANCE = GLYPH_WIDTH + 1;
    private static final int BAR_WIDTH = 60;
    /** Position du compteur de diamants, après la place prise par "x000/000". */
    private static final int DIAMOND_X = MARGIN + 80;
    private static final long BOUNCE_NANOS = 200_000_000L;
    private static final int BOUNCE_HEIGHT = 3;

    private static final Color TEXT = Color.web("#ffffff");
    private static final Color SHADOW = Color.web("#0f172a");
    private static final Color BAR_FILL = Color.web("#fde047");
    /** Ligne du carquois, sous les pièces. */
    private static final int ARROW_ROW_Y = MARGIN + 18;
    /** Zone de la flèche dans player.png. */
    private static final int ARROW_SHEET_X = 83;
    private static final int ARROW_SHEET_Y = 51;

    private static final String CHARS = "0123456789x/m+";
    /** Une ligne par rangée de pixels ; le bit de poids fort est à gauche. */
    private static final int[][] GLYPHS = {
        {0b01110, 0b10001, 0b10011, 0b10101, 0b11001, 0b10001, 0b01110},
        {0b00100, 0b01100, 0b00100, 0b00100, 0b00100, 0b00100, 0b01110},
        {0b01110, 0b10001, 0b00001, 0b00110, 0b01000, 0b10000, 0b11111},
        {0b11110, 0b00001, 0b00001, 0b01110, 0b00001, 0b00001, 0b11110},
        {0b00010, 0b00110, 0b01010, 0b10010, 0b11111, 0b00010, 0b00010},
        {0b11111, 0b10000, 0b11110, 0b00001, 0b00001, 0b10001, 0b01110},
        {0b00110, 0b01000, 0b10000, 0b11110, 0b10001, 0b10001, 0b01110},
        {0b11111, 0b00001, 0b00010, 0b00100, 0b01000, 0b01000, 0b01000},
        {0b01110, 0b10001, 0b10001, 0b01110, 0b10001, 0b10001, 0b01110},
        {0b01110, 0b10001, 0b10001, 0b01111, 0b00001, 0b00010, 0b01100},
        {0b00000, 0b00000, 0b10001, 0b01010, 0b00100, 0b01010, 0b10001},
        {0b00001, 0b00001, 0b00010, 0b00100, 0b01000, 0b10000, 0b10000},
        {0b00000, 0b00000, 0b11010, 0b10101, 0b10101, 0b10101, 0b10101},
        {0b00000, 0b00100, 0b00100, 0b11111, 0b00100, 0b00100, 0b00000},
    };

    private final SpriteSheet coinSheet;
    private final SpriteSheet diamondSheet;

    private final SpriteSheet heartSheet;
    private final SpriteSheet arrowSheet;

    private int lastCoins;
    private long bounceStart;
    private boolean bouncing;

    public HudRenderer() {
        this.coinSheet = loadIcon("/sprites/coin.png");
        this.diamondSheet = loadIcon("/sprites/diamond.png");
        this.heartSheet = loadIcon("/sprites/heart.png");
        this.arrowSheet = loadArrowSheet();
    }

    /** Dessine le HUD en coordonnées logiques (384 x 216). */
    public void render(GraphicsContext gc, World world) {
        Objects.requireNonNull(gc, "gc requis");
        Objects.requireNonNull(world, "world requis");

        int coins = world.getScore().getCoins();
        drawCounter(gc, coinSheet, MARGIN, MARGIN - bounceOffset(coins),
                String.format("x%03d/%03d", coins, world.getCoinsAvailable()));
        drawCounter(gc, diamondSheet, DIAMOND_X, MARGIN,
                String.format("x%02d", world.getScore().getDiamonds()));
        drawLives(gc, world.getPlayer().getLives());
        drawQuiver(gc, world.getPlayer());
        drawDistance(gc, world.getDistanceMeters(), world.getLevel().getTargetDistanceMeters());
    }

    /** Un cœur plein par vie restante, un cœur vide par vie perdue. */
    private void drawLives(GraphicsContext gc, int lives) {
        if (heartSheet == null) {
            return;
        }
        int x = (GameConfig.VIEW_WIDTH - Player.MAX_LIVES * GameConfig.TILE_SIZE) / 2;
        for (int i = 0; i < Player.MAX_LIVES; i++) {
            heartSheet.drawTile(gc, i < lives ? 0 : 1, 0, x + i * GameConfig.TILE_SIZE, MARGIN);
        }
    }

    /** Flèches restantes ; carquois vide, affiche aussi la progression vers la recharge. */
    private void drawQuiver(GraphicsContext gc, Player player) {
        if (arrowSheet != null) {
            arrowSheet.drawRegion(gc, ARROW_SHEET_X, ARROW_SHEET_Y, Arrow.WIDTH, Arrow.HEIGHT,
                    MARGIN + 3, ARROW_ROW_Y + 1);
        }
        String text = String.format("x%02d", player.getArrowCount());
        if (player.getArrowCount() == 0) {
            text += String.format("  %d/%d", player.getRefillProgress(), Player.COINS_PER_REFILL);
        }
        drawText(gc, text, MARGIN + 19, ARROW_ROW_Y);
    }

    private static SpriteSheet loadArrowSheet() {
        try {
            return SpriteSheet.loadWithColorKey("/sprites/player.png",
                    GameConfig.TILE_SIZE, GameConfig.TILE_SIZE, 0xFF00FF);
        } catch (IOException e) {
            System.out.println("Info : icône de flèche indisponible.");
            return null;
        }
    }

    private void drawDistance(GraphicsContext gc, int distance, int targetDistance) {
        String text = String.format("%03d/%03dm", distance, targetDistance);
        int right = GameConfig.VIEW_WIDTH - MARGIN;
        drawText(gc, text, right - text.length() * ADVANCE, MARGIN + 4);

        int barX = right - BAR_WIDTH;
        int barY = MARGIN + 14;
        double progress = targetDistance > 0 ? Math.min(1.0, distance / (double) targetDistance) : 0.0;
        gc.setFill(SHADOW);
        gc.fillRect(barX - 1, barY - 1, BAR_WIDTH + 2, 4);
        gc.setFill(BAR_FILL);
        gc.fillRect(barX, barY, (int) (BAR_WIDTH * progress), 2);
    }

    /** Hauteur du rebond en pixels : déclenché quand le nombre de pièces augmente. */
    private int bounceOffset(int coins) {
        long now = System.nanoTime();
        if (coins > lastCoins) {
            bounceStart = now;
            bouncing = true;
        } else if (coins < lastCoins) {
            bouncing = false; // partie recommencée
        }
        lastCoins = coins;

        if (!bouncing) {
            return 0;
        }
        long elapsed = now - bounceStart;
        if (elapsed >= BOUNCE_NANOS) {
            bouncing = false;
            return 0;
        }
        return (int) Math.round(Math.sin(Math.PI * elapsed / BOUNCE_NANOS) * BOUNCE_HEIGHT);
    }

    private void drawCounter(GraphicsContext gc, SpriteSheet icon, int x, int y, String text) {
        if (icon != null) {
            icon.drawTile(gc, 0, 0, x, y);
        }
        drawText(gc, text, x + 19, y + 4);
    }

    /** Écrit avec une ombre d'un pixel pour rester lisible sur le ciel comme sur la terre. */
    void drawText(GraphicsContext gc, String text, int x, int y) {
        drawGlyphs(gc, text, x + 1, y + 1, SHADOW);
        drawGlyphs(gc, text, x, y, TEXT);
    }

    private void drawGlyphs(GraphicsContext gc, String text, int x, int y, Color color) {
        gc.setFill(color);
        for (int i = 0; i < text.length(); i++) {
            int index = CHARS.indexOf(text.charAt(i));
            if (index < 0) {
                continue;
            }
            int[] rows = GLYPHS[index];
            for (int row = 0; row < rows.length; row++) {
                for (int col = 0; col < GLYPH_WIDTH; col++) {
                    if ((rows[row] & (1 << (GLYPH_WIDTH - 1 - col))) != 0) {
                        gc.fillRect(x + i * ADVANCE + col, y + row, 1, 1);
                    }
                }
            }
        }
    }

    private static SpriteSheet loadIcon(String path) {
        try {
            return SpriteSheet.load(path, GameConfig.TILE_SIZE, GameConfig.TILE_SIZE);
        } catch (IOException e) {
            System.out.println("Info : " + path + " absent, icône du HUD masquée.");
            return null;
        }
    }
}