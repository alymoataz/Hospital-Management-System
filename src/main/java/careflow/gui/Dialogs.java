package careflow.gui;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;


public final class Dialogs {

    private Dialogs() {
        // Only static helpers, no objects.
    }

    public static void info(String message) {
        show(Alert.AlertType.INFORMATION, message);
    }

    public static void error(String message) {
        show(Alert.AlertType.ERROR, message);
    }

    // Asks before an action that cannot be undone. Returns true only if the user clicked Yes.
    public static boolean confirm(String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.YES, ButtonType.NO);
        alert.setHeaderText(null);
        return alert.showAndWait().filter(button -> button == ButtonType.YES).isPresent();
    }

    private static void show(Alert.AlertType type, String message) {
        Alert alert = new Alert(type, message, ButtonType.OK);
        alert.setHeaderText(null);
        alert.showAndWait();
    }
}
