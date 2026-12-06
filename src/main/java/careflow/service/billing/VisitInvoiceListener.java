package careflow.service.billing;

import careflow.model.billing.Invoice;
import careflow.model.billing.InvoiceItem;
import careflow.service.VisitFinishedEvent;
import careflow.service.VisitFinishedListener;
import careflow.util.Result;

import java.math.BigDecimal;
import java.util.List;

// Observer pattern (behavioral)
public class VisitInvoiceListener implements VisitFinishedListener {

    private final InvoiceCreator invoiceCreator;

    public VisitInvoiceListener(InvoiceCreator invoiceCreator) {
        this.invoiceCreator = invoiceCreator;
    }

    @Override
    public void onVisitFinished(VisitFinishedEvent event) {
        // Scenario 2: invalid data received from another module.
        BigDecimal fee = event.getConsultationFee();
        if (fee == null || fee.signum() < 0) {
            throw new BillingException("Visit " + event.getVisitId() + " has an invalid consultation fee.");
        }
        InvoiceItem consultation = new InvoiceItem("Consultation - Dr. " + event.getDoctorName(), 1, fee);
        Result<Invoice> result = invoiceCreator.createInvoice(event.getPatientId(), event.getPatientName(),
                "Visit " + event.getVisitId(), List.of(consultation));
        if (!result.isSuccess()) {
            // P3 catches this around its notify call and shows the message to the doctor.
            throw new BillingException("Visit " + event.getVisitId() + " could not be billed: " + result.getMessage());
        }
    }
}
