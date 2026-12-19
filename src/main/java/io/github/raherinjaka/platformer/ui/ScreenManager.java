package io.github.raherinjaka.platformer.ui;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.Objects;
import javafx.animation.FadeTransition;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.layout.StackPane;
import javafx.scene.text.Font;
import javafx.util.Duration;

/**
 * Affiche un écran FXML par-dessus le jeu. Un seul écran à la fois ; le Canvas du jeu reste
 * dessous, au fond du {@link StackPane}.
 */
public final class ScreenManager {

    private static final String THEME_CSS = "/css/theme.css";
    private static final String PIXEL_FONT = "/fonts/PressStart2P-Regular.ttf";

    private static boolean fontLoaded;

    /** Écran chargé : sa vue et son contrôleur. */
    public record Screen<C>(Parent view, C controller) {
        public Screen {
            Objects.requireNonNull(view, "view requise");
            Objects.requireNonNull(controller, "controller requis");
        }
    }

    private final StackPane root;
    private Node current;

    public ScreenManager(StackPane root) {
        this.root = Objects.requireNonNull(root, "root requis");
    }

    /**
     * Charge un fichier FXML (chemin dans les ressources, ex. {@code /fxml/pause.fxml}) et lui
     * applique la feuille de style du jeu. La police pixel est chargée une seule fois.
     *
     * @throws IOException si le FXML, son contrôleur, la police ou la feuille de style sont
     *                     introuvables
     */
    public static <C> Screen<C> load(String fxmlResource) throws IOException {
        ensureFontLoaded();
        URL fxml = ScreenManager.class.getResource(fxmlResource);
        if (fxml == null) {
            throw new IOException("Écran introuvable : " + fxmlResource);
        }
        URL css = ScreenManager.class.getResource(THEME_CSS);
        if (css == null) {
            throw new IOException("Feuille de style introuvable : " + THEME_CSS);
        }
        FXMLLoader loader = new FXMLLoader(fxml);
        Parent view = loader.load();
        C controller = loader.getController();
        if (controller == null) {
            throw new IOException("Aucun contrôleur déclaré dans " + fxmlResource);
        }
        view.getStylesheets().add(css.toExternalForm());
        return new Screen<>(view, controller);
    }

    /**
     * Adresse de la feuille de style du jeu, à ajouter aussi à la {@code Scene} : les info-bulles
     * (Tooltip) sont des fenêtres à part et ne reçoivent pas les styles posés sur un écran.
     *
     * @throws IOException si la feuille de style est introuvable
     */
    public static String themeStylesheet() throws IOException {
        URL css = ScreenManager.class.getResource(THEME_CSS);
        if (css == null) {
            throw new IOException("Feuille de style introuvable : " + THEME_CSS);
        }
        return css.toExternalForm();
    }

    private static void ensureFontLoaded() throws IOException {
        if (fontLoaded) {
            return;
        }
        try (InputStream in = ScreenManager.class.getResourceAsStream(PIXEL_FONT)) {
            if (in == null) {
                throw new IOException("Police introuvable : " + PIXEL_FONT);
            }
            if (Font.loadFont(in, 16) == null) {
                throw new IOException("Police illisible : " + PIXEL_FONT);
            }
        }
        fontLoaded = true;
    }

    /** Affiche l'écran en remplaçant celui qui est déjà visible, avec une courte transition. */
    public void show(Screen<?> screen) {
        Objects.requireNonNull(screen, "screen requis");
        hide();
        Parent view = screen.view();
        view.setOpacity(0.0);
        root.getChildren().add(view);
        current = view;
        FadeTransition fade = new FadeTransition(Duration.millis(150), view);
        fade.setFromValue(0.0);
        fade.setToValue(1.0);
        fade.play();
    }

    /** Retire l'écran visible ; le jeu redevient seul à l'affichage. */
    public void hide() {
        if (current != null) {
            root.getChildren().remove(current);
            current = null;
        }
    }

    public boolean isShowing() {
        return current != null;
    }
}
