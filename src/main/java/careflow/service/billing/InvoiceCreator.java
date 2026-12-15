package careflow.service.billing;

import careflow.model.billing.Invoice;
import careflow.model.billing.InvoiceItem;

import java.util.List;

// The only billing actions that the pharmacy and the visit listener need (Interface Segregation):
// they can create invoices, but they can't take payments.
public interface InvoiceCreator {

    // Creates and saves a new UNPAID invoice. The reference is what it bills, e.g. "CON-3" or "PRE-2".
    // Throws BillingException if the data is invalid, the reference already has an invoice, or saving fails.
    Invoice createInvoice(String patientId, String reference, String description, List<InvoiceItem> items);

    // True when the visit or prescription with this reference already has an invoice.
    boolean hasInvoiceFor(String reference);
}