package io.github.raherinjaka.platformer.model.enemy;

import io.github.raherinjaka.platformer.model.Arrow;
import io.github.raherinjaka.platformer.model.Entity;
import io.github.raherinjaka.platformer.model.level.Level;
import java.util.Objects;

/** Ennemi en jeu : position, points de vie, action en cours et type (aucune dépendance JavaFX). */
public final class Enemy extends Entity {

    /** Ce que fait l'ennemi en ce moment. */
    public enum Action {
        /** Patrouille au sol ou veille à la surface. */
        WALK,
        /** En l'air, après avoir sauté un obstacle. */
        JUMP,
        /** Immobile, en train de frapper. */
        ATTACK,
        /** Caché sous le sol (invisible et intouchable). */
        HIDDEN,
        /** En train de sortir du sol. */
        EMERGE,
        /** En train de rentrer dans le sol. */
        RETREAT,
        /** Immobile, face au joueur qu'il vient de repérer, juste avant de charger (sanglier). */
        ALERT,
        /** Course en ligne droite jusqu'à un obstacle, un bord ou la distance maximale (sanglier). */
        CHARGE,
        /** Immobile et essoufflé après une charge (sanglier). */
        REST,
        /**
         * Rentré dans sa coquille (escargot) : invulnérable et inoffensif, les flèches le traversent.
         * L'action couvre la fermeture de la coquille puis l'attente à l'abri.
         */
        SHELL,
        /** Sort de sa coquille (escargot) : de nouveau vulnérable, encore immobile. */
        UNSHELL
    }

    /** Tolérance au-dessus de la tête : un joueur qui saute par-dessus ne déclenche rien. */
    private static final double VERTICAL_TOLERANCE = 4.0;

    /** Marge sur les bornes de la zone de coup, contre les erreurs d'arrondi des doubles. */
    private static final double EDGE_TOLERANCE = 1e-6;

    /** Durée pendant laquelle un ennemi qui survit à un coup ne peut plus être touché (secondes). */
    private static final double HIT_RECOVERY = 0.4;

    private final EnemyType type;
    private final double originX;
    private final double originY;
    private int health;
    private Action action;
    /** Secondes écoulées depuis le début de l'action en cours. */
    private double actionTime;
    private double stateDuration;
    private double cooldownLeft;
    private boolean hitDone;
    private boolean emergedPending;
    private boolean alertPending;
    private boolean facingRight;
    private double jumpStartX;
    /** Position X au début de l'action en cours. */
    private double actionStartX;
    /** Secondes de simulation depuis l'apparition : horloge du battement d'ailes et du clignotement. */
    private double age;
    /** Comme {@code age} mais arrêtée pendant une attaque : l'ondulation du vol reprend là où elle était. */
    private double flightTime;
    private double recoveryLeft;

    public Enemy(EnemyType type, double x, double y) {
        super(x, y, Objects.requireNonNull(type, "type requis").width(), type.height());
        this.type = type;
        this.originX = x;
        this.originY = y;
        this.health = type.health();
        this.action = type.behavior().initialAction();
        // Part vers la gauche, à la rencontre du joueur.
        this.vx = -type.speed();
        this.facingRight = false;
    }

    @Override
    public void setVx(double vx) {
        super.setVx(vx);
        if (vx > 0.0) {
            facingRight = true;
        } else if (vx < 0.0) {
            facingRight = false;
        }
    }

    /** Avance d'un pas fixe sans cible : les ennemis qui réagissent au joueur ne le voient pas. */
    public void update(Level level, double dt) {
        update(level, null, dt);
    }

    /**
     * Avance d'un pas fixe : chronomètres, puis déplacement selon le comportement du type.
     *
     * @param target le joueur, que certains comportements observent (sanglier) ; {@code null} si absent
     */
    public void update(Level level, Entity target, double dt) {
        capturePreviousPosition();
        cooldownLeft = Math.max(0.0, cooldownLeft - dt);
        recoveryLeft = Math.max(0.0, recoveryLeft - dt);
        age += dt;
        if (action != Action.ATTACK) {
            flightTime += dt;
        }
        actionTime += dt;
        if (action == Action.ATTACK) {
            type.attack().ifPresent(attack -> {
                if (actionTime >= attack.duration()) {
                    cooldownLeft = attack.cooldown();
                    switchTo(Action.WALK);
                }
            });
            return;
        }
        type.behavior().update(this, level, target, dt);
    }

