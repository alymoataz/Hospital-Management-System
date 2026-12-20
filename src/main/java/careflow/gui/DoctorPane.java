package careflow.gui;

import careflow.model.Department;
import careflow.model.Doctor;
import careflow.model.WorkingSchedule;
import careflow.service.DepartmentService;
import careflow.service.DoctorService;

import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import static careflow.gui.PharmacyBillingUi.addColumn;
import static careflow.gui.PharmacyBillingUi.button;
import static careflow.gui.PharmacyBillingUi.card;
import static careflow.gui.PharmacyBillingUi.setUp;
import static careflow.gui.PharmacyBillingUi.title;
import static careflow.gui.ScreenHelper.fieldLabel;

// Doctors tab (Module 2): add, edit, deactivate/reactivate.
public class DoctorPane extends BorderPane {

    private final DoctorService service;
    private final DepartmentService departments;
    private final TableView<Doctor> table = new TableView<>();
    private final Button editButton = button("Edit", "btn-secondary", this::editSelected);
    private final Button toggleButton = button("Deactivate", "btn-secondary", this::toggleActive);

    public DoctorPane(DoctorService service, DepartmentService departments) {
        this.service = service;
        this.departments = departments;

        setUp(table, "No doctors yet. Click \"+ Add Doctor\".");
        addColumn(table, "ID", Doctor::getId);
        addColumn(table, "Name", Doctor::getName);
        addColumn(table, "Specialty", Doctor::getSpecialty);
        addColumn(table, "Department",
                d -> departments.findById(d.getDepartmentId()).map(Department::getName).orElse("?"));
        addColumn(table, "Schedule", DoctorPane::scheduleText).setPrefWidth(260);
        addColumn(table, "Fee", d -> String.format("%.2f EGP", d.getConsultationFee()));
        addColumn(table, "Status", d -> d.isActive() ? "Active" : "Inactive");
        table.getSelectionModel().selectedItemProperty()
                .addListener((obs, old, selected) -> updateButtons());

        HBox header = new HBox(12, title("Doctors"));
        header.setAlignment(Pos.CENTER_LEFT);
        HBox actions = new HBox(8, button("+ Add Doctor", "btn-primary", () -> openForm(null)),
                editButton, toggleButton);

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
        Doctor selected = table.getSelectionModel().getSelectedItem();
        editButton.setDisable(selected == null);
        toggleButton.setDisable(selected == null);
        if (selected != null) {
            toggleButton.setText(selected.isActive() ? "Deactivate" : "Reactivate");
        }
    }

    private void editSelected() {
        Doctor selected = table.getSelectionModel().getSelectedItem();
        if (selected != null) {
            openForm(selected);
        }
    }

    private void toggleActive() {
        Doctor doctor = table.getSelectionModel().getSelectedItem();
        if (doctor == null) {
            return;
        }
        boolean deactivating = doctor.isActive();
        if (deactivating && !Dialogs.confirm("Deactivate " + doctor.getName() + "?")) {
            return;
        }
        List<String> errors = deactivating
                ? service.deactivate(doctor.getId())
                : service.reactivate(doctor.getId());
        if (!errors.isEmpty()) {
            ScreenHelper.showErrors(errors);
            return;
        }
        Dialogs.showSuccess(deactivating ? "Doctor deactivated." : "Doctor reactivated.");
        refresh();
    }

