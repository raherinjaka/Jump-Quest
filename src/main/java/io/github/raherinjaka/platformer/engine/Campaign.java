package io.github.raherinjaka.platformer.engine;

import io.github.raherinjaka.platformer.model.GameOutcome;
import io.github.raherinjaka.platformer.model.GameResult;
import io.github.raherinjaka.platformer.model.PlayerName;
import io.github.raherinjaka.platformer.model.StartingScore;
import io.github.raherinjaka.platformer.model.World;
import io.github.raherinjaka.platformer.model.level.Level;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Une partie complète : les niveaux joués les uns après les autres (aucune dépendance JavaFX).
 *
 * <p>Règles :
 * <ul>
 *   <li>à la ligne d'arrivée d'un niveau qui n'est pas le dernier, une transition (fondu, titre)
 *       mène au niveau suivant ; le joueur y arrive avec toutes ses vies et toutes ses flèches,
 *       mais garde ses pièces et ses diamants ;</li>
 *   <li>le résultat, cumulé sur tous les niveaux, n'est créé qu'une fois : à la victoire du
 *       dernier niveau ou au game over, quel que soit le niveau ;</li>
 *   <li>{@link #restart()} (game over, « Recommencer », « Rejouer ») ramène au premier niveau
 *       avec un score à zéro.</li>
 * </ul>
 */
public final class Campaign {

    private final List<Level> levels;
    private final PlayerName playerName;
    private final Consumer<GameResult> onFinished;
    /** Niveau où la partie commence et recommence : le premier, sauf option de test. */
    private final int startIndex;
    /** TEMPORAIRE (test) : vies infinies dans tous les niveaux de la partie. */
    private final boolean infiniteLives;

    private int index;
    private GameSession session;
    /** Gains cumulés des niveaux terminés. */
    private int bankedCoins;
    private int bankedDiamonds;
    private int bankedCoinsAvailable;
    private int bankedDistance;
    private LevelTransition transition;
    private boolean levelSwapped;
    private boolean levelChanged;
    private GameResult result;

    /**
     * @param levels     niveaux dans l'ordre de jeu (au moins un)
     * @param onFinished appelé une seule fois par partie, avec le résultat cumulé
     */
    public Campaign(List<Level> levels, PlayerName playerName, Consumer<GameResult> onFinished) {
        this(levels, playerName, onFinished, 0);
    }

    /**
     * @param startIndex index (à partir de 0) du niveau où la partie commence et recommence ;
     *                   0 en jeu normal, autre valeur seulement pour tester un niveau précis
     *                   (voir {@link StartLevelOption})
     */
    public Campaign(List<Level> levels, PlayerName playerName, Consumer<GameResult> onFinished,
            int startIndex) {
        this(levels, playerName, onFinished, startIndex, false);
    }

    /**
     * @param infiniteLives TEMPORAIRE (test) : vrai pour ne jamais perdre de vie
     *                      (voir {@link InfiniteLivesOption})
     */
    public Campaign(List<Level> levels, PlayerName playerName, Consumer<GameResult> onFinished,
            int startIndex, boolean infiniteLives) {
        Objects.requireNonNull(levels, "levels requis");
        if (levels.isEmpty()) {
            throw new IllegalArgumentException("Une campagne a besoin d'au moins un niveau");
        }
        this.levels = List.copyOf(levels);
        this.playerName = Objects.requireNonNull(playerName, "playerName requis");
        this.onFinished = Objects.requireNonNull(onFinished, "onFinished requis");
        if (startIndex < 0 || startIndex >= this.levels.size()) {
            throw new IllegalArgumentException("startIndex hors campagne : " + startIndex);
        }
        this.startIndex = startIndex;
        this.infiniteLives = infiniteLives;
        startFromFirstLevel();
    }

    /** Avance la partie d'un pas fixe : le niveau en cours, ou la transition entre deux niveaux. */
    public void update(double dt, boolean moveLeft, boolean moveRight, boolean jumpPressed,
            boolean shootPressed) {
        if (!Double.isFinite(dt) || dt <= 0.0) {
            throw new IllegalArgumentException("dt invalide : " + dt);
        }
        if (transition != null) {
            updateTransition(dt);
            return;
        }
        session.update(dt, moveLeft, moveRight, jumpPressed, shootPressed);
    }

    /**
     * Pendant la transition, les entrées sont ignorées. Le niveau terminé continue d'être mis à
     * jour sans entrée (cela vide ses événements) jusqu'à l'écran noir, où le suivant le remplace.
     */
    private void updateTransition(double dt) {
        if (!levelSwapped) {
            session.update(dt, false, false, false, false);
        }
        transition.update(dt);
        if (!levelSwapped && transition.phase() != LevelTransition.Phase.FADE_OUT) {
            enterNextLevel();
        }
        if (transition.isDone()) {
            transition = null;
        }
    }

    /** Appelé par la session du niveau, une fois, quand elle se termine. */
    private void onLevelFinished(GameResult levelResult) {
        boolean hasNext = index + 1 < levels.size();
        if (levelResult.outcome() == GameOutcome.WIN && hasNext) {
            // Le score du niveau contient déjà les gains précédents (voir StartingScore).
            bankedCoins = levelResult.coins();
            bankedDiamonds = levelResult.diamonds();
            bankedCoinsAvailable += levels.get(index).getCoinCells().size();
            bankedDistance += levelResult.distanceMeters();
            transition = new LevelTransition(index + 2);
            levelSwapped = false;
            return;
        }
        result = new GameResult(
                playerName,
                levelResult.levelId(),
                levelResult.coins(),
                levelResult.diamonds(),
                bankedDistance + levelResult.distanceMeters(),
                levelResult.outcome());
        onFinished.accept(result);
    }

    private void enterNextLevel() {
        index++;
        session = newSession();
        levelSwapped = true;
        levelChanged = true;
    }

    private GameSession newSession() {
        World world = new World(levels.get(index),
                new StartingScore(bankedCoins, bankedDiamonds, bankedCoinsAvailable));
        world.setInfiniteLives(infiniteLives);
        return new GameSession(world, playerName, this::onLevelFinished);
    }

    private void startFromFirstLevel() {
        index = startIndex;
        bankedCoins = 0;
        bankedDiamonds = 0;
        bankedCoinsAvailable = 0;
        bankedDistance = 0;
        transition = null;
        levelSwapped = false;
        result = null;
        session = newSession();
        levelChanged = true;
    }

    /**
     * Recommence la partie au niveau de départ (le premier en jeu normal), score à zéro, quel que
     * soit l'état actuel.
     */
    public void restart() {
        startFromFirstLevel();
    }

    /** @return {@code true} si la partie vient de passer en pause (impossible pendant une transition) */
    public boolean pause() {
        return transition == null && session.pause();
    }

    /** @return {@code true} si la partie vient de reprendre */
    public boolean resume() {
        return transition == null && session.resume();
    }

    public boolean isPaused() {
        return transition == null && session.getState() == GameSession.State.PAUSED;
    }

    /**
     * Vrai une seule fois après chaque mise en place d'un niveau (début de partie, niveau suivant,
     * recommencement) : l'affichage doit alors recréer sa caméra et remettre ses animations à zéro.
     */
    public boolean consumeLevelChange() {
        boolean changed = levelChanged;
        levelChanged = false;
        return changed;
    }

    /** Vrai quand la partie est terminée (victoire finale ou game over) et le résultat connu. */
    public boolean isFinished() {
        return result != null;
    }

    /** Vrai quand l'écran de fin peut s'afficher (après le délai d'animation pour un game over). */
    public boolean isEndScreenReady() {
        return result != null && session.isEndScreenReady();
    }

    /** Transition en cours entre deux niveaux, vide sinon. */
    public Optional<LevelTransition> getTransition() {
        return Optional.ofNullable(transition);
    }

    public boolean isInTransition() {
        return transition != null;
    }

    /** Résultat cumulé de la partie, vide tant qu'elle n'est pas terminée. */
    public Optional<GameResult> getResult() {
        return Optional.ofNullable(result);
    }

    public World getWorld() {
        return session.getWorld();
    }

    public Level getLevel() {
        return levels.get(index);
    }

    /** Numéro du niveau en cours, à partir de 1. */
    public int getLevelNumber() {
        return index + 1;
    }

    public int getLevelCount() {
        return levels.size();
    }

    public PlayerName getPlayerName() {
        return playerName;
    }
}
