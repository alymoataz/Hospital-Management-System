package careflow.gui;

import careflow.model.Appointment;
import careflow.model.AppointmentStatus;
import careflow.service.AppointmentService;
import careflow.service.PatientService;
import careflow.service.DoctorService;
import java.time.LocalDate;
import careflow.model.Priority;
import careflow.model.QueueEntry;
import careflow.model.QueueStatus;
import careflow.service.QueueService;
import careflow.util.StorageException;
import java.util.function.Consumer;
import careflow.model.Patient;
import careflow.model.Doctor;
import java.util.List;

import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;

public class QueueScreen extends BorderPane {

    private final QueueService service;
    private final AppointmentService appointmentService;
    private final PatientService patientService;
    private final DoctorService doctorService;
    private Consumer<QueueEntry> onConsultationStarted;
    private final TableView<QueueEntry> table = new TableView<>();

    private final Label waitingLabel = new Label("0");
    private final Label calledLabel = new Label("0");
    private final Label inConsultationLabel = new Label("0");

    private final ComboBox<String> doctorBox = new ComboBox<>();
    private final ComboBox<String> patientBox = new ComboBox<>();
    private final ComboBox<String> checkInDoctorBox = new ComboBox<>();
    private final ComboBox<Priority> priorityBox = new ComboBox<>();

    public void setOnConsultationStarted(
            Consumer<QueueEntry> callback) {
        this.onConsultationStarted = callback;
    }

    public QueueScreen(
            QueueService service,
            AppointmentService appointmentService,
            PatientService patientService,
            DoctorService doctorService) {

        this.service = service;
        this.appointmentService = appointmentService;
        this.patientService = patientService;
        this.doctorService = doctorService;

        loadPatientsAndDoctors();

        setPadding(new Insets(16));
        setTop(buildTop());
        setCenter(buildTable());
        setBottom(buildCheckInForm());

        refresh();
    }

    // ---------- layout ----------

    private VBox buildTop() {
        Label title = new Label("Patient Queue");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");

        HBox stats = new HBox(12,
                card("Waiting", waitingLabel),
                card("Called", calledLabel),
                card("In Consultation", inConsultationLabel));


        Button callNext = new Button("Call Next");
        callNext.setOnAction(e -> onCallNext());

        Button start = new Button("Start Consultation");
        start.setOnAction(e -> onStart());

        Button noShow = new Button("No Show");
        noShow.setOnAction(e -> onNoShow());

        Button refresh = new Button("Refresh");
        refresh.setOnAction(e -> refresh());

        HBox actions = new HBox(8, new Label("Doctor:"), doctorBox,
                callNext, start, noShow, refresh);

        VBox top = new VBox(12, title, stats, actions);
        top.setPadding(new Insets(0, 0, 12, 0));
        return top;
    }

    private VBox card(String name, Label value) {
        value.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");
        VBox box = new VBox(4, new Label(name), value);
        box.setPadding(new Insets(10));
        box.setPrefWidth(150);
        box.setStyle("-fx-border-color: #d0d7de; -fx-border-radius: 6; "
                + "-fx-background-radius: 6; -fx-background-color: white;");
        return box;
    }

    private TableView<QueueEntry> buildTable() {
        table.getColumns().add(column("Token", "token"));
        table.getColumns().add(column("Patient", "patientId"));
        table.getColumns().add(column("Doctor", "doctorId"));
        table.getColumns().add(column("Priority", "priority"));
        table.getColumns().add(column("Status", "status"));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(new Label("No patients in the queue."));
        return table;
    }

    private TableColumn<QueueEntry, Object> column(String title, String property) {
        TableColumn<QueueEntry, Object> col = new TableColumn<>(title);
        col.setCellValueFactory(new PropertyValueFactory<>(property));
        return col;
    }

    private HBox buildCheckInForm() {
        patientBox.setPromptText("Select patient");
        checkInDoctorBox.setPromptText("Select doctor");
        priorityBox.setItems(FXCollections.observableArrayList(Priority.values()));
        priorityBox.setValue(Priority.NORMAL);

        Button checkIn = new Button("Check In");
        checkIn.setOnAction(e -> onCheckIn());

        HBox form = new HBox(8, patientBox, checkInDoctorBox, priorityBox, checkIn);
        form.setPadding(new Insets(12, 0, 0, 0));
        return form;
    }

