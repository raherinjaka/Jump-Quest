package io.github.raherinjaka.platformer.model.enemy;

import io.github.raherinjaka.platformer.model.level.Level;

/** Stratégie de déplacement d'un ennemi. Les implémentations sont sans état et partagées. */
public interface EnemyBehavior {

    void update(Enemy enemy, Level level, double dt);

    /**
     * Vrai si l'ennemi marche sur le sol : il doit alors être posé sur une tuile solide et son
     * symbole se place juste au-dessus du sol. Un volant renvoie {@code false} : son symbole
     * désigne la case où il plane.
     */
    default boolean needsGround() {
        return true;
    }

    /** État initial d'un ennemi utilisant ce comportement à son apparition. */
    default Enemy.Action initialAction() {
        return Enemy.Action.WALK;
    }
}
