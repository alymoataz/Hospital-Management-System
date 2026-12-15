package careflow.gui;

import careflow.model.pharmacy.Medication;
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
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Supplier;

import static careflow.gui.PharmacyBillingUi.addColumn;
import static careflow.gui.PharmacyBillingUi.button;
import static careflow.gui.PharmacyBillingUi.card;
import static careflow.gui.PharmacyBillingUi.dateTime;
import static careflow.gui.PharmacyBillingUi.parseWholeNumber;
import static careflow.gui.PharmacyBillingUi.selectWhere;
import static careflow.gui.PharmacyBillingUi.setUp;
import static careflow.gui.PharmacyBillingUi.showProblems;
import static careflow.gui.PharmacyBillingUi.title;

// Pharmacy screen (Module 6), for the pharmacist.
// Prescriptions tab: pending prescriptions, stock check, dispense all / dispense available / reject.
// Inventory tab: medications, low stock, restock and add a new medication.
public class PharmacyScreen extends BorderPane {

    private final PharmacyService pharmacy;
    private final Supplier<List<String>> bringInNewWork;   // brings in finished visits; returns problems

    private final Label problemsLabel = new Label();
    private final TableView<PharmacyPrescription> prescriptionTable = new TableView<>();
    private final TableView<StockCheck> stockTable = new TableView<>();
    private final CheckBox showHandled = new CheckBox("Show dispensed and rejected too");
    private final Label selectedInfo = new Label();
    private final Button dispenseButton = button("Dispense all", "btn-primary", () -> dispense(false));
    private final Button dispenseAvailableButton = button("Dispense available", "btn-secondary", () -> dispense(true));
    private final Button rejectButton = button("Reject...", "btn-danger", this::reject);

    private final TableView<Medication> inventoryTable = new TableView<>();
    private final Label lowStockLabel = new Label();
    private final TextField restockQuantity = new TextField();
    private final TextField nameField = new TextField();
    private final TextField priceField = new TextField();
    private final TextField stockField = new TextField();
    private final TextField reorderField = new TextField();

    public PharmacyScreen(PharmacyService pharmacy) {
        this(pharmacy, List::of);
    }

    public PharmacyScreen(PharmacyService pharmacy, Supplier<List<String>> bringInNewWork) {
        this.pharmacy = Objects.requireNonNull(pharmacy);
        this.bringInNewWork = Objects.requireNonNull(bringInNewWork);

        TabPane tabs = new TabPane(
                new Tab("Prescriptions", buildPrescriptionsTab()),
                new Tab("Inventory", buildInventoryTab()));
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        problemsLabel.getStyleClass().add("error-label");
        problemsLabel.setWrapText(true);
        BorderPane.setMargin(problemsLabel, new Insets(0, 0, 8, 0));

        setTop(problemsLabel);
        setCenter(tabs);
        refresh();
    }



    // Brings in new prescriptions and reloads everything. Called when the screen opens and by Refresh.
    public void refresh() {
        showProblems(problemsLabel, bringInNewWork.get());
        refreshPrescriptions();
        refreshInventory();
    }

    // ---------------- Prescriptions tab ----------------

