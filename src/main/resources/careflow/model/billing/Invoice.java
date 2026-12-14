package careflow.model.billing;

import careflow.model.Identifiable;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// An invoice for one patient.
// This is the "context" of the State pattern: pay, applyDiscount and addItem are passed
// to the state of the current status, and that state decides what is allowed and what comes next.
public class Invoice implements Identifiable {

    private static final long serialVersionUID = 1L;

    private String id;
    private final String patientId;
    private final String reference;     // what it bills: a visit ("CON-3") or a prescription ("PRE-2")
    private final String description;   // shown on screen, e.g. "Consultation (visit CON-3)"
    private final LocalDateTime createdAt;
    private final List<InvoiceItem> items;
    private final List<Payment> payments;
    private BigDecimal discount;
    private InvoiceStatus status;

    public Invoice(String id, String patientId, String reference, String description, List<InvoiceItem> items) {
        if (id == null || id.isBlank()) {
            throw new BillingException("Invoice ID is missing.");
        }
        if (patientId == null || patientId.isBlank()) {
            throw new BillingException("An invoice needs a patient ID.");
        }
        if (items == null || items.isEmpty()) {
            throw new BillingException("An invoice needs at least one item.");
        }
        for (InvoiceItem item : items) {
            if (item == null) {
                throw new BillingException("An invoice item is missing.");
            }
        }
        this.id = id.trim();
        this.patientId = patientId.trim();
        this.reference = reference == null ? "" : reference.trim();
        this.description = (description == null || description.isBlank()) ? "Invoice" : description.trim();
        this.createdAt = LocalDateTime.now();
        this.items = new ArrayList<>(items);
        this.payments = new ArrayList<>();
        this.discount = Money.ZERO;
        this.status = InvoiceStatus.UNPAID;
        if (sumOf(this.items).signum() <= 0) {
            throw new BillingException("Invoice total must be greater than zero.");
        }
    }

    // Used by copy().
    private Invoice(Invoice other) {
        this.id = other.id;
        this.patientId = other.patientId;
        this.reference = other.reference;
        this.description = other.description;
        this.createdAt = other.createdAt;
        this.items = new ArrayList<>(other.items);
        this.payments = new ArrayList<>(other.payments);
        this.discount = other.discount;
        this.status = other.status;
    }

    // ---- Actions: the state of the current status decides (State pattern) ----

    public void pay(BigDecimal amount) {
        status.state().pay(this, amount);
    }

    public void applyDiscount(BigDecimal amount) {
        status.state().applyDiscount(this, amount);
    }

    public void addItem(InvoiceItem item) {
        if (item == null) {
            throw new BillingException("No item was given.");
        }
        status.state().addItem(this, item);
    }

    // ---- Used only by the state classes (same package) ----

    void addItemDirectly(InvoiceItem item) {
        items.add(item);
    }

    void addDiscountDirectly(BigDecimal amount) {
        discount = discount.add(amount);
    }

    void addPaymentDirectly(Payment payment) {
        payments.add(payment);
    }

    void changeStatus(InvoiceStatus newStatus) {
        status = newStatus;
    }

    // A separate copy. Services change the copy and keep it only if saving works.
    public Invoice copy() {
        return new Invoice(this);
    }

    // ---- Amounts ----

    public BigDecimal getSubtotal() {
        return sumOf(items);
    }

    private static BigDecimal sumOf(List<InvoiceItem> lines) {
        BigDecimal sum = Money.ZERO;
        for (InvoiceItem line : lines) {
            sum = sum.add(line.getTotal());
        }
        return sum;
    }

    public BigDecimal getTotal() {
        return getSubtotal().subtract(discount);
    }

    public BigDecimal getAmountPaid() {
        BigDecimal sum = Money.ZERO;
        for (Payment payment : payments) {
            sum = sum.add(payment.getAmount());
        }
        return sum;
    }

    public BigDecimal getBalance() {
        return getTotal().subtract(getAmountPaid());
    }

    // ---- Getters ----

    @Override
    public String getId() {
        return id;
    }

    // Required by the team's Identifiable interface.
    @Override
    public void setId(String id) {
        if (id == null || id.isBlank()) {
            throw new BillingException("Invoice ID is missing.");
        }
        this.id = id.trim();
    }

    public String getPatientId() {
        return patientId;
    }

    public String getReference() {
        return reference;
    }

    public String getDescription() {
        return description;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public List<InvoiceItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public List<Payment> getPayments() {
        return Collections.unmodifiableList(payments);
    }

    public BigDecimal getDiscount() {
        return discount;
    }

    public InvoiceStatus getStatus() {
        return status;
    }
}