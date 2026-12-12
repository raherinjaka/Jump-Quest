package io.github.raherinjaka.platformer.render;

import io.github.raherinjaka.platformer.GameConfig;
import io.github.raherinjaka.platformer.model.GameEvent;
import io.github.raherinjaka.platformer.model.World;
import io.github.raherinjaka.platformer.model.enemy.Enemy;
import io.github.raherinjaka.platformer.model.enemy.EnemyType;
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

    /** Planche d'un type d'ennemi : découpage, marche et ligne des pieds dans la case. */
    private record Look(SpriteSheet sheet, Animation walk, int footLine) { }

    private static final int FRAME = 18;
    private static final double BURST_FRAME_TIME = 0.09;
    private static final double POPUP_DURATION = 0.7;
    /** Silhouette blanche puis éclats (ligne 4 de la planche du gobelin). */
    private static final int BURST_ROW = 4;
    private static final int BURST_FRAMES = 4;

    private final Map<EnemyType, Look> looks = new EnumMap<>(EnemyType.class);
    private final List<Defeat> defeats = new ArrayList<>();
    private final HudRenderer text;

    EnemyRenderer(HudRenderer text) {
        this.text = Objects.requireNonNull(text, "text requis");
        register(EnemyType.GOBLIN, "/sprites/goblin_sheet_1.png", 16, new Animation(0.14, true,
                new Animation.Frame(0, 1), new Animation.Frame(1, 1),
                new Animation.Frame(2, 1), new Animation.Frame(3, 1)));
    }

    void update(World world, double dt) {
        looks.values().forEach(look -> look.walk().update(dt));
        defeats.forEach(defeat -> defeat.age += dt);
        defeats.removeIf(defeat -> defeat.age >= POPUP_DURATION);
        for (GameEvent event : world.getEvents()) {
            if (event.type() == GameEvent.Type.ENEMY_KILLED) {
                defeats.add(new Defeat((int) Math.round(event.x()), (int) Math.round(event.y()),
                        event.value()));
            }
        }
    }

    void reset() {
        looks.values().forEach(look -> look.walk().reset());
        defeats.clear();
    }

    void draw(GraphicsContext gc, World world, int camX, int camY, double alpha) {
        for (Enemy enemy : world.getEnemies()) {
            int centerX = (int) Math.round(enemy.interpolatedX(alpha) + enemy.getWidth() / 2.0) - camX;
            int bottom = (int) Math.round(enemy.interpolatedY(alpha)) + enemy.getHeight() - camY;
            if (centerX < -FRAME || centerX > GameConfig.VIEW_WIDTH + FRAME) {
                continue;
            }
            Look look = looks.get(enemy.getType());
            if (look == null) {
                gc.setFill(Color.web("#16a34a"));
                gc.fillRect(centerX - enemy.getWidth() / 2, bottom - enemy.getHeight(),
                        enemy.getWidth(), enemy.getHeight());
                continue;
            }
            Animation.Frame frame = look.walk().currentFrame();
            look.sheet().drawTile(gc, frame.col(), frame.row(),
                    centerX - FRAME / 2, bottom - look.footLine(), !enemy.isFacingRight());
        }
    }

    void drawDefeats(GraphicsContext gc, int camX, int camY) {
        Look burst = looks.get(EnemyType.GOBLIN);
        for (Defeat defeat : defeats) {
            int x = defeat.x - camX;
            int y = defeat.y - camY;
            int index = (int) (defeat.age / BURST_FRAME_TIME);
            if (burst != null && index < BURST_FRAMES) {
                burst.sheet().drawTile(gc, 1 + index, BURST_ROW, x - FRAME / 2, y - burst.footLine());
            }
            int rise = (int) (defeat.age / POPUP_DURATION * 12);
            text.drawText(gc, "+" + defeat.diamonds, x - 6, y - 26 - rise);
        }
    }

    private void register(EnemyType type, String path, int footLine, Animation walk) {
        try {
            looks.put(type, new Look(SpriteSheet.load(path, FRAME, FRAME), walk, footLine));
        } catch (IOException e) {
            System.out.println("Info : " + path + " absent, ennemi dessiné en rectangle.");
        }
    }

    private static final class Defeat {
        private final int x;
        private final int y;
        private final int diamonds;
        private double age;

        private Defeat(int x, int y, int diamonds) {
            this.x = x;
            this.y = y;
            this.diamonds = diamonds;
        }
    }
}
