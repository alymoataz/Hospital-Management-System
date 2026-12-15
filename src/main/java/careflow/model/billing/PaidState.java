package careflow.model.billing;

import java.math.BigDecimal;

// PAID: nothing is left to pay, so the invoice can no longer change.
class PaidState implements InvoiceState {

    @Override
    public void addItem(Invoice invoice, InvoiceItem item) {
        throw new BillingException("Invoice " + invoice.getId()
                + " is already paid. Put new charges on a new invoice.");
    }

    @Override
    public void applyDiscount(Invoice invoice, BigDecimal amount) {
        throw new BillingException("Invoice " + invoice.getId() + " is already paid, so it can't get a discount.");
    }

    @Override
    public void pay(Invoice invoice, BigDecimal amount) {
        throw new BillingException("Invoice " + invoice.getId() + " is already fully paid.");
    }
}