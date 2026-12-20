package io.github.raherinjaka.platformer.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.raherinjaka.platformer.model.GameOutcome;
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
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.Test;

/** La campagne avec les vrais niveaux du registre : niveau 1, transition, niveau 2, victoire. */
class RealLevelsCampaignTest {

    private static final double DT = 1.0 / 60.0;
    private static final int MAX_TICKS = 4000;

    private static List<Level> realLevels() throws IOException {
        TextLevelLoader loader = new TextLevelLoader(16);
        List<Level> levels = new ArrayList<>();
        for (LevelDescriptor descriptor : LevelRegistry.all()) {
            levels.add(loader.load(descriptor));
        }
        return levels;
    }

    private static void runUntil(Campaign campaign, boolean right, BooleanSupplier condition) {
        for (int i = 0; i < MAX_TICKS && !condition.getAsBoolean(); i++) {
            campaign.update(DT, false, right, false, false);
        }
        assertTrue(condition.getAsBoolean(), "la condition n'a pas été atteinte");
    }

    /**
     * Pose le joueur en haut de l'écran, huit tuiles avant l'arrivée : il tombe (environ cinq
     * tuiles de course) et atterrit avant la ligne, puis avance jusqu'à elle.
     */
    private static void dropNearTheFinish(Campaign campaign) {
        Player player = campaign.getWorld().getPlayer();
        player.setX((campaign.getLevel().getFinishCol() - 8) * 16.0);
        player.setY(0.0);
        player.capturePreviousPosition();
    }

    @Test
    void theWholeCampaignRunsFromLevelOneToTheFinalVictory() throws IOException {
        List<GameResult> received = new ArrayList<>();
        Campaign campaign = new Campaign(realLevels(), PlayerName.of("Alice"), received::add);
        campaign.consumeLevelChange();
        assertEquals("level_01", campaign.getLevel().getDescriptor().id());

        dropNearTheFinish(campaign);
        runUntil(campaign, true, campaign::isInTransition);
        assertTrue(received.isEmpty());
        int firstLevelDistance = campaign.getWorld().getDistanceMeters();

        runUntil(campaign, false, () -> !campaign.isInTransition());
        assertEquals("level_02", campaign.getLevel().getDescriptor().id());
        assertEquals(2, campaign.getLevelNumber());
        assertEquals(Player.MAX_LIVES, campaign.getWorld().getPlayer().getLives());
        assertTrue(campaign.consumeLevelChange());

        dropNearTheFinish(campaign);
        runUntil(campaign, true, campaign::isFinished);

        assertEquals(1, received.size());
        GameResult result = received.get(0);
        assertEquals(GameOutcome.WIN, result.outcome());
        assertEquals("level_02", result.levelId());
        // Distance du niveau 1 (~300 m) + distance du niveau 2 (~400 m), mesurées à l'arrivée.
        assertEquals(firstLevelDistance + campaign.getWorld().getDistanceMeters(),
                result.distanceMeters());
        assertTrue(result.distanceMeters() >= 690 && result.distanceMeters() <= 700,
                "distance cumulée : " + result.distanceMeters());
        assertFalse(campaign.isInTransition());
    }
}
