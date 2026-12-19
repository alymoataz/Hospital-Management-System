package careflow.gui;

import careflow.model.Patient;
import careflow.service.PatientService;

import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.Period;
import java.util.List;

import static careflow.gui.PharmacyBillingUi.addColumn;
import static careflow.gui.PharmacyBillingUi.button;
import static careflow.gui.PharmacyBillingUi.card;
import static careflow.gui.PharmacyBillingUi.setUp;
import static careflow.gui.PharmacyBillingUi.title;
import static careflow.gui.ScreenHelper.fieldLabel;

// Patient Directory (Module 1): search, add, edit, deactivate/reactivate.
public class PatientScreen extends BorderPane {

    private final PatientService service;
    private final TableView<Patient> table = new TableView<>();
    private final TextField searchField = new TextField();
    private final Button editButton = button("Edit", "btn-secondary", this::editSelected);
    private final Button toggleButton = button("Deactivate", "btn-secondary", this::toggleActive);

    public PatientScreen(PatientService service) {
        this.service = service;

        addColumn(table, "Patient ID", Patient::getId);
        addColumn(table, "Name", Patient::getName);
        addColumn(table, "Phone", Patient::getPhoneNumber);
        addColumn(table, "Age", p -> Period.between(p.getDateOfBirth(), LocalDate.now()).getYears());
        addColumn(table, "Status", p -> p.isActive() ? "Active" : "Inactive");
        table.getSelectionModel().selectedItemProperty()
                .addListener((obs, old, selected) -> updateButtons());

        searchField.setPromptText("Search by name, ID, or phone...");
        searchField.setPrefColumnCount(22);
        searchField.setAccessibleText("Search patients");
        searchField.textProperty().addListener((obs, old, text) -> refresh());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(12, title("Patient Directory"), spacer, searchField,
                button("+ Add Patient", "btn-primary", () -> openForm(null)));
        header.setAlignment(Pos.CENTER_LEFT);

        VBox panel = card(header, table, new HBox(8, editButton, toggleButton));
        VBox.setVgrow(table, Priority.ALWAYS);
        setCenter(panel);
        refresh();
    }

    public void refresh() {
        String query = searchField.getText() == null ? "" : searchField.getText();
        setUp(table, query.isBlank()
                ? "No patients yet. Click \"+ Add Patient\" to register one."
                : "No patients match your search.");
        table.getItems().setAll(service.search(query));
        updateButtons();
    }

    private void updateButtons() {
        Patient selected = table.getSelectionModel().getSelectedItem();
        editButton.setDisable(selected == null);
        toggleButton.setDisable(selected == null);
        if (selected != null) {
            toggleButton.setText(selected.isActive() ? "Deactivate" : "Reactivate");
        }
    }

    private void editSelected() {
        Patient selected = table.getSelectionModel().getSelectedItem();
        if (selected != null) {
            openForm(selected);
        }
    }

    private void toggleActive() {
        Patient patient = table.getSelectionModel().getSelectedItem();
        if (patient == null) {
            return;
        }
        boolean deactivating = patient.isActive();
        if (deactivating && !Dialogs.confirm("Deactivate " + patient.getName() + "?")) {
            return;
        }
        List<String> errors = deactivating
                ? service.deactivate(patient.getId())
                : service.reactivate(patient.getId());
        if (!errors.isEmpty()) {
            ScreenHelper.showErrors(errors);
            return;
        }
        Dialogs.showSuccess(deactivating ? "Patient deactivated." : "Patient reactivated.");
        refresh();
    }

    // existing == null means "add a new patient"; otherwise edit that patient
    private void openForm(Patient existing) {
        boolean isNew = (existing == null);

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(isNew ? "Add Patient" : "Edit Patient");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField name = new TextField(isNew ? "" : existing.getName());
        TextField phone = new TextField(isNew ? "" : existing.getPhoneNumber());
        DatePicker dob = new DatePicker(isNew ? null : existing.getDateOfBirth());
        TextField address = new TextField(isNew || existing.getAddress() == null ? "" : existing.getAddress());
        TextField emergency = new TextField(
                isNew || existing.getEmergencyContact() == null ? "" : existing.getEmergencyContact());
        name.setAccessibleText("Patient name");
        phone.setAccessibleText("Phone number");
        dob.setAccessibleText("Date of birth");
        address.setAccessibleText("Address (optional)");
        emergency.setAccessibleText("Emergency contact (optional)");
        phone.setPromptText("11 digits, e.g. 01012345678");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));
        grid.addRow(0, fieldLabel("Name *"), name);
        grid.addRow(1, fieldLabel("Phone *"), phone);
        grid.addRow(2, fieldLabel("Date of birth *"), dob);
        grid.addRow(3, fieldLabel("Address"), address);
        grid.addRow(4, fieldLabel("Emergency contact"), emergency);
        dialog.getDialogPane().setContent(grid);

        // On OK: run the service. If it returns errors, show them and keep the form open.
        Button ok = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        ok.addEventFilter(ActionEvent.ACTION, event -> {
            List<String> errors = isNew
                    ? service.register(name.getText(), phone.getText(), dob.getValue(),
                            address.getText(), emergency.getText())
                    : service.edit(existing.getId(), name.getText(), phone.getText(), dob.getValue(),
                            address.getText(), emergency.getText());
            if (!errors.isEmpty()) {
                ScreenHelper.showErrors(errors);
                event.consume();
            }
        });

        if (dialog.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            Dialogs.showSuccess(isNew ? "Patient registered." : "Patient updated.");
            refresh();
        }
    }
}
