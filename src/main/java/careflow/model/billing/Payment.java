package careflow.model.billing;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

// One payment made on an invoice. It never changes after it is created.
public class Payment implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String invoiceId;
    private final BigDecimal amount;
    private final LocalDateTime paidAt;

    public Payment(String invoiceId, BigDecimal amount, LocalDateTime paidAt) {
        this.invoiceId = invoiceId;
        this.amount = amount;
        this.paidAt = paidAt;
    }

    public String getInvoiceId() {
        return invoiceId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }
}