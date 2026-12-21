package io.github.raherinjaka.platformer.model.enemy;

import io.github.raherinjaka.platformer.model.Arrow;
import io.github.raherinjaka.platformer.model.Entity;
import io.github.raherinjaka.platformer.model.level.Level;

/** Stratégie de déplacement d'un ennemi. Les implémentations sont sans état et partagées. */
public interface EnemyBehavior {

    void update(Enemy enemy, Level level, double dt);

    /**
     * Comme {@link #update(Enemy, Level, double)}, en connaissant le joueur ({@code target},
     * éventuellement {@code null}). Par défaut le joueur est ignoré ; un comportement qui
     * réagit à lui (charge du sanglier) surcharge cette méthode.
     */
    default void update(Enemy enemy, Level level, Entity target, double dt) {
        update(enemy, level, dt);
    }

    /**
     * Appelée quand le joueur vient de tirer {@code arrow}. Par défaut l'ennemi ne réagit pas ;
     * l'escargot rentre dans sa coquille si la flèche part vers lui.
     */
    default void onArrowFired(Enemy enemy, Arrow arrow) {
    }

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
