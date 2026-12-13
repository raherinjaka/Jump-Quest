package io.github.raherinjaka.platformer.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.raherinjaka.platformer.model.enemy.Enemy;
import io.github.raherinjaka.platformer.model.enemy.EnemyType;
import io.github.raherinjaka.platformer.model.enemy.FlyerOrToughBehavior;
import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.model.level.LevelDescriptor;
import io.github.raherinjaka.platformer.model.level.LevelRegistry;
import io.github.raherinjaka.platformer.model.level.TextLevelLoader;
import io.github.raherinjaka.platformer.model.level.TileType;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Ennemi B : vol, deux coups, pause après un coup et chargement du niveau. */
class ButterflyTest {

    private static final double DT = 1.0 / 60.0;
    private static final int TILE = 16;
    /** Sol sur la ligne 7, papillon sur la ligne 4, joueur au départ en colonne 2. */
    private static final int FLOOR_ROW = 7;
    private static final int BUTTERFLY_COL = 10;
    private static final int BUTTERFLY_ROW = 4;

    private static Level openLevel(int solidCol) {
        return openLevel(solidCol, BUTTERFLY_COL, BUTTERFLY_ROW);
    }

    private static Level openLevel(int solidCol, int butterflyCol, int butterflyRow) {
        TileType[][] grid = new TileType[8][40];
        for (TileType[] row : grid) {
            Arrays.fill(row, TileType.EMPTY);
        }
        Arrays.fill(grid[FLOOR_ROW], TileType.SOLID);
        if (solidCol >= 0) {
            for (int row = 0; row < FLOOR_ROW; row++) {
                grid[row][solidCol] = TileType.SOLID;
            }
        }
        LevelDescriptor descriptor = new LevelDescriptor("test", "Test", 39, "/inutile");
        return new Level(descriptor, TILE, grid, 2, FLOOR_ROW - 1, 39, List.of(),
                List.of(new Level.EnemySpawn(EnemyType.BUTTERFLY, butterflyCol, butterflyRow)));
    }

    private static World world() {
        return new World(openLevel(-1));
    }

    private static void tick(World world, boolean shoot) {
        world.update(DT, false, false, false, shoot);
    }

    /** Met le joueur juste au-dessus du papillon, en chute. */
    private static void dropPlayerOnto(World world, Enemy butterfly) {
        Player player = world.getPlayer();
        player.setX(butterfly.getX() + 2.0);
        player.setY(butterfly.getY() - Player.HEIGHT - 2.0);
        player.setOnGround(false);
        player.setVy(200.0);
    }

    /** Joueur posé au sol, loin du papillon. */
    private static void parkPlayer(World world) {
        Player player = world.getPlayer();
        player.setX(2 * TILE);
        player.setY(FLOOR_ROW * TILE - Player.HEIGHT);
        player.setVy(0.0);
    }

    private static boolean sawEvent(World world, GameEvent.Type type) {
        return world.getEvents().stream().anyMatch(event -> event.type() == type);
    }

    // ----- Niveau et placement -----

    @Test
    void defaultLevelHasSixButterfliesAndEightGoblins() throws IOException {
        Level level = new TextLevelLoader(16).load(LevelRegistry.defaultLevel());
        long butterflies = level.getEnemySpawns().stream()
                .filter(spawn -> spawn.type() == EnemyType.BUTTERFLY).count();
        long goblins = level.getEnemySpawns().stream()
                .filter(spawn -> spawn.type() == EnemyType.GOBLIN).count();
        assertEquals(6, butterflies);
        assertEquals(8, goblins);
    }

    @Test
    void butterflyHoversCenteredInItsTileWithoutGround() {
        World world = world();
        Enemy butterfly = world.getEnemies().get(0);
        assertEquals(BUTTERFLY_ROW * TILE + (TILE - butterfly.getHeight()) / 2.0, butterfly.getY(), 1e-9);
        assertFalse(EnemyType.BUTTERFLY.behavior().needsGround());
        assertTrue(EnemyType.GOBLIN.behavior().needsGround());
    }

