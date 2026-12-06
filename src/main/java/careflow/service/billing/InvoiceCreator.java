package careflow.service.billing;

import careflow.model.billing.Invoice;
import careflow.model.billing.InvoiceItem;
import careflow.util.Result;

import java.util.List;

// Used by other parts of the system to bill a patient: the visit listener (consultation fee)
// and the pharmacy (dispensed medication).
// Small on purpose (Interface Segregation): they need to create invoices, not to take payments.
public interface InvoiceCreator {

    Result<Invoice> createInvoice(String patientId, String patientName, String source, List<InvoiceItem> items);
}
