package careflow.gui;

import careflow.model.Prescription;
import careflow.model.PrescriptionItem;
import careflow.model.VitalSigns;
import careflow.service.ConsultationService;
import careflow.util.StorageException;

import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;

public class ConsultationScreen extends BorderPane {

    private final ConsultationService service;
    private String consultationId;

    private final Label headerLabel = new Label("No consultation open.");
    private final Button completeButton = new Button("Complete Visit");
    private final TabPane tabs = new TabPane();

    private final TextArea symptomsArea = new TextArea();

    private final TextField tempField = new TextField();
    private final TextField heartField = new TextField();
    private final TextField bpField = new TextField();
    private final TextField weightField = new TextField();

    private final TextArea diagnosisArea = new TextArea();
    private final TextArea notesArea = new TextArea();

    private final TableView<PrescriptionItem> itemsTable = new TableView<>();
    private final TextField medField = new TextField();
    private final TextField dosageField = new TextField();
    private final TextField freqField = new TextField();
    private final TextField durationField = new TextField();
    private final TextField instrField = new TextField();
    private final TextField qtyField = new TextField();

    public ConsultationScreen(ConsultationService service) {
        this.service = service;

        setPadding(new Insets(16));
        setTop(buildHeader());
        setCenter(buildTabs());

        tabs.setDisable(true);
        completeButton.setDisable(true);
    }

    // ---------- open a consultation ----------

    // Called by the Queue screen (or a test) when a patient is IN_CONSULTATION
    public void open(String patientId, String doctorId) {
        try {
            consultationId = service.startConsultation(patientId, doctorId).getId();
            headerLabel.setText("Patient: " + patientId + "   |   Doctor: " + doctorId
                    + "   |   Consultation: " + consultationId);
            clearFields();
            refreshItems();
            tabs.setDisable(false);
            completeButton.setDisable(false);
        } catch (IllegalArgumentException | StorageException ex) {
            showError(ex.getMessage());
        }
    }

    // ---------- layout ----------

    private HBox buildHeader() {
        headerLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        completeButton.setOnAction(e -> onComplete());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(12, headerLabel, spacer, completeButton);
        header.setPadding(new Insets(0, 0, 12, 0));
        return header;
    }

    private TabPane buildTabs() {
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getTabs().addAll(
                new Tab("Symptoms", buildSymptomsTab()),
                new Tab("Vitals", buildVitalsTab()),
                new Tab("Diagnosis", buildDiagnosisTab()),
                new Tab("Notes", buildNotesTab()),
                new Tab("Prescription", buildPrescriptionTab()));
        return tabs;
    }

    private VBox buildSymptomsTab() {
        symptomsArea.setPromptText("Describe the patient's symptoms...");
        Button save = new Button("Save Symptoms");
        save.setOnAction(e -> onSaveSymptoms());
        return tabBox(symptomsArea, save);
    }

    private VBox buildVitalsTab() {
        tempField.setPromptText("Temperature (C)");
        heartField.setPromptText("Heart rate (bpm)");
        bpField.setPromptText("Blood pressure");
        weightField.setPromptText("Weight (kg)");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.addRow(0, new Label("Temperature (C)"), tempField);
        grid.addRow(1, new Label("Heart rate (bpm)"), heartField);
        grid.addRow(2, new Label("Blood pressure"), bpField);
        grid.addRow(3, new Label("Weight (kg)"), weightField);

        Button save = new Button("Save Vitals");
        save.setOnAction(e -> onSaveVitals());
        return tabBox(grid, save);
    }

    private VBox buildDiagnosisTab() {
        diagnosisArea.setPromptText("Enter diagnosis...");
        Button save = new Button("Save Diagnosis");
        save.setOnAction(e -> onSaveDiagnosis());
        return tabBox(diagnosisArea, save);
    }

    private VBox buildNotesTab() {
        notesArea.setPromptText("Clinical notes...");
        Button save = new Button("Save Notes");
        save.setOnAction(e -> onSaveNotes());
        return tabBox(notesArea, save);
    }

    private VBox buildPrescriptionTab() {
        itemsTable.getColumns().add(column("Medication", "medicationId"));
        itemsTable.getColumns().add(column("Dosage", "dosage"));
        itemsTable.getColumns().add(column("Frequency", "frequency"));
        itemsTable.getColumns().add(column("Duration", "duration"));
        itemsTable.getColumns().add(column("Instructions", "instructions"));
        itemsTable.getColumns().add(column("Qty", "quantity"));
        itemsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        itemsTable.setPlaceholder(new Label("No medication added yet."));

        medField.setPromptText("Medication");
        dosageField.setPromptText("Dosage");
        freqField.setPromptText("Frequency");
        durationField.setPromptText("Duration");
        instrField.setPromptText("Instructions");
        qtyField.setPromptText("Qty");
        qtyField.setPrefWidth(60);

        Button add = new Button("Add Medication");
        add.setOnAction(e -> onAddItem());

        HBox form = new HBox(8, medField, dosageField, freqField,
                durationField, instrField, qtyField, add);

        return tabBox(itemsTable, form);
    }

