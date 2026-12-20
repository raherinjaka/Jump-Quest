package io.github.raherinjaka.platformer.model.level;

import java.util.List;
import java.util.Optional;

/**
 * Registre central des niveaux du jeu.
 * Ajouter un niveau consiste à ajouter son fichier dans resources/levels/ et son descripteur ici.
 * L'ordre de la liste est l'ordre de jeu : le niveau 1 doit rester le premier (les tests s'y appuient).
 */
public final class LevelRegistry {

    private static final List<LevelDescriptor> LEVELS = List.of(
            new LevelDescriptor(
                    "level_01",
                    "La Forêt des Ruches",
                    300,
                    "/levels/level_01.txt"),
            new LevelDescriptor(
                    "level_02",
                    "Le Vol des Ruches",
                    400,
                    "/levels/level_02.txt"));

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
