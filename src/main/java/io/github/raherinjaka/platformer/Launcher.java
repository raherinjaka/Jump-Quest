package io.github.raherinjaka.platformer;

import javafx.application.Application;

/**
 * Point d'entrée du programme.
 *
 * <p>Cette classe n'étend volontairement pas Application : lancer directement
 * une sous-classe d'Application depuis un jar provoque l'erreur
 * « JavaFX runtime components are missing ».
 */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        Application.launch(App.class, args);
    }
}