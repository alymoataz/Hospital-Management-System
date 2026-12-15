package careflow.gui;

import careflow.model.billing.Money;
import careflow.model.pharmacy.DispenseStatus;
import careflow.model.pharmacy.Medication;
import careflow.model.pharmacy.PharmacyPrescription;
import careflow.model.pharmacy.StockCheck;
import careflow.service.pharmacy.PharmacyService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import static careflow.gui.PharmacyBillingUi.addColumn;
import static careflow.gui.PharmacyBillingUi.dateTime;
import static careflow.gui.PharmacyBillingUi.parseWholeNumber;
import static careflow.gui.PharmacyBillingUi.selectWhere;
import static careflow.gui.PharmacyBillingUi.setUp;
import static careflow.gui.PharmacyBillingUi.showError;
import static careflow.gui.PharmacyBillingUi.showInfo;

// Pharmacy screen (Module 6), for the pharmacist.
// Prescriptions tab: pending prescriptions, stock check, dispense all / dispense available / reject.
// Inventory tab: medications, low stock, restock and add a new medication.
// It is a BorderPane, so the main window can show it with setCenter(new PharmacyScreen(pharmacyService)).
public class PharmacyScreen extends BorderPane {

    private final PharmacyService pharmacy;

    private final TableView<PharmacyPrescription> prescriptionTable = new TableView<>();
    private final TableView<StockCheck> stockTable = new TableView<>();
    private final CheckBox showHandled = new CheckBox("Show dispensed and rejected prescriptions too");
    private final Label selectedInfo = new Label();
    private final Button dispenseButton = new Button("Dispense all");
    private final Button dispenseAvailableButton = new Button("Dispense available");
    private final Button rejectButton = new Button("Reject...");

    private final TableView<Medication> inventoryTable = new TableView<>();
    private final Label lowStockLabel = new Label();
    private final TextField restockQuantity = new TextField();
    private final TextField nameField = new TextField();
    private final TextField priceField = new TextField();
    private final TextField stockField = new TextField();
    private final TextField reorderField = new TextField();

    public PharmacyScreen(PharmacyService pharmacy) {
        this.pharmacy = Objects.requireNonNull(pharmacy);

        Label title = new Label("Pharmacy");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        TabPane tabs = new TabPane(
                new Tab("Prescriptions", buildPrescriptionsTab()),
                new Tab("Inventory", buildInventoryTab()));
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        setPadding(new Insets(12));
        setTop(title);
        setCenter(tabs);
        BorderPane.setMargin(title, new Insets(0, 0, 8, 0));
        refresh();
    }

    // Reloads everything from the service. Call it when the screen is shown again.
    public void refresh() {
        refreshPrescriptions();
        refreshInventory();
    }

    // ---------------- Prescriptions tab ----------------

    private VBox buildPrescriptionsTab() {
        setUp(prescriptionTable, "No prescriptions are waiting.");
        addColumn(prescriptionTable, "Prescription", PharmacyPrescription::getId);
        addColumn(prescriptionTable, "Patient", PharmacyPrescription::getPatientId);
        addColumn(prescriptionTable, "Doctor", PharmacyPrescription::getDoctorId);
        addColumn(prescriptionTable, "Visit", PharmacyPrescription::getVisitId);
        addColumn(prescriptionTable, "Received", p -> dateTime(p.getReceivedAt()));
        addColumn(prescriptionTable, "Medicines", p -> p.getItems().size());
        addColumn(prescriptionTable, "Status", PharmacyPrescription::getStatus);
        prescriptionTable.getSelectionModel().selectedItemProperty()
                .addListener((observable, oldValue, selected) -> showStock(selected));
        showHandled.setOnAction(e -> refreshPrescriptions());

        setUp(stockTable, "Select a prescription to check its stock.");
        addColumn(stockTable, "Medicine", StockCheck::getMedicationName).setPrefWidth(200);
        addColumn(stockTable, "Prescribed", StockCheck::getPrescribed);
        addColumn(stockTable, "Instructions", c -> c.getItem().getInstructions()).setPrefWidth(220);
        addColumn(stockTable, "In stock", c -> c.getMedication() == null ? "-" : c.getInStock());
        addColumn(stockTable, "Can give", c -> pendingSelected() ? c.getCanDispense() : "-");
        addColumn(stockTable, "Availability", c -> pendingSelected() ? c.getAvailability() : "-").setPrefWidth(130);
        addColumn(stockTable, "Given", c -> c.getItem().getDispensedQuantity());

        dispenseButton.setOnAction(e -> dispense(false));
        dispenseAvailableButton.setOnAction(e -> dispense(true));
        rejectButton.setOnAction(e -> reject());
        Button refreshButton = new Button("Refresh");
        refreshButton.setOnAction(e -> refresh());

        HBox topRow = new HBox(12, showHandled, refreshButton);
        topRow.setAlignment(Pos.CENTER_LEFT);
        Label stockTitle = new Label("Stock check");
        stockTitle.setStyle("-fx-font-weight: bold;");
        HBox actions = new HBox(8, dispenseButton, dispenseAvailableButton, rejectButton);

        VBox box = new VBox(8, topRow, prescriptionTable, stockTitle, selectedInfo, stockTable, actions);
        VBox.setVgrow(prescriptionTable, Priority.ALWAYS);
        VBox.setVgrow(stockTable, Priority.ALWAYS);
        box.setPadding(new Insets(10, 0, 0, 0));
        return box;
    }

