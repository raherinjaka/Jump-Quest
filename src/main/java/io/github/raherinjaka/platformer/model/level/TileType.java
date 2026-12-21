package io.github.raherinjaka.platformer.model.level;

/**
 * Types de tuiles d'un niveau (aucune dépendance JavaFX).
 */
public enum TileType {
    EMPTY('.', false, false, false, false),
    SOLID('#', true, false, false, false),
    PLATFORM('=', true, false, false, false),
    HAZARD('^', false, false, true, false),
    FINISH('F', false, false, false, true),
    ROCK('R', true, false, false, false),
    BARREL('B', true, false, false, false),
    /** Bloc de miel (zone des ruches). */
    HONEY('M', true, false, false, false),
    /** Bloc de pierre taillée (ruines). */
    BRICK('N', true, false, false, false),
    /** Branche : on la traverse par-dessous et on atterrit dessus. */
    BRANCH('~', false, true, false, false),
    /** Eau piège : non solide, mortelle comme les piques (une vie perdue, retour au dernier sol sûr). */
    WATER('E', false, false, true, false),

    // Décors sans collision, placés à la main dans le fichier niveau.
    HIVE('H', false, false, false, false),
    SMALL_HIVE('h', false, false, false, false),
    FLOWERS('Y', false, false, false, false),
    BIG_MUSHROOM('U', true, false, false, false, 22, 24),
    CHEST('K', true, false, false, false, 28, 26);

    private final char symbol;
    private final boolean solid;
    private final boolean oneWayPlatform;
    private final boolean hazard;
    private final boolean finishLine;
    private final int boxWidth;
    private final int boxHeight;

    TileType(char symbol, boolean solid, boolean oneWayPlatform, boolean hazard, boolean finishLine) {
        this(symbol, solid, oneWayPlatform, hazard, finishLine, 0, 0);
    }

    TileType(char symbol, boolean solid, boolean oneWayPlatform, boolean hazard, boolean finishLine, int boxWidth, int boxHeight)
    {
        this.symbol = symbol;
        this.solid = solid;
        this.oneWayPlatform = oneWayPlatform;
        this.hazard = hazard;
        this.finishLine = finishLine;
        this.boxWidth = boxWidth;
        this.boxHeight = boxHeight;
    }

    public boolean hasCustomBox() {
        return boxWidth > 0 && boxHeight > 0;
    }

    public int getBoxWidth() {
        return boxWidth;
    }

    public int getBoxHeight() {
        return boxHeight;
    }

    public char getSymbol() {
        return symbol;
    }

    public boolean isSolid() {
        return solid;
    }

    public boolean isOneWayPlatform() {
        return oneWayPlatform;
    }

    public boolean isHazard() {
        return hazard;
    }

    public boolean isFinishLine() {
        return finishLine;
    }

    /** Convertit un caractère de grille en {@link TileType}. */
    public static TileType fromSymbol(char c) {
        for (TileType type : values()) {
            if (type.symbol == c) {
                return type;
            }
        }
        throw new IllegalArgumentException("Symbole de tuile inconnu : '" + c + "'");
    }
}
