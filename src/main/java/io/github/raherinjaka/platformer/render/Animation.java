package io.github.raherinjaka.platformer.render;

import java.util.List;
import java.util.Objects;

/**
 * Suite ordonnée de frames issues d'une {@link SpriteSheet} avec durée fixe par frame.
 */
public final class Animation {

    /** Coordonnée (colonne, ligne) d'une image dans une SpriteSheet. */
    public record Frame(int col, int row) {
        public Frame {
            if (col < 0 || row < 0) {
                throw new IllegalArgumentException("Coordonnées de frame négatives : (" + col + "," + row + ")");
            }
        }
    }

    private final List<Frame> frames;
    private final double frameDuration;
    private final boolean looping;

    private int currentIndex;
    private double elapsed;

    public Animation(double frameDuration, boolean looping, Frame... frames) {
        this(frameDuration, looping, List.of(frames));
    }

    public Animation(double frameDuration, boolean looping, List<Frame> frames) {
        if (!Double.isFinite(frameDuration) || frameDuration <= 0.0) {
            throw new IllegalArgumentException("frameDuration doit être > 0 : " + frameDuration);
        }
        Objects.requireNonNull(frames, "frames requis");
        if (frames.isEmpty()) {
            throw new IllegalArgumentException("Une animation doit contenir au moins une frame");
        }
        this.frameDuration = frameDuration;
        this.looping = looping;
        this.frames = List.copyOf(frames);
    }

    public void reset() {
        this.currentIndex = 0;
        this.elapsed = 0.0;
    }

    public void update(double dt) {
        if (!Double.isFinite(dt) || dt <= 0.0 || frames.size() <= 1) {
            return;
        }
        elapsed += dt;
        while (elapsed >= frameDuration) {
            elapsed -= frameDuration;
            if (currentIndex + 1 < frames.size()) {
                currentIndex++;
            } else if (looping) {
                currentIndex = 0;
            }
        }
    }

    public Frame currentFrame() {
        return frames.get(currentIndex);
    }
}
