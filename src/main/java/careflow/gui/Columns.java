package careflow.gui;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.util.function.Function;

// Builds read-only table columns in one line and sizes them. Used by the pharmacy and billing screens.
public final class Columns {

    private Columns() {
        // Only static helpers, no objects.
    }

    // A text column, e.g. Columns.text("Patient", Invoice::getPatientName).
    public static <S> TableColumn<S, String> text(String title, Function<S, String> value) {
        return column(title, value, Function.identity());
    }

    // A column that sorts by the real value (number, amount, date) but shows it as formatted text.
    // Sorting the text "1,250.00" before "300.00" would be wrong, so the value itself is kept.
    public static <S, V> TableColumn<S, V> column(String title, Function<S, V> value, Function<V, String> format) {
        TableColumn<S, V> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(value.apply(cell.getValue())));
        column.setCellFactory(table -> new TableCell<>() {
            @Override
            protected void updateItem(V item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : format.apply(item));
            }
        });
        return column;
    }

    // Makes the columns share the whole table width (no empty space, no sideways scrolling).
    @SuppressWarnings("deprecation")
    public static void fillWidth(TableView<?> table) {
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
    }
}
