package io.github.raherinjaka.platformer.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.raherinjaka.platformer.model.GameEvent;
import io.github.raherinjaka.platformer.model.enemy.EnemyType;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class EventSoundsTest {

    private static Set<SoundEffect> sounds(GameEvent.Type... types) {
        List<GameEvent> events = Arrays.stream(types)
                .map(type -> new GameEvent(type, 0, 0))
                .toList();
        return EventSounds.soundsFor(events);
    }

    @Test
    void noEventNoSound() {
        assertEquals(Set.of(), sounds());
    }

    @Test
    void sameEventTwiceGivesOneSound() {
        assertEquals(Set.of(SoundEffect.COIN, SoundEffect.JUMP), sounds(
                GameEvent.Type.COIN_COLLECTED, GameEvent.Type.COIN_COLLECTED, GameEvent.Type.JUMP));
    }

    @Test
    void lastLifePlaysOnlyGameOver() {
        assertEquals(Set.of(SoundEffect.GAME_OVER),
                sounds(GameEvent.Type.LIFE_LOST, GameEvent.Type.GAME_OVER));
        assertEquals(Set.of(SoundEffect.HURT), sounds(GameEvent.Type.LIFE_LOST));
    }

    @Test
    void gainingALifePlaysTheCoinChimeOnceEvenWithACoinInTheSameStep() {
        assertEquals(Set.of(SoundEffect.COIN), sounds(GameEvent.Type.LIFE_GAINED));
        assertEquals(Set.of(SoundEffect.COIN, SoundEffect.ENEMY_DEATH), sounds(
                GameEvent.Type.ENEMY_KILLED, GameEvent.Type.LIFE_GAINED,
                GameEvent.Type.COIN_COLLECTED));
    }

    @Test
    void combatAndVictoryEvents() {
        assertEquals(
                Set.of(SoundEffect.SHOOT, SoundEffect.ENEMY_HIT, SoundEffect.ENEMY_DEATH),
                sounds(GameEvent.Type.SHOOT, GameEvent.Type.ENEMY_HIT,
                        GameEvent.Type.ENEMY_KILLED, GameEvent.Type.WIN));
        assertEquals(Set.of(), sounds(GameEvent.Type.ENEMY_ATTACK));
    }

    @Test
    void boarSnortsWhenItSpotsThePlayerAndHasItsOwnDeathSoundButNoAttackSound() {
        assertEquals(Set.of(SoundEffect.BOAR_SNORT), EventSounds.soundsFor(List.of(
                new GameEvent(GameEvent.Type.ENEMY_ALERT, 0, 0, EnemyType.BOAR))));
        assertEquals(Set.of(SoundEffect.BOAR_DIE), EventSounds.soundsFor(List.of(
                new GameEvent(GameEvent.Type.ENEMY_KILLED, 0, 0, 3, EnemyType.BOAR))));
        assertEquals(Set.of(), EventSounds.soundsFor(List.of(
                new GameEvent(GameEvent.Type.ENEMY_ATTACK, 0, 0, EnemyType.BOAR))));
        assertEquals(Set.of(SoundEffect.ENEMY_HIT), EventSounds.soundsFor(List.of(
                new GameEvent(GameEvent.Type.ENEMY_HIT, 0, 0, EnemyType.BOAR))));
    }

    @Test
    void onlyTheBoarAndTheSnailMakeASoundWhenTheyReactToThePlayer() {
        for (EnemyType type : EnemyType.values()) {
            Set<SoundEffect> sounds = EventSounds.soundsFor(List.of(
                    new GameEvent(GameEvent.Type.ENEMY_ALERT, 0, 0, type)));
            Set<SoundEffect> expected = switch (type) {
                case BOAR -> Set.of(SoundEffect.BOAR_SNORT);
                case SNAIL -> Set.of(SoundEffect.SNAIL_HIDE);
                default -> Set.of();
            };
            assertEquals(expected, sounds, type.name());
        }
        assertEquals(Set.of(), EventSounds.soundsFor(List.of(
                new GameEvent(GameEvent.Type.ENEMY_ALERT, 0, 0))));
    }

    @Test
    void snailClicksIntoItsShellAndHasItsOwnDeathSoundButNoAttackSound() {
        assertEquals(Set.of(SoundEffect.SNAIL_HIDE), EventSounds.soundsFor(List.of(
                new GameEvent(GameEvent.Type.ENEMY_ALERT, 0, 0, EnemyType.SNAIL))));
        assertEquals(Set.of(SoundEffect.SNAIL_DIE), EventSounds.soundsFor(List.of(
                new GameEvent(GameEvent.Type.ENEMY_KILLED, 0, 0, 2, EnemyType.SNAIL))));
        assertEquals(Set.of(), EventSounds.soundsFor(List.of(
                new GameEvent(GameEvent.Type.ENEMY_ATTACK, 0, 0, EnemyType.SNAIL))));
        assertEquals(Set.of(SoundEffect.ENEMY_HIT), EventSounds.soundsFor(List.of(
                new GameEvent(GameEvent.Type.ENEMY_HIT, 0, 0, EnemyType.SNAIL))));
    }

    @Test
    void enemySpecificAttackAndDeathSounds() {
        assertEquals(
                Set.of(SoundEffect.GOBLIN_ATTACK, SoundEffect.GOBLIN_DIE),
                EventSounds.soundsFor(List.of(
                        new GameEvent(GameEvent.Type.ENEMY_ATTACK, 0, 0, EnemyType.GOBLIN),
                        new GameEvent(GameEvent.Type.ENEMY_KILLED, 0, 0, 1, EnemyType.GOBLIN))));

        assertEquals(
                Set.of(SoundEffect.BEE_ATTACK, SoundEffect.BEE_DIE),
                EventSounds.soundsFor(List.of(
                        new GameEvent(GameEvent.Type.ENEMY_ATTACK, 0, 0, EnemyType.BEE),
                        new GameEvent(GameEvent.Type.ENEMY_KILLED, 0, 0, 2, EnemyType.BEE))));

        assertEquals(
                Set.of(SoundEffect.WORM_EMERGE, SoundEffect.WORM_ATTACK, SoundEffect.ENEMY_DEATH),
                EventSounds.soundsFor(List.of(
                        new GameEvent(GameEvent.Type.ENEMY_EMERGE, 0, 0, EnemyType.WORM),
                        new GameEvent(GameEvent.Type.ENEMY_ATTACK, 0, 0, EnemyType.WORM),
                        new GameEvent(GameEvent.Type.ENEMY_KILLED, 0, 0, 2, EnemyType.WORM))));
    }
}
