package careflow.model.billing;

import careflow.util.Money;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Objects;

// One charge on an invoice, e.g. "Consultation" x1 or "Amoxicillin" x21.
// Immutable: once created it never changes.
public final class InvoiceItem implements Serializable {

    // Version number for saved files.
    private static final long serialVersionUID = 1L;

    private final String description;
    private final int quantity;
    private final BigDecimal unitPrice;

    public InvoiceItem(String description, int quantity, BigDecimal unitPrice) {
        // Guards against programming mistakes only; user input is validated before it reaches here.
        if (quantity < 1 || unitPrice.signum() < 0) {
            throw new IllegalArgumentException("Invalid invoice item: " + description);
        }
        this.description = Objects.requireNonNull(description);
        this.quantity = quantity;
        this.unitPrice = Money.round(unitPrice);
    }

    public BigDecimal getLineTotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    public String getDescription() {
        return description;
    }

    public int getQuantity() {
        return quantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }
}