    // ---------- actions ----------

    private void onCheckIn() {

        String patientId = patientBox.getValue();
        String doctorId = checkInDoctorBox.getValue();

        if (patientId == null || doctorId == null) {
            showError("Select a patient and a doctor.");
            return;
        }

        var appointment = appointmentService.findCheckInAppointment(
                patientId, doctorId, LocalDate.now());

        if (appointment.isEmpty()) {
            showError("No booked appointment found for this patient "
                    + "with this doctor today.");
            return;
        }

        if (service.isCheckedIn(patientId)) {
            showError("Patient is already checked in.");
            return;
        }

        try {
            List<String> appointmentErrors =
                    appointmentService.checkIn(appointment.get().getId());

            if (!appointmentErrors.isEmpty()) {
                showError(String.join("\n", appointmentErrors));
                return;
            }

            QueueEntry entry = service.checkIn(
                    patientId,
                    doctorId,
                    priorityBox.getValue()
            );

            patientBox.setValue(null);
            refresh();

            showInfo("Checked in. Token: " + entry.getToken());

        } catch (IllegalArgumentException | StorageException ex) {
            showError(ex.getMessage());
        }
    }

    private void onCallNext() {
        String doctorId = doctorBox.getValue();
        if (doctorId == null) {
            showError("Select a doctor.");
            return;
        }
        try {
            QueueEntry called = service.callNext(doctorId);
            if (called == null) {
                showInfo("No waiting patients for this doctor.");
            } else {
                showInfo("Calling token " + called.getToken());
            }
            refresh();
        } catch (StorageException ex) {
            showError(ex.getMessage());
        }
    }

    private void onStart() {
        QueueEntry selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Select a patient first.");
            return;
        }
        try {
            service.startConsultation(selected.getToken());
            todaysAppointment(selected, AppointmentStatus.CHECKED_IN)
                    .ifPresent(a -> appointmentService.startConsultation(a.getId()));
            refresh();

            if (onConsultationStarted != null) {
                onConsultationStarted.accept(selected);
            }
        } catch (IllegalArgumentException | StorageException ex) {
            showError(ex.getMessage());
        }
    }

    private void onNoShow() {
        QueueEntry selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Select a patient first.");
            return;
        }
        if (!Dialogs.confirm("Mark token " + selected.getToken() + " as no-show?")) {
            return;
        }
        try {
            service.markNoShow(selected.getToken());
            todaysAppointment(selected, AppointmentStatus.CHECKED_IN)
                    .ifPresent(a -> appointmentService.markNoShow(a.getId()));
            refresh();
        } catch (IllegalArgumentException | StorageException ex) {
            showError(ex.getMessage());
        }
    }

    // ---------- helpers ----------

    public void refresh() {
        var entries = service.getQueue();
        table.setItems(FXCollections.observableArrayList(entries));

        waitingLabel.setText(String.valueOf(count(entries, QueueStatus.WAITING)));
        calledLabel.setText(String.valueOf(count(entries, QueueStatus.CALLED)));
        inConsultationLabel.setText(String.valueOf(count(entries, QueueStatus.IN_CONSULTATION)));
    }

    private long count(java.util.List<QueueEntry> list, QueueStatus status) {
        return list.stream().filter(e -> e.getStatus() == status).count();
    }

    private void showError(String message) { Dialogs.showError(message); }
    private void showInfo(String message) { Dialogs.showSuccess(message); }


    private java.util.Optional<Appointment> todaysAppointment(QueueEntry e, AppointmentStatus status) {
        return appointmentService.getByPatient(e.getPatientId()).stream()
                .filter(a -> a.getDoctorId().equals(e.getDoctorId())
                        && a.getDate().equals(LocalDate.now())
                        && a.getStatus() == status)
                .findFirst();
    }

    private void loadPatientsAndDoctors() {

        patientBox.setItems(FXCollections.observableArrayList(
                patientService.getAll().stream()
                        .filter(Patient::isActive)
                        .map(Patient::getId)
                        .toList()
        ));

        checkInDoctorBox.setItems(FXCollections.observableArrayList(
                doctorService.getAll().stream()
                        .filter(Doctor::isActive)
                        .map(Doctor::getId)
                        .toList()
        ));

        doctorBox.setItems(checkInDoctorBox.getItems());
        doctorBox.setPromptText("Select doctor");
    }
}