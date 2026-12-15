package careflow.model.billing;

import java.io.Serializable;
import java.math.BigDecimal;

// One line on an invoice, for example "Consultation fee  1 x 300.00".
// It never changes after it is created.
public class InvoiceItem implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String description;
    private final int quantity;
    private final BigDecimal unitPrice;

    public InvoiceItem(String description, int quantity, BigDecimal unitPrice) {
        if (description == null || description.isBlank()) {
            throw new BillingException("Each invoice line needs a description.");
        }
        if (quantity < 1) {
            throw new BillingException("Quantity must be at least 1.");
        }
        if (unitPrice == null || unitPrice.signum() < 0) {
            throw new BillingException("Price cannot be negative.");
        }
        if (Money.hasMoreThanTwoDecimals(unitPrice)) {
            throw new BillingException("Price can have at most 2 decimal places.");
        }
        this.description = description.trim();
        this.quantity = quantity;
        this.unitPrice = Money.round(unitPrice);
    }

    public BigDecimal getTotal() {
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