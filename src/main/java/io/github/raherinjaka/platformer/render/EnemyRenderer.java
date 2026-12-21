package io.github.raherinjaka.platformer.render;

import io.github.raherinjaka.platformer.GameConfig;
import io.github.raherinjaka.platformer.model.GameEvent;
import io.github.raherinjaka.platformer.model.World;
import io.github.raherinjaka.platformer.model.enemy.Enemy;
import io.github.raherinjaka.platformer.model.enemy.EnemyType;
import io.github.raherinjaka.platformer.model.enemy.WormBehavior;
import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

/** Dessine les ennemis, leur disparition et le gain de diamants au-dessus d'eux. */
final class EnemyRenderer {

    private record Look(
            SpriteSheet sheet,
            int cell,
            Animation walk,
            int footLine,
            int emergeRow,
            int emergeFrames,
            int attackRow,
            int attackFrames,
            int retreatRow,
            int retreatFrames,
            int jumpRow,
            int hitRow,
            boolean facesLeft,
            int flapFrames) { }

    private static final int FRAME = 18;
    /** Marge de clipping : la plus grande case des planches (abeille). */
    private static final int CULL_MARGIN = 64;
    private static final double BURST_FRAME_TIME = 0.09;
    private static final double POPUP_DURATION = 0.7;
    /** Silhouette blanche puis éclats (ligne 4 de la planche du gobelin). */
    private static final int BURST_ROW = 4;
    private static final int BURST_FRAMES = 4;
    /** Lignes de la planche du gobelin : attaque (4 frames, le coup est sur la 3e) et saut (5 frames). */
    private static final int GOBLIN_ATTACK_ROW = 2;
    private static final int ATTACK_FRAMES = 4;
    private static final int GOBLIN_JUMP_ROW = 5;
    /** Abeille : cases de 64 px, 4 frames de vol (ligne 0), de piqûre (ligne 1) et de coup reçu (ligne 2). */
    private static final int BEE_CELL = 64;
    private static final int BEE_FRAMES = 4;
    private static final int BEE_FLY_ROW = 0;
    private static final int BEE_ATTACK_ROW = 1;
    private static final int BEE_HIT_ROW = 2;
    /** Le corps de l'abeille est centré à y = 33 dans sa case ; boîte de 16 px → ligne 41. */
    private static final int BEE_FOOT_LINE = 41;
    /** Ver : cases de 32 px, sortie (ligne 0, 8 frames), attaque (ligne 1, 6 frames), rentrée (ligne 2, 8 frames). */
    private static final int WORM_CELL = 32;
    private static final int WORM_FOOT_LINE = 32;
    private static final int WORM_EMERGE_ROW = 0;
    private static final int WORM_EMERGE_FRAMES = 8;
    private static final int WORM_ATTACK_ROW = 1;
    private static final int WORM_ATTACK_FRAMES = 6;
    private static final int WORM_RETREAT_ROW = 2;
    private static final int WORM_RETREAT_FRAMES = 8;
    private static final double FLAP_FRAME_TIME = 0.07;
    private static final double HIT_FRAME_TIME = 0.1;
    /** Clignotement pendant la pause après un coup. */
    private static final double BLINK_PERIOD = 0.06;
    private static final double BLINK_ALPHA = 0.45;

    private final Map<EnemyType, Look> looks = new EnumMap<>(EnemyType.class);
    /** Planche du sanglier (cases 48x32, voir {@link BoarAnimation}), {@code null} si absente. */
    private final SpriteSheet boarSheet;
    /** Planche de l'escargot (cases 48x32, voir {@link SnailAnimation}), {@code null} si absente. */
    private final SpriteSheet snailSheet;
    private final List<Defeat> defeats = new ArrayList<>();
    private final HudRenderer text;

