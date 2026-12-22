package io.github.raherinjaka.platformer.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Un clic de souris différent selon le type de bouton, et le clic par défaut sinon. */
class ButtonSoundsTest {

    @Test
    void eachKindOfButtonHasItsOwnClick() {
        assertEquals(SoundEffect.CLICK_PLAY, ButtonSounds.forStyleClasses(List.of("icon-button", "ib-play")));
        assertEquals(SoundEffect.CLICK_OPTIONS, ButtonSounds.forStyleClasses(List.of("icon-button", "ib-gear")));
        assertEquals(SoundEffect.CLICK_RESTART, ButtonSounds.forStyleClasses(List.of("icon-button", "ib-restart")));
    }

    @Test
    void backHomeAndQuitShareTheBackClick() {
        for (String style : List.of("ib-back", "ib-home", "ib-close")) {
            assertEquals(SoundEffect.CLICK_BACK,
                    ButtonSounds.forStyleClasses(List.of("icon-button", style)), style);
        }
    }

    @Test
    void togglesLanguageButtonsAndUnknownStylesUseTheDefaultClick() {
        assertEquals(SoundEffect.CLICK, ButtonSounds.forStyleClasses(List.of("icon-button", "ib-speaker")));
        assertEquals(SoundEffect.CLICK, ButtonSounds.forStyleClasses(List.of("icon-button", "ib-headphones")));
        assertEquals(SoundEffect.CLICK, ButtonSounds.forStyleClasses(List.of("lang-button")));
        assertEquals(SoundEffect.CLICK, ButtonSounds.forStyleClasses(List.of()));
    }

    @Test
    void theFirstKnownStyleDecides() {
        assertEquals(SoundEffect.CLICK_PLAY,
                ButtonSounds.forStyleClasses(List.of("ib-play", "ib-back")));
    }

    @Test
    void mouseClicksAreAllDifferentFromEachOtherAndFromTheKeyboard() {
        List<SoundEffect> clicks = List.of(SoundEffect.CLICK, SoundEffect.CLICK_PLAY,
                SoundEffect.CLICK_BACK, SoundEffect.CLICK_OPTIONS, SoundEffect.CLICK_RESTART,
                SoundEffect.NAME_ERROR);
        for (int i = 0; i < clicks.size(); i++) {
            assertEquals(1.0, clicks.get(i).gain(), 0.0, "les clics gardent le plein niveau");
            for (int j = i + 1; j < clicks.size(); j++) {
                assertNotEquals(clicks.get(i).resourcePath(), clicks.get(j).resourcePath());
            }
        }
    }

    @Test
    void nullStyleListIsRefused() {
        assertThrows(NullPointerException.class, () -> ButtonSounds.forStyleClasses(null));
    }
}
