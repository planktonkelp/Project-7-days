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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;

/**
 * The ending video, played after Day 7 is finished:
 *   survived -> src/main/resources/video/successful.mp4
 *   failed   -> src/main/resources/video/failed.mp4
 * At 0:10 a SKIP button appears; it jumps to 0:47 (the rest of the video still plays).
 * At 1:24 the TABLET appears over the video: one page per task of the game (purpose, how to do it in real life,
 * Complete / Incomplete), with the orange arrows to flip pages. FINISH -> {@code after} (back to the launch screen).
 */
final class EndingVideo {
    private static final String SUCCESS = "/video/alive.mp4", SUCCESS_ALT = "/video/alive.mp4", FAILED = "/video/ded.mp4";
    private static final Duration SHOW_SKIP_AT = Duration.seconds(10), SKIP_TO = Duration.seconds(47);
    private static final Duration TABLET_AT = Duration.seconds(84);                 // 1:24

    private EndingVideo() { }

    private static URL find(boolean survived) {
        if (!survived) return EndingVideo.class.getResource(FAILED);
        URL u = EndingVideo.class.getResource(SUCCESS);
        return u != null ? u : EndingVideo.class.getResource(SUCCESS_ALT);
    }

    /** Is the video file there? (if not, the game shows the old result pop-up instead) */
    static boolean available(boolean survived) { return find(survived) != null; }

