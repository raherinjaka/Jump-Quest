package io.github.raherinjaka.platformer.model.level;

/**
 * Métadonnées d'un niveau disponible dans le jeu.
 */
public record LevelDescriptor(
        String id,
        String name,
        int lengthMeters,
        String resourcePath) {

    public LevelDescriptor {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("id niveau requis");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name niveau requis");
        }
        if (lengthMeters <= 0) {
            throw new IllegalArgumentException("lengthMeters doit être > 0 : " + lengthMeters);
        }
        if (resourcePath == null || resourcePath.isBlank()) {
            throw new IllegalArgumentException("resourcePath requis");
        }
    }
}
