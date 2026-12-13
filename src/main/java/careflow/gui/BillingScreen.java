package careflow.gui;

import careflow.model.billing.Invoice;
import careflow.model.billing.InvoiceItem;
import careflow.model.billing.InvoiceStatus;
import careflow.model.billing.Payment;
import careflow.service.billing.BillingService;
import careflow.util.Money;
import careflow.util.Result;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

// Accountant's screen: invoices, payments, discounts and remaining balances.

public class BillingScreen extends BorderPane {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final String ALL = "All";

    private final BillingService service;
    private final ObservableList<Invoice> invoices = FXCollections.observableArrayList();
    private final FilteredList<Invoice> shownInvoices = new FilteredList<>(invoices);
    private final TableView<Invoice> invoiceTable = new TableView<>();
    private final TableView<InvoiceItem> itemTable = new TableView<>();
    private final TableView<Payment> paymentTable = new TableView<>();
    private final TextField searchField = new TextField();
    private final ComboBox<String> statusFilter = new ComboBox<>();
    private final TextField amountField = new TextField();
    private final Label detailsTitle = new Label();
    private final Label statusBadge = new Label();
    private final Label issued = new Label();
    private final Label subtotal = new Label();
    private final Label discount = new Label();
    private final Label total = new Label();
    private final Label paid = new Label();
    private final Label balance = new Label();

    public BillingScreen(BillingService service) {
        this.service = service;
        getStyleClass().add("billing-screen");
        setPadding(new Insets(15));
        setTop(buildToolbar());
        SplitPane split = new SplitPane(buildInvoiceList(), buildDetails());
        split.setDividerPositions(0.58);
        setCenter(split);
        for (TableView<?> table : List.of(invoiceTable, itemTable, paymentTable)) {
            Columns.fillWidth(table);
        }
        refresh();
    }

    // Top: title, search and status filter

    private Node buildToolbar() {
        Label title = new Label("Billing");
        title.getStyleClass().add("screen-title");
        searchField.setPromptText("Search patient name or ID");
        searchField.setPrefWidth(220);
        searchField.textProperty().addListener((observable, oldValue, newValue) -> applyFilter());
        statusFilter.getItems().add(ALL);
        for (InvoiceStatus status : InvoiceStatus.values()) {
            statusFilter.getItems().add(status.name());
        }
        statusFilter.setValue(ALL);
        statusFilter.setOnAction(event -> applyFilter());
        Button refresh = new Button("Refresh");
        refresh.setOnAction(event -> refresh());

        HBox toolbar = new HBox(10, title, searchField, statusFilter, refresh);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        toolbar.setPadding(new Insets(0, 0, 10, 0));
        return toolbar;
    }

    // Left: the list of invoices

    private Node buildInvoiceList() {
        // The table shows a filtered + sorted view of all invoices; clicking a header sorts it.
        SortedList<Invoice> sorted = new SortedList<>(shownInvoices);
        sorted.comparatorProperty().bind(invoiceTable.comparatorProperty());
        invoiceTable.setItems(sorted);
        TableColumn<Invoice, String> idColumn = Columns.text("ID", Invoice::getId);
        TableColumn<Invoice, String> statusColumn = Columns.text("Status", invoice -> invoice.getStatus().name());
        idColumn.setMinWidth(75);
        statusColumn.setMinWidth(120);
        invoiceTable.getColumns().addAll(List.of(idColumn,
                Columns.text("Patient", Invoice::getPatientName),
                Columns.text("For", Invoice::getSource),
                Columns.column("Total", Invoice::getTotal, Money::format),
                Columns.column("Balance", Invoice::getBalance, Money::format),
                statusColumn));
        invoiceTable.setPlaceholder(new Label("No invoices to show."));
        invoiceTable.getSelectionModel().selectedItemProperty()
                .addListener((observable, oldValue, selected) -> showDetails(selected));
        return invoiceTable;
    }

    //  Right: the selected invoice and the actions

    private Node buildDetails() {
        TableColumn<InvoiceItem, String> descriptionColumn = Columns.text("Description", InvoiceItem::getDescription);
        descriptionColumn.setPrefWidth(160);  // gets the biggest share of the width
        itemTable.getColumns().addAll(List.of(descriptionColumn,
                Columns.column("Qty", InvoiceItem::getQuantity, String::valueOf),
                Columns.column("Unit price", InvoiceItem::getUnitPrice, Money::format),
                Columns.column("Line total", InvoiceItem::getLineTotal, Money::format)));
        itemTable.setPlaceholder(new Label("No items."));

        paymentTable.getColumns().addAll(List.of(
                Columns.column("Paid at", Payment::getPaidAt, DATE::format),
                Columns.column("Amount", Payment::getAmount, Money::format)));
        paymentTable.setPlaceholder(new Label("No payments yet."));

        GridPane totals = new GridPane();
        totals.setHgap(15);
        totals.setVgap(4);
        totals.addRow(0, new Label("Issued"), issued);
        totals.addRow(1, new Label("Subtotal"), subtotal);
        totals.addRow(2, new Label("Discount"), discount);
        totals.addRow(3, new Label("Total"), total);
        totals.addRow(4, new Label("Paid"), paid);
        totals.addRow(5, new Label("Balance"), balance);

        amountField.setPromptText("Amount");
        Button pay = new Button("Record payment");
        pay.setOnAction(event -> recordPayment());
        Button discountButton = new Button("Apply discount...");
        discountButton.setOnAction(event -> applyDiscount());
        Button serviceButton = new Button("Add service...");
        serviceButton.setOnAction(event -> addServiceCharge());

        VBox details = new VBox(10, new HBox(10, detailsTitle, statusBadge), itemTable, totals,
                new Label("Payment history"), paymentTable,
                new HBox(10, amountField, pay), new HBox(10, discountButton, serviceButton));
        details.setPadding(new Insets(0, 0, 0, 10));
        VBox.setVgrow(itemTable, Priority.ALWAYS);
        VBox.setVgrow(paymentTable, Priority.ALWAYS);
        showDetails(null);
        return details;
    }

