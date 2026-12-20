package careflow.gui;

import careflow.model.Department;
import careflow.service.DepartmentService;
import careflow.service.DoctorService;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.TableView;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;

import static careflow.gui.PharmacyBillingUi.addColumn;
import static careflow.gui.PharmacyBillingUi.button;
import static careflow.gui.PharmacyBillingUi.card;
import static careflow.gui.PharmacyBillingUi.setUp;
import static careflow.gui.PharmacyBillingUi.title;

// Departments tab (Module 2): add, rename, deactivate/reactivate.
public class DepartmentPane extends BorderPane {

    private final DepartmentService service;
    private final DoctorService doctors;
    private final TableView<Department> table = new TableView<>();
    private final Button renameButton = button("Rename", "btn-secondary", this::rename);
    private final Button toggleButton = button("Deactivate", "btn-secondary", this::toggleActive);

    public DepartmentPane(DepartmentService service, DoctorService doctors) {
        this.service = service;
        this.doctors = doctors;

        setUp(table, "No departments yet. Click \"+ Add Department\".");
        addColumn(table, "ID", Department::getId);
        addColumn(table, "Department", Department::getName);
        addColumn(table, "Status", d -> d.isActive() ? "Active" : "Inactive");
        table.getSelectionModel().selectedItemProperty()
                .addListener((obs, old, selected) -> updateButtons());

        HBox header = new HBox(12, title("Departments"));
        header.setAlignment(Pos.CENTER_LEFT);
        HBox actions = new HBox(8, button("+ Add Department", "btn-primary", this::add),
                renameButton, toggleButton);

        VBox panel = card(header, table, actions);
        VBox.setVgrow(table, Priority.ALWAYS);
        setCenter(panel);
        refresh();
    }

    public void refresh() {
        table.getItems().setAll(service.getAll());
        updateButtons();
    }

    private void updateButtons() {
        Department selected = table.getSelectionModel().getSelectedItem();
        renameButton.setDisable(selected == null);
        toggleButton.setDisable(selected == null);
        if (selected != null) {
            toggleButton.setText(selected.isActive() ? "Deactivate" : "Reactivate");
        }
    }

    private void add() {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Add Department");
        dialog.setHeaderText(null);
        dialog.setContentText("Name:");
        dialog.showAndWait().ifPresent(name -> finish(service.add(name), "Department added."));
    }

    private void rename() {
        Department department = table.getSelectionModel().getSelectedItem();
        if (department == null) {
            return;
        }
        TextInputDialog dialog = new TextInputDialog(department.getName());
        dialog.setTitle("Rename Department");
        dialog.setHeaderText(null);
        dialog.setContentText("New name:");
        dialog.showAndWait().ifPresent(
                name -> finish(service.rename(department.getId(), name), "Department renamed."));
    }

    private void toggleActive() {
        Department department = table.getSelectionModel().getSelectedItem();
        if (department == null) {
            return;
        }
        if (department.isActive()) {
            if (Dialogs.confirm("Deactivate " + department.getName() + "?")) {
                finish(service.deactivate(department.getId(), doctors), "Department deactivated.");
            }
        } else {
            finish(service.reactivate(department.getId()), "Department reactivated.");
        }
    }

    // Empty error list = success
    private void finish(List<String> errors, String successMessage) {
        if (!errors.isEmpty()) {
            ScreenHelper.showErrors(errors);
            return;
        }
        Dialogs.showSuccess(successMessage);
        refresh();
    }
}
