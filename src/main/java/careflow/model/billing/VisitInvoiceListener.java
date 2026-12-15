package careflow.model.billing;

import careflow.model.billing.BillingException;
import careflow.model.billing.Invoice;
import careflow.model.billing.InvoiceItem;
import careflow.service.billing.InvoiceCreator;
import careflow.util.VisitFinishedEvent;
import careflow.util.VisitFinishedListener;

import java.math.BigDecimal;
import java.util.List;

// Observer pattern (behavioral), the observer side.
// Person 3's consultation module announces a finished visit with a VisitFinishedEvent
// (their VisitNotifier is the subject). This listener is billing's reaction to that event:
// it creates the consultation invoice. A visit is never billed twice.
public class VisitInvoiceListener implements VisitFinishedListener {

    // The fee for one consultation.
    public static final BigDecimal CONSULTATION_FEE = new BigDecimal("300.00");

    private final careflow.service.billing.InvoiceCreator billing;

    public VisitInvoiceListener(InvoiceCreator billing) {
        if (billing == null) {
            throw new IllegalArgumentException("billing is required");
        }
        this.billing = billing;
    }

    @Override
    public void onVisitFinished(VisitFinishedEvent event) {
        if (event == null) {
            throw new BillingException("No visit was given.");
        }
        billVisit(event.getConsultationId(), event.getPatientId(), event.getDoctorId(), CONSULTATION_FEE);
    }

    // Creates the visit's invoice and returns it, or returns null when the visit already has one.
    // Invalid data from another module gives a clear message instead of a crash.
    public Invoice billVisit(String consultationId, String patientId, String doctorId, BigDecimal fee) {
        if (consultationId == null || consultationId.isBlank()) {
            throw new BillingException("The visit has no consultation ID, so it can't be billed.");
        }
        if (patientId == null || patientId.isBlank()) {
            throw new BillingException("Visit " + consultationId.trim() + " has no patient, so it can't be billed.");
        }
        if (fee == null || fee.signum() <= 0) {
            throw new BillingException("The consultation fee must be greater than zero.");
        }
        if (billing.hasInvoiceFor(consultationId)) {
            return null;
        }
        String line = (doctorId == null || doctorId.isBlank())
                ? "Consultation fee"
                : "Consultation fee (doctor " + doctorId.trim() + ")";
        return billing.createInvoice(patientId, consultationId, "Consultation (visit " + consultationId.trim() + ")",
                List.of(new InvoiceItem(line, 1, fee)));
    }
}