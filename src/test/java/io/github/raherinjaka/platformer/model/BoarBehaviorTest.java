package io.github.raherinjaka.platformer.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.raherinjaka.platformer.model.enemy.BoarBehavior;
import io.github.raherinjaka.platformer.model.enemy.Enemy;
import io.github.raherinjaka.platformer.model.enemy.EnemyType;
import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.model.level.LevelDescriptor;
import io.github.raherinjaka.platformer.model.level.TileType;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Comportement du sanglier : patrouille, repérage, charge, arrêts, coups et contact. */
class BoarBehaviorTest {

    private static final double DT = 1.0 / 60.0;
    private static final int TILE = 16;
    /** Première ligne de sol : le sanglier (22 px) a les pieds à y = 96, donc y = 74. */
    private static final int GROUND_ROW = 6;
    private static final double BOAR_Y = GROUND_ROW * TILE - EnemyType.BOAR.height();
    private static final double PLAYER_Y = GROUND_ROW * TILE - Player.HEIGHT;
    private static final double EPS = 1e-6;

    /** Sol plat (lignes 6 à 8) ; {@code shaper} y creuse des trous ou y pose des obstacles. */
    private static Level arena(int width, Consumer<TileType[][]> shaper) {
        TileType[][] grid = new TileType[9][width];
        for (int row = 0; row < grid.length; row++) {
            Arrays.fill(grid[row], row >= GROUND_ROW ? TileType.SOLID : TileType.EMPTY);
        }
        shaper.accept(grid);
        grid[5][width - 2] = TileType.FINISH;
        return new Level(new LevelDescriptor("boar_arena", "Boar Arena", width - 3, "/inutile"),
                TILE, grid, 1, 5, width - 2, List.of(), List.of());
    }

    private static Level flat(int width) {
        return arena(width, grid -> { });
    }

    private static Enemy boarAt(double x) {
        return new Enemy(EnemyType.BOAR, x, BOAR_Y);
    }

    private static Player playerAt(double x) {
        return new Player(x, PLAYER_Y);
    }

    private static void steps(Enemy boar, Level level, Entity target, int count) {
        for (int i = 0; i < count; i++) {
            boar.update(level, target, DT);
        }
    }

    /** Avance jusqu'à ce que l'action voulue commence ; échoue si elle n'arrive pas à temps. */
    private static void until(Enemy boar, Level level, Entity target, Enemy.Action action, int limit) {
        for (int i = 0; i < limit && boar.getAction() != action; i++) {
            boar.update(level, target, DT);
        }
        assertEquals(action, boar.getAction());
    }

    // ----- Données du type -----

    @Test
    void boarIsAGroundEnemyWithoutAttackThatHurtsByContact() {
        EnemyType boar = EnemyType.BOAR;
        assertEquals('P', boar.symbol());
        assertTrue(boar.behavior().needsGround());
        assertTrue(boar.attack().isEmpty());
        assertEquals(3, boar.health());
        assertEquals(2, boar.stompDamage());
        assertEquals(1, boar.arrowDamage());
        assertEquals(3, boar.diamonds());
        assertEquals(26.0, boar.speed());
    }

    @Test
    void behaviorParametersAreValidated() {
        assertThrows(IllegalArgumentException.class, () -> new BoarBehavior(0, 0.5, 125, 176, 1.1));
        assertThrows(IllegalArgumentException.class, () -> new BoarBehavior(112, -1, 125, 176, 1.1));
        assertThrows(IllegalArgumentException.class,
                () -> new BoarBehavior(112, 0.5, Double.NaN, 176, 1.1));
        assertThrows(IllegalArgumentException.class,
                () -> new BoarBehavior(112, 0.5, 125, Double.POSITIVE_INFINITY, 1.1));
        assertThrows(IllegalArgumentException.class, () -> new BoarBehavior(112, 0.5, 125, 176, 0));
    }

    // ----- Patrouille et repérage -----

    @Test
    void patrolsAtWalkingSpeedWhenThePlayerIsNotAround() {
        Level level = flat(40);
        Enemy boar = boarAt(400);

        steps(boar, level, playerAt(20), 60);

        assertEquals(Enemy.Action.WALK, boar.getAction());
        assertEquals(400 - 26.0, boar.getX(), 0.01);
        assertFalse(boar.isFacingRight());
    }

    @Test
    void worksWithoutAnyTarget() {
        Level level = flat(40);
        Enemy boar = boarAt(400);

        steps(boar, level, null, 30);
        boar.update(level, DT); // surcharge sans cible

        assertEquals(Enemy.Action.WALK, boar.getAction());
        assertTrue(boar.getX() < 400);
    }

