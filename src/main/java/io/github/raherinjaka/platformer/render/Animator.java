package io.github.raherinjaka.platformer.render;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Sélectionne et fait avancer l'animation correspondant à l'état logique courant.
 * Réutilisable pour le joueur, les ennemis et les objets animés.
 */
public final class Animator<S> {

    private final Map<S, Animation> animations = new HashMap<>();
    private final S defaultState;
    private S currentState;

    public Animator(S defaultState) {
        this.defaultState = Objects.requireNonNull(defaultState, "defaultState requis");
        this.currentState = defaultState;
    }

    public Animator<S> register(S state, Animation animation) {
        Objects.requireNonNull(state, "state requis");
        Objects.requireNonNull(animation, "animation requise");
        animations.put(state, animation);
        return this;
    }

    public void update(S nextState, double dt) {
        S resolved = animations.containsKey(nextState) ? nextState : defaultState;
        if (!Objects.equals(resolved, currentState)) {
            currentState = resolved;
            Animation active = animations.get(currentState);
            if (active != null) {
                active.reset();
            }
        }
        Animation active = animations.get(currentState);
        if (active != null) {
            active.update(dt);
        }
    }

    public void reset() {
        currentState = defaultState;
        Animation active = animations.get(currentState);
        if (active != null) {
            active.reset();
        }
    }

    public Animation.Frame currentFrame() {
        Animation active = animations.getOrDefault(currentState, animations.get(defaultState));
        if (active == null) {
            throw new IllegalStateException("Aucune animation enregistrée pour l'état : " + currentState);
        }
        return active.currentFrame();
    }
}
