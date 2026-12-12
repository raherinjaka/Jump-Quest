package io.github.raherinjaka.platformer.render;

import io.github.raherinjaka.platformer.GameConfig;
import io.github.raherinjaka.platformer.engine.Camera;
import io.github.raherinjaka.platformer.model.Arrow;
import io.github.raherinjaka.platformer.model.Coin;
import io.github.raherinjaka.platformer.model.GameEvent;
import io.github.raherinjaka.platformer.model.Player;
import io.github.raherinjaka.platformer.model.PlayerState;
import io.github.raherinjaka.platformer.model.World;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;

/**
 * Rendu complet du monde (fond, tuiles, décors, joueur animé, informations provisoires).
 * Les positions sont arrondies à l'entier en coordonnées logiques (384x216).
 */
public final class WorldRenderer {

    private static final String PLAYER_SPRITES_PATH = "/sprites/player.png";
    private static final int PLAYER_COLOR_KEY_MAGENTA = 0xFF00FF;

    /** Zone de la flèche seule dans player.png (case colonne 5, ligne 3). */
    private static final int ARROW_SHEET_X = 83;
    private static final int ARROW_SHEET_Y = 51;

    private static final Animation.Frame SHOOT_STANDING = new Animation.Frame(0, 1);
    private static final Animation.Frame SHOOT_AIRBORNE = new Animation.Frame(5, 2);
    /** Frame de course vers frame de tir ayant les mêmes jambes : la foulée ne saute pas. */
    private static final Map<Animation.Frame, Animation.Frame> SHOOT_RUNNING = Map.of(
            new Animation.Frame(2, 0), new Animation.Frame(0, 2),
            new Animation.Frame(3, 0), new Animation.Frame(1, 2),
            new Animation.Frame(4, 0), new Animation.Frame(2, 2),
            new Animation.Frame(1, 0), new Animation.Frame(5, 1));

    private static final String COIN_SPRITES_PATH = "/sprites/coin.png";
    /** Durée de l'éclat affiché à l'endroit d'une pièce ramassée (secondes). */
    private static final double SPARKLE_DURATION = 0.25;
    private static final Color SPARKLE_COLOR = Color.web("#fef9c3");
    /** Demi-période du clignotement pendant l'invincibilité (secondes). */
    private static final double BLINK_INTERVAL = 0.08;
    /** Laisse voir l'animation de mort avant d'afficher « Game Over » (secondes). */
    private static final double GAME_OVER_DELAY = 0.8;

    private static final Color SKY_TOP = Color.web("#5c94fc");
    private static final Color SKY_HORIZON = Color.web("#8ab4ff");
    private static final Color CLOUD_COLOR = Color.web("#f8fafc");
    private static final Color HUD_BG = Color.rgb(15, 23, 42, 0.65);

    private final TileRenderer tileRenderer = new TileRenderer();
    private final HudRenderer hudRenderer = new HudRenderer();
    private final EnemyRenderer enemyRenderer = new EnemyRenderer(hudRenderer);
    private final SpriteSheet coinSheet = loadCoinSheet();
    /** Toutes les pièces tournent en phase, comme dans les jeux de plateforme classiques. */
    private final Animation coinSpin = new Animation(0.12, true,
            new Animation.Frame(0, 0), new Animation.Frame(1, 0),
            new Animation.Frame(2, 0), new Animation.Frame(3, 0));
    private final List<Sparkle> sparkles = new ArrayList<>();
    private final SpriteSheet playerSheet;
    private final Animator<PlayerState> playerAnimator;
    private double timeSinceGameOver;

    public WorldRenderer() {
        this.playerSheet = loadPlayerSheet();
        this.playerAnimator = createPlayerAnimator();
    }

    /** Met à jour les animations à pas fixe (appelé depuis le tick logique). */
    public void updateAnimations(World world, double dt) {
        Objects.requireNonNull(world, "world requis");
        playerAnimator.update(world.getPlayer().getState(), dt);
        coinSpin.update(dt);
        enemyRenderer.update(world, dt);
        timeSinceGameOver = world.isGameOver() ? timeSinceGameOver + dt : 0.0;

        sparkles.forEach(sparkle -> sparkle.age += dt);
        sparkles.removeIf(sparkle -> sparkle.age >= SPARKLE_DURATION);
        for (GameEvent event : world.getEvents()) {
            if (event.type() == GameEvent.Type.COIN_COLLECTED) {
                sparkles.add(new Sparkle((int) event.x(), (int) event.y()));
            }
        }
    }

    public void resetAnimations() {
        playerAnimator.reset();
        coinSpin.reset();
        enemyRenderer.reset();
        sparkles.clear();
        timeSinceGameOver = 0.0;
    }

