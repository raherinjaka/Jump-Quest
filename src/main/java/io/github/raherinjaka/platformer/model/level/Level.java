package io.github.raherinjaka.platformer.model.level;

import io.github.raherinjaka.platformer.model.enemy.EnemyType;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Données immuables d'un niveau chargé (grille de tuiles, spawn, arrivée).
 * Aucune dépendance JavaFX.
 */
public final class Level {

    /** Case de la grille. */
    public record Cell(int col, int row) { }

    /** Ennemi à créer sur une case. */
    public record EnemySpawn(EnemyType type, int col, int row) { }

    /** Début d'une zone d'ambiance : elle dure jusqu'au début de la suivante. */
    public record ZoneStart(Zone zone, int col) { }

    private final LevelDescriptor descriptor;
    private final int tileSize;
    private final int widthTiles;
    private final int heightTiles;
    private final TileType[][] grid;
    private final int spawnCol;
    private final int spawnRow;
    private final int finishCol;
    private final List<Cell> coinCells;
    private final List<EnemySpawn> enemySpawns;
    /** Débuts de zones triés par colonne ; le premier est toujours à la colonne 0. */
    private final List<ZoneStart> zones;

    /** Niveau sans pièces. */
    public Level(LevelDescriptor descriptor, int tileSize, TileType[][] grid,
            int spawnCol, int spawnRow, int finishCol) {
        this(descriptor, tileSize, grid, spawnCol, spawnRow, finishCol, List.of());
    }

    public Level(LevelDescriptor descriptor, int tileSize, TileType[][] grid,
            int spawnCol, int spawnRow, int finishCol, List<Cell> coinCells) {
        this(descriptor, tileSize, grid, spawnCol, spawnRow, finishCol, coinCells, List.of());
    }

    public Level(LevelDescriptor descriptor, int tileSize, TileType[][] grid,
            int spawnCol, int spawnRow, int finishCol, List<Cell> coinCells,
            List<EnemySpawn> enemySpawns) {
        this(descriptor, tileSize, grid, spawnCol, spawnRow, finishCol, coinCells, enemySpawns,
                List.of());
    }

    /**
     * @param zoneStarts débuts de zones (peut être vide : tout le niveau est alors en forêt) ;
     *                   les colonnes doivent être dans la grille et toutes différentes
     */
    public Level(LevelDescriptor descriptor, int tileSize, TileType[][] grid,
            int spawnCol, int spawnRow, int finishCol, List<Cell> coinCells,
            List<EnemySpawn> enemySpawns, List<ZoneStart> zoneStarts) {
        this.descriptor = Objects.requireNonNull(descriptor, "descriptor requis");
        if (tileSize <= 0) {
            throw new IllegalArgumentException("tileSize invalide : " + tileSize);
        }
        if (grid == null || grid.length == 0 || grid[0] == null || grid[0].length == 0) {
            throw new IllegalArgumentException("Grille de niveau vide");
        }
        this.tileSize = tileSize;
        this.heightTiles = grid.length;
        this.widthTiles = grid[0].length;
        this.grid = new TileType[heightTiles][widthTiles];
        for (int r = 0; r < heightTiles; r++) {
            if (grid[r] == null || grid[r].length != widthTiles) {
                throw new IllegalArgumentException("Ligne " + r + " de longueur incohérente");
            }
            System.arraycopy(grid[r], 0, this.grid[r], 0, widthTiles);
        }
        if (!isInside(spawnCol, spawnRow)) {
            throw new IllegalArgumentException("Spawn hors grille : (" + spawnCol + "," + spawnRow + ")");
        }
        if (finishCol < 0 || finishCol >= widthTiles) {
            throw new IllegalArgumentException("Arrivée hors grille : " + finishCol);
        }
        this.spawnCol = spawnCol;
        this.spawnRow = spawnRow;
        this.finishCol = finishCol;
        this.coinCells = List.copyOf(Objects.requireNonNull(coinCells, "coinCells requis"));
        this.enemySpawns = List.copyOf(Objects.requireNonNull(enemySpawns, "enemySpawns requis"));
        for (EnemySpawn spawn : this.enemySpawns) {
            if (!isInside(spawn.col(), spawn.row())) {
                throw new IllegalArgumentException("Ennemi hors grille : " + spawn);
            }
        }
        for (Cell cell : this.coinCells) {
            if (!isInside(cell.col(), cell.row())) {
                throw new IllegalArgumentException("Pièce hors grille : " + cell);
            }
        }
        this.zones = normalizeZones(Objects.requireNonNull(zoneStarts, "zoneStarts requis"));
    }

    /** Trie les débuts de zones, vérifie les colonnes et ajoute la forêt à la colonne 0 au besoin. */
    private List<ZoneStart> normalizeZones(List<ZoneStart> zoneStarts) {
        List<ZoneStart> sorted = new ArrayList<>(zoneStarts);
        sorted.sort(Comparator.comparingInt(ZoneStart::col));
        for (int i = 0; i < sorted.size(); i++) {
            ZoneStart start = sorted.get(i);
            if (start.zone() == null || start.col() < 0 || start.col() >= widthTiles) {
                throw new IllegalArgumentException("Zone invalide : " + start);
            }
            if (i > 0 && sorted.get(i - 1).col() == start.col()) {
                throw new IllegalArgumentException("Deux zones à la colonne " + start.col());
            }
        }
        if (sorted.isEmpty() || sorted.get(0).col() != 0) {
            sorted.add(0, new ZoneStart(Zone.FOREST, 0));
        }
        return List.copyOf(sorted);
    }

    /** Débuts de zones triés par colonne (le premier est à la colonne 0). */
    public List<ZoneStart> getZones() {
        return zones;
    }

    /** Zone d'une colonne ; une colonne hors grille prend la zone de la colonne la plus proche. */
    public Zone zoneAt(int col) {
        int clamped = Math.max(0, Math.min(widthTiles - 1, col));
        Zone current = zones.get(0).zone();
        for (ZoneStart start : zones) {
            if (start.col() > clamped) {
                break;
            }
            current = start.zone();
        }
        return current;
    }

    public List<EnemySpawn> getEnemySpawns() {
        return enemySpawns;
    }

    public List<Cell> getCoinCells() {
        return coinCells;
    }

    public boolean isInside(int col, int row) {
        return col >= 0 && col < widthTiles && row >= 0 && row < heightTiles;
    }

    /** Retourne la tuile aux coordonnées données, ou {@link TileType#EMPTY} si hors grille. */
    public TileType getTile(int col, int row) {
        if (!isInside(col, row)) {
            return TileType.EMPTY;
        }
        return grid[row][col];
    }

    public LevelDescriptor getDescriptor() {
        return descriptor;
    }

    public int getTileSize() {
        return tileSize;
    }

    public int getWidthTiles() {
        return widthTiles;
    }

    public int getHeightTiles() {
        return heightTiles;
    }

    public int getWidthPixels() {
        return widthTiles * tileSize;
    }

    public int getHeightPixels() {
        return heightTiles * tileSize;
    }

    public double getSpawnX() {
        return spawnCol * (double) tileSize;
    }

    /** Calcule Y pour poser exactement les pieds de l'entité en bas de la tuile de spawn. */
    public double getSpawnY(int entityHeight) {
        return (spawnRow + 1) * (double) tileSize - entityHeight;
    }

    public int getFinishCol() {
        return finishCol;
    }

    public int getTargetDistanceMeters() {
        return Math.max(1, finishCol - spawnCol);
    }
}
