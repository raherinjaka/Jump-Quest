package io.github.raherinjaka.platformer.model.level;

import java.util.List;
import java.util.Optional;

/**
 * Registre central des niveaux du jeu.
 * Ajouter un niveau consiste à ajouter son fichier dans resources/levels/ et son descripteur ici.
 */
public final class LevelRegistry {

    private static final List<LevelDescriptor> LEVELS = List.of(
            new LevelDescriptor(
                    "level_01",
                    "Plaine des Premiers Sauts",
                    300,
                    "/levels/level_01.txt"));

    private LevelRegistry() {
    }

    public static List<LevelDescriptor> all() {
        return LEVELS;
    }

    public static LevelDescriptor defaultLevel() {
        return LEVELS.get(0);
    }

    public static Optional<LevelDescriptor> findById(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }
        return LEVELS.stream().filter(d -> d.id().equals(id)).findFirst();
    }
}