    EnemyRenderer(HudRenderer text) {
        this.text = Objects.requireNonNull(text, "text requis");
        register(EnemyType.GOBLIN, "/sprites/goblin_sheet_1.png", 16, new Animation(0.14, true,
                new Animation.Frame(0, 1), new Animation.Frame(1, 1),
                new Animation.Frame(2, 1), new Animation.Frame(3, 1)),
                GOBLIN_ATTACK_ROW, GOBLIN_JUMP_ROW);
        registerFlyer(EnemyType.BEE, "/sprites/bee.png");
        registerWorm(EnemyType.WORM, "/sprites/worm.png");
        this.boarSheet = loadBoarSheet();
        this.snailSheet = loadSnailSheet();
    }

    void update(World world, double dt) {
        looks.values().forEach(look -> look.walk().update(dt));
        defeats.forEach(defeat -> defeat.age += dt);
        defeats.removeIf(defeat -> defeat.age >= POPUP_DURATION);
        for (GameEvent event : world.getEvents()) {
            if (event.type() == GameEvent.Type.ENEMY_KILLED) {
                defeats.add(new Defeat((int) Math.round(event.x()), (int) Math.round(event.y()),
                        event.value(), event.enemyType(), event.facingRight()));
            }
        }
    }

    void reset() {
        looks.values().forEach(look -> look.walk().reset());
        defeats.clear();
    }

    void draw(GraphicsContext gc, World world, int camX, int camY, double alpha) {
        for (Enemy enemy : world.getEnemies()) {
            if (enemy.isHidden()) {
                continue;
            }
            int centerX = (int) Math.round(enemy.interpolatedX(alpha) + enemy.getWidth() / 2.0) - camX;
            int bottom = (int) Math.round(enemy.interpolatedY(alpha)) + enemy.getHeight() - camY;
            if (centerX < -CULL_MARGIN || centerX > GameConfig.VIEW_WIDTH + CULL_MARGIN) {
                continue;
            }
            if (enemy.getType() == EnemyType.BOAR && boarSheet != null) {
                drawBoar(gc, enemy, centerX, bottom);
                continue;
            }
            if (enemy.getType() == EnemyType.SNAIL && snailSheet != null) {
                drawSnail(gc, enemy, centerX, bottom);
                continue;
            }
            Look look = looks.get(enemy.getType());
            if (look == null) {
                gc.setFill(Color.web("#16a34a"));
                gc.fillRect(centerX - enemy.getWidth() / 2, bottom - enemy.getHeight(),
                        enemy.getWidth(), enemy.getHeight());
                continue;
            }
            Animation.Frame frame = frameOf(enemy, look);
            boolean blinkOff = enemy.isRecovering()
                    && (int) (enemy.getAge() / BLINK_PERIOD) % 2 == 0;
            if (blinkOff) {
                gc.setGlobalAlpha(BLINK_ALPHA);
            }
            look.sheet().drawTile(gc, frame.col(), frame.row(),
                    centerX - look.cell() / 2, bottom - look.footLine(),
                    enemy.isFacingRight() == look.facesLeft());
            if (blinkOff) {
                gc.setGlobalAlpha(1.0);
            }
        }
    }

    /** Le sanglier regarde vers la gauche dans sa planche : on la retourne quand il va vers la droite. */
    private void drawBoar(GraphicsContext gc, Enemy enemy, int centerX, int bottom) {
        BoarAnimation.Frame frame = BoarAnimation.frameOf(enemy);
        boarSheet.drawTile(gc, frame.col(), frame.row(),
                centerX - BoarAnimation.CELL_WIDTH / 2, bottom - BoarAnimation.FOOT_LINE,
                enemy.isFacingRight());
    }

    /**
     * L'escargot regarde vers la gauche dans sa planche : on la retourne quand il va vers la droite.
     * Il clignote pendant la pause qui suit un coup encaissé. Rentré dans sa coquille, il reste
     * dessiné (c'est seulement son corps qui devient intouchable).
     */
    private void drawSnail(GraphicsContext gc, Enemy enemy, int centerX, int bottom) {
        SnailAnimation.Frame frame = SnailAnimation.frameOf(enemy);
        boolean blinkOff = enemy.isRecovering()
                && (int) (enemy.getAge() / BLINK_PERIOD) % 2 == 0;
        if (blinkOff) {
            gc.setGlobalAlpha(BLINK_ALPHA);
        }
        snailSheet.drawTile(gc, frame.col(), frame.row(),
                centerX - SnailAnimation.CELL_WIDTH / 2, bottom - SnailAnimation.FOOT_LINE,
                enemy.isFacingRight());
        if (blinkOff) {
            gc.setGlobalAlpha(1.0);
        }
    }

