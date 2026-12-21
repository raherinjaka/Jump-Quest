package io.github.raherinjaka.platformer.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.raherinjaka.platformer.model.GameResult;
import io.github.raherinjaka.platformer.model.Player;
import io.github.raherinjaka.platformer.model.PlayerName;
import io.github.raherinjaka.platformer.model.level.Level;
import io.github.raherinjaka.platformer.model.level.LevelDescriptor;
import io.github.raherinjaka.platformer.model.level.LevelRegistry;
import io.github.raherinjaka.platformer.model.level.TextLevelLoader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class InfiniteLivesOptionTest {

    @Test
    void affirmativeValuesEnableTheOption() {
        for (String value : List.of("1", "true", "TRUE", " yes ", "oui", "on")) {
            assertTrue(InfiniteLivesOption.parse(value), value);
        }
    }

    @Test
    void everythingElseLeavesTheGameNormal() {
        for (String value : new String[] {null, "", "  ", "0", "false", "non", "off", "peut-être", "2"}) {
            assertFalse(InfiniteLivesOption.parse(value), String.valueOf(value));
        }
    }

    private static List<Level> realLevels() throws IOException {
        TextLevelLoader loader = new TextLevelLoader(16);
        List<Level> levels = new ArrayList<>();
        for (LevelDescriptor descriptor : LevelRegistry.all()) {
            levels.add(loader.load(descriptor));
        }
        return levels;
    }

    @Test
    void theCampaignAppliesTheOptionToEveryLevelItCreates() throws IOException {
        List<GameResult> results = new ArrayList<>();
        Campaign campaign = new Campaign(realLevels(), PlayerName.of("Alice"), results::add, 0, true);
        assertTrue(campaign.getWorld().getPlayer().hasInfiniteLives());

        campaign.restart();
        assertTrue(campaign.getWorld().getPlayer().hasInfiniteLives());
        assertEquals(Player.MAX_LIVES, campaign.getWorld().getPlayer().getLives());
    }

    @Test
    void theOptionIsOffByDefault() throws IOException {
        Campaign campaign = new Campaign(realLevels(), PlayerName.of("Alice"), result -> { });
        assertFalse(campaign.getWorld().getPlayer().hasInfiniteLives());

        Campaign explicit = new Campaign(realLevels(), PlayerName.of("Alice"), result -> { }, 0);
        assertFalse(explicit.getWorld().getPlayer().hasInfiniteLives());
    }
}
