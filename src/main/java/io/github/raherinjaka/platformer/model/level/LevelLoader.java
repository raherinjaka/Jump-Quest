package io.github.raherinjaka.platformer.model.level;

import java.io.IOException;

/**
 * Contrat de chargement d'un niveau depuis ses données externes.
 * Permet d'ajouter d'autres formats (ex. Tiled JSON) sans impacter le reste du jeu.
 */
public interface LevelLoader {

    Level load(LevelDescriptor descriptor) throws IOException;
}
