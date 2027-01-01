import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.RotateTransition;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.FillRule;
import javafx.scene.shape.SVGPath;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.util.Locale;
import java.util.Objects;

/**
 * The "Project: 7 Days" launch screen.
 *
 * Connect it to your game with ONE line, e.g. in your Application.start(...):
 *
 *     LaunchScreen.show(stage, () -> startMyGame(stage));
 *
 * The Runnable runs when the player clicks PLAY (or presses Enter).
 */
public class LaunchScreen {

    /** The artwork is designed at 1920x1080 and scales to any window size. */
    public static final double DESIGN_W = 1920;
    public static final double DESIGN_H = 1080;

    private static final String IMG = "/launcher/images/";
    private static final String CSS = "/launcher/launcher.css";

    private final StackPane root = new StackPane();
    private final Pane canvas = new Pane();
    private final RotateTransition spin;
    private final Runnable onPlay;
    private boolean starting = false;

    public LaunchScreen(Runnable onPlay) {
        this.onPlay = Objects.requireNonNull(onPlay, "onPlay");

        // ---------- layers (back to front) ----------
        ImageView background = image("background.png");

        ImageView typhoon = image("typhoon.png");          // 900x900, spins around its centre
        typhoon.setLayoutX(1008);
        typhoon.setLayoutY(141);

        ImageView overlay = image("overlay.png");          // clouds, rain, lightning, dark edges
        overlay.setMouseTransparent(true);

        ImageView title = image("title.png");

        Button play = menuButton("play", playIcon());          // (no Settings button here: settings are inside the game)

        // title + PLAY together, centred in the middle of the screen
        VBox menu = new VBox(40, title, play);
        menu.setAlignment(Pos.CENTER);
        menu.setMinSize(DESIGN_W, DESIGN_H);
        menu.setPrefSize(DESIGN_W, DESIGN_H);
        menu.setMaxSize(DESIGN_W, DESIGN_H);
        menu.setPickOnBounds(false);                           // clicks outside the button still reach the screen

        canvas.getChildren().addAll(background, typhoon, overlay, menu);
        canvas.setMinSize(DESIGN_W, DESIGN_H);
        canvas.setPrefSize(DESIGN_W, DESIGN_H);
        canvas.setMaxSize(DESIGN_W, DESIGN_H);

        // ---------- slow typhoon spin (counter-clockwise, one turn every 32 s) ----------
        spin = new RotateTransition(Duration.seconds(32), typhoon);
        spin.setByAngle(-360);
        spin.setInterpolator(Interpolator.LINEAR);
        spin.setCycleCount(Animation.INDEFINITE);
        spin.play();

        // ---------- launch screen music (src/main/resources/audio/menu_theme.mp3) ----------
        // Follows the Music (BGM) slider and Mute. If the file is missing, the screen is just silent.
        Sound.playMusic("menu_theme.mp3");

        // ---------- scale to window, keep 16:9 (black bars if needed) ----------
        root.getChildren().add(canvas);
        root.setStyle("-fx-background-color: black;");
        root.setFocusTraversable(true);
        root.widthProperty().addListener((o, a, b) -> rescale());
        root.heightProperty().addListener((o, a, b) -> rescale());

        // ---------- brightness ----------
        GameSettings.get().applyBrightness(canvas);

        // ---------- actions ----------
        play.setOnAction(e -> startGame());

        root.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) startGame();
        });

        root.getStylesheets().add(Objects.requireNonNull(
                getClass().getResource(CSS), "Missing " + CSS).toExternalForm());
    }

    /** Builds a Scene containing the launch screen. */
    public static Scene createScene(Runnable onPlay, double width, double height) {
        LaunchScreen screen = new LaunchScreen(onPlay);
        Scene scene = new Scene(screen.getRoot(), width, height, Color.BLACK);
        screen.getRoot().requestFocus();
        return scene;
    }

    /** Shows the launch screen on the given stage. onPlay runs when PLAY is clicked. */
    public static void show(Stage stage, Runnable onPlay) {
        double w = stage.getWidth() > 0 && !Double.isNaN(stage.getWidth()) ? stage.getWidth() : 1280;
        double h = stage.getHeight() > 0 && !Double.isNaN(stage.getHeight()) ? stage.getHeight() : 720;
        stage.setScene(createScene(onPlay, w, h));
        if (stage.getTitle() == null || stage.getTitle().isEmpty()) stage.setTitle("Project: 7 Days");
        stage.show();
        stage.getScene().getRoot().requestFocus();
    }

    public Parent getRoot() { return root; }

    /** Stops the animation (called automatically when PLAY is pressed). */
    public void stop() { spin.stop(); }

    // ------------------------------------------------------------------

    private void startGame() {
        if (starting) return;          // ignore double-clicks
        starting = true;
        Sound.stopMusic();             // launch music stops immediately when PLAY is clicked
        FadeTransition fade = new FadeTransition(Duration.millis(400), canvas);
        fade.setToValue(0);
        fade.setOnFinished(e -> {
            stop();
            Sound.stopMusic();
            onPlay.run();
        });
        fade.play();
    }

    private void rescale() {
        double s = Math.min(root.getWidth() / DESIGN_W, root.getHeight() / DESIGN_H);
        if (s <= 0 || Double.isNaN(s)) return;
        canvas.setScaleX(s);
        canvas.setScaleY(s);
    }

    private ImageView image(String file) {
        java.net.URL url = Objects.requireNonNull(getClass().getResource(IMG + file), "Missing image " + IMG + file);
        ImageView v = new ImageView(new Image(url.toExternalForm()));
        v.setSmooth(true);
        return v;
    }

    private static Button menuButton(String key, SVGPath icon) {
        Button b = new Button();
        b.textProperty().bind(Lang.bind(key));
        b.setGraphic(icon);
        b.setGraphicTextGap(22);
        b.getStyleClass().add("menu-button");
        b.setFocusTraversable(false);
        return b;
    }

    private static SVGPath playIcon() {
        SVGPath p = new SVGPath();
        p.setContent("M4,0 L4,48 L42,24 Z");
        p.getStyleClass().add("menu-icon");
        return p;
    }

    private static SVGPath gearIcon() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 16; i++) {
            double r = (i % 2 == 0) ? 26 : 18;
            double a = Math.PI * 2 * i / 16;
            sb.append(i == 0 ? "M" : "L")
                    .append(String.format(Locale.US, "%.1f,%.1f ", 26 + r * Math.cos(a), 26 + r * Math.sin(a)));
        }
        sb.append("Z M34,26 A8,8 0 1,0 18,26 A8,8 0 1,0 34,26 Z");
        SVGPath p = new SVGPath();
        p.setContent(sb.toString());
        p.setFillRule(FillRule.EVEN_ODD);
        p.getStyleClass().add("menu-icon");
        return p;
    }
}