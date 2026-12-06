package careflow.model.billing;

import careflow.util.Money;
import careflow.util.Result;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// Shared behavior of the two states that still accept money: UNPAID and PARTIALLY_PAID.
// Written once here so the payment rules are not repeated in both classes.
abstract class OpenInvoiceState implements InvoiceState {

    @Override
    public Result<Invoice> addItem(Invoice invoice, InvoiceItem item) {
        invoice.addItemDirectly(item);
        return Result.ok(invoice, "Added \"" + item.getDescription() + "\". New balance: "
                + Money.format(invoice.getBalance()) + ".");
    }

    // Scenario 1: invalid payment amount (zero, negative, or more than the balance).
    @Override
    public Result<Invoice> pay(Invoice invoice, BigDecimal amount) {
        if (amount == null) {
            return Result.fail("Enter a payment amount.");
        }
        BigDecimal value = Money.round(amount);
        if (value.signum() <= 0) {
            return Result.fail("Payment amount must be greater than zero.");
        }
        if (value.compareTo(invoice.getBalance()) > 0) {
            return Result.fail("Payment of " + Money.format(value) + " is more than the balance of "
                    + Money.format(invoice.getBalance()) + ".");
        }
        invoice.addPaymentDirectly(new Payment(value, LocalDateTime.now()));

        // Transition: the new balance decides the next state.
        if (invoice.getBalance().signum() == 0) {
            invoice.changeStatus(InvoiceStatus.PAID);
            return Result.ok(invoice, "Payment recorded. Invoice " + invoice.getId() + " is fully paid.");
        }
        invoice.changeStatus(InvoiceStatus.PARTIALLY_PAID);
        return Result.ok(invoice, "Payment recorded. Remaining balance: "
                + Money.format(invoice.getBalance()) + ".");
    }
}