    /**
     * Retire des points de vie. Sans effet pendant la courte pause qui suit un coup encaissé
     * (voir {@link #canBeHit()}) : un même saut ou une même flèche ne compte qu'une fois.
     *
     * @return {@code true} si ce coup élimine l'ennemi
     */
    public boolean damage(int amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Dégâts invalides : " + amount);
        }
        if (!canBeHit()) {
            return false;
        }
        health -= amount;
        alive = health > 0;
        if (alive) {
            recoveryLeft = HIT_RECOVERY;
            interruptAttack();
        }
        return !alive;
    }

    /** Un coup encaissé coupe l'attaque en cours : la pause avant la suivante démarre. */
    private void interruptAttack() {
        if (action == Action.ATTACK) {
            cooldownLeft = type.attack().map(EnemyType.Attack::cooldown).orElse(0.0);
            switchTo(Action.WALK);
        }
    }

    /**
     * Vrai si l'ennemi est en vie, visible, hors de sa coquille et peut encaisser un coup.
     * Un ennemi qui ne peut pas être touché ne blesse pas non plus au contact.
     */
    public boolean canBeHit() {
        return alive && action != Action.HIDDEN && action != Action.SHELL && recoveryLeft <= 0.0;
    }

    /** Vrai si l'ennemi est caché sous le sol. */
    public boolean isHidden() {
        return action == Action.HIDDEN;
    }

    /** Vrai si l'ennemi est rentré dans sa coquille : toujours dessiné, mais intouchable (escargot). */
    public boolean isShelled() {
        return action == Action.SHELL;
    }

    /**
     * Prévient l'ennemi que le joueur vient de tirer une flèche : certains comportements s'en
     * protègent (l'escargot se cache). Sans effet pour un ennemi mort.
     */
    public void onArrowFired(Arrow arrow) {
        Objects.requireNonNull(arrow, "arrow requis");
        if (alive) {
            type.behavior().onArrowFired(this, arrow);
        }
    }

    /**
     * Vrai pendant la pause qui suit un coup encaissé. L'ennemi est alors inoffensif et
     * intouchable, ce qui laisse au joueur qui a rebondi dessus le temps de s'en éloigner.
     */
    public boolean isRecovering() {
        return alive && recoveryLeft > 0.0;
    }

    // ----- Attaque -----

    /**
     * Vrai si l'ennemi peut commencer une attaque contre {@code target} : en marche ou en vol
     * (pas en saut ni sous terre), sans pause ni coup encaissé récemment, cible à moins de
     * {@code triggerRange} pixels sur le côté et à sa hauteur.
     */
    public boolean canAttack(Entity target) {
        Objects.requireNonNull(target, "target requis");
        EnemyType.Attack attack = type.attack().orElse(null);
        if (attack == null || !alive || action != Action.WALK || cooldownLeft > 0.0
                || recoveryLeft > 0.0) {
            return false;
        }
        double gap = Math.max(0.0, Math.max(target.getX() - (x + width),
                x - (target.getX() + target.getWidth())));
        boolean sameLevel = target.getY() + target.getHeight() > y - VERTICAL_TOLERANCE
                && target.getY() < y + height;
        return gap <= attack.triggerRange() && sameLevel;
    }

    /** Oriente l'ennemi face à {@code target}. */
    public void faceToward(Entity target) {
        Objects.requireNonNull(target, "target requis");
        facingRight = target.getCenterX() >= getCenterX();
        if (vx != 0.0) {
            vx = (facingRight ? 1 : -1) * Math.abs(vx);
        }
    }

    /** Se tourne vers {@code target} et commence l'attaque (voir {@link #canAttack}). */
    public void startAttack(Entity target) {
        Objects.requireNonNull(target, "target requis");
        if (type.attack().isEmpty()) {
            throw new IllegalStateException(type + " n'attaque pas");
        }
        faceToward(target);
        switchTo(Action.ATTACK);
    }

    /**
     * Renvoie {@code true} une seule fois par attaque, au moment où le coup part.
     * L'appelant vérifie ensuite avec {@link #hitZoneTouches} si le joueur est touché.
     */
    public boolean consumeHit() {
        if (action != Action.ATTACK || hitDone) {
            return false;
        }
        double hitTime = type.attack().map(EnemyType.Attack::hitTime).orElse(Double.MAX_VALUE);
        if (actionTime < hitTime) {
            return false;
        }
        hitDone = true;
        return true;
    }

    /**
     * Renvoie {@code true} une seule fois lorsque l'ennemi réagit au joueur : le sanglier qui le
     * repère et se prépare à charger, l'escargot qui rentre dans sa coquille.
     */
    public boolean consumeAlerted() {
        if (!alertPending) {
            return false;
        }
        alertPending = false;
        return true;
    }

    /** Renvoie {@code true} une seule fois lorsque l'ennemi commence à sortir du sol. */
    public boolean consumeEmerged() {
        if (!emergedPending) {
            return false;
        }
        emergedPending = false;
        return true;
    }

    /**
     * Vrai si {@code target} est dans la zone du coup : le corps de l'ennemi et la portée devant
     * lui, bornes comprises (un joueur pile à la limite du périmètre est touché).
     */
    public boolean hitZoneTouches(Entity target) {
        Objects.requireNonNull(target, "target requis");
        double reach = type.attack().map(EnemyType.Attack::reach).orElse(0.0);
        double targetRight = target.getX() + target.getWidth();
        boolean inFront = isFacingRight()
                ? target.getX() <= x + width + reach + EDGE_TOLERANCE && targetRight > x
                : targetRight >= x - reach - EDGE_TOLERANCE && target.getX() < x + width;
        return inFront && target.getY() < y + height && target.getY() + target.getHeight() > y;
    }

    /** Avancement de l'attaque dans [0, 1[, 0 hors attaque (sert à choisir la frame). */
    public double getAttackProgress() {
        if (action != Action.ATTACK) {
            return 0.0;
        }
        double duration = type.attack().map(EnemyType.Attack::duration).orElse(1.0);
        return Math.min(actionTime / duration, 0.999);
    }

    // ----- Transitions appelées par les comportements du même package -----

    void beginJump(double jumpVy, double jumpVx) {
        jumpStartX = x;
        vy = jumpVy;
        setVx(jumpVx);
        switchTo(Action.JUMP);
    }

    void endJump(double walkVx) {
        vy = 0.0;
        setVx(walkVx);
        switchTo(Action.WALK);
    }

    void beginEmerge() {
        switchTo(Action.EMERGE);
        emergedPending = true;
    }

    void reachSurface() {
        switchTo(Action.WALK);
    }

    void beginRetreat() {
        switchTo(Action.RETREAT);
    }

    /** S'arrête face au joueur ; {@link #consumeAlerted()} le signale une fois. */
    void beginAlert() {
        setVx(0.0);
        switchTo(Action.ALERT);
        alertPending = true;
    }

    /** Se met à courir ; la vitesse horizontale {@code chargeVx} fixe le sens de la charge. */
    void beginCharge(double chargeVx) {
        setVx(chargeVx);
        switchTo(Action.CHARGE);
    }

    /** S'arrête sur place sans changer de sens (le regard reste tourné vers l'avant). */
    void beginRest() {
        setVx(0.0);
        switchTo(Action.REST);
    }

    /** Reprend la marche de patrouille avec la vitesse horizontale {@code walkVx}. */
    void resumePatrol(double walkVx) {
        setVx(walkVx);
        switchTo(Action.WALK);
    }

    /**
     * Rentre dans sa coquille sans changer de sens ; {@link #consumeAlerted()} le signale une
     * fois (c'est le moment du bruit de coquille).
     */
    void beginShell() {
        setVx(0.0);
        switchTo(Action.SHELL);
        alertPending = true;
    }

    /** Commence à sortir de sa coquille : vulnérable, encore immobile. */
    void beginUnshell() {
        setVx(0.0);
        switchTo(Action.UNSHELL);
    }

    /** Position X au début de l'action en cours (sert à mesurer la distance d'une charge). */
    double getActionStartX() {
        return actionStartX;
    }

    void hideFor(double seconds) {
        switchTo(Action.HIDDEN);
        stateDuration = seconds;
    }

    double getStateDuration() {
        return stateDuration;
    }

    void setStateDuration(double stateDuration) {
        this.stateDuration = stateDuration;
    }

    /** Position X au décollage du dernier saut. */
    double getJumpStartX() {
        return jumpStartX;
    }

    private void switchTo(Action next) {
        action = next;
        actionTime = 0.0;
        actionStartX = x;
        hitDone = false;
    }

    // ----- Accès -----

    public EnemyType getType() {
        return type;
    }

    /** Position X d'apparition : centre de la patrouille d'un volant. */
    public double getOriginX() {
        return originX;
    }

    /** Position Y d'apparition : hauteur moyenne du vol. */
    public double getOriginY() {
        return originY;
    }

    /** Secondes de simulation écoulées depuis l'apparition. */
    public double getAge() {
        return age;
    }

    /** Temps de vol : {@link #getAge()} sans les attaques, pour une ondulation sans à-coup. */
    public double getFlightTime() {
        return flightTime;
    }

    public Action getAction() {
        return action;
    }

    /** Secondes écoulées depuis le début de l'action en cours (sert à choisir la frame). */
    public double getActionTime() {
        return actionTime;
    }

    public boolean isFacingRight() {
        return facingRight;
    }
}