    public void render(GraphicsContext gc, World world, Camera camera, double alpha) {
        Objects.requireNonNull(gc, "gc requis");
        Objects.requireNonNull(world, "world requis");
        Objects.requireNonNull(camera, "camera requise");

        int camX = camera.renderX(alpha);
        int camY = camera.renderY(alpha);

        gc.save();
        gc.setImageSmoothing(false);
        gc.scale(GameConfig.SCALE, GameConfig.SCALE);

        drawSkyAndClouds(gc, camX);
        tileRenderer.render(gc, world.getLevel(), camX, camY,
                camera.getViewWidth(), camera.getViewHeight());
        tileRenderer.renderDecorations(gc, world.getLevel(), camX, camY,
                camera.getViewWidth(), camera.getViewHeight());
        drawCoins(gc, world, camX, camY);
        enemyRenderer.draw(gc, world, camX, camY, alpha);
        drawPlayer(gc, world.getPlayer(), camX, camY, alpha);
        drawArrows(gc, world, camX, camY, alpha);
        drawSparkles(gc, camX, camY);
        enemyRenderer.drawDefeats(gc, camX, camY);
        hudRenderer.render(gc, world);
        drawEndMessage(gc, world);

        gc.restore();
    }

    private static SpriteSheet loadPlayerSheet() {
        try {
            return SpriteSheet.loadWithColorKey(
                    PLAYER_SPRITES_PATH,
                    GameConfig.TILE_SIZE,
                    GameConfig.TILE_SIZE,
                    PLAYER_COLOR_KEY_MAGENTA);
        } catch (IOException e) {
            System.out.println("Info : " + PLAYER_SPRITES_PATH + " absent, rendu carré utilisé.");
            return null;
        }
    }

    private static Animator<PlayerState> createPlayerAnimator() {
        Animator<PlayerState> animator = new Animator<>(PlayerState.IDLE);
        animator.register(PlayerState.IDLE,
                new Animation(0.25, true, new Animation.Frame(0, 0)));
        animator.register(PlayerState.RUN,
                new Animation(0.11, true,
                        new Animation.Frame(2, 0),
                        new Animation.Frame(3, 0),
                        new Animation.Frame(4, 0),
                        new Animation.Frame(1, 0)));
        animator.register(PlayerState.JUMP,
                new Animation(0.20, false, new Animation.Frame(5, 0)));
        animator.register(PlayerState.FALL,
                new Animation(0.20, false, new Animation.Frame(1, 0)));
        animator.register(PlayerState.HURT,
                new Animation(0.20, false, new Animation.Frame(0, 3)));
        animator.register(PlayerState.DEAD,
                new Animation(0.30, false,
                        new Animation.Frame(0, 3),
                        new Animation.Frame(3, 3)));
        return animator;
    }

    private void drawSkyAndClouds(GraphicsContext gc, int camX) {
        gc.setFill(SKY_TOP);
        gc.fillRect(0, 0, GameConfig.VIEW_WIDTH, GameConfig.VIEW_HEIGHT);

        gc.setFill(SKY_HORIZON);
        gc.fillRect(0, GameConfig.VIEW_HEIGHT - 64, GameConfig.VIEW_WIDTH, 64);

        // Nuages parallax simples à 25 % de la vitesse caméra
        gc.setFill(CLOUD_COLOR);
        int parallaxX = camX / 4;
        int period = 140;
        for (int baseX = -period; baseX < GameConfig.VIEW_WIDTH + period; baseX += period) {
            int cx = baseX - (parallaxX % period);
            int cy = 24 + Math.abs((baseX / period) % 2) * 18;
            gc.fillRect(cx, cy + 4, 28, 8);
            gc.fillRect(cx + 6, cy, 16, 12);
        }
    }

    private void drawPlayer(GraphicsContext gc, Player player, int camX, int camY, double alpha) {
        int px = (int) Math.round(player.interpolatedX(alpha)) - camX;
        int py = (int) Math.round(player.interpolatedY(alpha)) - camY;

        // Clignotement : le joueur est masqué un intervalle sur deux.
        if (player.isInvincible() && (int) (player.getInvincibilityLeft() / BLINK_INTERVAL) % 2 == 1) {
            return;
        }

        if (playerSheet != null) {
            Animation.Frame frame = playerFrame(player);
            int spriteX = px - (playerSheet.getTileWidth() - player.getWidth()) / 2;
            int spriteY = py - (playerSheet.getTileHeight() - player.getHeight());
            boolean flipX = !player.isFacingRight();
            playerSheet.drawTile(gc, frame.col(), frame.row(), spriteX, spriteY, flipX);
            return;
        }

        int w = player.getWidth();
        int h = player.getHeight();
        gc.setFill(Color.web("#1f2937"));
        gc.fillRect(px, py, w, h);

        gc.setFill(Color.web("#38bdf8"));
        gc.fillRect(px + 1, py + 1, w - 2, h - 2);

        gc.setFill(Color.WHITE);
        int eyeX = player.isFacingRight() ? px + w - 4 : px + 2;
        gc.fillRect(eyeX, py + 4, 2, 3);
    }

