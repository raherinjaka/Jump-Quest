package io.github.raherinjaka.platformer.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.raherinjaka.platformer.model.enemy.Enemy;
import io.github.raherinjaka.platformer.model.enemy.EnemyType;
import io.github.raherinjaka.platformer.model.enemy.SnailBehavior;
import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.model.level.LevelDescriptor;
import io.github.raherinjaka.platformer.model.level.TileType;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Comportement de l'escargot : marche, coquille, flèches, fenêtre de vulnérabilité et contact. */
class SnailBehaviorTest {

    private static final double DT = 1.0 / 60.0;
    private static final int TILE = 16;
    /** Première ligne de sol : l'escargot (16 px) a les pieds à y = 96, donc y = 80. */
    private static final int GROUND_ROW = 6;
    private static final double SNAIL_Y = GROUND_ROW * TILE - EnemyType.SNAIL.height();
    private static final double PLAYER_Y = GROUND_ROW * TILE - Player.HEIGHT;
    private static final double EPS = 1e-6;
    /** Pas pour dépasser la durée « à découvert » du départ (1,5 s = 90 pas) avec une marge. */
    private static final int EXPOSED_STEPS = 92;

    /** Sol plat (lignes 6 à 8) ; {@code shaper} y creuse des trous ou y pose des obstacles. */
    private static Level arena(int width, Consumer<TileType[][]> shaper) {
        TileType[][] grid = new TileType[9][width];
        for (int row = 0; row < grid.length; row++) {
            Arrays.fill(grid[row], row >= GROUND_ROW ? TileType.SOLID : TileType.EMPTY);
        }
        shaper.accept(grid);
        grid[5][width - 2] = TileType.FINISH;
        return new Level(new LevelDescriptor("snail_arena", "Snail Arena", width - 3, "/inutile"),
                TILE, grid, 1, 5, width - 2, List.of(), List.of());
    }

    private static Level flat(int width) {
        return arena(width, grid -> { });
    }

    private static Enemy snailAt(double x) {
        return new Enemy(EnemyType.SNAIL, x, SNAIL_Y);
    }

    private static Player playerAt(double x) {
        return new Player(x, PLAYER_Y);
    }

    private static void steps(Enemy snail, Level level, Entity target, int count) {
        for (int i = 0; i < count; i++) {
            snail.update(level, target, DT);
        }
    }

    /** Escargot qui marche depuis assez longtemps pour pouvoir se cacher (joueur absent). */
    private static Enemy exposedSnailAt(Level level, double x) {
        Enemy snail = snailAt(x);
        steps(snail, level, null, EXPOSED_STEPS);
        assertEquals(Enemy.Action.WALK, snail.getAction());
        return snail;
    }

    /** Un pas à la fois jusqu'à ce que l'action change ; renvoie le nombre de pas écoulés. */
    private static int stepsWhile(Enemy snail, Level level, Entity target, Enemy.Action action, int limit) {
        int count = 0;
        while (snail.getAction() == action && count < limit) {
            snail.update(level, target, DT);
            count++;
        }
        return count;
    }

    // ----- Données du type -----

    @Test
    void snailIsASlowGroundEnemyWithoutAttackThatHurtsByContact() {
        EnemyType snail = EnemyType.SNAIL;
        assertEquals('Z', snail.symbol());
        assertTrue(snail.behavior().needsGround());
        assertTrue(snail.attack().isEmpty());
        assertEquals(2, snail.health());
        assertEquals(2, snail.stompDamage(), "un saut sur la tête suffit");
        assertEquals(1, snail.arrowDamage(), "deux flèches");
        assertEquals(2, snail.diamonds());
        assertEquals(8.0, snail.speed());
        assertTrue(snail.speed() < EnemyType.GOBLIN.speed() / 2, "bien plus lent que les autres");
        assertEquals(22, snail.width());
        assertEquals(16, snail.height());
    }

    @Test
    void behaviorParametersAreValidated() {
        assertThrows(IllegalArgumentException.class, () -> new SnailBehavior(0, 1.8, 0.24, 1.5));
        assertThrows(IllegalArgumentException.class, () -> new SnailBehavior(56, -1, 0.24, 1.5));
        assertThrows(IllegalArgumentException.class, () -> new SnailBehavior(56, 1.8, Double.NaN, 1.5));
        assertThrows(IllegalArgumentException.class, () -> new SnailBehavior(56, 1.8, 0.24, -0.1));
        assertThrows(IllegalArgumentException.class,
                () -> new SnailBehavior(56, Double.POSITIVE_INFINITY, 0.24, 1.5));
        new SnailBehavior(56, 1.8, 0.24, 0.0); // 0 est permis : il peut se recacher tout de suite
    }