    static void play(Stage stage, boolean survived, Map<String, Boolean> history, Runnable after) {
        URL url = find(survived);
        if (url == null) { after.run(); return; }

        MediaPlayer player;
        try { player = new MediaPlayer(new Media(url.toExternalForm())); }
        catch (Exception e) { after.run(); return; }
        if (GameSettings.get().isMuted()) player.setVolume(0);                 // "Mute all sound" also mutes the video

        MediaView view = new MediaView(player);
        view.setPreserveRatio(true);
        view.setManaged(false);
        Pane holder = new Pane(view);
        holder.setMinSize(0, 0); holder.setPrefSize(0, 0);

        Button skip = new Button("SKIP  ▶▶");
        skip.setStyle("-fx-background-color: rgba(20,24,40,0.75); -fx-text-fill: white; -fx-font-size: 16px; -fx-font-weight: bold;"
                + "-fx-background-radius: 20; -fx-padding: 8 18 8 18; -fx-cursor: hand;");
        skip.setFocusTraversable(false);
        skip.setVisible(false); skip.setOpacity(0);                          // hidden until 0:10
        StackPane.setAlignment(skip, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(skip, new Insets(0, 24, 24, 0));

        // ---- the tablet (drawn like the game, on a canvas over the video) ----
        List<String> names = new ArrayList<>(history.keySet());
        Canvas tab = new Canvas();
        tab.setVisible(false);
        Pane tabLayer = new Pane(tab);
        tabLayer.setMinSize(0, 0); tabLayer.setPrefSize(0, 0);
        tabLayer.setPickOnBounds(false);

        StackPane root = new StackPane(holder, tabLayer, skip);
        root.setStyle("-fx-background-color: black;");

        double w = stage.getScene() != null ? stage.getScene().getWidth() : 1280;
        double h = stage.getScene() != null ? stage.getScene().getHeight() : 720;
        Scene scene = new Scene(root, w, h, javafx.scene.paint.Color.BLACK);

        Runnable fit = () -> {                                               // whole video inside the window, centred
            double sw = scene.getWidth(), sh = scene.getHeight();
            Media m = player.getMedia();
            double vw = m.getWidth() > 0 ? m.getWidth() : 16, vh = m.getHeight() > 0 ? m.getHeight() : 9;
            double k = Math.min(sw / vw, sh / vh);
            view.setFitWidth(vw * k); view.setFitHeight(vh * k);
            view.relocate((sw - vw * k) / 2, (sh - vh * k) / 2);
        };
        scene.widthProperty().addListener((o, a, b) -> fit.run());
        scene.heightProperty().addListener((o, a, b) -> fit.run());
        tab.widthProperty().bind(scene.widthProperty());
        tab.heightProperty().bind(scene.heightProperty());

        int[] page = {0}, hover = {0};
        boolean[] tabletOn = {false};
        Runnable draw = () -> {
            GraphicsContext gc = tab.getGraphicsContext2D();
            double cw = tab.getWidth(), ch = tab.getHeight();
            gc.setTransform(1, 0, 0, 1, 0, 0);
            gc.clearRect(0, 0, cw, ch);
            if (!tabletOn[0] || names.isEmpty()) return;
            double k = Math.min(cw / 960, ch / 540), ox = (cw - 960 * k) / 2, oy = (ch - 540 * k) / 2;
            gc.save(); gc.translate(ox, oy); gc.scale(k, k);
            String n = names.get(page[0]);
            TaskTablet.paint(new Graphics2D(gc), n, Boolean.TRUE.equals(history.get(n)), page[0], names.size(), hover[0]);
            gc.restore();
        };
        tab.widthProperty().addListener((o, a, b) -> draw.run());
        tab.heightProperty().addListener((o, a, b) -> draw.run());
        java.util.function.BiFunction<Double, Double, Integer> hitAt = (mx, my) -> {     // which button is under the mouse
            double cw = tab.getWidth(), ch = tab.getHeight();
            double k = Math.min(cw / 960, ch / 540), ox = (cw - 960 * k) / 2, oy = (ch - 540 * k) / 2;
            int hh = TaskTablet.hit((mx - ox) / k, (my - oy) / k);
            if (hh == 1 && page[0] == 0) return 0;
            if (hh == 2 && page[0] >= names.size() - 1) return 0;
            return hh;
        };

        boolean[] done = {false}, skipped = {false};
        Runnable finish = () -> {
            if (done[0]) return;
            done[0] = true;
            player.stop();
            player.dispose();
            after.run();
        };
        Runnable fadeOut = () -> {
            if (done[0]) return;
            FadeTransition f = new FadeTransition(Duration.millis(500), root);
            f.setToValue(0);
            f.setOnFinished(e -> finish.run());
            f.play();
        };
        Runnable showTablet = () -> {                                        // 1:24 (or the end of a shorter video)
            if (tabletOn[0]) return;
            if (names.isEmpty()) { fadeOut.run(); return; }
            tabletOn[0] = true;
            skip.setVisible(false);
            tab.setVisible(true);
            tab.setOpacity(0);
            draw.run();
            FadeTransition f = new FadeTransition(Duration.millis(400), tab); f.setToValue(1); f.play();
        };
        java.util.function.IntConsumer flip = d -> {
            int np = Math.max(0, Math.min(names.size() - 1, page[0] + d));
            if (np != page[0]) { page[0] = np; hover[0] = 0; draw.run(); }
        };
        tab.setOnMouseMoved(e -> {
            int hh = hitAt.apply(e.getX(), e.getY());
            if (hh != hover[0]) { hover[0] = hh; draw.run(); }
            tab.setCursor(hh > 0 ? javafx.scene.Cursor.HAND : javafx.scene.Cursor.DEFAULT);
        });
        tab.setOnMouseClicked(e -> {
            int hh = hitAt.apply(e.getX(), e.getY());
            if (hh == 1) flip.accept(-1);
            else if (hh == 2) flip.accept(1);
            else if (hh == 3) fadeOut.run();                                     // FINISH
        });
        Runnable doSkip = () -> {                                            // SKIP: jump to 0:47
            if (!skip.isVisible() || skipped[0]) return;
            skipped[0] = true;
            skip.setVisible(false);
            player.seek(SKIP_TO);
        };

        skip.setOnAction(e -> doSkip.run());
        scene.setOnKeyPressed(e -> {
            KeyCode k = e.getCode();
            if (tabletOn[0]) {                                                  // tablet: arrows flip pages, Enter = FINISH
                if (k == KeyCode.LEFT || k == KeyCode.A) flip.accept(-1);
                else if (k == KeyCode.RIGHT || k == KeyCode.D) flip.accept(1);
                else if (k == KeyCode.ENTER) fadeOut.run();
                return;
            }
            if (k == KeyCode.ESCAPE || k == KeyCode.ENTER || k == KeyCode.SPACE) doSkip.run();
        });
        player.currentTimeProperty().addListener((o, a, t) -> {             // show SKIP from 0:10 until 0:47, the tablet at 1:24
            if (!tabletOn[0] && t.greaterThanOrEqualTo(TABLET_AT)) { showTablet.run(); return; }
            boolean show = !skipped[0] && t.greaterThanOrEqualTo(SHOW_SKIP_AT) && t.lessThan(SKIP_TO);
            if (show && !skip.isVisible()) {
                skip.setVisible(true);
                FadeTransition f = new FadeTransition(Duration.millis(300), skip); f.setToValue(1); f.play();
            } else if (!show && skip.isVisible()) skip.setVisible(false);
        });
        player.setOnEndOfMedia(() -> { if (!tabletOn[0]) showTablet.run(); });   // video over: the tablet stays until FINISH
        player.setOnError(finish);
        player.setOnReady(() -> { fit.run(); player.play(); });

        stage.setScene(scene);
        root.requestFocus();
        fit.run();
    }
}