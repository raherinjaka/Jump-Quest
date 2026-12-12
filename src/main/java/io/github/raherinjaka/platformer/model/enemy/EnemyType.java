package io.github.raherinjaka.platformer.model.enemy;

/**
 * Description d'un type d'ennemi. Ajouter un ennemi revient à ajouter une ligne ici
 * (et un {@link EnemyBehavior} s'il se déplace autrement).
 */
public enum EnemyType {

    /** Ennemi A : marche au sol, vaincu d'un saut ou d'une flèche. */
    GOBLIN('G', 12, 14, 30.0, 1, 1, new WalkerBehavior());

    private final char symbol;
    private final int width;
    private final int height;
    private final double speed;
    private final int health;
    private final int diamonds;
    private final EnemyBehavior behavior;

    EnemyType(char symbol, int width, int height, double speed, int health, int diamonds,
            EnemyBehavior behavior) {
        this.symbol = symbol;
        this.width = width;
        this.height = height;
        this.speed = speed;
        this.health = health;
        this.diamonds = diamonds;
        this.behavior = behavior;
    }

    /** Symbole du fichier niveau. */
    public char symbol() {
        return symbol;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    /** Vitesse de marche en pixels par seconde. */
    public double speed() {
        return speed;
    }

    public int health() {
        return health;
    }

    public int diamonds() {
        return diamonds;
    }

    public EnemyBehavior behavior() {
        return behavior;
    }
}
