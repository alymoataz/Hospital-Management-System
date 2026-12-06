package careflow.model.billing;

import careflow.util.Money;
import careflow.util.Result;

import java.math.BigDecimal;

// UNPAID: no payment recorded yet. Everything is allowed, including a discount.
final class UnpaidState extends OpenInvoiceState {

    @Override
    public Result<Invoice> applyDiscount(Invoice invoice, BigDecimal amount) {
        if (amount == null) {
            return Result.fail("Enter a discount amount.");
        }
        BigDecimal value = Money.round(amount);
        if (value.signum() < 0) {
            return Result.fail("Discount cannot be negative.");
        }
        if (value.compareTo(invoice.getSubtotal()) > 0) {
            return Result.fail("Discount cannot be more than the subtotal of "
                    + Money.format(invoice.getSubtotal()) + ".");
        }
        invoice.setDiscountDirectly(value);

        // Transition: a full discount leaves nothing to pay, so the invoice is settled.
        if (invoice.getBalance().signum() == 0) {
            invoice.changeStatus(InvoiceStatus.PAID);
        }
        return Result.ok(invoice, "Discount applied. New total: " + Money.format(invoice.getTotal()) + ".");
    }
}
