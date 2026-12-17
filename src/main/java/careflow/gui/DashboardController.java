package careflow.gui;

import careflow.model.QueueEntry;
import careflow.model.User;
import careflow.model.pharmacy.Medication;
import careflow.service.ReportService;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

public class DashboardController {

    @FXML private Label welcomeLabel;
    @FXML private Label waitingValue;
    @FXML private Label activeConsultValue;
    @FXML private Label pendingRxValue;
    @FXML private Label collectedValue;
    @FXML private Label outstandingValue;
    @FXML private Label lowStockValue;

    @FXML private TableView<Medication> lowStockTable;
    @FXML private TableColumn<Medication, String> stockMedColumn;
    @FXML private TableColumn<Medication, String> stockQtyColumn;
    @FXML private TableColumn<Medication, String> stockReorderColumn;

    @FXML private TableView<QueueEntry> queueTable;
    @FXML private TableColumn<QueueEntry, String> queueTokenColumn;
    @FXML private TableColumn<QueueEntry, String> queuePatientColumn;
    @FXML private TableColumn<QueueEntry, String> queueStatusColumn;

    private ReportService reportService;
    private User currentUser;

    @FXML
    private void initialize() {
        lowStockTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        queueTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);

        stockMedColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getName()));
        stockQtyColumn.setCellValueFactory(cell -> new SimpleStringProperty(String.valueOf(cell.getValue().getStock())));
        stockReorderColumn.setCellValueFactory(cell -> new SimpleStringProperty(String.valueOf(cell.getValue().getReorderLevel())));

        queueTokenColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getToken()));
        queuePatientColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getPatientId()));
        queueStatusColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getStatus().toString()));

        Label emptyStock = new Label("All medications are sufficiently stocked.");
        emptyStock.getStyleClass().add("empty-state");
        lowStockTable.setPlaceholder(emptyStock);

        Label emptyQueue = new Label("Queue is currently empty.");
        emptyQueue.getStyleClass().add("empty-state");
        queueTable.setPlaceholder(emptyQueue);
    }

    public void setServices(ReportService reportService, User currentUser) {
        this.reportService = reportService;
        this.currentUser = currentUser;
        welcomeLabel.setText("Welcome back, " + currentUser.getUsername());
        handleRefresh();
    }

    @FXML
    private void handleRefresh() {
        if (reportService == null) return;
        reportService.syncModules();

        waitingValue.setText(String.valueOf(reportService.getWaitingPatientsCount()));
        activeConsultValue.setText(String.valueOf(reportService.getActiveConsultationsCount()));
        pendingRxValue.setText(String.valueOf(reportService.getPendingPrescriptionsCount()));
        collectedValue.setText(reportService.getFormattedCollected());
        outstandingValue.setText(reportService.getFormattedOutstanding());
        lowStockValue.setText(String.valueOf(reportService.getLowStockCount()));

        lowStockTable.getItems().setAll(reportService.getLowStockMedications());
        queueTable.getItems().setAll(reportService.getCurrentQueue());
    }
}