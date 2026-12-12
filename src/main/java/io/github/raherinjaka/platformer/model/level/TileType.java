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
    BARREL('B', true, false, false, false);

    private final char symbol;
    private final boolean solid;
    private final boolean oneWayPlatform;
    private final boolean hazard;
    private final boolean finishLine;

    TileType(char symbol, boolean solid, boolean oneWayPlatform, boolean hazard, boolean finishLine) {
        this.symbol = symbol;
        this.solid = solid;
        this.oneWayPlatform = oneWayPlatform;
        this.hazard = hazard;
        this.finishLine = finishLine;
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
