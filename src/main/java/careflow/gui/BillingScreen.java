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
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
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

// Billing screen (Module 7), for the accountant.
// Invoices (all, or one patient's), their items, payment history, full or partial payments,
// a discount before the first payment, extra charges, and what a patient still owes.
public class BillingScreen extends BorderPane {

    private final BillingService billing;
    private final Supplier<List<String>> bringInNewWork;   // brings in finished visits; returns problems

    private final Label problemsLabel = new Label();
    private final TextField patientField = new TextField();
    private final Label totalsLabel = new Label();
    private final TableView<Invoice> invoiceTable = new TableView<>();
    private final Label invoiceInfo = new Label();
    private final TableView<InvoiceItem> itemTable = new TableView<>();
    private final Label paymentsTitle = title("Payment history");
    private final TableView<Payment> paymentTable = new TableView<>();
    private final TextField amountField = new TextField();
    private final TextField chargeDescription = new TextField();
    private final TextField chargeQuantity = new TextField("1");
    private final TextField chargePrice = new TextField();
    private final List<Button> invoiceButtons = new ArrayList<>();
    private String patientFilter = "";   // "" means all patients

    public BillingScreen(BillingService billing) {
        this(billing, List::of);
    }

    public BillingScreen(BillingService billing, Supplier<List<String>> bringInNewWork) {
        this.billing = Objects.requireNonNull(billing);
        this.bringInNewWork = Objects.requireNonNull(bringInNewWork);

        problemsLabel.getStyleClass().add("error-label");
        problemsLabel.setWrapText(true);

        // Invoices, with a filter by patient
        patientField.setPromptText("Patient ID");
        patientField.setPrefColumnCount(9);
        patientField.setOnAction(e -> filterByPatient(patientField.getText()));
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox invoicesHeader = new HBox(8, title("Invoices"), spacer, new Label("Patient:"), patientField,
                button("Show patient", "btn-primary", () -> filterByPatient(patientField.getText())),
                button("Show all", "btn-secondary", () -> {
                    patientField.clear();
                    filterByPatient("");
                }),
                button("Refresh", "btn-secondary", this::refresh));
        invoicesHeader.setAlignment(Pos.CENTER_LEFT);

        setUp(invoiceTable, "No invoices yet. A visit's invoice appears here when the doctor completes it.");
        addColumn(invoiceTable, "Invoice", Invoice::getId).setPrefWidth(70);
        addColumn(invoiceTable, "Patient", Invoice::getPatientId).setPrefWidth(70);
        addColumn(invoiceTable, "For", Invoice::getDescription).setPrefWidth(230);
        addColumn(invoiceTable, "Date", i -> dateTime(i.getCreatedAt())).setPrefWidth(135);
        addColumn(invoiceTable, "Total", i -> Money.format(i.getTotal())).setPrefWidth(90);
        addColumn(invoiceTable, "Paid", i -> Money.format(i.getAmountPaid())).setPrefWidth(90);
        addColumn(invoiceTable, "Balance", i -> Money.format(i.getBalance())).setPrefWidth(90);
        addColumn(invoiceTable, "Status", Invoice::getStatus).setPrefWidth(115);
        invoiceTable.setMinHeight(120);
        invoiceTable.getSelectionModel().selectedItemProperty()
                .addListener((observable, oldValue, selected) -> showInvoice(selected));
        VBox invoicesCard = card(invoicesHeader, totalsLabel, invoiceTable);
        VBox.setVgrow(invoiceTable, Priority.ALWAYS);

        // Items and payments of the selected invoice
        setUp(itemTable, "Select an invoice to see its items.");
        addColumn(itemTable, "Item", InvoiceItem::getDescription).setPrefWidth(240);
        addColumn(itemTable, "Qty", InvoiceItem::getQuantity);
        addColumn(itemTable, "Price", i -> Money.format(i.getUnitPrice()));
        addColumn(itemTable, "Total", i -> Money.format(i.getTotal()));

        setUp(paymentTable, "No payments yet.");
        addColumn(paymentTable, "Date", p -> dateTime(p.getPaidAt())).setPrefWidth(135);
        addColumn(paymentTable, "Invoice", Payment::getInvoiceId);
        addColumn(paymentTable, "Amount", p -> Money.format(p.getAmount()));

        itemTable.setPrefHeight(130);
        itemTable.setMinHeight(120);
        paymentTable.setPrefHeight(130);
        paymentTable.setMinHeight(120);
        VBox itemsBox = new VBox(4, title("Items"), itemTable);
        VBox paymentsBox = new VBox(4, paymentsTitle, paymentTable);
        HBox.setHgrow(itemsBox, Priority.ALWAYS);
        HBox.setHgrow(paymentsBox, Priority.ALWAYS);
        HBox details = new HBox(12, itemsBox, paymentsBox);

        // Actions on the selected invoice
        amountField.setPromptText("Amount");
        amountField.setPrefColumnCount(10);
        HBox payRow = new HBox(8, new Label("Amount:"), amountField,
                invoiceButton("Pay amount", "btn-primary", this::payAmount),
                invoiceButton("Pay full balance", "btn-success", this::payFullBalance),
                invoiceButton("Apply discount", "btn-secondary", this::applyDiscount));
        payRow.setAlignment(Pos.CENTER_LEFT);

        chargeDescription.setPromptText("Description, e.g. Blood test");
        chargeQuantity.setPrefColumnCount(4);
        chargePrice.setPromptText("Price");
        chargePrice.setPrefColumnCount(8);
        HBox chargeRow = new HBox(8, new Label("New charge:"), chargeDescription, new Label("Qty"), chargeQuantity,
                chargePrice, invoiceButton("Add charge", "btn-secondary", this::addCharge));
        chargeRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(chargeDescription, Priority.ALWAYS);

        invoiceInfo.setWrapText(true);
        invoiceInfo.getStyleClass().add("card-title");
        VBox selectedCard = card(invoiceInfo, details, payRow, chargeRow);

        VBox center = new VBox(12, problemsLabel, invoicesCard, selectedCard);
        VBox.setVgrow(invoicesCard, Priority.ALWAYS);
        setCenter(center);
        refresh();
    }

    // Brings in new visits' invoices and reloads the screen. Called when the screen opens and by Refresh.
    public void refresh() {
        showProblems(problemsLabel, bringInNewWork.get());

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
            Dialogs.showError("Select an invoice first.");
            return;
        }
        try {
            Dialogs.showSuccess(action.apply(selected));
        } catch (IllegalStateException | IllegalArgumentException e) {
            // BillingException is an IllegalStateException, and a wrongly typed number is an
            // IllegalArgumentException: show the message instead of crashing.
            Dialogs.showError(e.getMessage());
        }
        refresh();
    }

    private Button invoiceButton(String text, String styleClass, Runnable action) {
        Button button = button(text, styleClass, action);
        invoiceButtons.add(button);
        return button;
    }
}