    private static SpriteSheet loadSnailSheet() {
        try {
            return SpriteSheet.load(SnailAnimation.SHEET_PATH,
                    SnailAnimation.CELL_WIDTH, SnailAnimation.CELL_HEIGHT);
        } catch (IOException e) {
            System.out.println("Info : " + SnailAnimation.SHEET_PATH
                    + " absent, escargot dessiné en rectangle.");
            return null;
        }
    }

    private static SpriteSheet loadBoarSheet() {
        try {
            return SpriteSheet.load(BoarAnimation.SHEET_PATH,
                    BoarAnimation.CELL_WIDTH, BoarAnimation.CELL_HEIGHT);
        } catch (IOException e) {
            System.out.println("Info : " + BoarAnimation.SHEET_PATH
                    + " absent, sanglier dessiné en rectangle.");
            return null;
        }
    }

    private static Animation.Frame frameOf(Enemy enemy, Look look) {
        if (enemy.isRecovering() && look.hitRow() >= 0) {
            int col = (int) (enemy.getAge() / HIT_FRAME_TIME) % look.attackFrames();
            return new Animation.Frame(col, look.hitRow());
        }
        if (enemy.getAction() == Enemy.Action.EMERGE && look.emergeRow() >= 0) {
            int col = progressColumn(enemy.getActionTime(),
                    WormBehavior.DEFAULT_EMERGE_DURATION, look.emergeFrames());
            return new Animation.Frame(col, look.emergeRow());
        }
        if (enemy.getAction() == Enemy.Action.RETREAT && look.retreatRow() >= 0) {
            int col = progressColumn(enemy.getActionTime(),
                    WormBehavior.DEFAULT_RETREAT_DURATION, look.retreatFrames());
            return new Animation.Frame(col, look.retreatRow());
        }
        if (enemy.getAction() == Enemy.Action.ATTACK && look.attackRow() >= 0) {
            int col = Math.min(look.attackFrames() - 1,
                    (int) (enemy.getAttackProgress() * look.attackFrames()));
            return new Animation.Frame(col, look.attackRow());
        }
        if (look.flapFrames() > 0) {
            double clock = enemy.getAge() + enemy.getOriginX() * 0.017;
            int col = (int) (clock / FLAP_FRAME_TIME) % look.flapFrames();
            return new Animation.Frame(col, BEE_FLY_ROW);
        }
        if (enemy.getAction() == Enemy.Action.JUMP && look.jumpRow() >= 0) {
            return new Animation.Frame(jumpColumn(enemy), look.jumpRow());
        }
        return look.walk().currentFrame();
    }

    private static int progressColumn(double elapsed, double duration, int frameCount) {
        if (duration <= 0.0) {
            return 0;
        }
        int col = (int) (elapsed / duration * frameCount);
        return Math.max(0, Math.min(frameCount - 1, col));
    }

    /** Décollage (0-1), montée (2), sommet (3), puis descente (4), d'après le temps et la vitesse verticale. */
    private static int jumpColumn(Enemy enemy) {
        if (enemy.getActionTime() < 0.05) {
            return 0;
        }
        if (enemy.getActionTime() < 0.10) {
            return 1;
        }
        if (enemy.getVy() < -60.0) {
            return 2;
        }
        return enemy.getVy() < 60.0 ? 3 : 4;
    }

