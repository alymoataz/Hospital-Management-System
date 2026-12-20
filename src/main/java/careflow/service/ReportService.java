package careflow.service;

import careflow.model.QueueEntry;
import careflow.model.QueueStatus;
import careflow.model.User;
import careflow.model.billing.Invoice;
import careflow.model.billing.Money;
import careflow.model.pharmacy.Medication;
import careflow.model.pharmacy.PharmacyPrescription;
import careflow.service.billing.BillingService;
import careflow.service.pharmacy.PharmacyService;

import java.math.BigDecimal;
import java.util.List;

// Facade pattern (structural): hides all subsystem services behind one clean API
// for the Overview Dashboard and Reports screens.
public class ReportService {

    private final UserService userService;
    private final QueueService queueService;
    private final PharmacyService pharmacyService;
    private final BillingService billingService;

    public ReportService(UserService userService,
                         QueueService queueService,
                         PharmacyService pharmacyService,
                         BillingService billingService) {
        this.userService = userService;
        this.queueService = queueService;
        this.pharmacyService = pharmacyService;
        this.billingService = billingService;
    }

    // Pulls any newly finished visits into Pharmacy/Billing before reading metrics
    public void syncModules() {
        PharmacyBillingModule.importFinishedVisits();
    }

    // ---------------- Dashboard KPI Counts ----------------

    public int getTotalUsers(User currentUser) {
        try {
            return userService.getAllUsers(currentUser).size();
        } catch (Exception e) {
            return 0;
        }
    }

    public long getWaitingPatientsCount() {
        return queueService.getQueue().stream()
                .filter(e -> e.getStatus() == QueueStatus.WAITING)
                .count();
    }

    public long getActiveConsultationsCount() {
        return queueService.getQueue().stream()
                .filter(e -> e.getStatus() == QueueStatus.IN_CONSULTATION)
                .count();
    }

    public long getPendingPrescriptionsCount() {
        return pharmacyService.getPendingPrescriptions().size();
    }

    public int getLowStockCount() {
        return pharmacyService.getLowStockMedications().size();
    }

    // ---------------- Financial Metrics ----------------

    public BigDecimal getTotalCollected() {
        return billingService.getTotalCollected();
    }

    public BigDecimal getTotalOutstanding() {
        return billingService.getTotalOutstanding();
    }

    public String getFormattedCollected() {
        return Money.format(getTotalCollected());
    }

    public String getFormattedOutstanding() {
        return Money.format(getTotalOutstanding());
    }

    // ---------------- Report Data Lists ----------------

    public List<Invoice> getAllInvoices() {
        return billingService.getAllInvoices();
    }

    public List<Medication> getLowStockMedications() {
        return pharmacyService.getLowStockMedications();
    }

    public List<PharmacyPrescription> getPendingPrescriptions() {
        return pharmacyService.getPendingPrescriptions();
    }

    public List<QueueEntry> getCurrentQueue() {
        return queueService.getQueue();
    }
}