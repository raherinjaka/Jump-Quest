package io.github.raherinjaka.platformer.physics;

import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.raherinjaka.platformer.model.Player;
import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.model.level.LevelDescriptor;
import io.github.raherinjaka.platformer.model.level.LevelRegistry;
import io.github.raherinjaka.platformer.model.level.TextLevelLoader;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Explore chaque niveau du registre avec le vrai moteur physique (sans les ennemis, sans jamais
 * toucher un pique) pour garantir que l'arrivée et toutes les pièces sont atteignables.
 */
class LevelReachabilityTest {

    private static final double DT = 1.0 / 60.0;
    private static final int TICKS_PER_CHOICE = 4;

    private record Node(double x, double y, double vx, double vy, boolean onGround) {
        String key() {
            return Math.round(x / 3) + ":" + Math.round(y / 3) + ":" + Math.round(vx / 60)
                    + ":" + Math.round(vy / 60) + ":" + onGround;
        }
    }

    static Stream<LevelDescriptor> levels() {
        return LevelRegistry.all().stream();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("levels")
    void finishAndEveryCoinCanBeReached(LevelDescriptor descriptor) throws IOException {
        Level level = new TextLevelLoader(16).load(descriptor);
        PhysicsEngine engine = new PhysicsEngine();
        List<Level.Cell> missing = new ArrayList<>(level.getCoinCells());
        boolean finished = false;

        Deque<Node> queue = new ArrayDeque<>();
        Set<String> seen = new HashSet<>();
        queue.add(new Node(level.getSpawnX(), level.getSpawnY(Player.HEIGHT), 0, 0, true));

        while (!queue.isEmpty()) {
            Node node = queue.poll();
            for (int direction = -1; direction <= 1; direction++) {
                for (boolean jump : new boolean[] {false, true}) {
                    if (jump && !node.onGround()) {
                        continue;
                    }
                    Player player = new Player(node.x(), node.y());
                    player.setVx(node.vx());
                    player.setVy(node.vy());
                    player.setOnGround(node.onGround());

                    boolean alive = true;
                    for (int tick = 0; tick < TICKS_PER_CHOICE && alive; tick++) {
                        player.applyInput(direction < 0, direction > 0, jump && tick == 0,
                                PhysicsConfig.MOVE_SPEED, PhysicsConfig.JUMP_VELOCITY, DT);
                        PhysicsEngine.StepOutcome outcome = engine.step(player, level, DT);
                        if (outcome == PhysicsEngine.StepOutcome.HAZARD
                                || outcome == PhysicsEngine.StepOutcome.FELL_OUT) {
                            alive = false;
                            break;
                        }
                        finished |= outcome == PhysicsEngine.StepOutcome.REACHED_FINISH;
                        AABB body = new AABB(player.getX(), player.getY(),
                                player.getWidth(), player.getHeight());
                        missing.removeIf(cell -> body.intersects(
                                new AABB(cell.col() * 16 + 1, cell.row() * 16 + 1, 14, 14)));
                    }
                    if (!alive) {
                        continue;
                    }
                    Node next = new Node(player.getX(), player.getY(), player.getVx(),
                            player.getVy(), player.isOnGround());
                    if (seen.add(next.key())) {
                        queue.add(next);
                    }
                }
            }
        }
        assertTrue(finished, "ligne d'arrivée inaccessible : " + descriptor.id());
        assertTrue(missing.isEmpty(), "pièces inaccessibles dans " + descriptor.id() + " : " + missing);
    }
}
