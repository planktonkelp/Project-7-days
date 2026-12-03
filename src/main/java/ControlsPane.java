import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/** Shows which keys do what. Edit CONTROLS below to match your game. */
public class ControlsPane extends VBox {

    /** { text key (see Lang.java), keys to show } */
    private static final String[][] CONTROLS = {
            {"ctl_move",   "W A S D  /  Arrow keys"},
            {"ctl_act",    "E  /  Click"},
            {"ctl_select", "Click the task list  /  1 - 9"},
            {"ctl_task",   "F  /  Fist button"},
            {"ctl_scroll", "Mouse wheel"},
            {"ctl_settings", "Esc  /  Menu > Settings"},
    };

    public ControlsPane(Runnable onBack) {
        super(30);
        Label title = new Label();
        title.textProperty().bind(Lang.bind("controls"));
        title.getStyleClass().add("panel-title");

        GridPane grid = new GridPane();
        grid.setHgap(40);
        grid.setVgap(18);
        for (int i = 0; i < CONTROLS.length; i++) {
            Label action = new Label();
            action.textProperty().bind(Lang.bind(CONTROLS[i][0]));
            action.getStyleClass().add("setting-label");
            action.setPrefWidth(360);

            Label key = new Label(CONTROLS[i][1]);
            key.getStyleClass().add("key-cap");

            grid.addRow(i, action, key);
        }

        Button back = new Button();
        back.textProperty().bind(Lang.bind("back"));
        back.getStyleClass().addAll("panel-button", "primary");
        back.setFocusTraversable(false);
        back.setOnAction(e -> onBack.run());
        HBox buttons = new HBox(back);
        buttons.setAlignment(Pos.CENTER);

        getChildren().addAll(title, grid, buttons);
        setAlignment(Pos.TOP_CENTER);
        getStyleClass().add("panel");
        setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);
    }
}