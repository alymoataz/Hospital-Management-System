package careflow.model.billing;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

// One payment made against an invoice (an entry in the payment history). Immutable.
public final class Payment implements Serializable {

    // Version number for saved files.
    private static final long serialVersionUID = 1L;

    private final BigDecimal amount;
    private final LocalDateTime paidAt;

    // Package-private: payments are only created by the invoice states, after the amount is checked.
    Payment(BigDecimal amount, LocalDateTime paidAt) {
        this.amount = amount;
        this.paidAt = paidAt;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }
}
