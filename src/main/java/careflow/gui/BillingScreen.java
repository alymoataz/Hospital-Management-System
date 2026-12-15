package careflow.gui;

import careflow.model.billing.Invoice;
import careflow.model.billing.InvoiceItem;
import careflow.model.billing.InvoiceStatus;
import careflow.model.billing.Money;
import careflow.model.billing.Payment;
import careflow.service.billing.BillingService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

import static careflow.gui.PharmacyBillingUi.addColumn;
import static careflow.gui.PharmacyBillingUi.dateTime;
import static careflow.gui.PharmacyBillingUi.parseWholeNumber;
import static careflow.gui.PharmacyBillingUi.selectWhere;
import static careflow.gui.PharmacyBillingUi.setUp;
import static careflow.gui.PharmacyBillingUi.showError;
import static careflow.gui.PharmacyBillingUi.showInfo;

// Billing screen (Module 7), for the accountant.
// Invoices (all, or one patient's), their items, payment history, full or partial payments,
// a discount before the first payment, extra charges, and what a patient still owes.
// It is a BorderPane, so the main window can show it with setCenter(new BillingScreen(billingService)).
public class BillingScreen extends BorderPane {

    private final BillingService billing;

    private final TextField patientField = new TextField();
    private final Label totalsLabel = new Label();
    private final TableView<Invoice> invoiceTable = new TableView<>();
    private final Label invoiceInfo = new Label();
    private final TableView<InvoiceItem> itemTable = new TableView<>();
    private final Label paymentsTitle = new Label("Payment history");
    private final TableView<Payment> paymentTable = new TableView<>();
    private final TextField amountField = new TextField();
    private final TextField chargeDescription = new TextField();
    private final TextField chargeQuantity = new TextField("1");
    private final TextField chargePrice = new TextField();
    private final List<Button> invoiceButtons = new ArrayList<>();
    private String patientFilter = "";   // "" means all patients

    public BillingScreen(BillingService billing) {
        this.billing = Objects.requireNonNull(billing);

        Label title = new Label("Billing");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");

        // Filter by patient
        patientField.setPromptText("Patient ID");
        patientField.setOnAction(e -> filterByPatient(patientField.getText()));
        Button showPatient = new Button("Show patient");
        showPatient.setOnAction(e -> filterByPatient(patientField.getText()));
        Button showAll = new Button("Show all");
        showAll.setOnAction(e -> {
            patientField.clear();
            filterByPatient("");
        });
        Button refreshButton = new Button("Refresh");
        refreshButton.setOnAction(e -> refresh());
        HBox filterRow = new HBox(8, new Label("Patient:"), patientField, showPatient, showAll, refreshButton);
        filterRow.setAlignment(Pos.CENTER_LEFT);

        // Invoices
        setUp(invoiceTable, "No invoices yet.");
        addColumn(invoiceTable, "Invoice", Invoice::getId);
        addColumn(invoiceTable, "Patient", Invoice::getPatientId);
        addColumn(invoiceTable, "For", Invoice::getDescription).setPrefWidth(230);
        addColumn(invoiceTable, "Date", i -> dateTime(i.getCreatedAt()));
        addColumn(invoiceTable, "Total", i -> Money.format(i.getTotal()));
        addColumn(invoiceTable, "Paid", i -> Money.format(i.getAmountPaid()));
        addColumn(invoiceTable, "Balance", i -> Money.format(i.getBalance()));
        addColumn(invoiceTable, "Status", Invoice::getStatus);
        invoiceTable.getSelectionModel().selectedItemProperty()
                .addListener((observable, oldValue, selected) -> showInvoice(selected));

        // Items and payments of the selected invoice
        setUp(itemTable, "Select an invoice to see its items.");
        addColumn(itemTable, "Item", InvoiceItem::getDescription).setPrefWidth(240);
        addColumn(itemTable, "Qty", InvoiceItem::getQuantity);
        addColumn(itemTable, "Price", i -> Money.format(i.getUnitPrice()));
        addColumn(itemTable, "Total", i -> Money.format(i.getTotal()));

        setUp(paymentTable, "No payments yet.");
        addColumn(paymentTable, "Date", p -> dateTime(p.getPaidAt()));
        addColumn(paymentTable, "Invoice", Payment::getInvoiceId);
        addColumn(paymentTable, "Amount", p -> Money.format(p.getAmount()));

        Label itemsTitle = new Label("Items");
        itemsTitle.setStyle("-fx-font-weight: bold;");
        paymentsTitle.setStyle("-fx-font-weight: bold;");
        VBox itemsBox = new VBox(4, itemsTitle, itemTable);
        VBox paymentsBox = new VBox(4, paymentsTitle, paymentTable);
        VBox.setVgrow(itemTable, Priority.ALWAYS);
        VBox.setVgrow(paymentTable, Priority.ALWAYS);
        HBox.setHgrow(itemsBox, Priority.ALWAYS);
        HBox.setHgrow(paymentsBox, Priority.ALWAYS);
        HBox details = new HBox(12, itemsBox, paymentsBox);

        // Actions on the selected invoice
        amountField.setPromptText("Amount");
        amountField.setPrefColumnCount(10);
        HBox payRow = new HBox(8, new Label("Amount:"), amountField,
                invoiceButton("Pay amount", this::payAmount),
                invoiceButton("Pay full balance", this::payFullBalance),
                invoiceButton("Apply discount", this::applyDiscount));
        payRow.setAlignment(Pos.CENTER_LEFT);

        chargeDescription.setPromptText("Description, e.g. Blood test");
        chargeQuantity.setPrefColumnCount(4);
        chargePrice.setPromptText("Price");
        chargePrice.setPrefColumnCount(8);
        HBox chargeRow = new HBox(8, new Label("New charge:"), chargeDescription, new Label("Qty"), chargeQuantity,
                chargePrice, invoiceButton("Add charge", this::addCharge));
        chargeRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(chargeDescription, Priority.ALWAYS);

        VBox center = new VBox(8, filterRow, totalsLabel, invoiceTable, invoiceInfo, details, payRow, chargeRow);
        VBox.setVgrow(invoiceTable, Priority.ALWAYS);
        VBox.setVgrow(details, Priority.ALWAYS);

        setPadding(new Insets(12));
        setTop(title);
        setCenter(center);
        BorderPane.setMargin(title, new Insets(0, 0, 8, 0));
        refresh();
    }

