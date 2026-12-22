package io.github.raherinjaka.platformer.audio;

import io.github.raherinjaka.platformer.model.GameEvent;
import io.github.raherinjaka.platformer.model.enemy.EnemyType;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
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
                // Pas de son dédié : le tintement des pièces sert de signal (voir SoundEffect).
                case LIFE_GAINED -> sounds.add(SoundEffect.COIN);
                case GAME_OVER -> sounds.add(SoundEffect.GAME_OVER);
                case ENEMY_HIT -> sounds.add(SoundEffect.ENEMY_HIT);
                case ENEMY_KILLED -> sounds.add(deathSoundFor(event.enemyType()));
                case ENEMY_ATTACK -> attackSoundFor(event.enemyType()).ifPresent(sounds::add);
                case ENEMY_EMERGE -> emergeSoundFor(event.enemyType()).ifPresent(sounds::add);
                case ENEMY_ALERT -> alertSoundFor(event.enemyType()).ifPresent(sounds::add);
                case WIN -> {
                    // La victoire lance la musique dédiée (/audio/music/Win.wav).
                }
            }
        }
        if (sounds.contains(SoundEffect.GAME_OVER)) {
            sounds.remove(SoundEffect.HURT);
        }
        return sounds;
    }

    private static SoundEffect deathSoundFor(EnemyType type) {
        if (type == null) {
            return SoundEffect.ENEMY_DEATH;
        }
        return switch (type) {
            case GOBLIN -> SoundEffect.GOBLIN_DIE;
            case BEE -> SoundEffect.BEE_DIE;
            case WORM -> SoundEffect.ENEMY_DEATH;
            case BOAR -> SoundEffect.BOAR_DIE;
            case SNAIL -> SoundEffect.SNAIL_DIE;
        };
    }

    private static Optional<SoundEffect> attackSoundFor(EnemyType type) {
        if (type == null) {
            return Optional.empty();
        }
        return switch (type) {
            case GOBLIN -> Optional.of(SoundEffect.GOBLIN_ATTACK);
            case BEE -> Optional.of(SoundEffect.BEE_ATTACK);
            case WORM -> Optional.of(SoundEffect.WORM_ATTACK);
            case BOAR -> Optional.empty(); // il blesse par contact, sans geste d'attaque
            case SNAIL -> Optional.empty(); // il blesse par contact, sans geste d'attaque
        };
    }

    /**
     * Réaction d'un ennemi au joueur : souffle du sanglier qui le repère juste avant de charger,
     * claquement de l'escargot qui rentre dans sa coquille.
     */
    private static Optional<SoundEffect> alertSoundFor(EnemyType type) {
        if (type == EnemyType.BOAR) {
            return Optional.of(SoundEffect.BOAR_SNORT);
        }
        if (type == EnemyType.SNAIL) {
            return Optional.of(SoundEffect.SNAIL_HIDE);
        }
        return Optional.empty();
    }

    private static Optional<SoundEffect> emergeSoundFor(EnemyType type) {
        if (type == EnemyType.WORM) {
            return Optional.of(SoundEffect.WORM_EMERGE);
        }
        return Optional.empty();
    }
}