    /** Frame à afficher : l'animation de déplacement, ou sa variante arc tendu pendant un tir. */
    private Animation.Frame playerFrame(Player player) {
        Animation.Frame movement = playerAnimator.currentFrame();
        if (!player.isShooting() || player.getState() == PlayerState.HURT) {
            return movement;
        }
        return switch (player.getState()) {
            case JUMP, FALL -> SHOOT_AIRBORNE;
            case RUN -> SHOOT_RUNNING.getOrDefault(movement, SHOOT_STANDING);
            default -> SHOOT_STANDING;
        };
    }

    private void drawArrows(GraphicsContext gc, World world, int camX, int camY, double alpha) {
        for (Arrow arrow : world.getArrows()) {
            int ax = (int) Math.round(arrow.interpolatedX(alpha)) - camX;
            int ay = (int) Math.round(arrow.interpolatedY(alpha)) - camY;
            if (playerSheet != null) {
                playerSheet.drawRegion(gc, ARROW_SHEET_X, ARROW_SHEET_Y, Arrow.WIDTH, Arrow.HEIGHT,
                        ax, ay, !arrow.isFacingRight());
            } else {
                gc.setFill(Color.web("#1f2937"));
                gc.fillRect(ax, ay + 2, Arrow.WIDTH, 1);
            }
        }
    }

    private void drawCoins(GraphicsContext gc, World world, int camX, int camY) {
        Animation.Frame frame = coinSpin.currentFrame();
        for (Coin coin : world.getCoins()) {
            int x = (int) coin.getX() - camX;
            int y = (int) coin.getY() - camY;
            if (coin.isCollected() || x <= -GameConfig.TILE_SIZE || x >= GameConfig.VIEW_WIDTH) {
                continue;
            }
            if (coinSheet != null) {
                coinSheet.drawTile(gc, frame.col(), frame.row(), x, y);
            } else {
                gc.setFill(Color.web("#fbbf24"));
                gc.fillOval(x + 3, y + 2, 10, 12);
            }
        }
    }

    /** Quatre points qui s'écartent du centre de la pièce. */
    private void drawSparkles(GraphicsContext gc, int camX, int camY) {
        gc.setFill(SPARKLE_COLOR);
        for (Sparkle sparkle : sparkles) {
            int radius = 3 + (int) (sparkle.age / SPARKLE_DURATION * 6);
            int cx = sparkle.x + GameConfig.TILE_SIZE / 2 - camX;
            int cy = sparkle.y + GameConfig.TILE_SIZE / 2 - camY;
            gc.fillRect(cx - radius, cy - 1, 2, 2);
            gc.fillRect(cx + radius - 2, cy - 1, 2, 2);
            gc.fillRect(cx - 1, cy - radius, 2, 2);
            gc.fillRect(cx - 1, cy + radius - 2, 2, 2);
        }
    }

    private static SpriteSheet loadCoinSheet() {
        try {
            return SpriteSheet.load(COIN_SPRITES_PATH, GameConfig.TILE_SIZE, GameConfig.TILE_SIZE);
        } catch (IOException e) {
            System.out.println("Info : " + COIN_SPRITES_PATH + " absent, rendu vectoriel utilisé.");
            return null;
        }
    }

    /** Messages provisoires, remplacés par les écrans de fin à l'étape 6. */
    private void drawEndMessage(GraphicsContext gc, World world) {
        if (world.isLevelCompleted()) {
            drawMessage(gc, "VICTOIRE ! Arrivee atteinte (" + world.getDistanceMeters() + " m)");
        } else if (world.isGameOver() && timeSinceGameOver >= GAME_OVER_DELAY) {
            drawMessage(gc, "GAME OVER - " + world.getDistanceMeters() + " m parcourus");
        }
    }

    private void drawMessage(GraphicsContext gc, String title) {
        gc.setFill(HUD_BG);
        gc.fillRect(62, 76, 260, 44);

        gc.setFill(Color.web("#fde047"));
        gc.setFont(Font.font("Monospaced", 12));
        gc.fillText(title, 72, 95);

        gc.setFill(Color.WHITE);
        gc.setFont(Font.font("Monospaced", 9));
        gc.fillText("Appuie sur R pour recommencer", 112, 111);
    }

    /** Éclat en cours après le ramassage d'une pièce. */
    private static final class Sparkle {
        private final int x;
        private final int y;
        private double age;

        private Sparkle(int x, int y) {
            this.x = x;
            this.y = y;
        }
    }
}