    @Test
    void seesAPlayerInFrontAndSnortsOnceBeforeCharging() {
        Level level = flat(40);
        Enemy boar = boarAt(300);
        Player player = playerAt(188); // 100 px devant son museau

        boar.update(level, player, DT);

        assertEquals(Enemy.Action.ALERT, boar.getAction());
        assertTrue(boar.consumeAlerted());
        assertFalse(boar.consumeAlerted(), "le souffle n'est signalé qu'une fois");
        double alertX = boar.getX();
        assertFalse(boar.isFacingRight());

        // Pendant l'alerte il reste immobile, puis il charge vers la gauche.
        for (int i = 0; i < 25; i++) {
            boar.update(level, player, DT);
            assertEquals(Enemy.Action.ALERT, boar.getAction());
            assertEquals(alertX, boar.getX(), EPS);
        }
        until(boar, level, player, Enemy.Action.CHARGE, 20);
        assertEquals(-BoarBehavior.DEFAULT_CHARGE_SPEED, boar.getVx(), EPS);
    }

    @Test
    void seesExactlyAtTheDetectionRangeButNotBeyond() {
        Level level = flat(40);

        Enemy near = boarAt(300);
        near.update(level, playerAt(300 - BoarBehavior.DEFAULT_DETECT_RANGE - Player.WIDTH), DT);
        assertEquals(Enemy.Action.ALERT, near.getAction());

        Enemy far = boarAt(300);
        far.update(level, playerAt(300 - BoarBehavior.DEFAULT_DETECT_RANGE - Player.WIDTH - 1), DT);
        assertEquals(Enemy.Action.WALK, far.getAction());
    }

    @Test
    void ignoresAPlayerBehindItOrAbove() {
        Level level = flat(40);

        Enemy behind = boarAt(300); // il regarde à gauche, le joueur est à sa droite
        behind.update(level, playerAt(360), DT);
        assertEquals(Enemy.Action.WALK, behind.getAction());

        Enemy below = boarAt(300);
        below.update(level, new Player(188, BOAR_Y - 40), DT); // pieds bien au-dessus de son dos
        assertEquals(Enemy.Action.WALK, below.getAction());
    }

    @Test
    void chargesToTheRightWhenFacingRightAndFlipsItsSpriteDirection() {
        Level level = flat(40);
        Enemy boar = boarAt(200);
        boar.setVx(EnemyType.BOAR.speed()); // patrouille vers la droite
        Player player = playerAt(260); // gap = 260 - 232 = 28 devant lui

        boar.update(level, player, DT);
        assertEquals(Enemy.Action.ALERT, boar.getAction());
        assertTrue(boar.isFacingRight());
        until(boar, level, player, Enemy.Action.CHARGE, 40);
        assertEquals(BoarBehavior.DEFAULT_CHARGE_SPEED, boar.getVx(), EPS);
    }

    // ----- Charge -----

    @Test
    void aChargeOnOpenGroundStopsAfterTheMaximumDistance() {
        Level level = flat(60);
        Enemy boar = boarAt(700);
        Player player = playerAt(588);

        until(boar, level, player, Enemy.Action.CHARGE, 60);
        double startX = boar.getX();
        until(boar, level, player, Enemy.Action.REST, 200);

        double travelled = startX - boar.getX();
        assertTrue(travelled >= BoarBehavior.DEFAULT_MAX_CHARGE_DISTANCE, "distance : " + travelled);
        assertTrue(travelled < BoarBehavior.DEFAULT_MAX_CHARGE_DISTANCE + 3.0, "distance : " + travelled);
        assertEquals(0.0, boar.getVx());
        assertEquals(BOAR_Y, boar.getY(), EPS);
    }

    /** Ce qui barre la route du sanglier à la colonne 12. */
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
                    // Comme au niveau 2 : l'eau prend la place des deux lignes de sol, du terrain dessous.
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
    void aChargeStopsInFrontOfEveryObstacleAndNeverFalls(Obstacle obstacle) {
        Level level = levelWith(obstacle);
        Enemy boar = boarAt(256);
        Player player = playerAt(180); // 64 px devant lui, de l'autre côté de l'obstacle
        double leftLimit = 13 * TILE; // le bord gauche du sanglier ne doit jamais entrer dans la colonne 12
        double minX = boar.getX();
        boolean charged = false;
        boolean rested = false;

        for (int i = 0; i < 300; i++) {
            boar.update(level, player, DT);
            charged |= boar.getAction() == Enemy.Action.CHARGE;
            rested |= boar.getAction() == Enemy.Action.REST;
            minX = Math.min(minX, boar.getX());
            assertTrue(boar.getX() >= leftLimit - EPS, obstacle + " : x = " + boar.getX());
            assertEquals(BOAR_Y, boar.getY(), EPS, obstacle + " : il ne doit jamais tomber");
        }

        assertTrue(charged && rested, obstacle + " : charge puis repos attendus");
        assertTrue(minX < leftLimit + 3.0, obstacle + " : il doit avoir couru jusqu'à l'obstacle (" + minX + ")");
    }

