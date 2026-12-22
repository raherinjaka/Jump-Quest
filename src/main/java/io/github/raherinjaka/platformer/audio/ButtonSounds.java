package io.github.raherinjaka.platformer.audio;

import java.util.Collection;
import java.util.Map;
import java.util.Objects;

/**
 * Choisit le clic de souris d'un bouton d'après ses classes de style (les {@code ib-*} du thème).
 * Java pur : pas de JavaFX, donc testable sans écran.
 */
public final class ButtonSounds {

    private static final Map<String, SoundEffect> BY_STYLE_CLASS = Map.of(
            "ib-play", SoundEffect.CLICK_PLAY,
            "ib-back", SoundEffect.CLICK_BACK,
            "ib-home", SoundEffect.CLICK_BACK,
            "ib-close", SoundEffect.CLICK_BACK,
            "ib-gear", SoundEffect.CLICK_OPTIONS,
            "ib-restart", SoundEffect.CLICK_RESTART);

    private ButtonSounds() {
    }

    /**
     * Le premier style connu décide ; sans style connu (bascules muet, FR / EN, futurs boutons),
     * c'est le clic par défaut {@link SoundEffect#CLICK}.
     */
    public static SoundEffect forStyleClasses(Collection<String> styleClasses) {
        Objects.requireNonNull(styleClasses, "styleClasses requis");
        for (String styleClass : styleClasses) {
            SoundEffect effect = BY_STYLE_CLASS.get(styleClass);
            if (effect != null) {
                return effect;
            }
        }
        return SoundEffect.CLICK;
    }
}
