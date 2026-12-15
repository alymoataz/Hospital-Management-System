package careflow.model.billing;

import java.math.BigDecimal;

// UNPAID: no payment yet. Payments, new charges and a discount are allowed.
class UnpaidState extends OpenInvoiceState {

    @Override
    public void applyDiscount(Invoice invoice, BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new BillingException("Discount must be greater than zero.");
        }
        if (Money.hasMoreThanTwoDecimals(amount)) {
            throw new BillingException("Discount can have at most 2 decimal places.");
        }
        BigDecimal value = Money.round(amount);
        if (value.compareTo(invoice.getBalance()) > 0) {
            throw new BillingException("Discount of " + Money.format(value) + " is more than the balance of "
                    + Money.format(invoice.getBalance()) + ".");
        }
        invoice.addDiscountDirectly(value);

        // Transition: a discount of the whole balance leaves nothing to pay.
        if (invoice.getBalance().signum() == 0) {
            invoice.changeStatus(InvoiceStatus.PAID);
        }
    }
}