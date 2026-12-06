package careflow.gui;

import javafx.scene.Node;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;


public class FormDialog extends Dialog<ButtonType> {

    private final GridPane grid = new GridPane();

    public FormDialog(String title, String header) {
        setTitle(title);
        setHeaderText(header);
        grid.setHgap(10);
        grid.setVgap(8);
        getDialogPane().setContent(grid);
        getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
    }

    // Adds one row: a label and its input field.
    public void addRow(String label, Node field) {
        grid.addRow(grid.getRowCount(), new Label(label), field);
    }

    // Shows the dialog and waits. Returns true only if the user pressed OK.
    public boolean showAndConfirm() {
        return showAndWait().filter(button -> button == ButtonType.OK).isPresent();
    }
}
