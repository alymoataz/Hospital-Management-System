package careflow.service.billing;

import careflow.model.billing.BillingException;
import careflow.model.billing.Invoice;
import careflow.model.billing.InvoiceItem;
import careflow.model.billing.Money;
import careflow.model.billing.Payment;
import careflow.storage.PharmacyBillingFileStore;
import careflow.storage.PharmacyBillingStore;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;

// Billing (Module 7): invoices, full or partial payments, payment history and balances.
public class BillingServiceImpl implements BillingService {

    // Where invoices are saved when the app runs. No other module uses this file name.
    public static final Path DEFAULT_FILE = Path.of("data", "billing_invoices.ser");

    private static final String ID_PREFIX = "INV-";

    private final PharmacyBillingStore<Invoice> store;
    private List<Invoice> invoices;

    // Loads the saved invoices. Throws BillingException with a clear message if the file can't be read.
    public BillingServiceImpl(PharmacyBillingStore<Invoice> store) {
        this.store = Objects.requireNonNull(store);
        try {
            this.invoices = new ArrayList<>(store.loadAll());
        } catch (IOException e) {
            throw new BillingException("The invoices could not be loaded: " + e.getMessage());
        }
    }

    // A ready-made service that saves to data/billing_invoices.ser.
    public static BillingServiceImpl openDefault() {
        return new BillingServiceImpl(new PharmacyBillingFileStore<>(DEFAULT_FILE));
    }

    @Override
    public Invoice createInvoice(String patientId, String description, List<InvoiceItem> items) {
        Invoice invoice = new Invoice(nextId(), patientId, description, items);
        List<Invoice> updated = new ArrayList<>(invoices);
        updated.add(invoice);
        save(updated);
        invoices = updated;
        return invoice.copy();
    }

    @Override
    public List<Invoice> getAllInvoices() {
        List<Invoice> result = new ArrayList<>();
        for (Invoice invoice : invoices) {
            result.add(invoice.copy());
        }
        return result;
    }

    @Override
    public List<Invoice> getInvoicesForPatient(String patientId) {
        List<Invoice> result = new ArrayList<>();
        for (Invoice invoice : invoices) {
            if (samePatient(invoice, patientId)) {
                result.add(invoice.copy());
            }
        }
        return result;
    }

    @Override
    public Invoice getInvoice(String invoiceId) {
        return find(invoiceId).copy();
    }

    @Override
    public Invoice recordPayment(String invoiceId, BigDecimal amount) {
        return change(invoiceId, invoice -> invoice.pay(amount));
    }

    @Override
    public Invoice payFullBalance(String invoiceId) {
        return change(invoiceId, invoice -> invoice.pay(invoice.getBalance()));
    }

    @Override
    public Invoice applyDiscount(String invoiceId, BigDecimal amount) {
        return change(invoiceId, invoice -> invoice.applyDiscount(amount));
    }

    @Override
    public Invoice addCharge(String invoiceId, String description, int quantity, BigDecimal unitPrice) {
        return change(invoiceId, invoice -> invoice.addItem(new InvoiceItem(description, quantity, unitPrice)));
    }

    @Override
    public BigDecimal getPatientBalance(String patientId) {
        BigDecimal sum = Money.ZERO;
        for (Invoice invoice : invoices) {
            if (samePatient(invoice, patientId)) {
                sum = sum.add(invoice.getBalance());
            }
        }
        return sum;
    }

    @Override
    public List<Payment> getPaymentHistory(String patientId) {
        List<Payment> history = new ArrayList<>();
        for (Invoice invoice : invoices) {
            if (samePatient(invoice, patientId)) {
                history.addAll(invoice.getPayments());
            }
        }
        history.sort(Comparator.comparing(Payment::getPaidAt));
        return history;
    }

    @Override
    public BigDecimal getTotalCollected() {
        BigDecimal sum = Money.ZERO;
        for (Invoice invoice : invoices) {
            sum = sum.add(invoice.getAmountPaid());
        }
        return sum;
    }

    @Override
    public BigDecimal getTotalOutstanding() {
        BigDecimal sum = Money.ZERO;
        for (Invoice invoice : invoices) {
            sum = sum.add(invoice.getBalance());
        }
        return sum;
    }

    // Changes a copy of the invoice and keeps the copy only if saving works.
    // If the save fails, the list in memory was never touched, so the change is undone.
    private Invoice change(String invoiceId, Consumer<Invoice> action) {
        Invoice original = find(invoiceId);
        Invoice changed = original.copy();
        action.accept(changed);                  // the State pattern rules run here
        List<Invoice> updated = new ArrayList<>(invoices);
        updated.set(invoices.indexOf(original), changed);
        save(updated);
        invoices = updated;
        return changed.copy();
    }

    private void save(List<Invoice> updated) {
        try {
            store.saveAll(updated);
        } catch (IOException e) {
            throw new BillingException("The change was not saved, so it was undone. " + e.getMessage());
        }
    }

    private Invoice find(String invoiceId) {
        if (invoiceId == null || invoiceId.isBlank()) {
            throw new BillingException("Choose an invoice first.");
        }
        for (Invoice invoice : invoices) {
            if (invoice.getId().equalsIgnoreCase(invoiceId.trim())) {
                return invoice;
            }
        }
        throw new BillingException("Invoice " + invoiceId.trim() + " was not found.");
    }

    private static boolean samePatient(Invoice invoice, String patientId) {
        return patientId != null && invoice.getPatientId().equalsIgnoreCase(patientId.trim());
    }

    // Next free number: INV-0001, INV-0002, ...
    private String nextId() {
        int highest = 0;
        for (Invoice invoice : invoices) {
            try {
                highest = Math.max(highest, Integer.parseInt(invoice.getId().substring(ID_PREFIX.length())));
            } catch (RuntimeException ignored) {
                // an ID in another format doesn't count
            }
        }
        return String.format(Locale.ROOT, "%s%04d", ID_PREFIX, highest + 1);
    }
}