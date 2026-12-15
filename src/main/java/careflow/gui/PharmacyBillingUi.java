package careflow.gui;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Predicate;

// Small helpers shared by PharmacyScreen and BillingScreen: pop-up messages, table columns and number input.
// Only these two screens use it, and its name can't clash with a teammate's class.
final class PharmacyBillingUi {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private PharmacyBillingUi() {
        // only static methods
    }

    static void showError(String message) {
        show(Alert.AlertType.ERROR, "Not done", message);
    }

    static void showInfo(String message) {
        show(Alert.AlertType.INFORMATION, "Done", message);
    }

    private static void show(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type, message, ButtonType.OK);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.showAndWait();
    }

    // Columns fill the table's width, and a message shows when the table is empty.
    static <S> void setUp(TableView<S> table, String emptyMessage) {
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.setPlaceholder(new Label(emptyMessage));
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