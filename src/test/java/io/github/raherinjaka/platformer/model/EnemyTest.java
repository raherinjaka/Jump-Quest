package io.github.raherinjaka.platformer.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.raherinjaka.platformer.model.enemy.Enemy;
import io.github.raherinjaka.platformer.model.enemy.EnemyType;
import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.model.level.LevelDescriptor;
import io.github.raherinjaka.platformer.model.level.LevelRegistry;
import io.github.raherinjaka.platformer.model.level.TextLevelLoader;
import io.github.raherinjaka.platformer.model.level.TileType;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class EnemyTest {

    private static final double DT = 1.0 / 60.0;

    /** Sol plat de la colonne 0 à 19, puis le vide ; joueur en colonne 2. */
    private static World world(int goblinCol) {
        TileType[][] grid = new TileType[6][30];
        for (TileType[] row : grid) {
            Arrays.fill(row, TileType.EMPTY);
        }
        Arrays.fill(grid[5], 0, 20, TileType.SOLID);
        LevelDescriptor descriptor = new LevelDescriptor("test", "Test", 27, "/inutile");
        return new World(new Level(descriptor, 16, grid, 2, 4, 29, List.of(),
                List.of(new Level.EnemySpawn(EnemyType.GOBLIN, goblinCol, 4))));
    }

    private static void run(World world, boolean right, boolean shoot) {
        world.update(DT, false, right, false, shoot);
    }

    @Test
    void walkerTurnsBackAtTheEdgeAndStaysOnGround() {
        World world = world(17);
        boolean turned = false;
        for (int i = 0; i < 600; i++) {
            run(world, false, false);
            if (!world.getEnemies().isEmpty()) {
                Enemy goblin = world.getEnemies().get(0);
                turned |= goblin.isFacingRight();
                assertTrue(goblin.getX() + goblin.getWidth() <= 20 * 16 + 1e-6);
            }
        }
        assertTrue(turned);
    }

    @Test
    void arrowKillsAndGivesOneDiamond() {
        World world = world(8);
        run(world, false, true);
        for (int i = 0; i < 40; i++) {
            run(world, false, false);
        }
        assertTrue(world.getEnemies().isEmpty());
        assertEquals(1, world.getScore().getDiamonds());
        assertEquals(Player.MAX_LIVES, world.getPlayer().getLives());

        world.reset();
        assertEquals(1, world.getEnemies().size());
        assertEquals(0, world.getScore().getDiamonds());
    }

    @Test
    void sideContactCostsALife() {
        World world = world(6);
        for (int i = 0; i < 200 && world.getPlayer().getLives() == Player.MAX_LIVES; i++) {
            run(world, false, false);
        }
        assertEquals(Player.MAX_LIVES - 1, world.getPlayer().getLives());
        assertEquals(1, world.getEnemies().size());

        // Invincible : le gobelin traverse sans retirer d'autre vie.
        for (int i = 0; i < 60; i++) {
            run(world, false, false);
        }
        assertEquals(Player.MAX_LIVES - 1, world.getPlayer().getLives());
    }

    @Test
    void landingOnTheHeadKillsAndBounces() {
        World world = world(6);
        Player player = world.getPlayer();
        run(world, false, false);
        Enemy goblin = world.getEnemies().get(0);
        // Place le joueur juste au-dessus du gobelin, en chute.
        player.setX(goblin.getX());
        player.setY(goblin.getY() - Player.HEIGHT - 2);
        player.setOnGround(false);
        player.setVy(200);

        run(world, false, false);

        assertTrue(world.getEnemies().isEmpty());
        assertTrue(player.getVy() < 0);
        assertEquals(Player.MAX_LIVES, player.getLives());
        assertEquals(1, world.getScore().getDiamonds());
    }

    private static long countSpawns(Level level, EnemyType type) {
        return level.getEnemySpawns().stream().filter(spawn -> spawn.type() == type).count();
    }

    @Test
    void defaultLevelHasEightGoblins() throws IOException {
        Level level = new TextLevelLoader(16).load(LevelRegistry.defaultLevel());
        assertEquals(8, countSpawns(level, EnemyType.GOBLIN));
    }

    // ----- Saut des obstacles -----

    private static final int GROUND_ROW = 5;
    private static final int OBSTACLE_COL = 20;

    /** Niveau de 40 colonnes : sol plein sur la ligne 5, {@code obstacleRow} posée sur la ligne 4. */
    private static Level flatLevel(String obstacleRow) {
        return levelFrom(".".repeat(40), ".".repeat(40), ".".repeat(40), ".".repeat(40),
                obstacleRow, "#".repeat(40));
    }

    private static Level levelFrom(String... rows) {
        TileType[][] grid = new TileType[rows.length][rows[0].length()];
        for (int r = 0; r < rows.length; r++) {
            for (int c = 0; c < rows[r].length(); c++) {
                grid[r][c] = TileType.fromSymbol(rows[r].charAt(c));
            }
        }
        LevelDescriptor descriptor = new LevelDescriptor("test", "Test", rows[0].length(), "/inutile");
        return new Level(descriptor, 16, grid, 0, rows.length - 2, rows[0].length() - 1);
    }

    private static String row(int length, String... patches) {
        StringBuilder sb = new StringBuilder(".".repeat(length));
        for (String patch : patches) {
            int at = Integer.parseInt(patch.substring(0, patch.indexOf(':')));
            String tiles = patch.substring(patch.indexOf(':') + 1);
            sb.replace(at, at + tiles.length(), tiles);
        }
        return sb.toString();
    }

    private static Enemy goblinAt(int col, boolean facingRight) {
        Enemy goblin = new Enemy(EnemyType.GOBLIN, col * 16 + 2.0, GROUND_ROW * 16 - 14.0);
        if (facingRight) {
            goblin.setVx(EnemyType.GOBLIN.speed());
        }
        return goblin;
    }

    /** Fait vivre le gobelin et note s'il a sauté ; échoue s'il quitte le sol sans sauter. */
    private static boolean patrol(Enemy goblin, Level level, int ticks) {
        boolean jumped = false;
        for (int i = 0; i < ticks; i++) {
            goblin.update(level, DT);
            assertTrue(goblin.isAlive(), "le gobelin est tombé");
            jumped |= goblin.getAction() == Enemy.Action.JUMP;
            if (goblin.getAction() == Enemy.Action.WALK) {
                assertEquals(GROUND_ROW * 16 - 14.0, goblin.getY(), 1e-9, "décollé du sol");
            }
        }
        return jumped;
    }

    @Test
    void goblinJumpsOverARockGoingRight() {
        Level level = flatLevel(row(40, OBSTACLE_COL + ":R"));
        Enemy goblin = goblinAt(14, true);

        assertTrue(patrol(goblin, level, 400));

        assertTrue(goblin.getX() >= (OBSTACLE_COL + 1) * 16, "doit avoir franchi le rocher");
        assertEquals(Enemy.Action.WALK, goblin.getAction());
        assertTrue(goblin.isFacingRight(), "continue dans la même direction");
    }

    @Test
    void goblinJumpsOverABarrelGoingLeft() {
        Level level = flatLevel(row(40, OBSTACLE_COL + ":B"));
        Enemy goblin = goblinAt(26, false);

        assertTrue(patrol(goblin, level, 400));

        assertTrue(goblin.getX() + goblin.getWidth() <= OBSTACLE_COL * 16, "doit avoir franchi le tonneau");
        assertFalse(goblin.isFacingRight());
    }

    @Test
    void goblinDoesNotJumpAHole() {
        // Trou de 3 colonnes (20 à 22) dans le sol, sans obstacle.
        Level level = levelFrom(".".repeat(40), ".".repeat(40), ".".repeat(40), ".".repeat(40),
                ".".repeat(40), "#".repeat(20) + "...".concat("#".repeat(17)));
        Enemy goblin = goblinAt(14, true);

        assertFalse(patrol(goblin, level, 900));
        assertTrue(goblin.getX() + goblin.getWidth() <= 20 * 16 + 1e-6, "ne dépasse pas le bord");
    }

    @Test
    void goblinDoesNotJumpARockWhenTheGroundEndsBehindIt() {
        Level level = levelFrom(".".repeat(40), ".".repeat(40), ".".repeat(40), ".".repeat(40),
                row(40, OBSTACLE_COL + ":R"), "#".repeat(22) + ".".repeat(18));
        Enemy goblin = goblinAt(14, true);

        assertFalse(patrol(goblin, level, 900));
        assertTrue(goblin.getX() + goblin.getWidth() <= OBSTACLE_COL * 16 + 1e-6);
    }

    @Test
    void goblinDoesNotJumpTwoRocksSideBySide() {
        Level level = flatLevel(row(40, OBSTACLE_COL + ":RR"));
        Enemy goblin = goblinAt(14, true);

        assertFalse(patrol(goblin, level, 600));
        assertTrue(goblin.getX() + goblin.getWidth() <= OBSTACLE_COL * 16 + 1e-6);
    }

    @Test
    void goblinDoesNotJumpARockWithSpikesBehindIt() {
        Level level = flatLevel(row(40, OBSTACLE_COL + ":R^"));
        Enemy goblin = goblinAt(14, true);

        assertFalse(patrol(goblin, level, 600));
        assertTrue(goblin.getX() + goblin.getWidth() <= OBSTACLE_COL * 16 + 1e-6);
    }

    @Test
    void goblinDoesNotJumpARockUnderALowCeiling() {
        Level level = levelFrom(".".repeat(40), ".".repeat(40), row(40, OBSTACLE_COL + ":="),
                ".".repeat(40), row(40, OBSTACLE_COL + ":R"), "#".repeat(40));
        Enemy goblin = goblinAt(14, true);

        assertFalse(patrol(goblin, level, 600));
        assertTrue(goblin.getX() + goblin.getWidth() <= OBSTACLE_COL * 16 + 1e-6);
    }

    @Test
    void goblinDoesNotJumpWhenALowPlatformIsAboveItsTakeoffPoint() {
        // Plateforme au-dessus du pied du rocher (colonnes 15 à 19), pas au-dessus du rocher lui-même :
        // un saut s'y cognerait et recommencerait sans fin.
        Level level = levelFrom(".".repeat(40), ".".repeat(40), row(40, "15:====="),
                ".".repeat(40), row(40, OBSTACLE_COL + ":R"), "#".repeat(40));
        Enemy goblin = goblinAt(14, true);

        assertFalse(patrol(goblin, level, 900));
        assertTrue(goblin.getX() + goblin.getWidth() <= OBSTACLE_COL * 16 + 1e-6);
    }

    @Test
    void goblinsOfTheDefaultLevelNeverFallNorLeaveTheGround() throws IOException {
        Level level = new TextLevelLoader(16).load(LevelRegistry.defaultLevel());
        int tile = level.getTileSize();
        for (Level.EnemySpawn spawn : level.getEnemySpawns()) {
            if (spawn.type() != EnemyType.GOBLIN) {
                continue;
            }
            Enemy goblin = new Enemy(spawn.type(), spawn.col() * tile + (tile - spawn.type().width()) / 2.0,
                    (spawn.row() + 1) * tile - spawn.type().height());
            double groundY = goblin.getY();
            for (int i = 0; i < 7200; i++) { // deux minutes
                goblin.update(level, DT);
                assertTrue(goblin.isAlive(), "gobelin tombé (colonne " + spawn.col() + ")");
                if (goblin.getAction() == Enemy.Action.WALK) {
                    int footRow = (int) Math.floor((goblin.getY() + goblin.getHeight() + 0.5) / tile);
                    int leftCol = (int) Math.floor(goblin.getX() / tile);
                    int rightCol = (int) Math.floor((goblin.getX() + goblin.getWidth() - 0.001) / tile);
                    boolean supported = level.getTile(leftCol, footRow).isSolid()
                            || level.getTile(rightCol, footRow).isSolid();
                    assertTrue(supported, "gobelin sans sol sous les pieds (colonne " + spawn.col() + ")");
                }
                assertTrue(goblin.getY() <= groundY + 1e-6, "gobelin sous son sol de départ");
            }
        }
    }

    // ----- Attaque -----

    private static Player playerBeside(Enemy goblin, double gap) {
        // Joueur à gauche du gobelin, au sol, à `gap` pixels de lui.
        Player player = new Player(goblin.getX() - gap - Player.WIDTH, goblin.getY() + goblin.getHeight() - Player.HEIGHT);
        return player;
    }

    @Test
    void goblinOnlyStartsAnAttackInsideItsPerimeter() {
        Enemy goblin = goblinAt(20, false);
        assertTrue(goblin.canAttack(playerBeside(goblin, 31.0)));
        assertFalse(goblin.canAttack(playerBeside(goblin, 40.0)));

        // Joueur en plein saut, bien au-dessus de la tête : pas de déclenchement.
        Player above = playerBeside(goblin, 10.0);
        above.setY(goblin.getY() - 40.0);
        assertFalse(goblin.canAttack(above));
    }

    @Test
    void goblinAttackHitsAfterItsWindUpAndCostsOneLife() {
        World world = world(6);
        Enemy goblin = world.getEnemies().get(0);
        for (int i = 0; i < 300 && goblin.getAction() != Enemy.Action.ATTACK; i++) {
            run(world, false, false);
        }
        assertEquals(Enemy.Action.ATTACK, goblin.getAction());
        assertEquals(Player.MAX_LIVES, world.getPlayer().getLives(), "pas de coup avant la montée du bras");

        double frozenX = goblin.getX();
        int ticks = 0;
        boolean swing = false;
        while (world.getPlayer().getLives() == Player.MAX_LIVES && ticks < 60) {
            run(world, false, false);
            ticks++;
            swing |= world.getEvents().stream().anyMatch(e -> e.type() == GameEvent.Type.ENEMY_ATTACK);
            assertEquals(frozenX, goblin.getX(), 1e-9, "immobile pendant l'attaque");
        }
        assertTrue(swing);
        assertEquals(Player.MAX_LIVES - 1, world.getPlayer().getLives());
        assertTrue(ticks >= 11 && ticks <= 14, "le coup part vers 0,2 s, pas : " + ticks);
    }

    @Test
    void movingAwayDuringTheWindUpDodgesTheHit() {
        World world = world(6);
        Enemy goblin = world.getEnemies().get(0);
        for (int i = 0; i < 300 && goblin.getAction() != Enemy.Action.ATTACK; i++) {
            run(world, false, false);
        }
        assertEquals(Enemy.Action.ATTACK, goblin.getAction());

        boolean swing = false;
        for (int i = 0; i < 30; i++) {
            world.update(DT, true, false, false, false); // recule à gauche
            swing |= world.getEvents().stream().anyMatch(e -> e.type() == GameEvent.Type.ENEMY_ATTACK);
        }
        assertTrue(swing, "le coup est parti");
        assertEquals(Player.MAX_LIVES, world.getPlayer().getLives(), "mais il a été esquivé");
    }

    @Test
    void stompingAnAttackingGoblinStillKillsItWithoutDamage() {
        World world = world(6);
        Enemy goblin = world.getEnemies().get(0);
        for (int i = 0; i < 300 && goblin.getAction() != Enemy.Action.ATTACK; i++) {
            run(world, false, false);
        }
        assertEquals(Enemy.Action.ATTACK, goblin.getAction());

        Player player = world.getPlayer();
        player.setX(goblin.getX());
        player.setY(goblin.getY() - Player.HEIGHT - 2);
        player.setOnGround(false);
        player.setVy(200);
        run(world, false, false);

        assertTrue(world.getEnemies().isEmpty());
        assertEquals(Player.MAX_LIVES, player.getLives());
        assertEquals(1, world.getScore().getDiamonds());
    }
}