    // existing == null means "add a new doctor"; otherwise edit that doctor
    private void openForm(Doctor existing) {
        boolean isNew = (existing == null);

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(isNew ? "Add Doctor" : "Edit Doctor");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField name = new TextField(isNew ? "" : existing.getName());
        TextField specialty = new TextField(isNew ? "" : existing.getSpecialty());
        TextField fee = new TextField(isNew ? "" : String.valueOf(existing.getConsultationFee()));
        name.setAccessibleText("Doctor name");
        specialty.setAccessibleText("Specialty");
        fee.setAccessibleText("Consultation fee in EGP");

        // only active departments can be chosen
        ComboBox<Department> deptBox = new ComboBox<>(
                FXCollections.observableArrayList(departments.getActive()));
        deptBox.setConverter(new StringConverter<Department>() {
            @Override
            public String toString(Department d) {
                return d == null ? "" : d.getName();
            }

            @Override
            public Department fromString(String s) {
                return null;
            }
        });
        deptBox.setAccessibleText("Department");
        if (!isNew) {
            departments.findById(existing.getDepartmentId()).ifPresent(deptBox::setValue);
        }

        // working days
        DayOfWeek[] days = DayOfWeek.values();
        CheckBox[] dayBoxes = new CheckBox[days.length];
        HBox dayRow = new HBox(8);
        for (int i = 0; i < days.length; i++) {
            dayBoxes[i] = new CheckBox(days[i].getDisplayName(TextStyle.SHORT, Locale.ENGLISH));
            if (!isNew && existing.getWorkingSchedule().getWorkingDays().contains(days[i])) {
                dayBoxes[i].setSelected(true);
            }
            dayRow.getChildren().add(dayBoxes[i]);
        }

        // hours and slot length as dropdowns, so no text parsing is needed
        ComboBox<LocalTime> startBox = new ComboBox<>(FXCollections.observableArrayList(timeOptions()));
        ComboBox<LocalTime> endBox = new ComboBox<>(FXCollections.observableArrayList(timeOptions()));
        ComboBox<Integer> slotBox = new ComboBox<>(FXCollections.observableArrayList(10, 15, 20, 30, 45, 60));
        startBox.setAccessibleText("Start time");
        endBox.setAccessibleText("End time");
        slotBox.setAccessibleText("Appointment duration in minutes");
        if (isNew) {
            slotBox.setValue(30);
        } else {
            startBox.setValue(existing.getWorkingSchedule().getStartTime());
            endBox.setValue(existing.getWorkingSchedule().getEndTime());
            slotBox.setValue(existing.getWorkingSchedule().getSlotMinutes());
        }

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));
        grid.addRow(0, fieldLabel("Name *"), name);
        grid.addRow(1, fieldLabel("Specialty *"), specialty);
        grid.addRow(2, fieldLabel("Department *"), deptBox);
        grid.addRow(3, fieldLabel("Working days *"), dayRow);
        grid.addRow(4, fieldLabel("Start time *"), startBox);
        grid.addRow(5, fieldLabel("End time *"), endBox);
        grid.addRow(6, fieldLabel("Appointment (min) *"), slotBox);
        grid.addRow(7, fieldLabel("Fee (EGP) *"), fee);
        dialog.getDialogPane().setContent(grid);

        Button ok = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        ok.addEventFilter(ActionEvent.ACTION, event -> {
            Set<DayOfWeek> selectedDays = EnumSet.noneOf(DayOfWeek.class);
            for (int i = 0; i < days.length; i++) {
                if (dayBoxes[i].isSelected()) {
                    selectedDays.add(days[i]);
                }
            }
            String deptId = (deptBox.getValue() == null) ? null : deptBox.getValue().getId();
            int slot = (slotBox.getValue() == null) ? 0 : slotBox.getValue();
            double feeValue = parseFee(fee.getText());

            List<String> errors = isNew
                    ? service.add(name.getText(), specialty.getText(), deptId, selectedDays,
                            startBox.getValue(), endBox.getValue(), slot, feeValue)
                    : service.edit(existing.getId(), name.getText(), specialty.getText(), deptId,
                            selectedDays, startBox.getValue(), endBox.getValue(), slot, feeValue);
            if (!errors.isEmpty()) {
                ScreenHelper.showErrors(errors);
                event.consume();
            }
        });

        if (dialog.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            Dialogs.showSuccess(isNew ? "Doctor added." : "Doctor updated.");
            refresh();
        }
    }

    // ---------- helpers ----------
    // Not a number -> NaN, which the service reports as an invalid fee
    private static double parseFee(String text) {
        String t = text == null ? "" : text.trim();
        if (!t.matches("\\d+(\\.\\d{1,2})?")) {
            return Double.NaN;
        }
        return Double.parseDouble(t);
    }

    // 06:00, 06:30, ... 23:30
    private static List<LocalTime> timeOptions() {
        List<LocalTime> times = new ArrayList<>();
        for (int minutes = 6 * 60; minutes <= 23 * 60 + 30; minutes += 30) {
            times.add(LocalTime.of(minutes / 60, minutes % 60));
        }
        return times;
    }

    // e.g. "Mon, Tue, Wed 09:00-12:00 (30 min)"
    private static String scheduleText(Doctor doctor) {
        WorkingSchedule s = doctor.getWorkingSchedule();
        String dayList = s.getWorkingDays().stream()
                .map(d -> d.getDisplayName(TextStyle.SHORT, Locale.ENGLISH))
                .collect(Collectors.joining(", "));
        return dayList + " " + s.getStartTime() + "-" + s.getEndTime()
                + " (" + s.getSlotMinutes() + " min)";
    }
}
