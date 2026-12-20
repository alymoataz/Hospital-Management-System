package careflow.gui;

import javafx.scene.control.Label;

import java.util.List;

final class ScreenHelper {
    private ScreenHelper() {
    }

    // services return a list of messages; Dialogs shows one string
    static void showErrors(List<String> errors) {
        Dialogs.showError(String.join("\n", errors));
    }

    static Label fieldLabel(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("field-label");
        return label;
    }
}