    // ----- Marche -----

    @Test
    void walksVerySlowlyTowardTheLeftWhenThePlayerIsFarAway() {
        Level level = flat(40);
        Enemy snail = snailAt(300);

        steps(snail, level, playerAt(20), 120); // 2 secondes

        assertEquals(Enemy.Action.WALK, snail.getAction());
        assertEquals(300 - 2 * 8.0, snail.getX(), 0.05);
        assertFalse(snail.isFacingRight());
        assertEquals(SNAIL_Y, snail.getY(), EPS);
    }

    @Test
    void worksWithoutAnyTarget() {
        Level level = flat(40);
        Enemy snail = snailAt(300);

        steps(snail, level, null, 30);
        snail.update(level, DT); // surcharge sans cible

        assertEquals(Enemy.Action.WALK, snail.getAction());
        assertTrue(snail.getX() < 300);
    }

    /** Ce qui barre la route de l'escargot à la colonne 12. */
    private enum Obstacle { HOLE, WATER, ROCK, BARREL, SPIKES, WALL }

    private static Level levelWith(Obstacle obstacle) {
        return arena(30, grid -> {
            switch (obstacle) {
                case HOLE -> {
                    for (int row = GROUND_ROW; row < grid.length; row++) {
                        Arrays.fill(grid[row], 10, 13, TileType.EMPTY);
                    }
                }
                case WATER -> {
                    // Comme au niveau 2 : l'eau prend la place des deux lignes de sol.
                    Arrays.fill(grid[GROUND_ROW], 10, 13, TileType.WATER);
                    Arrays.fill(grid[GROUND_ROW + 1], 10, 13, TileType.WATER);
                }
                case ROCK -> grid[5][12] = TileType.ROCK;
                case BARREL -> grid[5][12] = TileType.BARREL;
                case SPIKES -> grid[5][12] = TileType.HAZARD;
                case WALL -> {
                    grid[5][12] = TileType.SOLID;
                    grid[4][12] = TileType.SOLID;
                }
            }
        });
    }

    @ParameterizedTest
    @EnumSource(Obstacle.class)
    void stopsInFrontOfEveryObstacleTurnsAroundAndNeverFalls(Obstacle obstacle) {
        Level level = levelWith(obstacle);
        Enemy snail = snailAt(13 * TILE + 8); // à 8 px de l'obstacle, qu'il touche en 1 s
        double leftLimit = 13 * TILE; // son bord gauche ne doit jamais entrer dans la colonne 12
        double minX = snail.getX();
        boolean turnedRight = false;

        for (int i = 0; i < 900; i++) { // 15 s
            snail.update(level, playerAt(400), DT);
            minX = Math.min(minX, snail.getX());
            turnedRight |= snail.isFacingRight();
            assertTrue(snail.getX() >= leftLimit - EPS, obstacle + " : x = " + snail.getX());
            assertEquals(SNAIL_Y, snail.getY(), EPS, obstacle + " : il ne doit jamais tomber");
        }

        assertTrue(turnedRight, obstacle + " : demi-tour attendu");
        assertTrue(minX < leftLimit + 1.0, obstacle + " : il doit être allé jusqu'à l'obstacle (" + minX + ")");
    }

    @Test
    void neverLeavesItsPlatformWhateverThePlayerDoes() {
        // Sol seulement entre les colonnes 5 et 20 ; le joueur fait des allers-retours sur la plateforme.
        Level level = arena(30, grid -> {
            for (int row = GROUND_ROW; row < grid.length; row++) {
                Arrays.fill(grid[row], 0, 5, TileType.EMPTY);
                Arrays.fill(grid[row], 21, 30, TileType.EMPTY);
            }
        });
        Enemy snail = snailAt(8 * TILE);
        boolean hid = false;
        boolean turnedRight = false;
        boolean walkedLeft = false;

        for (int i = 0; i < 6000; i++) { // 100 s
            double playerX = (i / 240) % 2 == 0 ? 6 * TILE : 19 * TILE;
            snail.update(level, playerAt(playerX), DT);
            hid |= snail.isShelled();
            turnedRight |= snail.isFacingRight();
            walkedLeft |= !snail.isFacingRight();
            assertTrue(snail.getX() >= 5 * TILE - EPS, "sorti par la gauche : " + snail.getX());
            assertTrue(snail.getX() + snail.getWidth() <= 21 * TILE + EPS,
                    "sorti par la droite : " + snail.getX());
            assertEquals(SNAIL_Y, snail.getY(), EPS);
        }
        assertTrue(hid, "il aurait dû se cacher au moins une fois");
        assertTrue(turnedRight && walkedLeft);
    }