    private VBox tabBox(javafx.scene.Node... nodes) {
        VBox box = new VBox(10, nodes);
        box.setPadding(new Insets(12));
        return box;
    }

    private TableColumn<PrescriptionItem, Object> column(String title, String property) {
        TableColumn<PrescriptionItem, Object> col = new TableColumn<>(title);
        col.setCellValueFactory(new PropertyValueFactory<>(property));
        return col;
    }

    // ---------- actions ----------

    private void onSaveSymptoms() {
        if (!requireOpen()) return;
        try {
            service.addSymptoms(consultationId, symptomsArea.getText().trim());
            showInfo("Symptoms saved.");
        } catch (IllegalArgumentException | StorageException ex) {
            showError(ex.getMessage());
        }
    }

    private void onSaveVitals() {
        if (!requireOpen()) return;
        try {
            double temp = Double.parseDouble(tempField.getText().trim());
            int heart = Integer.parseInt(heartField.getText().trim());
            int bp = Integer.parseInt(bpField.getText().trim());
            double weight = Double.parseDouble(weightField.getText().trim());

            if (temp < 30 || temp > 45) {
                showError("Temperature must be between 30 and 45.");
                return;
            }
            if (heart < 20 || heart > 250) {
                showError("Heart rate must be between 20 and 250.");
                return;
            }
            if (bp < 40 || bp > 300) {
                showError("Blood pressure must be between 40 and 300.");
                return;
            }
            if (weight <= 0) {
                showError("Weight must be greater than 0.");
                return;
            }

            service.recordVitalSigns(consultationId,
                    new VitalSigns(temp, heart, bp, weight));
            showInfo("Vitals saved.");
        } catch (NumberFormatException ex) {
            showError("Enter valid numbers for all vital signs.");
        } catch (IllegalArgumentException | StorageException ex) {
            showError(ex.getMessage());
        }
    }

    private void onSaveDiagnosis() {
        if (!requireOpen()) return;
        try {
            service.addDiagnosis(consultationId, diagnosisArea.getText().trim());
            showInfo("Diagnosis saved.");
        } catch (IllegalArgumentException | StorageException ex) {
            showError(ex.getMessage());
        }
    }

    private void onSaveNotes() {
        if (!requireOpen()) return;
        try {
            service.addNotes(consultationId, notesArea.getText().trim());
            showInfo("Notes saved.");
        } catch (IllegalArgumentException | StorageException ex) {
            showError(ex.getMessage());
        }
    }

    private void onAddItem() {
        if (!requireOpen()) return;
        if (medField.getText().trim().isEmpty()) {
            showError("Medication is required.");
            return;
        }
        try {
            int qty = Integer.parseInt(qtyField.getText().trim());
            if (qty <= 0) {
                showError("Quantity must be greater than 0.");
                return;
            }

            service.createPrescription(consultationId);
            service.addPrescriptionItem(consultationId, new PrescriptionItem(
                    medField.getText().trim(),
                    dosageField.getText().trim(),
                    freqField.getText().trim(),
                    durationField.getText().trim(),
                    instrField.getText().trim(),
                    qty));

            medField.clear();
            dosageField.clear();
            freqField.clear();
            durationField.clear();
            instrField.clear();
            qtyField.clear();
            refreshItems();
        } catch (NumberFormatException ex) {
            showError("Quantity must be a whole number.");
        } catch (IllegalArgumentException | IllegalStateException | StorageException ex) {
            showError(ex.getMessage());
        }
    }

    private void onComplete() {
        if (!requireOpen()) return;

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Complete this visit? You cannot edit it afterwards.",
                ButtonType.YES, ButtonType.NO);
        if (confirm.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) {
            return;
        }
        try {
            service.finishConsultation(consultationId);
            tabs.setDisable(true);
            completeButton.setDisable(true);
            headerLabel.setText(headerLabel.getText() + "   (FINISHED)");
            showInfo("Visit completed.");
        } catch (IllegalArgumentException | IllegalStateException | StorageException ex) {
            showError(ex.getMessage());
        }
    }

    // ---------- helpers ----------

    private boolean requireOpen() {
        if (consultationId == null) {
            showError("No consultation is open.");
            return false;
        }
        return true;
    }

    private void refreshItems() {
        Prescription p = service.getConsultation(consultationId).getPrescription();
        if (p == null) {
            itemsTable.setItems(FXCollections.observableArrayList());
        } else {
            itemsTable.setItems(FXCollections.observableArrayList(p.getItems()));
        }
    }

    private void clearFields() {
        symptomsArea.clear();
        tempField.clear();
        heartField.clear();
        bpField.clear();
        weightField.clear();
        diagnosisArea.clear();
        notesArea.clear();
    }

    private void showError(String message) {
        new Alert(Alert.AlertType.ERROR, message).showAndWait();
    }

    private void showInfo(String message) {
        new Alert(Alert.AlertType.INFORMATION, message).showAndWait();
    }
}