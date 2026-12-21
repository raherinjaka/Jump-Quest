package io.github.raherinjaka.platformer.model.level;

import java.util.Locale;
import java.util.Optional;

/**
 * Zone d'ambiance d'un niveau : elle décide du fond et des décors dessinés (aucune dépendance JavaFX).
 *
 * <p>Dans le fichier niveau, une zone commence à une colonne donnée avec une ligne
 * {@code @zone caverne 150} et dure jusqu'à la directive suivante. Sans directive, tout le niveau
 * est en forêt.
 */
public enum Zone {

    /** Forêt : ciel, sapins en fond, arbres et buissons sur le sol. */
    FOREST("foret"),
    /** Caverne : intérieur d'une ruche, fond en alvéoles, pas d'arbres ni de ciel. */
    CAVERN("caverne");

    private final String fileName;

    Zone(String fileName) {
        this.fileName = fileName;
    }

    /** Nom utilisé dans les fichiers niveau. */
    public String fileName() {
        return fileName;
    }

    /**
     * Retrouve une zone par son nom de fichier (majuscules et accents tolérés).
     *
     * @return la zone, ou vide si le nom est inconnu
     */
    public static Optional<Zone> fromName(String name) {
        if (name == null) {
            return Optional.empty();
        }
        String cleaned = name.strip().toLowerCase(Locale.ROOT).replace('ê', 'e');
        for (Zone zone : values()) {
            if (zone.fileName.equals(cleaned)) {
                return Optional.of(zone);
            }
        }
        return switch (cleaned) {
            case "forest" -> Optional.of(FOREST);
            case "cavern", "cave" -> Optional.of(CAVERN);
            default -> Optional.empty();
        };
    }
}