    // ----- Approche du joueur -----

    @Test
    void hidesWhenThePlayerComesWithinRangeFromTheLeft() {
        Level level = flat(40);
        Enemy near = exposedSnailAt(level, 300);
        double gapNear = SnailBehavior.DEFAULT_DETECT_RANGE - 0.5;
        near.update(level, playerAt(near.getX() - Player.WIDTH - gapNear), DT);
        assertEquals(Enemy.Action.SHELL, near.getAction());

        Enemy far = exposedSnailAt(level, 300);
        double gapFar = SnailBehavior.DEFAULT_DETECT_RANGE + 0.5;
        far.update(level, playerAt(far.getX() - Player.WIDTH - gapFar), DT);
        assertEquals(Enemy.Action.WALK, far.getAction());
    }

    @Test
    void hidesWhenThePlayerComesWithinRangeFromTheRightToo() {
        Level level = flat(40);
        Enemy near = exposedSnailAt(level, 300);
        near.update(level, playerAt(near.getX() + near.getWidth()
                + SnailBehavior.DEFAULT_DETECT_RANGE - 0.5), DT);
        assertEquals(Enemy.Action.SHELL, near.getAction());

        Enemy far = exposedSnailAt(level, 300);
        far.update(level, playerAt(far.getX() + far.getWidth()
                + SnailBehavior.DEFAULT_DETECT_RANGE + 0.5), DT);
        assertEquals(Enemy.Action.WALK, far.getAction());
    }

    @Test
    void ignoresAPlayerStandingHigherUp() {
        Level level = flat(40);
        Enemy snail = exposedSnailAt(level, 300);

        snail.update(level, new Player(snail.getX() - 20, SNAIL_Y - 40), DT);

        assertEquals(Enemy.Action.WALK, snail.getAction());
    }

    @Test
    void cannotHideUntilItHasBeenOutLongEnough() {
        Level level = flat(40);
        Enemy snail = snailAt(300);
        Player player = playerAt(300 - Player.WIDTH - 10); // tout près dès le départ

        steps(snail, level, player, 60); // 1 s : encore à découvert
        assertEquals(Enemy.Action.WALK, snail.getAction());

        steps(snail, level, player, 40); // au-delà de 1,5 s
        assertEquals(Enemy.Action.SHELL, snail.getAction());
    }

    @Test
    void hidingIsSignalledExactlyOnce() {
        Level level = flat(40);
        Enemy snail = exposedSnailAt(level, 300);
        assertFalse(snail.consumeAlerted());

        snail.update(level, playerAt(snail.getX() - Player.WIDTH - 20), DT);
        assertTrue(snail.consumeAlerted());
        assertFalse(snail.consumeAlerted(), "le claquement de la coquille n'est signalé qu'une fois");
        steps(snail, level, playerAt(snail.getX() - Player.WIDTH - 20), 30);
        assertFalse(snail.consumeAlerted());
    }

    // ----- Dans la coquille -----

    @Test
    void aShelledSnailIsMotionlessUntouchableAndStillAlive() {
        Level level = flat(40);
        Enemy snail = exposedSnailAt(level, 300);
        Player player = playerAt(snail.getX() - Player.WIDTH - 20);
        snail.update(level, player, DT);
        assertTrue(snail.isShelled());
        double x = snail.getX();

        steps(snail, level, player, 60);

        assertEquals(x, snail.getX(), EPS);
        assertEquals(0.0, snail.getVx());
        assertFalse(snail.canBeHit());
        assertFalse(snail.isHidden(), "rentré dans sa coquille, pas enfoui : il reste dessiné");
        assertFalse(snail.damage(5), "rien ne l'atteint dans sa coquille");
        assertTrue(snail.isAlive());
        assertFalse(snail.isRecovering());
    }

