package careflow.gui;

import careflow.model.Appointment;
import careflow.model.Doctor;
import careflow.model.Patient;
import careflow.service.AppointmentService;
import careflow.service.DoctorService;
import careflow.service.PatientService;

import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.TableView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.function.Function;

import static careflow.gui.PharmacyBillingUi.addColumn;
import static careflow.gui.PharmacyBillingUi.button;
import static careflow.gui.PharmacyBillingUi.card;
import static careflow.gui.PharmacyBillingUi.setUp;
import static careflow.gui.PharmacyBillingUi.title;
import static careflow.gui.ScreenHelper.fieldLabel;

// Appointments (Module 3): a doctor's day as a list of slots.
public class AppointmentScreen extends BorderPane {

    // one table row = one slot; appointment is null when the slot is free
    private record Row(LocalTime time, Appointment appointment) {
    }

    private final AppointmentService service;
    private final PatientService patients;
    private final DoctorService doctors;

    private final ComboBox<Doctor> doctorBox = new ComboBox<>();
    private final DatePicker datePicker = new DatePicker(LocalDate.now());
    private final TableView<Row> table = new TableView<>();
    private final Button bookButton = button("Book", "btn-primary", this::book);
    private final Button rescheduleButton = button("Reschedule", "btn-secondary", this::reschedule);
    private final Button cancelButton = button("Cancel appointment", "btn-danger", this::cancel);
    private final Button noShowButton = button("Mark no-show", "btn-secondary", this::markNoShow);

    public AppointmentScreen(AppointmentService service, PatientService patients, DoctorService doctors) {
        this.service = service;
        this.patients = patients;
        this.doctors = doctors;

        doctorBox.setConverter(converter(d -> d.getName() + " (" + d.getSpecialty() + ")"));
        doctorBox.setPromptText("Choose a doctor");
        doctorBox.setAccessibleText("Doctor");
        datePicker.setAccessibleText("Date");
        doctorBox.setOnAction(e -> refreshTable());
        datePicker.setOnAction(e -> refreshTable());

        addColumn(table, "Time", Row::time);
        addColumn(table, "Patient", r -> r.appointment() == null ? "" : patientLabel(r.appointment()));
        addColumn(table, "Status", r -> r.appointment() == null ? "Free" : r.appointment().getStatus());
        table.getSelectionModel().selectedItemProperty()
                .addListener((obs, old, selected) -> updateButtons());

        HBox filters = new HBox(12, title("Appointments"), doctorBox, datePicker);
        filters.setAlignment(Pos.CENTER_LEFT);
        HBox actions = new HBox(8, bookButton, rescheduleButton, cancelButton, noShowButton);

        VBox panel = card(filters, table, actions);
        VBox.setVgrow(table, Priority.ALWAYS);
        setCenter(panel);
        refresh();
    }

    // reloads the doctor list (keeping the choice) and the table
    public void refresh() {
        Doctor chosen = doctorBox.getValue();
        List<Doctor> active = doctors.getAll().stream().filter(Doctor::isActive).toList();
        doctorBox.setItems(FXCollections.observableArrayList(active));
        if (chosen != null) {
            for (Doctor d : active) {
                if (d.getId().equals(chosen.getId())) {
                    doctorBox.setValue(d);
                }
            }
        }
        refreshTable();
    }

    private void refreshTable() {
        Doctor doctor = doctorBox.getValue();
        LocalDate date = datePicker.getValue();
        table.getItems().clear();
        if (doctor == null || date == null) {
            setUp(table, "Choose a doctor and a date to see their slots.");
            updateButtons();
            return;
        }
        List<LocalTime> slots = doctor.getWorkingSchedule().generateSlots(date);
        setUp(table, "This doctor does not work on this day.");
        List<Appointment> day = service.getByDoctorAndDate(doctor.getId(), date);
        for (LocalTime slot : slots) {
            Appointment taken = null;
            for (Appointment a : day) {
                if (a.holdsSlot() && a.getTime().equals(slot)) {
                    taken = a;
                }
            }
            table.getItems().add(new Row(slot, taken));
        }
        updateButtons();
    }

    private void updateButtons() {
        Row row = table.getSelectionModel().getSelectedItem();
        boolean free = row != null && row.appointment() == null;
        boolean booked = row != null && row.appointment() != null;
        bookButton.setDisable(!free);
        rescheduleButton.setDisable(!booked);
        cancelButton.setDisable(!booked);
        noShowButton.setDisable(!booked);
    }

