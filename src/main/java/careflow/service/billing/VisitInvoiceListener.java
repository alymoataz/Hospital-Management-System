package careflow.service.billing;

import careflow.model.billing.BillingException;
import careflow.model.billing.Invoice;
import careflow.model.billing.InvoiceItem;

import java.math.BigDecimal;
import java.util.List;

// Observer pattern (behavioral), the observer side.
// Handoff: Person 3's consultation module announces "visit finished" to everything registered with it.
// This class is billing's reaction to that announcement: it creates the consultation invoice.
// It takes plain values (IDs and fee), so it doesn't depend on any of Person 3's classes.
public class VisitInvoiceListener {

    // Used when the visit doesn't come with its own fee.
    public static final BigDecimal DEFAULT_CONSULTATION_FEE = new BigDecimal("300.00");

    private final InvoiceCreator invoiceCreator;

    public VisitInvoiceListener(InvoiceCreator invoiceCreator) {
        if (invoiceCreator == null) {
            throw new IllegalArgumentException("invoiceCreator is required");
        }
        this.invoiceCreator = invoiceCreator;
    }

    public Invoice onVisitFinished(String visitId, String patientId, String doctorId) {
        return onVisitFinished(visitId, patientId, doctorId, DEFAULT_CONSULTATION_FEE);
    }

    public Invoice onVisitFinished(String visitId, String patientId, String doctorId, BigDecimal fee) {
        // Invalid data from another module gives a clear message instead of a crash.
        if (patientId == null || patientId.isBlank()) {
            throw new BillingException("Visit " + text(visitId) + " has no patient, so it can't be billed.");
        }
        if (fee == null || fee.signum() <= 0) {
            throw new BillingException("The consultation fee must be greater than zero.");
        }
        String description = text(visitId).isEmpty() ? "Consultation" : "Consultation (visit " + text(visitId) + ")";
        String line = text(doctorId).isEmpty() ? "Consultation fee" : "Consultation fee (doctor " + text(doctorId) + ")";
        return invoiceCreator.createInvoice(patientId, description, List.of(new InvoiceItem(line, 1, fee)));
    }

    private static String text(String value) {
        return value == null ? "" : value.trim();
    }
}