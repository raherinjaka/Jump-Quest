package io.github.raherinjaka.platformer.model.enemy;

import java.util.Optional;

/**
 * Description d'un type d'ennemi. Ajouter un ennemi revient à ajouter une ligne ici
 * (et un {@link EnemyBehavior} s'il se déplace autrement).
 */
public enum EnemyType {

    /**
     * Ennemi A : marche au sol, saute les rochers et tonneaux d'une tuile (jamais un trou),
     * frappe le joueur à moins de 2 tuiles. Vaincu d'un saut ou d'une flèche.
     */
    GOBLIN('G', 12, 14, 30.0, 1, 1, new WalkerBehavior(true),
    		new Attack(8.0, 8.0, 0.20, 0.40, 0.90)),

    /**
     * Ennemi B : papillon qui plane en allers-retours ondulés autour de sa case. Deux coups
     * (saut dessus ou flèche) pour l'abattre. Quand le joueur est à moins de 10 px sur le côté
     * et à sa hauteur, il s'arrête, se tourne vers lui et lance son trait (ligne 2 de la
     * planche, 8 frames) ; le coup part sur la 5e frame et retire 1 vie si le joueur est encore
     * à portée.
     */
    BUTTERFLY('P', 18, 12, 28.0, 2, 2, new FlyerOrToughBehavior(),
            new Attack(10.0, 10.0, 0.28, 0.56, 1.00));

    /**
     * Attaque au corps à corps. Les durées sont en secondes, les distances en pixels.
     *
     * @param triggerRange écart horizontal maximal avec le joueur pour déclencher l'attaque
     * @param reach portée du coup devant l'ennemi (le coup touche à {@code hitTime})
     * @param hitTime instant du coup depuis le début de l'attaque
     * @param duration durée totale de l'animation d'attaque
     * @param cooldown pause avant la prochaine attaque, comptée à partir de la fin de celle-ci
     */
    public record Attack(double triggerRange, double reach, double hitTime, double duration,
            double cooldown) {

        public Attack {
            if (triggerRange <= 0 || reach <= 0 || cooldown < 0) {
                throw new IllegalArgumentException("Portées ou délai invalides");
            }
            if (hitTime < 0 || hitTime >= duration) {
                throw new IllegalArgumentException("hitTime doit être dans [0, duration[");
            }
        }
    }

    private final char symbol;
    private final int width;
    private final int height;
    private final double speed;
    private final int health;
    private final int diamonds;
    private final EnemyBehavior behavior;
    /** {@code null} pour un ennemi qui n'attaque pas. */
    private final Attack attack;

    EnemyType(char symbol, int width, int height, double speed, int health, int diamonds,
            EnemyBehavior behavior) {
        this(symbol, width, height, speed, health, diamonds, behavior, null);
    }

    EnemyType(char symbol, int width, int height, double speed, int health, int diamonds,
            EnemyBehavior behavior, Attack attack) {
        this.symbol = symbol;
        this.width = width;
        this.height = height;
        this.speed = speed;
        this.health = health;
        this.diamonds = diamonds;
        this.behavior = behavior;
        this.attack = attack;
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

    /** Profil d'attaque, vide si l'ennemi n'attaque pas. */
    public Optional<Attack> attack() {
        return Optional.ofNullable(attack);
    }
}
