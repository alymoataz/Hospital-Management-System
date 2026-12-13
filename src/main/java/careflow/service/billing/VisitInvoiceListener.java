package careflow.service.billing;

import careflow.model.billing.Invoice;
import careflow.model.billing.InvoiceItem;
import careflow.util.Result;
import careflow.util.VisitFinishedEvent;
import careflow.util.VisitFinishedListener;

import java.math.BigDecimal;
import java.util.List;

// Observer pattern (behavioral)
public class VisitInvoiceListener implements VisitFinishedListener {

    // The visit event has no fee yet, so every consultation is billed at this fee.
    private static final BigDecimal CONSULTATION_FEE = new BigDecimal("300.00");

    private final InvoiceCreator invoiceCreator;

    public VisitInvoiceListener(InvoiceCreator invoiceCreator) {
        this.invoiceCreator = invoiceCreator;
    }

    @Override
    public void onVisitFinished(VisitFinishedEvent event) {
        // Scenario 2: invalid data received from another module.
        if (event.getPatientId() == null || event.getPatientId().isBlank()) {
            throw new BillingException("Visit " + event.getConsultationId() + " has no patient.");
        }
        InvoiceItem consultation = new InvoiceItem("Consultation - Dr. " + event.getDoctorId(), 1, CONSULTATION_FEE);
        Result<Invoice> result = invoiceCreator.createInvoice(event.getPatientId(), event.getPatientId(),
                "Visit " + event.getConsultationId(), List.of(consultation));
        if (!result.isSuccess()) {
            throw new BillingException("Visit " + event.getConsultationId() + " could not be billed: " + result.getMessage());
        }
    }
}