    private PharmacyPrescription selectedPrescription() {
        return prescriptionTable.getSelectionModel().getSelectedItem();
    }

    private boolean pendingSelected() {
        PharmacyPrescription selected = selectedPrescription();
        return selected != null && selected.isPending();
    }

    private void refreshPrescriptions() {
        PharmacyPrescription selected = selectedPrescription();
        String selectedId = selected == null ? null : selected.getId();
        prescriptionTable.getItems().setAll(showHandled.isSelected()
                ? pharmacy.getAllPrescriptions()
                : pharmacy.getPendingPrescriptions());
        if (selectedId != null) {
            selectWhere(prescriptionTable, p -> p.getId().equals(selectedId));
        }
        showStock(selectedPrescription());
    }

    // "Check stock": shows, for each medicine, how much is in stock and how much can be given.
    private void showStock(PharmacyPrescription selected) {
        boolean pending = selected != null && selected.isPending();
        dispenseButton.setDisable(!pending);
        dispenseAvailableButton.setDisable(!pending);
        rejectButton.setDisable(!pending);
        if (selected == null) {
            selectedInfo.setText("Select a prescription to check its stock.");
            stockTable.getItems().clear();
            return;
        }
        try {
            stockTable.getItems().setAll(pharmacy.checkStock(selected.getId()));
            selectedInfo.setText(describe(selected));
        } catch (IllegalStateException e) {
            stockTable.getItems().clear();
            selectedInfo.setText(e.getMessage());
        }
    }

    private static String describe(PharmacyPrescription prescription) {
        String start = "Prescription " + prescription.getId() + " for patient " + prescription.getPatientId();
        return switch (prescription.getStatus()) {
            case PENDING -> start + ". Check the stock below, then dispense or reject it.";
            case REJECTED -> start + " was rejected on " + dateTime(prescription.getHandledAt())
                    + ". Reason: " + prescription.getRejectionReason();
            default -> start + " was " + prescription.getStatus().toString().toLowerCase(Locale.ROOT)
                    + " on " + dateTime(prescription.getHandledAt()) + ".";
        };
    }

    private void dispense(boolean onlyAvailable) {
        PharmacyPrescription selected = selectedPrescription();
        if (selected == null) {
            showError("Select a prescription first.");
            return;
        }
        try {
            PharmacyPrescription result = onlyAvailable
                    ? pharmacy.dispenseAvailable(selected.getId())
                    : pharmacy.dispense(selected.getId());
            if (result.getStatus() == DispenseStatus.DISPENSED) {
                showInfo("Prescription " + result.getId() + " was dispensed in full. An invoice was created for patient "
                        + result.getPatientId() + ".");
            } else {
                showInfo("Prescription " + result.getId() + " was partially dispensed. The invoice covers only what was given.");
            }
        } catch (IllegalStateException | IllegalArgumentException e) {
            // PharmacyException is an IllegalStateException: show the message instead of crashing.
            showError(e.getMessage());
        }
        refresh();
    }

    private void reject() {
        PharmacyPrescription selected = selectedPrescription();
        if (selected == null) {
            showError("Select a prescription first.");
            return;
        }
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Reject prescription");
        dialog.setHeaderText("Why is prescription " + selected.getId() + " rejected?");
        dialog.setContentText("Reason:");
        dialog.showAndWait().ifPresent(reason -> {
            try {
                pharmacy.reject(selected.getId(), reason);
                showInfo("Prescription " + selected.getId() + " was rejected.");
            } catch (IllegalStateException | IllegalArgumentException e) {
                showError(e.getMessage());
            }
            refresh();
        });
    }