    // ----- Vol -----

    @Test
    void flightStaysInItsPatrolZoneAndUndulates() {
        Level level = openLevel(-1);
        Enemy butterfly = new Enemy(EnemyType.BUTTERFLY, 160.0, 66.0);
        double minY = Double.MAX_VALUE;
        double maxY = -Double.MAX_VALUE;
        int turns = 0;
        boolean wasRight = butterfly.isFacingRight();
        for (int i = 0; i < 60 * 30; i++) { // trente secondes
            butterfly.update(level, DT);
            assertTrue(butterfly.isAlive());
            assertTrue(Math.abs(butterfly.getX() - 160.0) <= 48.0 + 1e-6, "sorti de sa zone : " + butterfly.getX());
            assertTrue(Math.abs(butterfly.getY() - 66.0) <= 10.0 + 1e-6, "hors de son ondulation");
            minY = Math.min(minY, butterfly.getY());
            maxY = Math.max(maxY, butterfly.getY());
            if (butterfly.isFacingRight() != wasRight) {
                turns++;
                wasRight = butterfly.isFacingRight();
            }
        }
        assertTrue(maxY - minY > 19.0, "l'ondulation doit atteindre ses deux extrêmes");
        assertTrue(turns >= 8, "il doit faire des allers-retours : " + turns);
    }

    @Test
    void butterflyTurnsBackBeforeASolidBlock() {
        Level level = openLevel(12); // mur plein colonne 12 (x = 192)
        Enemy butterfly = new Enemy(EnemyType.BUTTERFLY, 10 * TILE - 1.0, 66.0);
        butterfly.setVx(EnemyType.BUTTERFLY.speed());
        boolean turned = false;
        for (int i = 0; i < 600; i++) {
            butterfly.update(level, DT);
            assertTrue(butterfly.getX() + butterfly.getWidth() <= 12 * TILE + 1e-6, "dans le mur");
            turned |= !butterfly.isFacingRight();
        }
        assertTrue(turned);
    }

    @Test
    void flyerRejectsInvalidSettings() {
        assertThrows(IllegalArgumentException.class, () -> new FlyerOrToughBehavior(-1.0, 10.0, 1.0));
        assertThrows(IllegalArgumentException.class, () -> new FlyerOrToughBehavior(48.0, -1.0, 1.0));
        assertThrows(IllegalArgumentException.class, () -> new FlyerOrToughBehavior(48.0, 10.0, 0.0));
        assertThrows(IllegalArgumentException.class, () -> new FlyerOrToughBehavior(48.0, 10.0, Double.NaN));
    }

    // ----- Deux coups -----

    @Test
    void secondHitInsideTheRecoveryWindowIsIgnored() {
        Enemy butterfly = new Enemy(EnemyType.BUTTERFLY, 160.0, 66.0);
        assertFalse(butterfly.damage(1), "le premier coup ne tue pas");
        assertTrue(butterfly.isRecovering());
        assertFalse(butterfly.canBeHit());
        assertFalse(butterfly.damage(1), "ignoré pendant la pause");
        assertTrue(butterfly.isAlive());

        Level level = openLevel(-1);
        for (int i = 0; i < 30; i++) { // 0,5 s : la pause (0,4 s) est finie
            butterfly.update(level, DT);
        }
        assertTrue(butterfly.canBeHit());
        assertTrue(butterfly.damage(1), "le second coup tue");
        assertFalse(butterfly.isAlive());
    }

    @Test
    void firstStompHurtsWithoutKillingAndTheBounceIsNotACollision() {
        World world = world();
        Enemy butterfly = world.getEnemies().get(0);
        dropPlayerOnto(world, butterfly);
        tick(world, false);

        assertTrue(sawEvent(world, GameEvent.Type.ENEMY_HIT));
        assertFalse(sawEvent(world, GameEvent.Type.ENEMY_KILLED));
        assertEquals(1, world.getEnemies().size());
        assertTrue(butterfly.isRecovering());
        assertEquals(0, world.getScore().getDiamonds());
        assertTrue(world.getPlayer().getVy() < 0.0, "le joueur rebondit");

        // Pendant la remontée, le joueur chevauche encore le papillon : aucune vie perdue.
        for (int i = 0; i < 20; i++) {
            tick(world, false);
            assertEquals(Player.MAX_LIVES, world.getPlayer().getLives());
        }
    }

