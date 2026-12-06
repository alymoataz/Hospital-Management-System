package careflow.service.billing;

import careflow.model.billing.Invoice;
import careflow.util.Result;

import java.math.BigDecimal;
import java.util.List;


public interface BillingService {

    List<Invoice> getAllInvoices();


    List<Invoice> getInvoicesForPatient(String patientId);

    Result<Invoice> recordPayment(String invoiceId, BigDecimal amount);

    Result<Invoice> applyDiscount(String invoiceId, BigDecimal amount);

    // Additional services (ex. X-ray) added to an open invoice.
    Result<Invoice> addServiceCharge(String invoiceId, String description, BigDecimal amount);
}
