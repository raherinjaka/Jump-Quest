package io.github.raherinjaka.platformer.audio;

import io.github.raherinjaka.platformer.model.GameEvent;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** Choisit les bruitages à jouer pour les événements d'un pas de simulation. */
public final class EventSounds {

    private EventSounds() {
    }

    /**
     * Chaque son apparaît au plus une fois par pas, pour éviter de superposer deux fois le même.
     * Au dernier coup reçu, seul le son de game over est joué.
     */
    public static Set<SoundEffect> soundsFor(List<GameEvent> events) {
        Objects.requireNonNull(events, "events requis");
        Set<SoundEffect> sounds = EnumSet.noneOf(SoundEffect.class);
        for (GameEvent event : events) {
            switch (event.type()) {
                case JUMP -> sounds.add(SoundEffect.JUMP);
                case SHOOT -> sounds.add(SoundEffect.SHOOT);
                case COIN_COLLECTED -> sounds.add(SoundEffect.COIN);
                case LIFE_LOST -> sounds.add(SoundEffect.HURT);
                case GAME_OVER -> sounds.add(SoundEffect.GAME_OVER);
                case ENEMY_HIT -> sounds.add(SoundEffect.ENEMY_HIT);
                case ENEMY_KILLED -> sounds.add(SoundEffect.ENEMY_DEATH);
                case WIN -> sounds.add(SoundEffect.VICTORY);
                case ENEMY_ATTACK -> {
                    // Pas de son : le même événement sert au gobelin et à l'abeille.
                }
            }
        }
        if (sounds.contains(SoundEffect.GAME_OVER)) {
            sounds.remove(SoundEffect.HURT);
        }
        return sounds;
    }
}