    @Test
    void theShellLastsThenItComesOutVulnerableThenStaysExposedBeforeHidingAgain() {
        Level level = flat(40);
        Enemy snail = exposedSnailAt(level, 300);
        Player player = playerAt(snail.getX() - Player.WIDTH - 30); // reste là, à 30 px

        snail.update(level, player, DT);
        assertEquals(Enemy.Action.SHELL, snail.getAction());

        // Dans la coquille : 1,8 s (108 pas).
        int inShell = stepsWhile(snail, level, player, Enemy.Action.SHELL, 400);
        assertTrue(inShell >= 106 && inShell <= 112, "pas dans la coquille : " + inShell);

        // Il ressort : déjà vulnérable, encore immobile, 0,24 s (15 pas).
        assertEquals(Enemy.Action.UNSHELL, snail.getAction());
        assertTrue(snail.canBeHit());
        assertEquals(0.0, snail.getVx());
        int unshelling = stepsWhile(snail, level, player, Enemy.Action.UNSHELL, 100);
        assertTrue(unshelling >= 13 && unshelling <= 17, "pas de sortie : " + unshelling);

        // À découvert : il marche pendant 1,5 s sans pouvoir se recacher, joueur pourtant tout près.
        assertEquals(Enemy.Action.WALK, snail.getAction());
        assertFalse(snail.isFacingRight(), "il garde le regard tourné vers le joueur");
        assertTrue(snail.getVx() < 0);
        int exposed = stepsWhile(snail, level, player, Enemy.Action.WALK, 400);
        assertTrue(exposed >= 88 && exposed <= 93, "pas à découvert : " + exposed);

        // Puis, le joueur étant toujours là, il rentre de nouveau.
        assertEquals(Enemy.Action.SHELL, snail.getAction());
    }

    @Test
    void doesNotComeOutWhileThePlayerIsOnTopOfIt() {
        Level level = flat(40);
        Enemy snail = exposedSnailAt(level, 300);
        Player onIt = playerAt(snail.getX() + 5); // chevauche l'escargot
        snail.update(level, onIt, DT);
        assertEquals(Enemy.Action.SHELL, snail.getAction());

        steps(snail, level, onIt, 300); // bien plus que les 1,8 s de la coquille
        assertEquals(Enemy.Action.SHELL, snail.getAction());

        snail.update(level, playerAt(snail.getX() - 100), DT);
        assertEquals(Enemy.Action.UNSHELL, snail.getAction());
    }

    // ----- Flèches -----

    private static Arrow arrowAt(double x, double y, boolean right) {
        return new Arrow(x, y, right);
    }

    @Test
    void hidesWhenAnArrowIsFiredTowardItInRange() {
        Level level = flat(40);
        Enemy snail = exposedSnailAt(level, 300); // x = 288, centre 299
        double y = SNAIL_Y + 3; // même hauteur que le tir d'un joueur au sol

        snail.onArrowFired(arrowAt(200, y, true));

        assertEquals(Enemy.Action.SHELL, snail.getAction());
        assertTrue(snail.consumeAlerted());
    }

    @Test
    void ignoresArrowsFiredAwayTooFarOrOutOfLine() {
        Level level = flat(40);

        Enemy away = exposedSnailAt(level, 300);
        away.onArrowFired(arrowAt(400, SNAIL_Y + 3, true)); // il est derrière la flèche
        assertEquals(Enemy.Action.WALK, away.getAction());

        Enemy wrongWay = exposedSnailAt(level, 300);
        wrongWay.onArrowFired(arrowAt(200, SNAIL_Y + 3, false)); // elle part dans l'autre sens
        assertEquals(Enemy.Action.WALK, wrongWay.getAction());

        Enemy far = exposedSnailAt(level, 300);
        far.onArrowFired(arrowAt(100, SNAIL_Y + 3, true)); // portée de 160 px dépassée
        assertEquals(Enemy.Action.WALK, far.getAction());

        Enemy above = exposedSnailAt(level, 300);
        above.onArrowFired(arrowAt(200, SNAIL_Y - 20, true)); // tir en l'air, passe au-dessus
        assertEquals(Enemy.Action.WALK, above.getAction());
    }

