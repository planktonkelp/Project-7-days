import javafx.animation.FadeTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.net.URL;

/**
 * The story video that plays after PLAY, before the game starts.
 * Put the video at  src/main/resources/video/intro.mp4  (MP4, H.264 video + AAC sound).
 * The player can skip it with the SKIP button, Esc, Enter, Space or a click.
 * If the video file is missing or can't be played, the game simply starts.
 */
final class IntroVideo {
    private static final String FILE = "/video/intro.mp4";
    private static final double CUT_END_SECONDS = 6;                         // skip the last 6 seconds of the video

    private IntroVideo() { }

    /** The video copied to a temporary file once: a new player made from a file plays reliably every time
     *  (playing straight from inside the game's files can fail the 2nd time, which skipped the intro after Quit). */
    private static String cachedSource;
    private static String source() {
        if (cachedSource != null && new java.io.File(java.net.URI.create(cachedSource)).exists()) return cachedSource;
        URL url = IntroVideo.class.getResource(FILE);
        if (url == null) return null;
        try (java.io.InputStream in = url.openStream()) {
            java.io.File tmp = java.io.File.createTempFile("typhoon_intro", ".mp4");
            tmp.deleteOnExit();
            java.nio.file.Files.copy(in, tmp.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            cachedSource = tmp.toURI().toString();
        } catch (Exception e) {
            cachedSource = null;
            return url.toExternalForm();                                     // could not copy: play it from the game's files
        }
        return cachedSource;
    }

    /** Plays the intro every time PLAY is pressed (also after Quit / the ending), then starts the game. */
    static void play(Stage stage, Runnable startGame) { play(stage, startGame, false); }

    private static void play(Stage stage, Runnable startGame, boolean retried) {
        String src = source();
        if (src == null) { startGame.run(); return; }                       // no video yet: go straight to the game

        MediaPlayer player;
        try { player = new MediaPlayer(new Media(src)); }
        catch (Exception e) {
            if (!retried) { cachedSource = null; play(stage, startGame, true); return; }   // try once more with a fresh copy
            startGame.run(); return;
        }

        Sound.stopMusic();                                                   // launch-screen music off while the video plays
        MediaView view = new MediaView(player);
        view.setPreserveRatio(true);                                         // black bars instead of stretching or cutting off
        view.setManaged(false);                                              // we size it ourselves (so it never grows past the window)
        Pane holder = new Pane(view);
        holder.setMinSize(0, 0); holder.setPrefSize(0, 0);

        Button skip = new Button("SKIP  ▶▶");
        skip.setStyle("-fx-background-color: rgba(20,24,40,0.75); -fx-text-fill: white; -fx-font-size: 16px; -fx-font-weight: bold;"
                + "-fx-background-radius: 20; -fx-padding: 8 18 8 18; -fx-cursor: hand;");
        skip.setFocusTraversable(false);
        StackPane.setAlignment(skip, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(skip, new Insets(0, 24, 24, 0));

        StackPane root = new StackPane(holder, skip);
        root.setStyle("-fx-background-color: black;");

        double w = stage.getScene() != null ? stage.getScene().getWidth() : 1280;
        double h = stage.getScene() != null ? stage.getScene().getHeight() : 720;
        Scene scene = new Scene(root, w, h, javafx.scene.paint.Color.BLACK);

        // fit the whole video inside the window and centre it
        Runnable fit = () -> {
            double sw = scene.getWidth(), sh = scene.getHeight();
            Media m = player.getMedia();
            double vw = m.getWidth() > 0 ? m.getWidth() : 16, vh = m.getHeight() > 0 ? m.getHeight() : 9;
            double k = Math.min(sw / vw, sh / vh);
            view.setFitWidth(vw * k); view.setFitHeight(vh * k);
            view.relocate((sw - vw * k) / 2, (sh - vh * k) / 2);
        };
        scene.widthProperty().addListener((o, a, b) -> fit.run());
        scene.heightProperty().addListener((o, a, b) -> fit.run());

        boolean[] done = {false};
        Runnable finish = () -> {                                            // runs once: stop the video, start the game
            if (done[0]) return;
            done[0] = true;
            player.stop();
            player.dispose();
            startGame.run();
        };
        Runnable fadeOut = () -> {
            if (done[0]) return;
            FadeTransition f = new FadeTransition(Duration.millis(400), root);
            f.setToValue(0);
            f.setOnFinished(e -> finish.run());
            f.play();
        };

        skip.setOnAction(e -> fadeOut.run());
        scene.setOnKeyPressed(e -> {
            KeyCode k = e.getCode();
            if (k == KeyCode.ESCAPE || k == KeyCode.ENTER || k == KeyCode.SPACE) fadeOut.run();
        });
        player.setOnEndOfMedia(fadeOut);                                     // video finished
        player.setOnError(() -> {                                            // can't play it: try once more, then just start the game
            if (done[0]) return;
            if (!retried) { done[0] = true; player.dispose(); cachedSource = null; play(stage, startGame, true); }
            else finish.run();
        });

        player.setOnReady(() -> {                                            // start once it's loaded (smoother start)
            Duration end = player.getMedia().getDuration().subtract(Duration.seconds(CUT_END_SECONDS));
            if (end.greaterThan(Duration.ZERO)) {
                player.setStopTime(end);                                     // end the video a few seconds early
                player.currentTimeProperty().addListener((o, a, b) -> { if (b.greaterThanOrEqualTo(end)) fadeOut.run(); });
            }
            fit.run(); player.play();
        });

        stage.setScene(scene);
        root.requestFocus();
        fit.run();
    }
}