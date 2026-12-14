package io.github.raherinjaka.platformer.ui;

import java.io.IOException;
import java.net.URL;
import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.TranslateTransition;
import javafx.scene.Group;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

/**
 * Fond des menus : 6 couches de pixel art empilées (Pixel Art Parallax Background, OlegKrylov,
 * CC BY 4.0). Seule la couche des nuages bouge, lentement ; elle se raccorde parfaitement
 * bord à bord, ce qui n'est pas le cas des autres couches.
 *
 * <p>Les couches sont agrandies pour couvrir toute la zone (sans déformation, rognées en haut
 * et en bas si besoin), lissage désactivé pour garder des pixels nets.
 */
public final class ParallaxBackground extends Pane {

    private static final String LAYER_PATH = "/ui/parallax/%d.png";
    private static final int LAYER_COUNT = 6;
    private static final int CLOUD_LAYER = 2;
    /** Temps que met la couche des nuages pour défiler d'une largeur d'écran. */
    private static final double CLOUD_DRIFT_SECONDS = 240.0;

    private final TranslateTransition cloudDrift;

    /**
     * @throws IOException si une couche est introuvable ou illisible
     */
    public ParallaxBackground(double width, double height) throws IOException {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("dimensions invalides : " + width + "x" + height);
        }
        setPrefSize(width, height);
        setMinSize(USE_PREF_SIZE, USE_PREF_SIZE);
        setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);
        setClip(new Rectangle(width, height));

        Group clouds = null;
        double cloudWidth = width;
        for (int i = 1; i <= LAYER_COUNT; i++) {
            Image image = loadLayer(i);
            double scale = Math.max(width / image.getWidth(), height / image.getHeight());
            double layerWidth = image.getWidth() * scale;
            double layerHeight = image.getHeight() * scale;
            double top = (height - layerHeight) / 2.0;
            if (i == CLOUD_LAYER) {
                // Deux copies côte à côte : quand la première sort, la seconde prend sa place.
                clouds = new Group(layerView(image, 0, top, layerWidth, layerHeight),
                        layerView(image, layerWidth, top, layerWidth, layerHeight));
                cloudWidth = layerWidth;
                getChildren().add(clouds);
            } else {
                getChildren().add(layerView(image, 0, top, layerWidth, layerHeight));
            }
        }

        cloudDrift = new TranslateTransition(Duration.seconds(CLOUD_DRIFT_SECONDS), clouds);
        cloudDrift.setByX(-cloudWidth);
        cloudDrift.setInterpolator(Interpolator.LINEAR);
        cloudDrift.setCycleCount(Animation.INDEFINITE);
    }

    private static Image loadLayer(int index) throws IOException {
        String path = String.format(LAYER_PATH, index);
        URL url = ParallaxBackground.class.getResource(path);
        if (url == null) {
            throw new IOException("Couche du fond introuvable : " + path);
        }
        Image image = new Image(url.toExternalForm());
        if (image.isError()) {
            throw new IOException("Couche du fond illisible : " + path);
        }
        return image;
    }

    private static ImageView layerView(Image image, double x, double y, double w, double h) {
        ImageView view = new ImageView(image);
        view.setSmooth(false);
        view.setFitWidth(w);
        view.setFitHeight(h);
        view.setLayoutX(x);
        view.setLayoutY(y);
        return view;
    }

    /** Lance le défilement des nuages (à appeler quand le menu s'affiche). */
    public void start() {
        cloudDrift.play();
    }

    /** Met le défilement en pause (à appeler quand le jeu démarre). */
    public void stop() {
        cloudDrift.pause();
    }
}
