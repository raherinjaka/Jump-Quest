package io.github.raherinjaka.platformer.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.model.level.LevelDescriptor;
import io.github.raherinjaka.platformer.model.level.LevelRegistry;
import io.github.raherinjaka.platformer.model.level.TextLevelLoader;
import java.io.IOException;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class LevelRegistryTest {

    @Test
    void levelOneStaysFirstAndLevelTwoFollows() {
        assertEquals("level_01", LevelRegistry.all().get(0).id());
        assertEquals("level_01", LevelRegistry.defaultLevel().id());
        assertEquals("level_02", LevelRegistry.all().get(1).id());
        assertTrue(LevelRegistry.findById("level_02").isPresent());
    }

    @Test
    void idsAreUnique() {
        Set<String> ids = new HashSet<>();
        for (LevelDescriptor descriptor : LevelRegistry.all()) {
            assertTrue(ids.add(descriptor.id()), "id en double : " + descriptor.id());
        }
    }

    @Test
    void everyLevelLoadsAndItsAnnouncedLengthMatchesItsRealDistance() throws IOException {
        TextLevelLoader loader = new TextLevelLoader(16);
        for (LevelDescriptor descriptor : LevelRegistry.all()) {
            Level level = loader.load(descriptor);
            assertEquals(descriptor.lengthMeters(), level.getTargetDistanceMeters(),
                    "longueur annoncée de " + descriptor.id());
        }
    }
}
