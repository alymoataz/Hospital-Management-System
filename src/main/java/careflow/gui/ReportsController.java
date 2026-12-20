package careflow.gui;

import careflow.model.billing.Invoice;
import careflow.model.billing.Money;
import careflow.model.pharmacy.Medication;
import careflow.model.pharmacy.PharmacyPrescription;
import careflow.service.ReportService;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

public class ReportsController {

    @FXML private Label collectedLabel;
    @FXML private Label outstandingLabel;

    @FXML private TableView<Invoice> invoiceTable;
    @FXML private TableColumn<Invoice, String> invIdColumn;
    @FXML private TableColumn<Invoice, String> invPatientColumn;
    @FXML private TableColumn<Invoice, String> invDescColumn;
    @FXML private TableColumn<Invoice, String> invTotalColumn;
    @FXML private TableColumn<Invoice, String> invPaidColumn;
    @FXML private TableColumn<Invoice, String> invBalanceColumn;
    @FXML private TableColumn<Invoice, String> invStatusColumn;

    @FXML private TableView<Medication> lowStockTable;
    @FXML private TableColumn<Medication, String> medIdColumn;
    @FXML private TableColumn<Medication, String> medNameColumn;
    @FXML private TableColumn<Medication, String> medStockColumn;
    @FXML private TableColumn<Medication, String> medReorderColumn;
    @FXML private TableColumn<Medication, String> medPriceColumn;

    @FXML private TableView<PharmacyPrescription> pendingRxTable;
    @FXML private TableColumn<PharmacyPrescription, String> rxIdColumn;
    @FXML private TableColumn<PharmacyPrescription, String> rxPatientColumn;
    @FXML private TableColumn<PharmacyPrescription, String> rxDoctorColumn;
    @FXML private TableColumn<PharmacyPrescription, String> rxCountColumn;

    private ReportService reportService;

    @FXML
    private void initialize() {
        invoiceTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        lowStockTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        pendingRxTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);

        invIdColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getId()));
        invPatientColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPatientId()));
        invDescColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDescription()));
        invTotalColumn.setCellValueFactory(c -> new SimpleStringProperty(Money.format(c.getValue().getTotal())));
        invPaidColumn.setCellValueFactory(c -> new SimpleStringProperty(Money.format(c.getValue().getAmountPaid())));
        invBalanceColumn.setCellValueFactory(c -> new SimpleStringProperty(Money.format(c.getValue().getBalance())));
        invStatusColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatus().toString()));

        medIdColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getId()));
        medNameColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));
        medStockColumn.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getStock())));
        medReorderColumn.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getReorderLevel())));
        medPriceColumn.setCellValueFactory(c -> new SimpleStringProperty(Money.format(c.getValue().getUnitPrice())));

        rxIdColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getId()));
        rxPatientColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPatientId()));
        rxDoctorColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDoctorId()));
        rxCountColumn.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getItems().size())));

        Label emptyInv = new Label("No invoices recorded yet.");
        emptyInv.getStyleClass().add("empty-state");
        invoiceTable.setPlaceholder(emptyInv);

        Label emptyMed = new Label("No low stock medications.");
        emptyMed.getStyleClass().add("empty-state");
        lowStockTable.setPlaceholder(emptyMed);

        Label emptyRx = new Label("No pending prescriptions.");
        emptyRx.getStyleClass().add("empty-state");
        pendingRxTable.setPlaceholder(emptyRx);
    }

    public void setServices(ReportService reportService) {
        this.reportService = reportService;
        handleRefresh();
    }

    @FXML
    private void handleRefresh() {
        if (reportService == null) return;
        reportService.syncModules();

        collectedLabel.setText(reportService.getFormattedCollected());
        outstandingLabel.setText(reportService.getFormattedOutstanding());

        invoiceTable.getItems().setAll(reportService.getAllInvoices());
        lowStockTable.getItems().setAll(reportService.getLowStockMedications());
        pendingRxTable.getItems().setAll(reportService.getPendingPrescriptions());
    }
}