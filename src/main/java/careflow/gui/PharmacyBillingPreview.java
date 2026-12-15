package careflow.gui;

import careflow.model.pharmacy.PharmacyPrescription;
import careflow.service.billing.BillingServiceImpl;
import careflow.service.billing.VisitInvoiceListener;
import careflow.service.pharmacy.PharmacyServiceImpl;
import careflow.storage.PharmacyBillingFileStore;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;

// Opens the Pharmacy and Billing screens with sample data, so you can try them before
// the main menu links to them. It saves to a temporary folder, so real data is never touched.
// It is in the test folder, so it is not part of the app.
// Run it in IntelliJ: right-click this file -> Run 'PharmacyBillingPreview.main()'.
public class PharmacyBillingPreview {

    public static void main(String[] args) {
        Application.launch(PreviewApp.class, args);
    }

    public static class PreviewApp extends Application {

        @Override
        public void start(Stage stage) throws Exception {
            Path folder = Files.createTempDirectory("careflow-pharmacy-billing-preview");
            BillingServiceImpl billing = new BillingServiceImpl(
                    new PharmacyBillingFileStore<>(folder.resolve("invoices.ser")));
            PharmacyServiceImpl pharmacy = new PharmacyServiceImpl(
                    new PharmacyBillingFileStore<>(folder.resolve("medications.ser")),
                    new PharmacyBillingFileStore<>(folder.resolve("prescriptions.ser")),
                    billing);

            // Sample inventory
            pharmacy.addMedication("Paracetamol 500mg", new BigDecimal("2.50"), 200, 50);
            pharmacy.addMedication("Amoxicillin 500mg", new BigDecimal("6.00"), 10, 20);
            pharmacy.addMedication("Ibuprofen 400mg", new BigDecimal("3.25"), 0, 30);

            // What Person 3 sends after two consultations
            pharmacy.receivePrescription(new PharmacyPrescription.Builder("RX-1", "P-1", "D-1")
                    .visitId("V-1")
                    .addItem("Paracetamol 500mg", 20, "1 tablet every 6 hours")
                    .build());
            pharmacy.receivePrescription(new PharmacyPrescription.Builder("RX-2", "P-2", "D-1")
                    .visitId("V-2")
                    .addItem("Amoxicillin 500mg", 21, "1 capsule every 8 hours")
                    .addItem("Ibuprofen 400mg", 10, "after meals")
                    .build());

            // What happens when Person 3 announces "visit finished"
            VisitInvoiceListener visitBilling = new VisitInvoiceListener(billing);
            visitBilling.onVisitFinished("V-1", "P-1", "D-1");
            visitBilling.onVisitFinished("V-2", "P-2", "D-1");

            PharmacyScreen pharmacyScreen = new PharmacyScreen(pharmacy);
            BillingScreen billingScreen = new BillingScreen(billing);
            Tab pharmacyTab = new Tab("Pharmacy", pharmacyScreen);
            Tab billingTab = new Tab("Billing", billingScreen);
            pharmacyTab.setOnSelectionChanged(e -> pharmacyScreen.refresh());
            billingTab.setOnSelectionChanged(e -> billingScreen.refresh());
            TabPane tabs = new TabPane(pharmacyTab, billingTab);
            tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

            stage.setTitle("CareFlow - Pharmacy and Billing preview");
            stage.setScene(new Scene(tabs, 1100, 720));
            stage.show();
        }
    }
}