    @Test
    void twoStompsKillAndGiveTwoDiamonds() {
        World world = world();
        Enemy butterfly = world.getEnemies().get(0);
        dropPlayerOnto(world, butterfly);
        tick(world, false);
        assertTrue(butterfly.isRecovering());

        // On s'éloigne le temps de la pause, puis on retombe dessus.
        for (int i = 0; i < 30; i++) {
            parkPlayer(world);
            tick(world, false);
        }
        assertTrue(butterfly.canBeHit());

        dropPlayerOnto(world, butterfly);
        tick(world, false);

        assertTrue(world.getEnemies().isEmpty());
        assertEquals(2, world.getScore().getDiamonds());
        assertEquals(Player.MAX_LIVES, world.getPlayer().getLives());
        assertTrue(sawEvent(world, GameEvent.Type.ENEMY_KILLED));
    }

    @Test
    void sideContactWithAButterflyCostsALife() {
        World world = world();
        Enemy butterfly = world.getEnemies().get(0);
        Player player = world.getPlayer();
        // Joueur au même niveau que le papillon, en plein vol vers le haut : contact de côté.
        player.setX(butterfly.getX() - 4.0);
        player.setY(butterfly.getY());
        player.setOnGround(false);
        player.setVy(-50.0);
        tick(world, false);

        assertEquals(Player.MAX_LIVES - 1, world.getPlayer().getLives());
    }

    @Test
    void anArrowHurtsTheButterflyOnceAndIsConsumed() {
        // Papillon à hauteur de tir, loin du joueur ; le joueur tire en continu jusqu'au premier coup au but.
        World world = new World(openLevel(-1, 8, 6));
        GameEvent.Type first = null;
        for (int i = 0; i < 300 && first == null; i++) {
            tick(world, true);
            for (GameEvent event : world.getEvents()) {
                if (event.type() == GameEvent.Type.ENEMY_HIT || event.type() == GameEvent.Type.ENEMY_KILLED) {
                    first = event.type();
                }
            }
        }
        assertEquals(GameEvent.Type.ENEMY_HIT, first, "le premier coup ne tue pas");
        assertEquals(1, world.getEnemies().size());
        assertEquals(0, world.getScore().getDiamonds());
        assertEquals(Player.MAX_LIVES, world.getPlayer().getLives());
    }

    // ----- Attaque -----

    /** Joueur posé au sol, sur le côté gauche du papillon, à {@code gap} pixels de lui. */
    private static void placePlayerBeside(World world, Enemy butterfly, double gap) {
        Player player = world.getPlayer();
        player.setX(butterfly.getX() - gap - Player.WIDTH);
        player.setY(FLOOR_ROW * TILE - Player.HEIGHT);
        player.setVy(0.0);
    }

    private static boolean waitForAttack(World world, Enemy butterfly) {
        for (int i = 0; i < 120 && butterfly.getAction() != Enemy.Action.ATTACK; i++) {
            tick(world, false);
        }
        return butterfly.getAction() == Enemy.Action.ATTACK;
    }

    @Test
    void butterflyOnlyStartsAnAttackWhenThePlayerIsClose() {
        Enemy butterfly = new Enemy(EnemyType.BUTTERFLY, 160.0, 66.0);
        assertTrue(butterfly.canAttack(new Player(butterfly.getX() - 9.0 - Player.WIDTH, butterfly.getY())));
        assertFalse(butterfly.canAttack(new Player(butterfly.getX() - 25.0 - Player.WIDTH, butterfly.getY())));
        // Joueur bien au-dessus : pas de déclenchement.
        assertFalse(butterfly.canAttack(new Player(butterfly.getX() - 4.0 - Player.WIDTH, butterfly.getY() - 40.0)));
    }

