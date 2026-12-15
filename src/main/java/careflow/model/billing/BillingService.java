package careflow.model.billing;

import careflow.model.billing.Invoice;
import careflow.model.billing.Payment;
import careflow.service.billing.InvoiceCreator;

import java.math.BigDecimal;
import java.util.List;

// Everything the billing screen (and the dashboard reports) can do with invoices.
// Every method that changes an invoice also saves it. If saving fails, the change is undone
// and a BillingException explains what happened.
public interface BillingService extends InvoiceCreator {

    List<Invoice> getAllInvoices();

    List<Invoice> getInvoicesForPatient(String patientId);

    Invoice getInvoice(String invoiceId);

    // Full or partial payment.
    Invoice recordPayment(String invoiceId, BigDecimal amount);

    // Pays everything that is left on the invoice.
    Invoice payFullBalance(String invoiceId);

    Invoice applyDiscount(String invoiceId, BigDecimal amount);

    Invoice addCharge(String invoiceId, String description, int quantity, BigDecimal unitPrice);

    // What the patient still owes on all their invoices.
    BigDecimal getPatientBalance(String patientId);

    // Every payment the patient made, oldest first.
    List<Payment> getPaymentHistory(String patientId);

    // For the dashboard reports.
    BigDecimal getTotalCollected();

    BigDecimal getTotalOutstanding();
}