    // Actions

    // Scenario 1: invalid payment amount. The text format is checked here; the amount rules
    // (more than zero, not more than the balance, invoice not already paid) belong to the invoice state.
    private void recordPayment() {
        Invoice invoice = requireSelection();
        if (invoice == null) {
            return;
        }
        Optional<BigDecimal> amount = Money.parse(amountField.getText());
        if (amount.isEmpty()) {
            Dialogs.showError("Enter an amount like 150 or 99.50.");
            return;
        }
        // Payments cannot be undone, so ask first.
        if (!Dialogs.confirm("Record a payment of " + Money.format(amount.get()) + " for " + invoice.getId() + "?")) {
            return;
        }
        Result<Invoice> result = service.recordPayment(invoice.getId(), amount.get());
        if (result.isSuccess()) {
            amountField.clear();
        }
        show(result);
    }

    private void applyDiscount() {
        Invoice invoice = requireSelection();
        if (invoice == null) {
            return;
        }
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Apply discount");
        dialog.setHeaderText(invoice.getId() + " - subtotal " + Money.format(invoice.getSubtotal()));
        dialog.setContentText("Discount amount:");
        dialog.showAndWait().ifPresent(text -> {
            Optional<BigDecimal> amount = Money.parse(text);
            if (amount.isEmpty()) {
                Dialogs.showError("Enter an amount like 50 or 12.50.");
            } else {
                show(service.applyDiscount(invoice.getId(), amount.get()));
            }
        });
    }

    private void addServiceCharge() {
        Invoice invoice = requireSelection();
        if (invoice == null) {
            return;
        }
        TextField description = new TextField();
        description.setPromptText("e.g. X-ray");
        TextField amount = new TextField();
        FormDialog dialog = new FormDialog("Add service", "Additional service for " + invoice.getId());
        dialog.addRow("Service", description);
        dialog.addRow("Amount", amount);
        if (!dialog.showAndConfirm()) {
            return;
        }
        Optional<BigDecimal> value = Money.parse(amount.getText());
        if (value.isEmpty()) {
            Dialogs.showError("Enter an amount like 200 or 75.50.");
            return;
        }
        show(service.addServiceCharge(invoice.getId(), description.getText(), value.get()));
    }

    // Helpers

    // Shows the result. After a success the list is reloaded so it shows the saved invoice.
    private void show(Result<Invoice> result) {
        if (result.isSuccess()) {
            Dialogs.showSuccess(result.getMessage());
            refresh();
        } else {
            Dialogs.showError(result.getMessage());
        }
    }

    // Reloads the invoices and selects the same invoice again (after a change it is a new copy).
    private void refresh() {
        Invoice selected = invoiceTable.getSelectionModel().getSelectedItem();
        String selectedId = selected == null ? null : selected.getId();
        invoices.setAll(service.getAllInvoices());
        for (Invoice invoice : invoiceTable.getItems()) {
            if (invoice.getId().equals(selectedId)) {
                invoiceTable.getSelectionModel().select(invoice);
                return;
            }
        }
    }

    private void applyFilter() {
        String text = searchField.getText().trim().toLowerCase(Locale.ROOT);
        String status = statusFilter.getValue();
        shownInvoices.setPredicate(invoice ->
                (ALL.equals(status) || invoice.getStatus().name().equals(status))
                        && (invoice.getPatientName().toLowerCase(Locale.ROOT).contains(text)
                        || invoice.getPatientId().toLowerCase(Locale.ROOT).contains(text)));
    }

    private Invoice requireSelection() {
        Invoice invoice = invoiceTable.getSelectionModel().getSelectedItem();
        if (invoice == null) {
            Dialogs.showError("Select an invoice first.");
        }
        return invoice;
    }

    private void showDetails(Invoice invoice) {
        if (invoice == null) {
            detailsTitle.setText("Select an invoice");
            setStatusBadge(null);
            itemTable.getItems().clear();
            paymentTable.getItems().clear();
            for (Label label : List.of(issued, subtotal, discount, total, paid, balance)) {
                label.setText("-");
            }
            return;
        }
        detailsTitle.setText(invoice.getId() + "  " + invoice.getPatientName() + "  (" + invoice.getSource() + ")");
        setStatusBadge(invoice.getStatus());
        itemTable.getItems().setAll(invoice.getItems());
        paymentTable.getItems().setAll(invoice.getPayments());
        issued.setText(DATE.format(invoice.getIssuedAt()));
        subtotal.setText(Money.format(invoice.getSubtotal()));
        discount.setText(Money.format(invoice.getDiscount()));
        total.setText(Money.format(invoice.getTotal()));
        paid.setText(Money.format(invoice.getAmountPaid()));
        balance.setText(Money.format(invoice.getBalance()));
    }

    // Status indicator.
    private void setStatusBadge(InvoiceStatus status) {
        statusBadge.getStyleClass().removeIf(styleClass -> styleClass.startsWith("status-"));
        if (status == null) {
            statusBadge.setText("");
            return;
        }
        statusBadge.setText(status.name());
        statusBadge.getStyleClass().add("status-" + status.name().toLowerCase(Locale.ROOT).replace('_', '-'));
    }
}