    // ---------------- Inventory tab ----------------

    private VBox buildInventoryTab() {
        setUp(inventoryTable, "No medications yet. Add one below.");
        addColumn(inventoryTable, "ID", Medication::getId);
        addColumn(inventoryTable, "Name", Medication::getName).setPrefWidth(240);
        addColumn(inventoryTable, "Price", m -> Money.format(m.getUnitPrice()));
        addColumn(inventoryTable, "In stock", Medication::getStock);
        addColumn(inventoryTable, "Reorder at", Medication::getReorderLevel);
        addColumn(inventoryTable, "Stock level", m -> m.isOutOfStock() ? "Out of stock" : m.isLowStock() ? "Low" : "OK");

        restockQuantity.setPromptText("Quantity");
        restockQuantity.setPrefColumnCount(8);
        Button restockButton = new Button("Restock selected");
        restockButton.setOnAction(e -> restock());
        HBox restockRow = new HBox(8, new Label("Add units to the selected medication:"), restockQuantity, restockButton);
        restockRow.setAlignment(Pos.CENTER_LEFT);

        nameField.setPromptText("Name, e.g. Paracetamol 500mg");
        priceField.setPromptText("Price");
        priceField.setPrefColumnCount(7);
        stockField.setPromptText("Stock");
        stockField.setPrefColumnCount(6);
        reorderField.setPromptText("Reorder level");
        reorderField.setPrefColumnCount(8);
        Button addButton = new Button("Add medication");
        addButton.setOnAction(e -> addMedication());
        HBox addRow = new HBox(8, nameField, priceField, stockField, reorderField, addButton);
        HBox.setHgrow(nameField, Priority.ALWAYS);

        Label addTitle = new Label("Add a new medication");
        addTitle.setStyle("-fx-font-weight: bold;");
        lowStockLabel.setWrapText(true);

        VBox box = new VBox(8, inventoryTable, lowStockLabel, restockRow, new Separator(), addTitle, addRow);
        VBox.setVgrow(inventoryTable, Priority.ALWAYS);
        box.setPadding(new Insets(10, 0, 0, 0));
        return box;
    }

    private void refreshInventory() {
        Medication selected = inventoryTable.getSelectionModel().getSelectedItem();
        String selectedId = selected == null ? null : selected.getId();
        inventoryTable.getItems().setAll(pharmacy.getInventory());
        if (selectedId != null) {
            selectWhere(inventoryTable, m -> m.getId().equals(selectedId));
        }

        List<String> lowNames = new ArrayList<>();
        for (Medication medication : pharmacy.getLowStockMedications()) {
            lowNames.add(medication.getName() + " (" + medication.getStock() + ")");
        }
        if (lowNames.isEmpty()) {
            lowStockLabel.setText("No medication is low on stock.");
            lowStockLabel.setStyle("");
        } else {
            lowStockLabel.setText("Low on stock, order more: " + String.join(", ", lowNames));
            lowStockLabel.setStyle("-fx-text-fill: #b00020;");
        }
    }

    private void restock() {
        Medication selected = inventoryTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Select a medication in the table first.");
            return;
        }
        try {
            int quantity = parseWholeNumber("quantity", restockQuantity.getText());
            Medication updated = pharmacy.restock(selected.getId(), quantity);
            restockQuantity.clear();
            showInfo(updated.getName() + " now has " + updated.getStock() + " in stock.");
        } catch (IllegalStateException | IllegalArgumentException e) {
            showError(e.getMessage());
        }
        refresh();   // the stock check of pending prescriptions changes too
    }

    private void addMedication() {
        try {
            Medication added = pharmacy.addMedication(
                    nameField.getText(),
                    Money.parse(priceField.getText()),
                    parseWholeNumber("stock", stockField.getText()),
                    parseWholeNumber("reorder level", reorderField.getText()));
            nameField.clear();
            priceField.clear();
            stockField.clear();
            reorderField.clear();
            showInfo(added.getName() + " was added as " + added.getId() + ".");
        } catch (IllegalStateException | IllegalArgumentException e) {
            showError(e.getMessage());
        }
        refresh();
    }
}