    void drawDefeats(GraphicsContext gc, int camX, int camY) {
        Look burst = looks.get(EnemyType.GOBLIN);
        for (Defeat defeat : defeats) {
            int x = defeat.x - camX;
            int y = defeat.y - camY;
            if (defeat.type == EnemyType.BOAR && boarSheet != null) {
                // Le sanglier clignote en blanc (animation « coup reçu ») avant de disparaître.
                BoarAnimation.Frame frame = BoarAnimation.defeatFrameAt(defeat.age);
                if (frame != null) {
                    boarSheet.drawTile(gc, frame.col(), frame.row(),
                            x - BoarAnimation.CELL_WIDTH / 2, y - BoarAnimation.FOOT_LINE,
                            defeat.facingRight);
                }
            } else if (defeat.type == EnemyType.SNAIL && snailSheet != null) {
                // L'escargot s'affaisse puis clignote en blanc (ligne « mort » de sa planche).
                SnailAnimation.Frame frame = SnailAnimation.defeatFrameAt(defeat.age);
                if (frame != null) {
                    snailSheet.drawTile(gc, frame.col(), frame.row(),
                            x - SnailAnimation.CELL_WIDTH / 2, y - SnailAnimation.FOOT_LINE,
                            defeat.facingRight);
                }
            } else {
                int index = (int) (defeat.age / BURST_FRAME_TIME);
                if (burst != null && index < BURST_FRAMES) {
                    burst.sheet().drawTile(gc, 1 + index, BURST_ROW,
                            x - FRAME / 2, y - burst.footLine());
                }
            }
            int rise = (int) (defeat.age / POPUP_DURATION * 12);
            text.drawText(gc, "+" + defeat.diamonds, x - 6, y - 26 - rise);
        }
    }

    private void register(EnemyType type, String path, int footLine, Animation walk,
            int attackRow, int jumpRow) {
        try {
            looks.put(type, new Look(SpriteSheet.load(path, FRAME, FRAME), FRAME, walk, footLine,
                    -1, 0, attackRow, ATTACK_FRAMES, -1, 0, jumpRow, -1, false, 0));
        } catch (IOException e) {
            System.out.println("Info : " + path + " absent, ennemi dessiné en rectangle.");
        }
    }

    /** Volant : vol en boucle sur la ligne 0, tête tournée vers la gauche. */
    private void registerFlyer(EnemyType type, String path) {
        try {
            Animation still = new Animation(1.0, false, new Animation.Frame(0, BEE_FLY_ROW));
            looks.put(type, new Look(SpriteSheet.load(path, BEE_CELL, BEE_CELL),
                    BEE_CELL, still, BEE_FOOT_LINE, -1, 0, BEE_ATTACK_ROW, BEE_FRAMES,
                    -1, 0, -1, BEE_HIT_ROW, true, BEE_FRAMES));
        } catch (IOException e) {
            System.out.println("Info : " + path + " absent, ennemi dessiné en rectangle.");
        }
    }

    /** Ver : sortie (ligne 0), guet en surface, attaque (ligne 1), rentrée (ligne 2). */
    private void registerWorm(EnemyType type, String path) {
        try {
            Animation surfaceIdle = new Animation(0.35, true,
                    new Animation.Frame(7, WORM_EMERGE_ROW),
                    new Animation.Frame(0, WORM_ATTACK_ROW));
            looks.put(type, new Look(SpriteSheet.load(path, WORM_CELL, WORM_CELL),
                    WORM_CELL, surfaceIdle, WORM_FOOT_LINE,
                    WORM_EMERGE_ROW, WORM_EMERGE_FRAMES,
                    WORM_ATTACK_ROW, WORM_ATTACK_FRAMES,
                    WORM_RETREAT_ROW, WORM_RETREAT_FRAMES,
                    -1, -1, false, 0));
        } catch (IOException e) {
            System.out.println("Info : " + path + " absent, ennemi dessiné en rectangle.");
        }
    }

    private static final class Defeat {
        private final int x;
        private final int y;
        private final int diamonds;
        private final EnemyType type;
        private final boolean facingRight;
        private double age;

        private Defeat(int x, int y, int diamonds, EnemyType type, boolean facingRight) {
            this.x = x;
            this.y = y;
            this.diamonds = diamonds;
            this.type = type;
            this.facingRight = facingRight;
        }
    }
}
