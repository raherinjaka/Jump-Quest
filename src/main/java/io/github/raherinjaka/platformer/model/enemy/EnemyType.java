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
    GOBLIN('G', 12, 14, 30.0, 1, 1, 1, 1, 2, new WalkerBehavior(true),
            new Attack(8.0, 8.0, 0.20, 0.40, 0.90)),

    /**
     * Ennemi B : abeille qui plane en allers-retours ondulés autour de sa case. Deux coups
     * (saut dessus ou flèche) pour l'abattre.
     */
    BEE('A', 16, 16, 28.0, 2, 1, 1, 2, 4, new FlyerOrToughBehavior(),
            new Attack(10.0, 10.0, 0.28, 0.56, 1.00)),

    /**
     * Ennemi C : ver embusqué sous terre qui surgit aléatoirement, attaque si le joueur est à
     * portée ou rentre au bout de 5 s. Vaincu en 2 flèches ou 3 sauts dessus (= 2 diamants).
     */
    WORM('W', 16, 24, 0.0, 6, 2, 3, 2, 3, new WormBehavior(),
            new Attack(14.0, 14.0, 0.24, 0.48, 0.90)),

    /**
     * Ennemi D : sanglier qui patrouille puis charge en ligne droite quand le joueur est devant lui
     * (voir {@link BoarBehavior}). Il blesse au contact. Vaincu en 2 sauts dessus ou 3 flèches.
     */
    BOAR('P', 26, 18, 26.0, 3, 2, 1, 3, 3, new BoarBehavior(), null),

    /**
     * Ennemi E : escargot de la caverne, très lent, qui blesse au contact. Il rentre dans sa
     * coquille (invulnérable un moment) quand le joueur s'approche ou lui tire dessus ; une fois
     * ressorti, un saut sur la tête ou 2 flèches suffisent (voir {@link SnailBehavior}).
     */
    SNAIL('Z', 22, 16, 8.0, 2, 2, 1, 2, 2, new SnailBehavior(), null);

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
    private final int stompDamage;
    private final int arrowDamage;
    private final int diamonds;
    /** Points de vie gagnés quand il meurt (voir {@code Player.LIFE_POINTS_PER_LIFE}). */
    private final int lifePoints;
    private final EnemyBehavior behavior;
    /** {@code null} pour un ennemi qui n'attaque pas. */
    private final Attack attack;

    EnemyType(char symbol, int width, int height, double speed, int health, int diamonds,
            int lifePoints, EnemyBehavior behavior) {
        this(symbol, width, height, speed, health, 1, 1, diamonds, lifePoints, behavior, null);
    }

    EnemyType(char symbol, int width, int height, double speed, int health, int stompDamage,
            int arrowDamage, int diamonds, int lifePoints, EnemyBehavior behavior, Attack attack) {
        this.symbol = symbol;
        this.width = width;
        this.height = height;
        this.speed = speed;
        this.health = health;
        this.stompDamage = stompDamage;
        this.arrowDamage = arrowDamage;
        this.diamonds = diamonds;
        this.lifePoints = lifePoints;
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

    /** Dégâts infligés lorsqu'on lui saute sur la tête. */
    public int stompDamage() {
        return stompDamage;
    }

    /** Dégâts infligés par une flèche. */
    public int arrowDamage() {
        return arrowDamage;
    }

    public int diamonds() {
        return diamonds;
    }

    /**
     * Points de vie rapportés par sa mort (saut ou flèche). Douze points font une vie : une
     * abeille (4) en vaut le tiers, un gobelin (2) le sixième.
     */
    public int lifePoints() {
        return lifePoints;
    }

    public EnemyBehavior behavior() {
        return behavior;
    }

    /** Profil d'attaque, vide si l'ennemi n'attaque pas. */
    public Optional<Attack> attack() {
        return Optional.ofNullable(attack);
    }
}
