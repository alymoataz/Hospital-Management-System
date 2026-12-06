package careflow.model.billing;

import careflow.model.Identifiable;
import careflow.util.Result;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

// A bill for one patient: items, an optional discount, and the payments made.
// This is the Context of the State pattern: it never checks its own status with if/else,
// it hands every operation to the object of its current status (see InvoiceState).
public final class Invoice implements Identifiable, Serializable {

    // Version number for saved files.
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String patientId;
    private final String patientName;
    private final String source;  // what it is for, e.g. "Visit V-0012" or "Prescription RX-0003"
    private final LocalDateTime issuedAt;
    private final List<InvoiceItem> items;
    private final List<Payment> payments;
    private BigDecimal discount;
    private InvoiceStatus status;

    public Invoice(String id, String patientId, String patientName, String source, List<InvoiceItem> items) {
        this.id = Objects.requireNonNull(id);
        this.patientId = Objects.requireNonNull(patientId);
        this.patientName = Objects.requireNonNullElse(patientName, "");
        this.source = Objects.requireNonNullElse(source, "");
        this.issuedAt = LocalDateTime.now();
        this.items = new ArrayList<>(items);
        this.payments = new ArrayList<>();
        this.discount = BigDecimal.ZERO;
        // Nothing to pay (e.g. a free consultation) means the invoice is settled from the start.
        this.status = getBalance().signum() == 0 ? InvoiceStatus.PAID : InvoiceStatus.UNPAID;
    }

    // Copy constructor used by copy(). Items and payments are immutable, so copying the lists is enough.
    private Invoice(Invoice other) {
        this.id = other.id;
        this.patientId = other.patientId;
        this.patientName = other.patientName;
        this.source = other.source;
        this.issuedAt = other.issuedAt;
        this.items = new ArrayList<>(other.items);
        this.payments = new ArrayList<>(other.payments);
        this.discount = other.discount;
        this.status = other.status;
    }

    // ----- Operations: each one is handled by the current state -----

    public Result<Invoice> addItem(InvoiceItem item) {
        return status.behavior().addItem(this, item);
    }

    public Result<Invoice> applyDiscount(BigDecimal amount) {
        return status.behavior().applyDiscount(this, amount);
    }

    public Result<Invoice> pay(BigDecimal amount) {
        return status.behavior().pay(this, amount);
    }

    // A separate copy. Services change the copy and keep it only if saving works.
    public Invoice copy() {
        return new Invoice(this);
    }

    // ----- Calculated amounts -----

    public BigDecimal getSubtotal() {
        BigDecimal sum = BigDecimal.ZERO;
        for (InvoiceItem item : items) {
            sum = sum.add(item.getLineTotal());
        }
        return sum;
    }

    public BigDecimal getTotal() {
        return getSubtotal().subtract(discount);
    }

    public BigDecimal getAmountPaid() {
        BigDecimal sum = BigDecimal.ZERO;
        for (Payment payment : payments) {
            sum = sum.add(payment.getAmount());
        }
        return sum;
    }

    public BigDecimal getBalance() {
        return getTotal().subtract(getAmountPaid());
    }

    // ----- Changes made only by the state classes (package-private, so the screens cannot skip the rules) -----

    void addItemDirectly(InvoiceItem item) {
        items.add(item);
    }

    void setDiscountDirectly(BigDecimal discount) {
        this.discount = discount;
    }

    void addPaymentDirectly(Payment payment) {
        payments.add(payment);
    }

    void changeStatus(InvoiceStatus status) {
        this.status = status;
    }

    // ----- Getters -----

    @Override
    public String getId() {
        return id;
    }

    public String getPatientId() {
        return patientId;
    }

    public String getPatientName() {
        return patientName;
    }

    public String getSource() {
        return source;
    }

    public LocalDateTime getIssuedAt() {
        return issuedAt;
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
