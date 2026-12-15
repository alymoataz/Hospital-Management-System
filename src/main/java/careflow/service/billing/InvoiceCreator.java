package careflow.service.billing;

import careflow.model.billing.Invoice;
import careflow.model.billing.InvoiceItem;

import java.util.List;

// The only billing action that the pharmacy and the visit listener need (Interface Segregation):
// they can create invoices, but they can't take payments.
public interface InvoiceCreator {

    // Creates and saves a new UNPAID invoice.
    // Throws BillingException if the data is invalid or saving fails.
    Invoice createInvoice(String patientId, String description, List<InvoiceItem> items);
}