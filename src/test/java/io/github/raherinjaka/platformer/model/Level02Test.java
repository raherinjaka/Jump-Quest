package io.github.raherinjaka.platformer.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.raherinjaka.platformer.model.enemy.EnemyType;
import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.model.level.LevelRegistry;
import io.github.raherinjaka.platformer.model.level.TextLevelLoader;
import io.github.raherinjaka.platformer.model.level.TileType;
import java.io.IOException;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class Level02Test {

    /** Largeur de l'écran du jeu en tuiles (384 / 16). */
    private static final int SCREEN_TILES = 24;

    private static Level one;
    private static Level two;

    @BeforeAll
    static void load() throws IOException {
        TextLevelLoader loader = new TextLevelLoader(16);
        one = loader.load(LevelRegistry.findById("level_01").orElseThrow());
        two = loader.load(LevelRegistry.findById("level_02").orElseThrow());
    }

    private static Map<EnemyType, Integer> count(Level level) {
        Map<EnemyType, Integer> counts = new EnumMap<>(EnemyType.class);
        for (Level.EnemySpawn spawn : level.getEnemySpawns()) {
            counts.merge(spawn.type(), 1, Integer::sum);
        }
        return counts;
    }

    private static int hazards(Level level) {
        int total = 0;
        for (int row = 0; row < level.getHeightTiles(); row++) {
            for (int col = 0; col < level.getWidthTiles(); col++) {
                if (level.getTile(col, row).isHazard()) {
                    total++;
                }
            }
        }
        return total;
    }

    /**
     * Passages dangereux en bas ou au ras du sol : gouffres sans sol sur la ligne la plus basse et
     * étangs (colonnes contenant de l'eau). Une suite de colonnes voisines compte pour un seul.
     */
    private static int pits(Level level) {
        int bottom = level.getHeightTiles() - 1;
        int pits = 0;
        boolean inPit = false;
        for (int col = 0; col < level.getWidthTiles(); col++) {
            boolean dangerous = !level.getTile(col, bottom).isSolid();
            for (int row = 0; row < level.getHeightTiles() && !dangerous; row++) {
                dangerous = level.getTile(col, row) == TileType.WATER;
            }
            if (dangerous && !inPit) {
                pits++;
            }
            inPit = dangerous;
        }
        return pits;
    }

    @Test
    void levelTwoIsAbout400MetersLongAndTallerThanLevelOne() {
        assertEquals(400, two.getTargetDistanceMeters());
        assertTrue(two.getHeightTiles() > one.getHeightTiles());
        assertTrue(two.getHeightTiles() <= 40);
    }

    @Test
    void levelTwoIsHarderThanLevelOne() {
        Map<EnemyType, Integer> first = count(one);
        Map<EnemyType, Integer> second = count(two);
        for (EnemyType type : EnemyType.values()) {
            assertTrue(second.getOrDefault(type, 0) > first.getOrDefault(type, 0),
                    "plus de " + type + " attendus au niveau 2");
        }
        assertTrue(hazards(two) > hazards(one), "plus de piques");
        assertTrue(pits(two) > pits(one), "plus de trous");
    }

    @Test
    void thereAreNeverMoreThanFourBeesOnOneScreen() {
        for (int start = 0; start + SCREEN_TILES <= two.getWidthTiles(); start++) {
            int from = start;
            long bees = two.getEnemySpawns().stream()
                    .filter(spawn -> spawn.type() == EnemyType.BEE)
                    .filter(spawn -> spawn.col() >= from && spawn.col() < from + SCREEN_TILES)
                    .count();
            assertTrue(bees <= 4, bees + " abeilles à partir de la colonne " + start);
        }
    }

    @Test
    void thereAreEnoughCoinsToRefillTheQuiver() {
        // 10 pièces = 1 recharge de 5 flèches ; au moins quelques recharges complètes.
        assertTrue(two.getCoinCells().size() >= 5 * Player.COINS_PER_REFILL);
    }

    @Test
    void groundEnemiesStandOnSolidBlocksNotOnBranches() {
        for (Level.EnemySpawn spawn : two.getEnemySpawns()) {
            if (spawn.type().behavior().needsGround()) {
                TileType below = two.getTile(spawn.col(), spawn.row() + 1);
                assertTrue(below.isSolid(), spawn + " n'a pas de sol solide dessous : " + below);
            }
        }
    }

    @Test
    void theStartIsOnTheLeftAndTheFinishLineIsFarOnTheRight() {
        assertTrue(two.getSpawnX() < 16 * 10);
        assertTrue(two.getFinishCol() > two.getWidthTiles() - 10);
    }

    @Test
    void levelTwoIsMadeOfForestThenCaveThenAFreshAirRun() {
        assertEquals(185, two.getZones().get(1).col());
        assertEquals(372, two.getZones().get(2).col());
        assertTrue(two.getFinishCol() - 372 >= 10, "au moins 10 m de course à l'air libre avant l'arrivée");
    }

    @Test
    void theCaveIsFullOfBeesAndTheForestHasNone() {
        long caveBees = 0;
        for (Level.EnemySpawn spawn : two.getEnemySpawns()) {
            boolean cave = two.zoneAt(spawn.col()) == io.github.raherinjaka.platformer.model.level.Zone.CAVERN;
            if (spawn.type() == EnemyType.BEE) {
                assertTrue(cave, "abeille hors de la caverne : " + spawn);
                caveBees++;
            }
        }
        assertTrue(caveBees >= 20, "beaucoup d'abeilles attendues dans la caverne : " + caveBees);
    }

    @Test
    void boarsAreOnlyInTheForestAndStandOnEarth() {
        long boars = 0;
        for (Level.EnemySpawn spawn : two.getEnemySpawns()) {
            if (spawn.type() != EnemyType.BOAR) {
                continue;
            }
            boars++;
            assertEquals(io.github.raherinjaka.platformer.model.level.Zone.FOREST, two.zoneAt(spawn.col()),
                    "sanglier hors de la forêt : " + spawn);
            assertEquals(TileType.SOLID, two.getTile(spawn.col(), spawn.row() + 1),
                    "un sanglier se pose sur de la terre : " + spawn);
        }
        assertTrue(boars >= 1, "au moins un sanglier au niveau 2");
        assertEquals(0, count(one).getOrDefault(EnemyType.BOAR, 0), "le niveau 1 ne change pas");
    }

    @Test
    void snailsAreOnlyInTheCaveAndStandOnSolidGround() {
        long snails = 0;
        for (Level.EnemySpawn spawn : two.getEnemySpawns()) {
            if (spawn.type() != EnemyType.SNAIL) {
                continue;
            }
            snails++;
            assertEquals(io.github.raherinjaka.platformer.model.level.Zone.CAVERN, two.zoneAt(spawn.col()),
                    "escargot hors de la caverne : " + spawn);
            assertTrue(two.getTile(spawn.col(), spawn.row() + 1).isSolid(),
                    "un escargot se pose sur du solide : " + spawn);
        }
        assertTrue(snails >= 3, "plusieurs escargots dans la caverne : " + snails);
        assertEquals(0, count(one).getOrDefault(EnemyType.SNAIL, 0), "le niveau 1 ne change pas");
    }

    @Test
    void waterTrapsExistInTheForestTheDescentAndTheCave() {
        boolean forest = false;
        boolean cave = false;
        boolean descent = false;
        for (int row = 0; row < two.getHeightTiles(); row++) {
            for (int col = 0; col < two.getWidthTiles(); col++) {
                if (two.getTile(col, row) == TileType.WATER) {
                    forest |= col < 150;
                    descent |= col >= 150 && col < 185;
                    cave |= col >= 185 && col < 372;
                }
            }
        }
        assertTrue(forest && descent && cave);
    }

    @Test
    void theCeilingIsSolidAboveTheCaveAndOpenSkyAboveTheForest() {
        for (int col = 190; col < 370; col += 7) {
            assertTrue(two.getTile(col, 0).isSolid(), "plafond de miel colonne " + col);
        }
        for (int col = 5; col < 140; col += 7) {
            assertEquals(TileType.EMPTY, two.getTile(col, 0), "ciel colonne " + col);
        }
    }

    @Test
    void theDescentLosesAboutFourteenRowsAndTheClimbGetsThemBack() {
        int forestTop = firstSolidRow(two, 5);
        int caveFloor = firstSolidRow(two, 190);
        int exit = firstSolidRow(two, 380);
        assertEquals(14, forestTop);
        assertEquals(28, caveFloor);
        assertEquals(forestTop, exit);
    }

    @Test
    void noStepOnTheMainPathIsHigherThanTwoRows() {
        // Une marche de plus de 2 lignes (32 px) ne se saute pas : on vérifie chaque colonne voisine
        // hors gouffres et étangs.
        for (int col = 1; col < two.getWidthTiles(); col++) {
            int left = firstSolidRow(two, col - 1);
            int right = firstSolidRow(two, col);
            if (left >= two.getHeightTiles() || right >= two.getHeightTiles()) {
                continue;
            }
            assertTrue(left - right <= 2, "marche trop haute colonne " + col + " : " + (left - right));
        }
    }

    // ----- Équilibrage (LOT 6) -----

    /** Colonnes libres nécessaires à un sanglier pour charger (son corps compris). */
    private static final int BOAR_RUNWAY_TILES = 8;

    private static List<Level.EnemySpawn> spawnsOf(EnemyType type) {
        return two.getEnemySpawns().stream().filter(spawn -> spawn.type() == type).toList();
    }

    /** Vrai si un sanglier posé sur la ligne {@code row} peut occuper cette colonne. */
    private static boolean boarCanStand(int col, int row) {
        if (col < 0 || col >= two.getWidthTiles()) {
            return false;
        }
        // Il mesure 18 px : il dépasse sur la ligne au-dessus de la sienne.
        for (int r = row - 1; r <= row; r++) {
            TileType body = two.getTile(col, r);
            if (body.isSolid() || body.isHazard()) {
                return false;
            }
        }
        return two.getTile(col, row + 1).isSolid();
    }

    /** Première colonne du couloir d'un sanglier, en partant vers la gauche. */
    private static int runwayStart(Level.EnemySpawn boar) {
        int col = boar.col();
        while (boarCanStand(col - 1, boar.row())) {
            col--;
        }
        return col;
    }

    @Test
    void everyBoarHasEnoughRoomToCharge() {
        List<Level.EnemySpawn> boars = spawnsOf(EnemyType.BOAR);
        assertTrue(boars.size() >= 3, "plusieurs sangliers attendus : " + boars.size());
        for (Level.EnemySpawn boar : boars) {
            int end = boar.col();
            while (boarCanStand(end + 1, boar.row())) {
                end++;
            }
            int width = end - runwayStart(boar) + 1;
            assertTrue(width >= BOAR_RUNWAY_TILES, "couloir de " + width + " colonnes pour " + boar);
        }
    }

    @Test
    void noBoarCanReachThePlayerRightAfterAPond() {
        for (Level.EnemySpawn boar : spawnsOf(EnemyType.BOAR)) {
            int start = runwayStart(boar);
            for (int col = start - 2; col < start; col++) {
                assertTrue(two.getTile(col, boar.row() + 1) != TileType.WATER,
                        "le couloir de " + boar + " débouche sur un étang colonne " + col);
            }
        }
    }

    @Test
    void noBoarCanWalkUpToTheSpawn() {
        // Sinon un joueur immobile au départ finit par se faire charger.
        int spawnCol = (int) (two.getSpawnX() / 16);
        for (Level.EnemySpawn boar : spawnsOf(EnemyType.BOAR)) {
            int start = runwayStart(boar);
            double gap = start * 16 - (two.getSpawnX() + Player.WIDTH);
            assertTrue(start > spawnCol && gap > 0, boar + " peut atteindre le départ (colonne " + start + ")");
        }
    }

    @Test
    void oneArrowCannotMakeTwoSnailsHide() {
        List<Level.EnemySpawn> snails = spawnsOf(EnemyType.SNAIL);
        for (Level.EnemySpawn first : snails) {
            for (Level.EnemySpawn second : snails) {
                if (first == second || first.row() != second.row()) {
                    continue;
                }
                double distance = Math.abs(first.col() - second.col()) * 16.0;
                assertTrue(distance > Arrow.MAX_RANGE_PX + EnemyType.SNAIL.width(),
                        first + " et " + second + " trop proches : " + distance + " px");
            }
        }
    }

    @Test
    void theArrowsAloneAreNotEnoughToKillEveryEnemy() {
        int needed = 0;
        for (Level.EnemySpawn spawn : two.getEnemySpawns()) {
            EnemyType type = spawn.type();
            needed += (type.health() + type.arrowDamage() - 1) / type.arrowDamage();
        }
        // Meilleur cas : toutes les pièces ramassées carquois vide.
        int available = Player.ARROWS_PER_QUIVER
                + two.getCoinCells().size() / Player.COINS_PER_REFILL * Player.ARROWS_PER_QUIVER;
        assertTrue(available < needed, available + " flèches pour " + needed + " nécessaires");
        assertTrue(available * 2 >= needed, "au moins la moitié : " + available + " / " + needed);
    }

    @Test
    void theForestAndTheCaveBothGiveArrowRefills() {
        long forest = two.getCoinCells().stream().filter(cell -> cell.col() < 185).count();
        long cave = two.getCoinCells().stream()
                .filter(cell -> cell.col() >= 185 && cell.col() < 372).count();
        assertTrue(forest >= 3 * Player.COINS_PER_REFILL, "pièces avant la caverne : " + forest);
        assertTrue(cave >= 3 * Player.COINS_PER_REFILL, "pièces dans la caverne : " + cave);
    }

    @Test
    void killingEverythingNeverGivesMoreThanFourteenLives() {
        int points = two.getEnemySpawns().stream()
                .mapToInt(spawn -> spawn.type().lifePoints()).sum();
        assertTrue(points <= 14 * Player.LIFE_POINTS_PER_LIFE, points + " points de vie");
    }

    /** Première ligne solide d'une colonne, en ignorant le plafond de la caverne et l'eau. */
    private static int firstSolidRow(Level level, int col) {
        int row = 0;
        // On saute le plafond (miel suspendu depuis le haut du niveau).
        while (row < level.getHeightTiles() && level.getTile(col, row).isSolid()) {
            row++;
        }
        for (; row < level.getHeightTiles(); row++) {
            if (level.getTile(col, row).isSolid()) {
                return row;
            }
            if (level.getTile(col, row) == TileType.WATER) {
                return row + 2; // le fond de l'étang
            }
        }
        return level.getHeightTiles();
    }
}