    @Test
    void anArrowDoesNotMakeItHideWhileItIsStillExposedOrStunnedOrAlreadyInItsShell() {
        Level level = flat(40);

        Enemy fresh = snailAt(300); // pas encore resté assez longtemps à découvert
        fresh.onArrowFired(arrowAt(200, SNAIL_Y + 3, true));
        assertEquals(Enemy.Action.WALK, fresh.getAction());

        Enemy stunned = exposedSnailAt(level, 300);
        assertFalse(stunned.damage(1));
        stunned.onArrowFired(arrowAt(200, SNAIL_Y + 3, true));
        assertEquals(Enemy.Action.WALK, stunned.getAction());

        Enemy shelled = exposedSnailAt(level, 300);
        shelled.onArrowFired(arrowAt(200, SNAIL_Y + 3, true));
        steps(shelled, level, null, 30);
        double inShell = shelled.getActionTime();
        shelled.onArrowFired(arrowAt(200, SNAIL_Y + 3, true));
        assertEquals(inShell, shelled.getActionTime(), EPS, "la coquille ne repart pas de zéro");
    }

    @Test
    void twoArrowsKillItOnceOutOfItsShell() {
        Level level = flat(40);
        Enemy snail = snailAt(300);

        assertFalse(snail.damage(EnemyType.SNAIL.arrowDamage()));
        assertTrue(snail.isRecovering());
        steps(snail, level, null, 30); // fin de la pause qui suit un coup
        assertTrue(snail.damage(EnemyType.SNAIL.arrowDamage()));
        assertFalse(snail.isAlive());
    }

    @Test
    void oneStompKillsIt() {
        assertTrue(snailAt(300).damage(EnemyType.SNAIL.stompDamage()));
    }

    @Test
    void aHitSnailIsStunnedThenWalksAgain() {
        Level level = flat(40);
        Enemy snail = snailAt(300);
        assertFalse(snail.damage(1));
        double x = snail.getX();

        steps(snail, level, null, 20); // 0,33 s : figé
        assertEquals(x, snail.getX(), EPS);
        steps(snail, level, null, 40);
        assertFalse(snail.isRecovering());
        assertTrue(snail.getX() < x);
    }

    // ----- Dans le monde -----

    /** Arène de 40 colonnes : le joueur apparaît en {@code spawnCol, spawnRow}, l'escargot en {@code snailCol}. */
    private static World worldWithSnail(int spawnCol, int spawnRow, int snailCol) {
        TileType[][] grid = new TileType[9][40];
        for (int row = 0; row < grid.length; row++) {
            Arrays.fill(grid[row], row >= GROUND_ROW ? TileType.SOLID : TileType.EMPTY);
        }
        grid[5][38] = TileType.FINISH;
        Level level = new Level(new LevelDescriptor("snail_world", "Snail World", 37, "/inutile"),
                TILE, grid, spawnCol, spawnRow, 38, List.of(),
                List.of(new Level.EnemySpawn(EnemyType.SNAIL, snailCol, 5)));
        return new World(level);
    }

    private static boolean has(World world, GameEvent.Type type) {
        return world.getEvents().stream().anyMatch(event -> event.type() == type);
    }

    private static void idle(World world, int count) {
        for (int i = 0; i < count; i++) {
            world.update(DT, false, false, false, false);
        }
    }

    @Test
    void theSnailIsPlacedOnTheGroundOfItsCell() {
        World world = worldWithSnail(2, 5, 10);
        Enemy snail = world.getEnemies().get(0);

        assertEquals(EnemyType.SNAIL, snail.getType());
        assertEquals(SNAIL_Y, snail.getY(), EPS);
        assertEquals(10 * TILE + (TILE - EnemyType.SNAIL.width()) / 2.0, snail.getX(), EPS);
    }

    @Test
    void walkingIntoAnExposedSnailCostsALife() {
        World world = worldWithSnail(2, 5, 4); // à 17 px du joueur, encore « à découvert »
        boolean lifeLost = false;

        for (int i = 0; i < 40 && !lifeLost; i++) {
            world.update(DT, false, true, false, false);
            lifeLost = has(world, GameEvent.Type.LIFE_LOST);
        }

        assertTrue(lifeLost, "le contact avec un escargot sorti blesse");
        assertEquals(3, world.getPlayer().getLives());
    }

