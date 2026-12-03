import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;

/** JavaFX entry point: one full-window Canvas, letterboxed to the game's 960x540 view; mouse + multi-touch input. */
public class Main extends Application {
    private static final double STEP = 0.016;       // fixed game step (same speed as the Swing version)
    private GameFrame frame;
    private Canvas canvas;
    private double scale = 1, offX = 0, offY = 0;
    private long lastTouchNs = 0, lastNow = 0;
    private double acc = 0;
    private AnimationTimer timer;
    private SettingsPane settings;                  // same settings window as the launch screen

    @Override public void start(Stage stage) {
        stage.setTitle("Typhoon Prep: 7 Days");
        // 1) Show the launch screen first. PLAY calls startGame(stage).
        stage.setScene(LaunchScreen.createScene(() -> IntroVideo.play(stage, () -> startGame(stage)), 1280, 720));
        stage.show();
        stage.getScene().getRoot().requestFocus();
    }

    /** Quit in the game menu: stop the game and show the launch screen again. */
    private void backToMenu(Stage stage) {
        if (timer != null) timer.stop();
        Sound.stopMusic();
        GameMusic.stop();                                    // game background music off on the launch screen
        double w = stage.getScene().getWidth(), h = stage.getScene().getHeight();
        stage.setScene(LaunchScreen.createScene(() -> IntroVideo.play(stage, () -> startGame(stage)), w, h));
        stage.getScene().getRoot().requestFocus();
    }

    /** The in-game Settings window (with Save) is drawn by the game itself. */
    private boolean settingsOpen() { return frame != null && frame.getPanel().isSettingsOpen(); }

    private void openSettings() {
        if (settingsOpen()) return;
        frame.getPanel().openSettings();
    }

