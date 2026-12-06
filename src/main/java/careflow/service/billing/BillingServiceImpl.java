package careflow.service.billing;

import careflow.model.billing.Invoice;
import careflow.model.billing.InvoiceItem;
import careflow.storage.Repository;
import careflow.util.Result;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

// Business logic , (billing and payments).

public class BillingServiceImpl implements BillingService, InvoiceCreator {

    private static final String ID_PREFIX = "INV-";

    private final Repository<Invoice> invoices;

    // The repository is passed in, not created here (Dependency Inversion), so tests can give a fake storage.
    public BillingServiceImpl(Repository<Invoice> invoices) {
        this.invoices = invoices;
    }

    //InvoiceCreator: used by the visit listener and the pharmacy

    @Override
    public synchronized Result<Invoice> createInvoice(String patientId, String patientName, String source,
                                                      List<InvoiceItem> items) {
        if (patientId == null || patientId.isBlank()) {
            return Result.fail("The invoice has no patient.");
        }
        if (items == null || items.isEmpty()) {
            return Result.fail("The invoice has no items.");
        }
        Invoice invoice = new Invoice(invoices.nextId(ID_PREFIX), patientId, patientName, source, items);
        return invoices.saveChange(Result.ok(invoice, "Invoice " + invoice.getId() + " was created."));
    }

    //  BillingService: used by the accountant's screen

    @Override
    public synchronized List<Invoice> getAllInvoices() {
        return invoices.findAll();
    }

    @Override
    public synchronized List<Invoice> getInvoicesForPatient(String patientId) {
        return invoices.findWhere(invoice -> invoice.getPatientId().equals(patientId));
    }

    @Override
    public synchronized Result<Invoice> recordPayment(String invoiceId, BigDecimal amount) {
        return change(invoiceId, invoice -> invoice.pay(amount));
    }

    @Override
    public synchronized Result<Invoice> applyDiscount(String invoiceId, BigDecimal amount) {
        return change(invoiceId, invoice -> invoice.applyDiscount(amount));
    }

    @Override
    public synchronized Result<Invoice> addServiceCharge(String invoiceId, String description, BigDecimal amount) {
        if (description == null || description.isBlank()) {
            return Result.fail("Enter a description for the service.");
        }
        if (amount == null || amount.signum() <= 0) {
            return Result.fail("The service amount must be greater than zero.");
        }
        return change(invoiceId, invoice -> invoice.addItem(new InvoiceItem(description.trim(), 1, amount)));
    }

    // Runs one change on a COPY of the invoice, then saves it.
    // The stored invoice is replaced only if the change is allowed AND the file was saved.
    private Result<Invoice> change(String invoiceId, Function<Invoice, Result<Invoice>> action) {
        Optional<Invoice> found = invoices.findById(invoiceId);
        if (found.isEmpty()) {
            return Result.fail("Invoice " + invoiceId + " was not found.");
        }
        return invoices.saveChange(action.apply(found.get().copy()));
    }
}