    private VBox buildPrescriptionsTab() {
        setUp(prescriptionTable, "No prescriptions are waiting. They arrive here when a doctor completes a visit.");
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

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox listHeader = new HBox(12, title("Prescriptions"), spacer, showHandled,
                button("Refresh", "btn-secondary", this::refresh));
        listHeader.setAlignment(Pos.CENTER_LEFT);
        VBox listCard = card(listHeader, prescriptionTable);
        VBox.setVgrow(prescriptionTable, Priority.ALWAYS);

        selectedInfo.setWrapText(true);
        HBox actions = new HBox(8, dispenseButton, dispenseAvailableButton, rejectButton);
        VBox stockCard = card(title("Stock check"), selectedInfo, stockTable, actions);
        VBox.setVgrow(stockTable, Priority.ALWAYS);

        VBox box = new VBox(12, listCard, stockCard);
        VBox.setVgrow(listCard, Priority.ALWAYS);
        VBox.setVgrow(stockCard, Priority.ALWAYS);
        box.setPadding(new Insets(12, 0, 0, 0));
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
            Dialogs.showError("Select a prescription first.");
            return;
        }
        try {
            PharmacyPrescription result = onlyAvailable
                    ? pharmacy.dispenseAvailable(selected.getId())
                    : pharmacy.dispense(selected.getId());
            if (result.getStatus() == DispenseStatus.DISPENSED) {
                Dialogs.showSuccess("Prescription " + result.getId() + " was dispensed in full. "
                        + "An invoice was created for patient " + result.getPatientId() + ".");
            } else {
                Dialogs.showSuccess("Prescription " + result.getId() + " was partially dispensed. "
                        + "The invoice covers only what was given.");
            }
        } catch (IllegalStateException | IllegalArgumentException e) {
            // PharmacyException is an IllegalStateException: show the message instead of crashing.
            Dialogs.showError(e.getMessage());
        }
        refresh();
    }

    private void reject() {
        PharmacyPrescription selected = selectedPrescription();
        if (selected == null) {
            Dialogs.showError("Select a prescription first.");
            return;
        }
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Reject prescription");
        dialog.setHeaderText("Why is prescription " + selected.getId() + " rejected?");
        dialog.setContentText("Reason:");
        dialog.showAndWait().ifPresent(reason -> {
            try {
                pharmacy.reject(selected.getId(), reason);
                Dialogs.showSuccess("Prescription " + selected.getId() + " was rejected.");
            } catch (IllegalStateException | IllegalArgumentException e) {
                Dialogs.showError(e.getMessage());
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
        lowStockLabel.setWrapText(true);

        restockQuantity.setPromptText("Quantity");
        restockQuantity.setPrefColumnCount(8);
        HBox restockRow = new HBox(8, new Label("Add units to the selected medication:"), restockQuantity,
                button("Restock selected", "btn-secondary", this::restock));
        restockRow.setAlignment(Pos.CENTER_LEFT);
        VBox listCard = card(title("Medications"), inventoryTable, lowStockLabel, restockRow);
        VBox.setVgrow(inventoryTable, Priority.ALWAYS);

        nameField.setPromptText("Name, e.g. Paracetamol 500mg");
        priceField.setPromptText("Price");
        priceField.setPrefColumnCount(7);
        stockField.setPromptText("Stock");
        stockField.setPrefColumnCount(6);
        reorderField.setPromptText("Reorder level");
        reorderField.setPrefColumnCount(8);
        HBox addRow = new HBox(8, nameField, priceField, stockField, reorderField,
                button("Add medication", "btn-primary", this::addMedication));
        HBox.setHgrow(nameField, Priority.ALWAYS);
        VBox addCard = card(title("Add a new medication"), addRow);

        VBox box = new VBox(12, listCard, addCard);
        VBox.setVgrow(listCard, Priority.ALWAYS);
        box.setPadding(new Insets(12, 0, 0, 0));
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
        lowStockLabel.getStyleClass().removeAll("error-label", "success-label");
        if (lowNames.isEmpty()) {
            lowStockLabel.setText("No medication is low on stock.");
            lowStockLabel.getStyleClass().add("success-label");
        } else {
            lowStockLabel.setText("Low on stock, order more: " + String.join(", ", lowNames));
            lowStockLabel.getStyleClass().add("error-label");
        }
    }

    private void restock() {
        Medication selected = inventoryTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Dialogs.showError("Select a medication in the table first.");
            return;
        }
        try {
            int quantity = parseWholeNumber("quantity", restockQuantity.getText());
            Medication updated = pharmacy.restock(selected.getId(), quantity);
            restockQuantity.clear();
            Dialogs.showSuccess(updated.getName() + " now has " + updated.getStock() + " in stock.");
        } catch (IllegalStateException | IllegalArgumentException e) {
            Dialogs.showError(e.getMessage());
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
            Dialogs.showSuccess(added.getName() + " was added as " + added.getId() + ".");
        } catch (IllegalStateException | IllegalArgumentException e) {
            Dialogs.showError(e.getMessage());
        }
        refresh();
    }
}