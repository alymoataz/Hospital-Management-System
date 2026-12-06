package careflow.gui;

import careflow.model.Medication;
import careflow.model.Prescription;
import careflow.model.PrescriptionItem;
import careflow.service.pharmacy.PharmacyService;
import careflow.util.Money;
import careflow.util.Result;
import javafx.css.PseudoClass;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Pattern;

// Pharmacist's screen : pending prescriptions and the inventory.
public class PharmacyScreen extends TabPane {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final PseudoClass LOW_STOCK = PseudoClass.getPseudoClass("low-stock");
    private static final Pattern WHOLE_NUMBER = Pattern.compile("\\d{1,6}");

    private final PharmacyService service;
    private final TableView<Prescription> prescriptionTable = new TableView<>();
    private final TableView<PrescriptionItem> itemTable = new TableView<>();
    private final TableView<Medication> inventoryTable = new TableView<>();
    private Map<String, Integer> stockById = new HashMap<>();  // for the "In stock" numbers

    public PharmacyScreen(PharmacyService service) {
        this.service = service;
        getStyleClass().add("pharmacy-screen");
        setTabClosingPolicy(TabClosingPolicy.UNAVAILABLE);
        getTabs().addAll(buildPrescriptionsTab(), buildInventoryTab());
        refresh();
    }

    //Tab 1: pending prescriptions

    private Tab buildPrescriptionsTab() {
        prescriptionTable.getColumns().addAll(List.of(
                Columns.text("ID", Prescription::getId),
                Columns.text("Patient", Prescription::getPatientName),
                Columns.text("Doctor", Prescription::getDoctorName),
                Columns.column("Date", Prescription::getCreatedAt, DATE::format),
                Columns.column("Medications", prescription -> prescription.getItems().size(), String::valueOf)));
        prescriptionTable.setPlaceholder(new Label("No pending prescriptions."));
        prescriptionTable.getSelectionModel().selectedItemProperty()
                .addListener((observable, oldValue, selected) -> showItems(selected));

        itemTable.getColumns().addAll(List.of(
                Columns.text("Medication", PrescriptionItem::getMedicationName),
                Columns.text("Dosage", PrescriptionItem::getDosage),
                Columns.text("Frequency", PrescriptionItem::getFrequency),
                Columns.text("Duration", PrescriptionItem::getDuration),
                Columns.text("Instructions", PrescriptionItem::getInstructions),
                Columns.column("Prescribed", PrescriptionItem::getQuantity, String::valueOf),
                Columns.column("In stock", this::stockOf, String::valueOf)));
        itemTable.setPlaceholder(new Label("Select a prescription to see its medications."));

        Button dispense = new Button("Dispense...");
        dispense.setOnAction(event -> dispenseSelected());
        Button reject = new Button("Reject...");
        reject.setOnAction(event -> rejectSelected());
        Button refresh = new Button("Refresh");
        refresh.setOnAction(event -> refresh());

        return new Tab("Prescriptions", page("Pending prescriptions", prescriptionTable,
                new Label("Medications"), itemTable, new HBox(10, dispense, reject, refresh)));
    }

    // Asks how many units of each medication to hand over, then calls the service.
    private void dispenseSelected() {
        Prescription prescription = prescriptionTable.getSelectionModel().getSelectedItem();
        if (prescription == null) {
            Dialogs.error("Select a prescription first.");
            return;
        }
        FormDialog dialog = new FormDialog("Dispense " + prescription.getId(), "Units to hand over (0 = not given)");
        List<TextField> fields = new ArrayList<>();
        for (PrescriptionItem item : prescription.getItems()) {
            // Suggest what can be given now: the prescribed amount, or less if the stock is short.
            TextField field = new TextField(String.valueOf(Math.min(item.getQuantity(), stockOf(item))));
            field.setPrefColumnCount(5);
            fields.add(field);
            dialog.addRow(item.getMedicationName() + "  (prescribed " + item.getQuantity()
                    + ", in stock " + stockOf(item) + ")", field);
        }
        if (!dialog.showAndConfirm()) {
            return;
        }
        List<Integer> quantities = new ArrayList<>();
        for (TextField field : fields) {
            Optional<Integer> quantity = parseWholeNumber(field.getText());
            if (quantity.isEmpty()) {
                Dialogs.error("Quantities must be whole numbers (0 or more).");
                return;
            }
            quantities.add(quantity.get());
        }
        show(service.dispense(prescription.getId(), quantities));
    }

    private void rejectSelected() {
        Prescription prescription = prescriptionTable.getSelectionModel().getSelectedItem();
        if (prescription == null) {
            Dialogs.error("Select a prescription first.");
            return;
        }
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Reject " + prescription.getId());
        dialog.setHeaderText("Rejecting cannot be undone.");  // the user confirms with OK or backs out with Cancel
        dialog.setContentText("Reason:");
        dialog.showAndWait().ifPresent(reason -> show(service.reject(prescription.getId(), reason)));
    }