    @Test
    void attackHitsAfterItsWindUpAndCostsOneLife() {
        World world = new World(openLevel(-1, 8, 6));
        Enemy butterfly = world.getEnemies().get(0);
        placePlayerBeside(world, butterfly, 6.0);

        int ticks = 0;
        boolean swing = false;
        while (world.getPlayer().getLives() == Player.MAX_LIVES && ticks < 90) {
            tick(world, false);
            ticks++;
            swing |= sawEvent(world, GameEvent.Type.ENEMY_ATTACK);
        }
        assertTrue(swing, "le coup est parti");
        assertEquals(Player.MAX_LIVES - 1, world.getPlayer().getLives());
        assertTrue(ticks >= 16 && ticks <= 19, "le coup part vers 0,28 s, pas : " + ticks);
    }

    @Test
    void movingAwayDuringTheWindUpDodgesTheHit() {
        World world = new World(openLevel(-1, 8, 6));
        Enemy butterfly = world.getEnemies().get(0);
        placePlayerBeside(world, butterfly, 6.0);
        assertTrue(waitForAttack(world, butterfly));

        boolean swing = false;
        for (int i = 0; i < 30; i++) {
            world.update(DT, true, false, false, false); // recule à gauche
            swing |= sawEvent(world, GameEvent.Type.ENEMY_ATTACK);
        }
        assertTrue(swing, "le coup est parti");
        assertEquals(Player.MAX_LIVES, world.getPlayer().getLives(), "mais il a été esquivé");
    }

    @Test
    void butterflyHoldsStillWhileAttackingThenResumesItsFlightSmoothly() {
        Level level = openLevel(-1);
        Enemy butterfly = new Enemy(EnemyType.BUTTERFLY, 160.0, 66.0);
        for (int i = 0; i < 20; i++) {
            butterfly.update(level, DT);
        }
        butterfly.startAttack(new Player(butterfly.getX() - 4.0 - Player.WIDTH, butterfly.getY()));
        double frozenX = butterfly.getX();
        double frozenY = butterfly.getY();

        int guard = 0;
        while (butterfly.getAction() == Enemy.Action.ATTACK && guard++ < 200) {
            butterfly.update(level, DT);
            assertEquals(frozenX, butterfly.getX(), 1e-9, "immobile pendant l'attaque");
            assertEquals(frozenY, butterfly.getY(), 1e-9, "suspendu pendant l'attaque");
        }
        assertEquals(Enemy.Action.WALK, butterfly.getAction());

        butterfly.update(level, DT);
        assertEquals(frozenY, butterfly.getY(), 1.0, "l'ondulation reprend sans saut");
    }

    @Test
    void aStompInterruptsTheAttackAndTheHurtButterflyDoesNotStrike() {
        World world = new World(openLevel(-1, 8, 6));
        Enemy butterfly = world.getEnemies().get(0);
        placePlayerBeside(world, butterfly, 6.0);
        assertTrue(waitForAttack(world, butterfly));

        dropPlayerOnto(world, butterfly);
        tick(world, false);

        assertTrue(butterfly.isRecovering());
        assertEquals(Enemy.Action.WALK, butterfly.getAction(), "l'attaque est coupée");
        for (int i = 0; i < 20; i++) {
            tick(world, false);
            assertEquals(Player.MAX_LIVES, world.getPlayer().getLives());
        }
    }

    @Test
    void aButterflyInRecoveryDoesNotStartAnAttack() {
        Enemy butterfly = new Enemy(EnemyType.BUTTERFLY, 160.0, 66.0);
        Player close = new Player(butterfly.getX() - 4.0 - Player.WIDTH, butterfly.getY());
        assertTrue(butterfly.canAttack(close));
        butterfly.damage(1);
        assertFalse(butterfly.canAttack(close));
    }
}
