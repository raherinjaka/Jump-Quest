package io.github.raherinjaka.platformer.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.raherinjaka.platformer.model.GameEvent;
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
    void combatAndVictoryEvents() {
        assertEquals(
                Set.of(SoundEffect.SHOOT, SoundEffect.ENEMY_HIT, SoundEffect.ENEMY_DEATH,
                        SoundEffect.VICTORY),
                sounds(GameEvent.Type.SHOOT, GameEvent.Type.ENEMY_HIT,
                        GameEvent.Type.ENEMY_KILLED, GameEvent.Type.WIN));
        assertEquals(Set.of(), sounds(GameEvent.Type.ENEMY_ATTACK));
    }
}