    // Reloads the invoices from the service. Call it when the screen is shown again.
    public void refresh() {
        Invoice selected = invoiceTable.getSelectionModel().getSelectedItem();
        String selectedId = selected == null ? null : selected.getId();

        List<Invoice> invoices = patientFilter.isEmpty()
                ? billing.getAllInvoices()
                : billing.getInvoicesForPatient(patientFilter);
        Collections.reverse(invoices);   // newest first
        invoiceTable.getItems().setAll(invoices);
        if (selectedId != null) {
            selectWhere(invoiceTable, i -> i.getId().equals(selectedId));
        }

        if (patientFilter.isEmpty()) {
            totalsLabel.setText("All patients: collected " + Money.format(billing.getTotalCollected())
                    + ", still owed " + Money.format(billing.getTotalOutstanding()) + ".");
        } else {
            totalsLabel.setText("Patient " + patientFilter + " still owes "
                    + Money.format(billing.getPatientBalance(patientFilter)) + " in total.");
        }
        showInvoice(invoiceTable.getSelectionModel().getSelectedItem());
    }

    private void filterByPatient(String patientId) {
        patientFilter = patientId == null ? "" : patientId.trim();
        invoiceTable.getSelectionModel().clearSelection();
        refresh();
    }

    private void showInvoice(Invoice invoice) {
        for (Button button : invoiceButtons) {
            button.setDisable(invoice == null);
        }
        if (invoice == null) {
            itemTable.getItems().clear();
            invoiceInfo.setText("Select an invoice to pay it or see its details.");
            if (patientFilter.isEmpty()) {
                paymentsTitle.setText("Payment history");
                paymentTable.getItems().clear();
            } else {
                paymentsTitle.setText("Payment history of patient " + patientFilter);
                paymentTable.getItems().setAll(billing.getPaymentHistory(patientFilter));
            }
            return;
        }
        itemTable.getItems().setAll(invoice.getItems());
        paymentsTitle.setText("Payments for " + invoice.getId());
        paymentTable.getItems().setAll(invoice.getPayments());
        invoiceInfo.setText(invoice.getId() + " (" + invoice.getStatus() + "): subtotal " + Money.format(invoice.getSubtotal())
                + ", discount " + Money.format(invoice.getDiscount())
                + ", total " + Money.format(invoice.getTotal())
                + ", paid " + Money.format(invoice.getAmountPaid())
                + ", balance " + Money.format(invoice.getBalance()) + ".");
    }

    // ---------------- Actions ----------------

    private void payAmount() {
        onSelectedInvoice(invoice -> {
            Invoice updated = billing.recordPayment(invoice.getId(), Money.parse(amountField.getText()));
            amountField.clear();
            return afterPayment(updated);
        });
    }

    private void payFullBalance() {
        onSelectedInvoice(invoice -> afterPayment(billing.payFullBalance(invoice.getId())));
    }

    private void applyDiscount() {
        onSelectedInvoice(invoice -> {
            Invoice updated = billing.applyDiscount(invoice.getId(), Money.parse(amountField.getText()));
            amountField.clear();
            return "Discount applied to " + updated.getId() + ". New balance: " + Money.format(updated.getBalance()) + ".";
        });
    }

    private void addCharge() {
        onSelectedInvoice(invoice -> {
            Invoice updated = billing.addCharge(invoice.getId(), chargeDescription.getText(),
                    parseWholeNumber("quantity", chargeQuantity.getText()), Money.parse(chargePrice.getText()));
            chargeDescription.clear();
            chargeQuantity.setText("1");
            chargePrice.clear();
            return "Charge added to " + updated.getId() + ". New balance: " + Money.format(updated.getBalance()) + ".";
        });
    }

    private static String afterPayment(Invoice invoice) {
        if (invoice.getStatus() == InvoiceStatus.PAID) {
            return "Payment recorded. Invoice " + invoice.getId() + " is fully paid.";
        }
        return "Payment recorded. Invoice " + invoice.getId() + " still has " + Money.format(invoice.getBalance()) + " to pay.";
    }

    // Runs an action on the selected invoice, shows its message, then refreshes the screen.
    private void onSelectedInvoice(Function<Invoice, String> action) {
        Invoice selected = invoiceTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Select an invoice first.");
            return;
        }
        try {
            showInfo(action.apply(selected));
        } catch (IllegalStateException | IllegalArgumentException e) {
            // BillingException is an IllegalStateException, and a wrongly typed number is an
            // IllegalArgumentException: show the message instead of crashing.
            showError(e.getMessage());
        }
        refresh();
    }

    private Button invoiceButton(String text, Runnable action) {
        Button button = new Button(text);
        button.setOnAction(e -> action.run());
        invoiceButtons.add(button);
        return button;
    }
}