package careflow.model.billing;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// Rules shared by the two states that still accept money: UNPAID and PARTIALLY_PAID.
// Written once here so the payment rules are not repeated in both classes.
abstract class OpenInvoiceState implements InvoiceState {

    // New charges can be added while the invoice is still open.
    @Override
    public void addItem(Invoice invoice, InvoiceItem item) {
        invoice.addItemDirectly(item);
    }

    // Full or partial payment.
    // Scenario 1 (invalid payment amount): missing, zero, negative, more than 2 decimals, or more than the balance.
    @Override
    public void pay(Invoice invoice, BigDecimal amount) {
        if (amount == null) {
            throw new BillingException("Enter a payment amount.");
        }
        if (amount.signum() <= 0) {
            throw new BillingException("Payment amount must be greater than zero.");
        }
        if (Money.hasMoreThanTwoDecimals(amount)) {
            throw new BillingException("Payment amount can have at most 2 decimal places.");
        }
        BigDecimal value = Money.round(amount);
        if (value.compareTo(invoice.getBalance()) > 0) {
            throw new BillingException("Payment of " + Money.format(value) + " is more than the balance of "
                    + Money.format(invoice.getBalance()) + ".");
        }
        invoice.addPaymentDirectly(new Payment(invoice.getId(), value, LocalDateTime.now()));

        // Transition: the new balance decides the next status.
        if (invoice.getBalance().signum() == 0) {
            invoice.changeStatus(InvoiceStatus.PAID);
        } else {
            invoice.changeStatus(InvoiceStatus.PARTIALLY_PAID);
        }
    }
}