import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.beans.binding.Bindings;
import javafx.geometry.HPos;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

/** Settings window shown on top of the launch screen (the typhoon keeps spinning behind it). */
public class SettingsPane extends StackPane {

    private final VBox settingsPanel;
    private final ControlsPane controlsPanel;
    private Runnable onClosed;

    public SettingsPane(double width, double height) {
        GameSettings s = GameSettings.get();

        Rectangle dim = new Rectangle(width, height);
        dim.getStyleClass().add("dim");
        dim.setOnMouseClicked(e -> close());

        Label title = new Label();
        title.textProperty().bind(Lang.bind("settings"));
        title.getStyleClass().add("panel-title");

        // Brightness
        Slider brightness = slider(s.brightnessProperty().get());
        brightness.valueProperty().bindBidirectional(s.brightnessProperty());

        // Mute
        ToggleButton mute = new ToggleButton();
        mute.selectedProperty().bindBidirectional(s.mutedProperty());
        mute.textProperty().bind(Bindings.when(mute.selectedProperty())
                .then(Lang.bind("on")).otherwise(Lang.bind("off")));
        mute.getStyleClass().add("switch");

        // SFX / BGM
        Slider sfx = slider(s.sfxVolumeProperty().get());
        sfx.valueProperty().bindBidirectional(s.sfxVolumeProperty());
        sfx.disableProperty().bind(s.mutedProperty());

        Slider bgm = slider(s.bgmVolumeProperty().get());
        bgm.valueProperty().bindBidirectional(s.bgmVolumeProperty());
        bgm.disableProperty().bind(s.mutedProperty());

        // Language
        ToggleGroup langGroup = new ToggleGroup();
        ToggleButton en = langButton("english", GameSettings.Language.ENGLISH, langGroup);
        ToggleButton tl = langButton("tagalog", GameSettings.Language.TAGALOG, langGroup);
        syncLanguage(langGroup);
        s.languageProperty().addListener((o, a, b) -> syncLanguage(langGroup));
        langGroup.selectedToggleProperty().addListener((o, oldT, newT) -> {
            if (newT == null) {                 // don't allow "no language"
                langGroup.selectToggle(oldT);
            } else {
                s.languageProperty().set((GameSettings.Language) newT.getUserData());
            }
        });
        HBox langBox = new HBox(12, en, tl);
        langBox.setAlignment(Pos.CENTER_LEFT);

        GridPane grid = new GridPane();
        grid.setHgap(30);
        grid.setVgap(22);
        ColumnConstraints c1 = new ColumnConstraints(300);
        ColumnConstraints c2 = new ColumnConstraints(380);
        ColumnConstraints c3 = new ColumnConstraints(70);
        c3.setHalignment(HPos.RIGHT);
        grid.getColumnConstraints().addAll(c1, c2, c3);
        int r = 0;
        grid.addRow(r++, label("brightness"), brightness, valueLabel(brightness));
        grid.addRow(r++, label("mute"), mute);
        grid.addRow(r++, label("sfx"), sfx, valueLabel(sfx));
        grid.addRow(r++, label("bgm"), bgm, valueLabel(bgm));
        grid.addRow(r, label("language"), langBox);

        // Bottom buttons
        Button controls = panelButton("controls");
        Button reset = panelButton("reset");
        Button back = panelButton("back");
        back.getStyleClass().add("primary");

        Label toast = new Label();
        toast.getStyleClass().add("toast");
        toast.setOpacity(0);

        reset.setOnAction(e -> {
            s.resetToDefaults();
            toast.setText(Lang.tr("reset_done"));
            toast.setOpacity(1);
            PauseTransition wait = new PauseTransition(Duration.seconds(1.5));
            wait.setOnFinished(ev -> {
                FadeTransition f = new FadeTransition(Duration.millis(400), toast);
                f.setToValue(0);
                f.play();
            });
            wait.play();
        });
        back.setOnAction(e -> close());

        HBox buttons = new HBox(18, controls, reset, back);
        buttons.setAlignment(Pos.CENTER);

        settingsPanel = new VBox(30, title, grid, buttons, toast);
        settingsPanel.setAlignment(Pos.TOP_CENTER);
        settingsPanel.getStyleClass().add("panel");
        settingsPanel.setMaxSize(VBox.USE_PREF_SIZE, VBox.USE_PREF_SIZE);

        controlsPanel = new ControlsPane(this::showSettings);
        controlsPanel.setVisible(false);

        controls.setOnAction(e -> showControls());

        getChildren().addAll(dim, settingsPanel, controlsPanel);
        setPrefSize(width, height);
        setMinSize(width, height);
        setMaxSize(width, height);
    }

    public void open() {
        showSettings();
        setOpacity(0);
        setVisible(true);
        FadeTransition f = new FadeTransition(Duration.millis(200), this);
        f.setToValue(1);
        f.play();
    }

    public void close() {
        if (!isVisible()) return;
        FadeTransition f = new FadeTransition(Duration.millis(200), this);
        f.setToValue(0);
        f.setOnFinished(e -> {
            setVisible(false);
            if (onClosed != null) onClosed.run();
        });
        f.play();
    }

    /** Runs after the window has closed (used by the game to un-pause). */
    public void setOnClosed(Runnable r) { onClosed = r; }

    private void showSettings() {
        controlsPanel.setVisible(false);
        settingsPanel.setVisible(true);
    }

    private void showControls() {
        settingsPanel.setVisible(false);
        controlsPanel.setVisible(true);
    }

    // ---- helpers ----
    private static Slider slider(double value) {
        Slider sl = new Slider(0, 100, value);
        sl.setPrefWidth(380);
        sl.setFocusTraversable(false);
        return sl;
    }

    private static Label valueLabel(Slider sl) {
        Label l = new Label();
        l.textProperty().bind(Bindings.format("%.0f", sl.valueProperty()));
        l.getStyleClass().add("value");
        return l;
    }

    private static Label label(String key) {
        Label l = new Label();
        l.textProperty().bind(Lang.bind(key));
        l.getStyleClass().add("setting-label");
        return l;
    }

    private static Button panelButton(String key) {
        Button b = new Button();
        b.textProperty().bind(Lang.bind(key));
        b.getStyleClass().add("panel-button");
        b.setFocusTraversable(false);
        return b;
    }

    private static ToggleButton langButton(String key, GameSettings.Language lang, ToggleGroup g) {
        ToggleButton t = new ToggleButton();
        t.textProperty().bind(Lang.bind(key));
        t.setUserData(lang);
        t.setToggleGroup(g);
        t.getStyleClass().add("lang-button");
        t.setFocusTraversable(false);
        return t;
    }

    private static void syncLanguage(ToggleGroup g) {
        for (Toggle t : g.getToggles()) {
            if (t.getUserData() == GameSettings.get().getLanguage()) {
                g.selectToggle(t);
            }
        }
    }
}