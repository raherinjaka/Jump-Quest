package io.github.raherinjaka.platformer.model.level;

import io.github.raherinjaka.platformer.model.enemy.EnemyType;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Chargeur de niveaux au format texte grille (.txt).
 *
 * <p>Symboles reconnus : '.' vide, '#' solide, '=' plateforme traversable,
 * '^' pique, 'R' rocher, 'B' jarre, 'M' miel, 'N' pierre, '~' branche, 'C' pièce, 'G' gobelin,
 * 'A' abeille, 'W' ver, 'S' point de départ (unique), 'F' ligne d'arrivée.
 * Décors sans collision : 'H' grande ruche, 'h' petite ruche, 'Y' fleurs, 'U' champignon, 'K' coffre.
 * Eau piège : 'E' (mortelle comme les piques).
 *
 * <p>Les lignes commençant par ';' sont des commentaires. Les lignes commençant par '@' sont des
 * directives, jamais des lignes de grille : {@code @zone caverne 150} fait commencer la zone
 * « caverne » à la colonne 150 (la première colonne du fichier est la colonne 0) ; elle dure
 * jusqu'à la directive suivante. Noms de zones : {@code foret}, {@code caverne}. Sans directive,
 * tout le niveau est en forêt.
 */
public final class TextLevelLoader implements LevelLoader {

    public static final int DEFAULT_TILE_SIZE = 16;
    private static final char SPAWN_SYMBOL = 'S';
    private static final char COIN_SYMBOL = 'C';

    private final int tileSize;

    public TextLevelLoader() {
        this(DEFAULT_TILE_SIZE);
    }

    public TextLevelLoader(int tileSize) {
        if (tileSize <= 0) {
            throw new IllegalArgumentException("tileSize doit être > 0 : " + tileSize);
        }
        this.tileSize = tileSize;
    }

    @Override
    public Level load(LevelDescriptor descriptor) throws IOException {
        Objects.requireNonNull(descriptor, "descriptor requis");

        String path = descriptor.resourcePath();
        InputStream stream = TextLevelLoader.class.getResourceAsStream(path);
        if (stream == null) {
            throw new IOException("Ressource niveau introuvable : " + path);
        }

        List<String> lines = new ArrayList<>();
        List<String> directives = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String raw;
            while ((raw = reader.readLine()) != null) {
                String line = raw.stripTrailing();
                if (line.isEmpty() || line.startsWith(";")) {
                    continue;
                }
                if (line.startsWith("@")) {
                    directives.add(line.strip());
                    continue;
                }
                lines.add(line);
            }
        }

        if (lines.isEmpty()) {
            throw new IOException("Fichier niveau vide : " + path);
        }

        int height = lines.size();
        int width = lines.get(0).length();
        if (width == 0) {
            throw new IOException("Première ligne du niveau vide : " + path);
        }

        TileType[][] grid = new TileType[height][width];
        int spawnCol = -1;
        int spawnRow = -1;
        int finishCol = -1;
        List<Level.Cell> coinCells = new ArrayList<>();
        List<Level.EnemySpawn> enemySpawns = new ArrayList<>();

        for (int row = 0; row < height; row++) {
            String line = lines.get(row);
            if (line.length() != width) {
                throw new IOException(
                        "Largeur incohérente à la ligne " + (row + 1)
                        + " (attendu " + width + ", reçu " + line.length() + ") dans " + path);
            }
            for (int col = 0; col < width; col++) {
                char c = line.charAt(col);
                if (c == SPAWN_SYMBOL) {
                    if (spawnCol != -1) {
                        throw new IOException("Plusieurs points de départ 'S' dans " + path);
                    }
                    spawnCol = col;
                    spawnRow = row;
                    grid[row][col] = TileType.EMPTY;
                } else if (c == COIN_SYMBOL) {
                    coinCells.add(new Level.Cell(col, row));
                    grid[row][col] = TileType.EMPTY;
                } else if (enemyFor(c) != null) {
                    enemySpawns.add(new Level.EnemySpawn(enemyFor(c), col, row));
                    grid[row][col] = TileType.EMPTY;
                } else {
                    TileType tile = TileType.fromSymbol(c);
                    grid[row][col] = tile;
                    if (tile == TileType.FINISH) {
                        finishCol = col;
                    }
                }
            }
        }

        if (spawnCol == -1) {
            throw new IOException("Point de départ 'S' manquant dans " + path);
        }
        if (finishCol == -1) {
            throw new IOException("Ligne d'arrivée 'F' manquante dans " + path);
        }

        for (Level.EnemySpawn spawn : enemySpawns) {
            if (!spawn.type().behavior().needsGround()) {
                continue; // un volant n'a pas besoin de sol
            }
            if (spawn.row() + 1 >= height || !grid[spawn.row() + 1][spawn.col()].isSolid()) {
                throw new IOException("Ennemi sans sol à la ligne " + (spawn.row() + 1)
                        + ", colonne " + (spawn.col() + 1) + " dans " + path);
            }
        }

        List<Level.ZoneStart> zoneStarts = parseDirectives(directives, width, path);
        return new Level(descriptor, tileSize, grid, spawnCol, spawnRow, finishCol,
                coinCells, enemySpawns, zoneStarts);
    }

    /** Lit les directives {@code @zone <nom> <colonne>} ; toute autre directive est une erreur. */
    private static List<Level.ZoneStart> parseDirectives(List<String> directives, int width, String path)
            throws IOException {
        List<Level.ZoneStart> starts = new ArrayList<>();
        for (String directive : directives) {
            String[] parts = directive.split("\\s+");
            if (!parts[0].equals("@zone") || parts.length != 3) {
                throw new IOException("Directive inconnue ou mal formée « " + directive
                        + " » (attendu : @zone <foret|caverne> <colonne>) dans " + path);
            }
            Zone zone = Zone.fromName(parts[1]).orElseThrow(
                    () -> new IOException("Zone inconnue « " + parts[1] + " » dans " + path));
            int col;
            try {
                col = Integer.parseInt(parts[2]);
            } catch (NumberFormatException e) {
                throw new IOException("Colonne de zone invalide « " + parts[2] + " » dans " + path, e);
            }
            if (col < 0 || col >= width) {
                throw new IOException("Colonne de zone hors grille (" + col + ", largeur " + width
                        + ") dans " + path);
            }
            for (Level.ZoneStart other : starts) {
                if (other.col() == col) {
                    throw new IOException("Deux zones commencent à la colonne " + col + " dans " + path);
                }
            }
            starts.add(new Level.ZoneStart(zone, col));
        }
        return starts;
    }

    private static EnemyType enemyFor(char symbol) {
        for (EnemyType type : EnemyType.values()) {
            if (type.symbol() == symbol) {
                return type;
            }
        }
        return null;
    }
}
