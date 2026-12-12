package io.github.raherinjaka.platformer.model.enemy;

import io.github.raherinjaka.platformer.model.level.Level;

/** Stratégie de déplacement d'un ennemi. Les implémentations sont sans état et partagées. */
public interface EnemyBehavior {

    void update(Enemy enemy, Level level, double dt);
}