    private String patientLabel(Appointment a) {
        return patients.findById(a.getPatientId())
                .map(p -> p.getId() + " - " + p.getName())
                .orElse(a.getPatientId());
    }

    // ---------- actions ----------
    private void book() {
        Row row = table.getSelectionModel().getSelectedItem();
        Doctor doctor = doctorBox.getValue();
        if (row == null || doctor == null) {
            return;
        }
        List<Patient> active = patients.getAll().stream().filter(Patient::isActive).toList();
        ComboBox<Patient> patientBox = new ComboBox<>(FXCollections.observableArrayList(active));
        patientBox.setConverter(converter(p -> p.getId() + " - " + p.getName()));
        patientBox.setPromptText("Choose a patient");
        patientBox.setAccessibleText("Patient");

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Book appointment");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));
        grid.addRow(0, fieldLabel("Doctor"), new javafx.scene.control.Label(doctor.getName()));
        grid.addRow(1, fieldLabel("Date"), new javafx.scene.control.Label(String.valueOf(datePicker.getValue())));
        grid.addRow(2, fieldLabel("Time"), new javafx.scene.control.Label(String.valueOf(row.time())));
        grid.addRow(3, fieldLabel("Patient *"), patientBox);
        dialog.getDialogPane().setContent(grid);

        Button ok = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        ok.addEventFilter(ActionEvent.ACTION, event -> {
            if (patientBox.getValue() == null) {
                ScreenHelper.showErrors(List.of("Choose a patient."));
                event.consume();
                return;
            }
            List<String> errors = service.book(patientBox.getValue().getId(), doctor.getId(),
                    datePicker.getValue(), row.time());
            if (!errors.isEmpty()) {
                ScreenHelper.showErrors(errors);
                event.consume();
            }
        });
        if (dialog.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            Dialogs.showSuccess("Appointment booked.");
            refreshTable();
        }
    }

    private void reschedule() {
        Row row = table.getSelectionModel().getSelectedItem();
        Doctor doctor = doctorBox.getValue();
        if (row == null || row.appointment() == null || doctor == null) {
            return;
        }
        Appointment appointment = row.appointment();

        DatePicker newDate = new DatePicker(appointment.getDate());
        ComboBox<LocalTime> newTime = new ComboBox<>();
        newDate.setAccessibleText("New date");
        newTime.setAccessibleText("New time");
        Runnable loadSlots = () -> newTime.setItems(FXCollections.observableArrayList(
                service.getFreeSlots(doctor.getId(), newDate.getValue())));
        loadSlots.run();
        newDate.setOnAction(e -> loadSlots.run());

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Reschedule appointment");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));
        grid.addRow(0, fieldLabel("New date *"), newDate);
        grid.addRow(1, fieldLabel("New time *"), newTime);
        dialog.getDialogPane().setContent(grid);

        Button ok = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        ok.addEventFilter(ActionEvent.ACTION, event -> {
            List<String> errors = service.reschedule(appointment.getId(),
                    newDate.getValue(), newTime.getValue());
            if (!errors.isEmpty()) {
                ScreenHelper.showErrors(errors);
                event.consume();
            }
        });
        if (dialog.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            Dialogs.showSuccess("Appointment rescheduled.");
            refreshTable();
        }
    }

    private void cancel() {
        Row row = table.getSelectionModel().getSelectedItem();
        if (row == null || row.appointment() == null) {
            return;
        }
        if (!Dialogs.confirm("Cancel the appointment at " + row.time() + "?")) {
            return;
        }
        finish(service.cancel(row.appointment().getId()), "Appointment cancelled.");
    }

    private void markNoShow() {
        Row row = table.getSelectionModel().getSelectedItem();
        if (row == null || row.appointment() == null) {
            return;
        }
        if (!Dialogs.confirm("Mark this patient as a no-show? This cannot be undone.")) {
            return;
        }
        finish(service.markNoShow(row.appointment().getId()), "Marked as no-show.");
    }

    // Empty error list = success
    private void finish(List<String> errors, String successMessage) {
        if (!errors.isEmpty()) {
            ScreenHelper.showErrors(errors);
        } else {
            Dialogs.showSuccess(successMessage);
        }
        refreshTable();
    }

    private static <T> StringConverter<T> converter(Function<T, String> text) {
        return new StringConverter<T>() {
            @Override
            public String toString(T item) {
                return item == null ? "" : text.apply(item);
            }

            @Override
            public T fromString(String s) {
                return null;
            }
        };
    }
}