    @Test
    void aShelledSnailHurtsNobodyAndLetsThePlayerWalkThrough() {
        World world = worldWithSnail(2, 5, 12); // le joueur est à plus de 100 px
        idle(world, EXPOSED_STEPS); // il est resté assez longtemps à découvert
        boolean hid = false;

        for (int i = 0; i < 200; i++) {
            world.update(DT, false, true, false, false); // le joueur marche droit sur lui
            hid |= has(world, GameEvent.Type.ENEMY_ALERT);
            assertFalse(has(world, GameEvent.Type.LIFE_LOST), "pas de blessure au pas " + i);
        }

        assertTrue(hid, "l'escargot s'est caché à l'approche du joueur");
        assertEquals(4, world.getPlayer().getLives());
        assertTrue(world.getPlayer().getX() > world.getEnemies().get(0).getX(),
                "le joueur est passé de l'autre côté");
    }

    @Test
    void jumpingOnAnExposedSnailKillsItAtOnce() {
        World world = worldWithSnail(6, 1, 6); // le joueur tombe du ciel sur lui
        GameEvent kill = null;

        for (int i = 0; i < 90 && kill == null; i++) {
            world.update(DT, false, false, false, false);
            assertFalse(has(world, GameEvent.Type.LIFE_LOST));
            kill = world.getEvents().stream()
                    .filter(e -> e.type() == GameEvent.Type.ENEMY_KILLED).findFirst().orElse(null);
        }

        assertNotNull(kill, "un saut sur la tête le vainc");
        assertEquals(EnemyType.SNAIL, kill.enemyType());
        assertEquals(EnemyType.SNAIL.diamonds(), kill.value());
        assertEquals(EnemyType.SNAIL.diamonds(), world.getScore().getDiamonds());
        assertTrue(world.getEnemies().isEmpty());
        assertEquals(4, world.getPlayer().getLives());
    }

    @Test
    void twoArrowsAtTheRightMomentKillItWithoutItHiding() {
        World world = worldWithSnail(2, 5, 8);
        GameEvent kill = null;
        int shots = 0;

        for (int i = 0; i < 200 && kill == null; i++) {
            boolean shoot = i == 0 || i == 45; // la pause qui suit un coup dure 0,4 s
            world.update(DT, false, false, false, shoot);
            if (has(world, GameEvent.Type.SHOOT)) {
                shots++;
            }
            assertFalse(has(world, GameEvent.Type.ENEMY_ALERT), "il n'a pas eu le temps de se cacher");
            kill = world.getEvents().stream()
                    .filter(e -> e.type() == GameEvent.Type.ENEMY_KILLED).findFirst().orElse(null);
        }

        assertNotNull(kill, "deux flèches bien espacées le vainquent");
        assertEquals(2, shots);
        assertFalse(kill.facingRight());
        assertEquals(EnemyType.SNAIL.diamonds(), world.getScore().getDiamonds());
    }

    @Test
    void shootingAnExposedSnailAfterItsWindowMakesItHideAndTheArrowPassesThrough() {
        World world = worldWithSnail(2, 5, 8); // à environ 80 px du joueur
        idle(world, 95); // l'escargot peut maintenant se protéger
        assertFalse(world.getEnemies().get(0).isShelled());

        world.update(DT, false, false, false, true); // le joueur tire vers lui
        assertTrue(has(world, GameEvent.Type.SHOOT));
        GameEvent alert = world.getEvents().stream()
                .filter(e -> e.type() == GameEvent.Type.ENEMY_ALERT).findFirst().orElse(null);
        assertNotNull(alert, "l'escargot réagit au tir");
        assertEquals(EnemyType.SNAIL, alert.enemyType());
        assertTrue(world.getEnemies().get(0).isShelled());

        for (int i = 0; i < 80; i++) { // la flèche vole puis disparaît
            world.update(DT, false, false, false, false);
            assertFalse(has(world, GameEvent.Type.ENEMY_HIT), "la flèche traverse la coquille");
            assertFalse(has(world, GameEvent.Type.ENEMY_KILLED));
        }
        assertTrue(world.getArrows().isEmpty());
        assertEquals(1, world.getEnemies().size());
        assertTrue(world.getEnemies().get(0).isAlive());
    }

    @Test
    void shootingAwayFromTheSnailDoesNotMakeItHide() {
        World world = worldWithSnail(8, 5, 2); // l'escargot est à gauche, le joueur regarde à droite
        idle(world, 95);

        world.update(DT, false, false, false, true);

        assertTrue(has(world, GameEvent.Type.SHOOT));
        assertFalse(has(world, GameEvent.Type.ENEMY_ALERT));
        assertFalse(world.getEnemies().get(0).isShelled());
    }
}
