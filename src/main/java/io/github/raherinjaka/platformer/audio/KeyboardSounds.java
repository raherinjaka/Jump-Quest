package io.github.raherinjaka.platformer.audio;

import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Frappe au clavier dans le champ du nom : tire l'une des cinq variantes, jamais deux fois de
 * suite la même (sinon la frappe ressemble à une mitraillette). Java pur, testable.
 */
public final class KeyboardSounds {

    /** Les variantes de frappe. */
    public static final List<SoundEffect> VARIANTS = List.of(
            SoundEffect.KEY_1, SoundEffect.KEY_2, SoundEffect.KEY_3,
            SoundEffect.KEY_4, SoundEffect.KEY_5);

    private final Random random;
    private SoundEffect last;

    public KeyboardSounds() {
        this(new Random());
    }

    public KeyboardSounds(Random random) {
        this.random = Objects.requireNonNull(random, "random requis");
    }

    /** La variante à jouer pour la prochaine touche. */
    public SoundEffect next() {
        SoundEffect effect;
        do {
            effect = VARIANTS.get(random.nextInt(VARIANTS.size()));
        } while (effect == last);
        last = effect;
        return effect;
    }

    /**
     * Vrai pour un caractère réellement tapé (lettre, chiffre, espace, symbole). Faux pour une
     * touche de contrôle : Entrée, Tab, Retour arrière, Échap, ou une chaîne vide.
     */
    public static boolean isTypedCharacter(String character) {
        return character != null && !character.isEmpty()
                && !Character.isISOControl(character.codePointAt(0));
    }
}