    /** 2) Starts the actual game (this is the code that used to be in start). */
    private void startGame(Stage stage) {
        Sound.stopMusic();                                   // (launch screen music, if any) off
        GameMusic.start();                                   // background music: resources/music/musicbg.mp4, looping
        frame = new GameFrame();
        frame.setOnQuit(() -> backToMenu(stage));          // Quit -> launch screen
        frame.setOnOpenSettings(this::openSettings);       // Menu > Settings
        frame.setOnGameOver(survived -> {                  // after Day 7: the ending video, then the launch screen
            if (timer != null) timer.stop();
            GameMusic.stop();
            EndingVideo.play(stage, survived, frame.taskHistory(), () -> backToMenu(stage));
        });
        lastNow = 0; acc = 0;
        canvas = new Canvas(GamePanel.W, GamePanel.H);

        Pane root = new Pane(canvas);
        Runnable fit = () -> { };
        root.widthProperty().addListener((o, a, b) -> fit.run());
        root.heightProperty().addListener((o, a, b) -> fit.run());
        canvas.widthProperty().bind(root.widthProperty());
        canvas.heightProperty().bind(root.heightProperty());
        // keep the window the same size as the launch screen
        double w = stage.getScene() != null ? stage.getScene().getWidth() : GamePanel.W;
        double h = stage.getScene() != null ? stage.getScene().getHeight() : GamePanel.H;
        Scene scene = new Scene(root, w, h, javafx.scene.paint.Color.BLACK);
        scene.getStylesheets().add(getClass().getResource("/launcher/launcher.css").toExternalForm());

        // brightness setting from the launch screen applies to the game too
        GameSettings.get().applyBrightness(root);

        // ----- keyboard (desktop) -----
        scene.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ESCAPE) {                    // Esc opens / closes the settings
                if (settingsOpen()) frame.getPanel().closeSettings();
                else if (!frame.getPanel().hasModal()) openSettings();
                return;
            }
            int k = vk(e.getCode()); if (k != 0) frame.getPanel().keyDown(k);
        });
        scene.setOnKeyReleased(e -> { int k = vk(e.getCode()); if (k != 0) frame.getPanel().keyUp(k); });

        // ----- mouse (desktop); synthesized mouse events that follow a touch are ignored -----
        canvas.setOnMousePressed(e -> { if (!fromTouch(e)) frame.getPanel().press(lx(e.getX()), ly(e.getY()), -1); });
        canvas.setOnMouseReleased(e -> { if (!fromTouch(e)) frame.getPanel().release(-1); });
        canvas.setOnMouseMoved(e -> frame.getPanel().move(lx(e.getX()), ly(e.getY())));
        canvas.setOnMouseDragged(e -> { if (!fromTouch(e)) frame.getPanel().move(lx(e.getX()), ly(e.getY())); });

        // ----- touch (phones): every finger is tracked separately, so you can hold an arrow and tap jump -----
        canvas.setOnTouchPressed(e -> { lastTouchNs = System.nanoTime(); frame.getPanel().press(lx(e.getTouchPoint().getX()), ly(e.getTouchPoint().getY()), e.getTouchPoint().getId()); e.consume(); });
        canvas.setOnTouchReleased(e -> { lastTouchNs = System.nanoTime(); frame.getPanel().release(e.getTouchPoint().getId()); e.consume(); });

        canvas.setOnTouchMoved(e -> { lastTouchNs = System.nanoTime(); frame.getPanel().move(lx(e.getTouchPoint().getX()), ly(e.getTouchPoint().getY())); e.consume(); });
        canvas.setOnScroll(e -> { if (e.getDeltaY() != 0 && !e.isDirect()) frame.getPanel().scroll(-e.getDeltaY()); });

        stage.setScene(scene);
        fit.run();
        canvas.requestFocus();

        timer = new AnimationTimer() {
            @Override public void handle(long now) {
                if (lastNow == 0) lastNow = now;
                if (settingsOpen()) { lastNow = now; acc = 0; render(); return; }   // paused while settings are open
                acc += Math.min(0.1, (now - lastNow) / 1e9);
                lastNow = now;
                int guard = 0;
                while (acc >= STEP && guard++ < 6) {
                    frame.getPanel().update();
                    frame.update(STEP);
                    acc -= STEP;
                }
                if (acc > STEP * 6) acc = 0;
                render();
                GamePanel p = frame.getPanel();
                scene.setCursor(p.hideCursor() ? Cursor.NONE : p.handCursor ? Cursor.HAND : Cursor.DEFAULT);   // hammer mini game draws its own
            }
        };
        timer.start();
    }

    private boolean fromTouch(MouseEvent e) { return e.isSynthesized() || System.nanoTime() - lastTouchNs < 600_000_000L; }
    private double lx(double x) { return (x - offX) / scale; }
    private double ly(double y) { return (y - offY) / scale; }

    private void render() {
        GraphicsContext gc = canvas.getGraphicsContext2D();
        double w = canvas.getWidth(), h = canvas.getHeight();
        gc.setTransform(1, 0, 0, 1, 0, 0);
        gc.setFill(javafx.scene.paint.Color.BLACK);
        gc.fillRect(0, 0, w, h);
        scale = Math.min(w / GamePanel.W, h / GamePanel.H);
        offX = (w - GamePanel.W * scale) / 2;
        offY = (h - GamePanel.H * scale) / 2;
        gc.save();
        gc.translate(offX, offY);
        gc.scale(scale, scale);
        gc.beginPath();
        gc.rect(0, 0, GamePanel.W, GamePanel.H);
        gc.clip();
        frame.getPanel().paint(new Graphics2D(gc));
        gc.restore();
    }

    private static int vk(KeyCode c) {
        switch (c) {
            case LEFT: return KeyEvent.VK_LEFT;   case RIGHT: return KeyEvent.VK_RIGHT;
            case UP: return KeyEvent.VK_UP;       case DOWN: return KeyEvent.VK_DOWN;
            case SPACE: return KeyEvent.VK_SPACE; case ENTER: return KeyEvent.VK_ENTER;
            case A: return KeyEvent.VK_A; case D: return KeyEvent.VK_D; case W: return KeyEvent.VK_W;
            case S: return KeyEvent.VK_S; case E: return KeyEvent.VK_E; case F: return KeyEvent.VK_F;
            case DIGIT1: case NUMPAD1: return KeyEvent.VK_1; case DIGIT2: case NUMPAD2: return KeyEvent.VK_2;
            case DIGIT3: case NUMPAD3: return KeyEvent.VK_3; case DIGIT4: case NUMPAD4: return KeyEvent.VK_4;
            case DIGIT5: case NUMPAD5: return KeyEvent.VK_5; case DIGIT6: case NUMPAD6: return KeyEvent.VK_6;
            case DIGIT7: case NUMPAD7: return KeyEvent.VK_7; case DIGIT8: case NUMPAD8: return KeyEvent.VK_8;
            case DIGIT9: case NUMPAD9: return KeyEvent.VK_9;
            default: return 0;
        }
    }

    public static void main(String[] args) { launch(args); }
}