    @ParameterizedTest
    @EnumSource(Obstacle.class)
    void afterTheChargeItRestsThenTurnsAroundAndPatrols(Obstacle obstacle) {
        Level level = levelWith(obstacle);
        Enemy boar = boarAt(256);
        Player player = playerAt(180);

        until(boar, level, player, Enemy.Action.REST, 200);
        double restX = boar.getX();
        steps(boar, level, player, 30);
        assertEquals(Enemy.Action.REST, boar.getAction(), "encore essoufflé");
        assertEquals(restX, boar.getX(), EPS);
        assertFalse(boar.isFacingRight());

        until(boar, level, player, Enemy.Action.WALK, 60);
        assertTrue(boar.isFacingRight(), obstacle + " : demi-tour attendu face à l'obstacle");
        assertEquals(EnemyType.BOAR.speed(), boar.getVx(), EPS);
        double before = boar.getX();
        steps(boar, level, player, 30);
        assertTrue(boar.getX() > before, "il s'éloigne de l'obstacle");
    }

    @Test
    void afterAChargeThatEndedOnOpenGroundItKeepsItsDirection() {
        Level level = flat(60);
        Enemy boar = boarAt(700);
        Player player = playerAt(588);

        until(boar, level, player, Enemy.Action.REST, 300);
        until(boar, level, new Player(0, PLAYER_Y), Enemy.Action.WALK, 100);

        assertFalse(boar.isFacingRight());
        assertEquals(-EnemyType.BOAR.speed(), boar.getVx(), EPS);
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
        Enemy boar = boarAt(8 * TILE);
        boolean charged = false;
        boolean turnedRight = false;

        for (int i = 0; i < 4000; i++) {
            double playerX = (i / 120) % 2 == 0 ? 6 * TILE : 19 * TILE;
            boar.update(level, playerAt(playerX), DT);
            charged |= boar.getAction() == Enemy.Action.CHARGE;
            turnedRight |= boar.isFacingRight();
            assertTrue(boar.getX() >= 5 * TILE - EPS, "sorti par la gauche : " + boar.getX());
            assertTrue(boar.getX() + boar.getWidth() <= 21 * TILE + EPS,
                    "sorti par la droite : " + boar.getX());
            assertEquals(BOAR_Y, boar.getY(), EPS);
        }
        assertTrue(charged, "il aurait dû charger au moins une fois");
        assertTrue(turnedRight);
    }

    // ----- Coups reçus -----

    @Test
    void aHitBoarIsStunnedThenResumesWhatItWasDoing() {
        Level level = flat(40);
        Enemy boar = boarAt(300);

        assertFalse(boar.damage(1));
        assertTrue(boar.isRecovering());
        assertFalse(boar.canBeHit());
        double x = boar.getX();

        steps(boar, level, null, 20); // 0,33 s : encore figé
        assertEquals(x, boar.getX(), EPS);

        steps(boar, level, null, 30);
        assertFalse(boar.isRecovering());
        assertTrue(boar.getX() < x, "il se remet en marche");
    }

    @Test
    void aStunnedChargingBoarStopsMovingUntilItRecovers() {
        Level level = flat(60);
        Enemy boar = boarAt(700);
        Player player = playerAt(588);
        until(boar, level, player, Enemy.Action.CHARGE, 60);
        steps(boar, level, player, 10);

        assertFalse(boar.damage(1));
        double x = boar.getX();
        steps(boar, level, player, 20);

        assertEquals(x, boar.getX(), EPS);
        assertEquals(Enemy.Action.CHARGE, boar.getAction());
        steps(boar, level, player, 20);
        assertTrue(boar.getX() < x, "la charge reprend");
    }

    @Test
    void twoStompsOrThreeArrowsKillIt() {
        Level level = flat(40);

        Enemy stomped = boarAt(300);
        assertFalse(stomped.damage(EnemyType.BOAR.stompDamage()));
        steps(stomped, level, null, 30); // fin de la pause qui suit un coup
        assertTrue(stomped.damage(EnemyType.BOAR.stompDamage()));
        assertFalse(stomped.isAlive());

        Enemy shot = boarAt(300);
        for (int arrow = 1; arrow <= 3; arrow++) {
            assertEquals(arrow == 3, shot.damage(EnemyType.BOAR.arrowDamage()), "flèche " + arrow);
            steps(shot, level, null, 30);
        }
        assertFalse(shot.isAlive());
    }

    // ----- Dans le monde -----

