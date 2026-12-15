package careflow.service;

import careflow.service.billing.BillingService;
import careflow.service.billing.BillingServiceImpl;
import careflow.service.billing.VisitInvoiceListener;
import careflow.service.pharmacy.PharmacyService;
import careflow.service.pharmacy.PharmacyServiceImpl;

import java.util.List;

// Person 4's services, created once and shared by the Pharmacy screen, the Billing screen and the reports,
// so they all work on the same data. They save through the team's FileHandler.
// Nothing in the app has to set this up: it starts by itself the first time it is used.
public final class PharmacyBillingModule {

    private static BillingServiceImpl billing;
    private static PharmacyServiceImpl pharmacy;
    private static PharmacyBillingHandoff handoff;

    private PharmacyBillingModule() {
        // only static methods
    }

    public static synchronized BillingService billing() {
        start();
        return billing;
    }

    public static synchronized PharmacyService pharmacy() {
        start();
        return pharmacy;
    }

    // Brings in the visits that Person 3 finished since last time (their invoices and prescriptions).
    // Returns what went wrong, if anything.
    public static synchronized List<String> importFinishedVisits() {
        start();
        return handoff.importFinishedVisits();
    }

    // Throws PharmacyException or BillingException if a saved file can't be read.
    // Nothing is kept in that case, so the next call tries again.
    private static void start() {
        if (handoff != null) {
            return;
        }
        BillingServiceImpl newBilling = BillingServiceImpl.openDefault();
        PharmacyServiceImpl newPharmacy = PharmacyServiceImpl.openDefault(newBilling);
        billing = newBilling;
        pharmacy = newPharmacy;
        handoff = PharmacyBillingHandoff.fromSavedConsultations(newPharmacy, new VisitInvoiceListener(newBilling));
    }
}