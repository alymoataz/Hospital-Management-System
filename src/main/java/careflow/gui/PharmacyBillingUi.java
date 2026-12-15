package careflow.gui;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.VBox;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Predicate;

// Small helpers shared by PharmacyScreen and BillingScreen. They use the style classes
// from the team's theme.css (card, card-title, btn-..., error-label), so both screens match the app.
final class PharmacyBillingUi {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private PharmacyBillingUi() {
        // only static methods
    }

    // A white panel from theme.css holding the given nodes.
    static VBox card(Node... nodes) {
        VBox card = new VBox(8, nodes);
        card.getStyleClass().add("card");
        return card;
    }

    static Label title(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("card-title");
        return label;
    }

    // styleClass is one of theme.css's buttons: btn-primary, btn-secondary, btn-success or btn-danger.
    static Button button(String text, String styleClass, Runnable action) {
        Button button = new Button(text);
        button.getStyleClass().add(styleClass);
        button.setOnAction(e -> action.run());
        return button;
    }

    // Shows problems in a red label, or hides the label when there are none.
    static void showProblems(Label label, List<String> problems) {
        boolean any = problems != null && !problems.isEmpty();
        label.setText(any ? String.join("\n", problems) : "");
        label.setVisible(any);
        label.setManaged(any);
    }

    // Columns fill the table's width, and a message shows when the table is empty.
    static <S> void setUp(TableView<S> table, String emptyMessage) {
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        Label placeholder = new Label(emptyMessage);
        placeholder.getStyleClass().add("empty-state");
        table.setPlaceholder(placeholder);
    }

    // Adds a column that shows, as text, whatever the getter returns for each row.
    static <S> TableColumn<S, String> addColumn(TableView<S> table, String title, Function<S, Object> getter) {
        TableColumn<S, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(Objects.toString(getter.apply(cell.getValue()), "")));
        column.setSortable(false);
        table.getColumns().add(column);
        return column;
    }

    // Selects the first row that passes the test (used to keep the selection after a refresh).
    static <S> void selectWhere(TableView<S> table, Predicate<S> test) {
        for (S row : table.getItems()) {
            if (test.test(row)) {
                table.getSelectionModel().select(row);
                return;
            }
        }
    }

    static String dateTime(LocalDateTime value) {
        return value == null ? "" : DATE_TIME.format(value);
    }

    // Reads a whole number typed by the user, for example a quantity.
    static int parseWholeNumber(String fieldName, String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Enter the " + fieldName + ".");
        }
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("The " + fieldName + " must be a whole number, like 10.");
        }
    }
}