    //inventory

    private Tab buildInventoryTab() {
        inventoryTable.getColumns().addAll(List.of(
                Columns.text("ID", Medication::getId),
                Columns.text("Name", Medication::getName),
                Columns.column("Unit price", Medication::getUnitPrice, Money::format),
                Columns.column("Stock", Medication::getStock, String::valueOf),
                Columns.column("Reorder level", Medication::getReorderLevel, String::valueOf),
                Columns.text("Status", medication -> medication.isLowStock() ? "Low stock" : "OK")));
        inventoryTable.setPlaceholder(new Label("No medications in the inventory yet."));
        // Low-stock rows get the ":low-stock"
        inventoryTable.setRowFactory(table -> new TableRow<>() {
            @Override
            protected void updateItem(Medication medication, boolean empty) {
                super.updateItem(medication, empty);
                pseudoClassStateChanged(LOW_STOCK, !empty && medication != null && medication.isLowStock());
            }
        });

        Button addStock = new Button("Add stock...");
        addStock.setOnAction(event -> addStockToSelected());
        Button addMedication = new Button("Add medication...");
        addMedication.setOnAction(event -> addMedication());

        return new Tab("Inventory", page("Inventory", inventoryTable, new HBox(10, addStock, addMedication)));
    }

    private void addStockToSelected() {
        Medication medication = inventoryTable.getSelectionModel().getSelectedItem();
        if (medication == null) {
            Dialogs.error("Select a medication first.");
            return;
        }
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Add stock");
        dialog.setHeaderText(medication.getName() + " - current stock " + medication.getStock());
        dialog.setContentText("Units received:");
        dialog.showAndWait().ifPresent(text -> {
            Optional<Integer> quantity = parseWholeNumber(text);
            if (quantity.isEmpty()) {
                Dialogs.error("Enter a whole number, e.g. 50.");
            } else {
                show(service.addStock(medication.getId(), quantity.get()));
            }
        });
    }

    private void addMedication() {
        TextField name = new TextField();
        TextField price = new TextField();
        TextField stock = new TextField("0");
        TextField reorderLevel = new TextField("10");
        FormDialog dialog = new FormDialog("Add medication", "New medication for the inventory");
        dialog.addRow("Name", name);
        dialog.addRow("Unit price", price);
        dialog.addRow("Stock", stock);
        dialog.addRow("Reorder level", reorderLevel);
        if (!dialog.showAndConfirm()) {
            return;
        }
        Optional<BigDecimal> unitPrice = Money.parse(price.getText());
        Optional<Integer> units = parseWholeNumber(stock.getText());
        Optional<Integer> level = parseWholeNumber(reorderLevel.getText());
        if (unitPrice.isEmpty() || units.isEmpty() || level.isEmpty()) {
            Dialogs.error("Price must be an amount like 12.50; stock and reorder level must be whole numbers.");
            return;
        }
        show(service.addMedication(name.getText(), unitPrice.get(), units.get(), level.get()));
    }

    // shared helpers

    // Shows the result. After a success the tables are reloaded with the saved data.
    private void show(Result<?> result) {
        if (result.isSuccess()) {
            Dialogs.info(result.getMessage());
            refresh();
        } else {
            Dialogs.error(result.getMessage());
        }
    }

    private void refresh() {
        List<Medication> inventory = service.getInventory();
        Map<String, Integer> stock = new HashMap<>();
        for (Medication medication : inventory) {
            stock.put(medication.getId(), medication.getStock());
        }
        stockById = stock;
        inventoryTable.getItems().setAll(inventory);
        prescriptionTable.getItems().setAll(service.getPendingPrescriptions());
    }

    private void showItems(Prescription prescription) {
        if (prescription == null) {
            itemTable.getItems().clear();
        } else {
            itemTable.getItems().setAll(prescription.getItems());
        }
    }

    private int stockOf(PrescriptionItem item) {
        return stockById.getOrDefault(item.getMedicationId(), 0);
    }

    // Reads a whole number typed by the user, or empty if it is not one.
    // The format is checked first, so invalid input never causes an exception.
    private static Optional<Integer> parseWholeNumber(String text) {
        String value = text == null ? "" : text.trim();
        return WHOLE_NUMBER.matcher(value).matches() ? Optional.of(Integer.parseInt(value)) : Optional.empty();
    }

    // A padded column with a title on top; tables take the free space and fill their width.
    private static VBox page(String title, Node... children) {
        Label heading = new Label(title);
        heading.getStyleClass().add("screen-title");
        VBox page = new VBox(10, heading);
        page.getChildren().addAll(children);
        page.setPadding(new Insets(15));
        for (Node child : children) {
            if (child instanceof TableView) {
                VBox.setVgrow(child, Priority.ALWAYS);
                Columns.fillWidth((TableView<?>) child);
            }
        }
        return page;
    }
}