    /** Arène à deux colonnes de mur de chaque côté ; le sanglier est en colonne {@code boarCol}. */
    private static World worldWithBoar(int spawnCol, int spawnRow, int boarCol) {
        TileType[][] grid = new TileType[9][40];
        for (int row = 0; row < grid.length; row++) {
            Arrays.fill(grid[row], row >= GROUND_ROW ? TileType.SOLID : TileType.EMPTY);
        }
        grid[5][38] = TileType.FINISH;
        Level level = new Level(new LevelDescriptor("boar_world", "Boar World", 37, "/inutile"),
                TILE, grid, spawnCol, spawnRow, 38, List.of(),
                List.of(new Level.EnemySpawn(EnemyType.BOAR, boarCol, 5)));
        return new World(level);
    }

    private static boolean has(World world, GameEvent.Type type) {
        return world.getEvents().stream().anyMatch(event -> event.type() == type);
    }

    @Test
    void theBoarIsPlacedOnTheGroundOfItsCell() {
        World world = worldWithBoar(2, 5, 10);
        Enemy boar = world.getEnemies().get(0);

        assertEquals(EnemyType.BOAR, boar.getType());
        assertEquals(BOAR_Y, boar.getY(), EPS);
        assertEquals(10 * TILE + (TILE - EnemyType.BOAR.width()) / 2.0, boar.getX(), EPS);
    }

    @Test
    void aStandingPlayerIsSnortedAtThenRunOverAndLosesALife() {
        World world = worldWithBoar(2, 5, 10); // gap de 108 px entre son museau et le joueur
        boolean alert = false;
        boolean lifeLost = false;
        int alertStep = -1;
        int lifeStep = -1;

        for (int i = 0; i < 200 && !lifeLost; i++) {
            world.update(DT, false, false, false, false);
            if (has(world, GameEvent.Type.ENEMY_ALERT)) {
                assertFalse(alert, "un seul souffle");
                alert = true;
                alertStep = i;
                GameEvent event = world.getEvents().stream()
                        .filter(e -> e.type() == GameEvent.Type.ENEMY_ALERT).findFirst().orElseThrow();
                assertEquals(EnemyType.BOAR, event.enemyType());
            }
            if (has(world, GameEvent.Type.LIFE_LOST)) {
                lifeLost = true;
                lifeStep = i;
            }
        }

        assertTrue(alert, "le souffle précède la charge");
        assertTrue(lifeLost, "le joueur immobile est percuté");
        assertTrue(lifeStep - alertStep > 30, "la charge laisse au moins 0,5 s pour réagir");
        assertEquals(3, world.getPlayer().getLives());
    }

    @Test
    void jumpingOnTheBoardamagesItWithoutHurtingThePlayer() {
        // Le joueur tombe du ciel sur le sanglier : saut sur la tête = 2 points de dégâts.
        World world = worldWithBoar(6, 1, 6);
        boolean hit = false;

        for (int i = 0; i < 90 && !hit; i++) {
            world.update(DT, false, false, false, false);
            hit = has(world, GameEvent.Type.ENEMY_HIT);
            assertFalse(has(world, GameEvent.Type.LIFE_LOST), "pas de blessure en sautant dessus");
        }

        assertTrue(hit);
        Enemy boar = world.getEnemies().get(0);
        assertTrue(boar.isAlive());
        assertTrue(boar.isRecovering());
        assertEquals(4, world.getPlayer().getLives());
    }

    @Test
    void arrowsKillItAndTheDeathEventCarriesItsFacing() {
        // Joueur en colonne 2 qui tire vers la droite ; le sanglier est à 76 px.
        World world = worldWithBoar(2, 5, 8);
        GameEvent kill = null;
        int arrows = 0;

        for (int i = 0; i < 400 && kill == null; i++) {
            world.update(DT, false, false, false, true);
            if (has(world, GameEvent.Type.SHOOT)) {
                arrows++;
            }
            kill = world.getEvents().stream()
                    .filter(e -> e.type() == GameEvent.Type.ENEMY_KILLED).findFirst().orElse(null);
        }

        assertNotNull(kill, "le sanglier doit tomber sous les flèches");
        assertEquals(EnemyType.BOAR, kill.enemyType());
        assertEquals(EnemyType.BOAR.diamonds(), kill.value());
        assertFalse(kill.facingRight(), "il regardait vers le joueur, donc vers la gauche");
        assertEquals(EnemyType.BOAR.diamonds(), world.getScore().getDiamonds());
        assertTrue(world.getEnemies().isEmpty());
        assertTrue(arrows >= 3, "3 flèches nécessaires : " + arrows);
        assertEquals(4, world.getPlayer().getLives(), "le sanglier a été abattu avant d'arriver");
    }
}
